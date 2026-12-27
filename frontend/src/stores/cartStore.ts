import { defineStore } from 'pinia'
import { cartService } from '../services/customerService'
import { getApiErrorMessage } from '../services/api'
import type { CartResponse, OrderResponse } from '../types/commerce'

let cartLoadRequest: Promise<void> | null = null

interface CartState {
  cart: CartResponse | null
  loaded: boolean
  loading: boolean
  mutating: boolean
  checkoutInProgress: boolean
  error: string
  sessionVersion: number
}

export const useCartStore = defineStore('cart', {
  state: (): CartState => ({
    cart: null,
    loaded: false,
    loading: false,
    mutating: false,
    checkoutInProgress: false,
    error: '',
    sessionVersion: 0,
  }),

  getters: {
    itemCount: (state) =>
      state.cart?.items.reduce((count, item) => count + item.quantity, 0) ?? 0,
    canCheckout: (state) =>
      Boolean(
        state.cart &&
          state.cart.items.length > 0 &&
          state.cart.allItemsAvailable &&
          state.cart.totals.length === 1,
      ),
  },

  actions: {
    async loadCart(force = false): Promise<void> {
      if (!force && this.loaded) {
        return
      }
      if (cartLoadRequest) {
        return cartLoadRequest
      }

      const requestVersion = this.sessionVersion
      this.loading = true
      this.error = ''
      const request = cartService
        .getCart()
        .then((cart) => {
          if (requestVersion === this.sessionVersion) {
            this.cart = cart
            this.loaded = true
          }
        })
        .catch((error: unknown) => {
          if (requestVersion === this.sessionVersion) {
            this.error = getApiErrorMessage(
              error,
              'Unable to load your cart.',
            )
          }
          throw error
        })
        .finally(() => {
          if (requestVersion === this.sessionVersion) {
            this.loading = false
          }
          if (cartLoadRequest === request) {
            cartLoadRequest = null
          }
        })

      cartLoadRequest = request
      return request
    },

    async addProduct(
      productId: number,
      quantity: number,
      availableQuantity: number,
    ): Promise<boolean> {
      if (this.mutating || this.loading || this.checkoutInProgress) {
        return false
      }
      if (
        !Number.isSafeInteger(quantity) ||
        quantity < 1 ||
        quantity > availableQuantity
      ) {
        throw new Error('Choose a quantity that is currently in stock.')
      }
      const requestVersion = this.sessionVersion
      await this.mutateCart(() =>
        cartService.addItem(productId, quantity),
        requestVersion,
      )
      return requestVersion === this.sessionVersion
    },

    async updateQuantity(itemId: number, quantity: number): Promise<boolean> {
      if (this.mutating || this.loading || this.checkoutInProgress) {
        return false
      }
      const item = this.cart?.items.find((cartItem) => cartItem.itemId === itemId)
      if (!item) {
        throw new Error('This cart item is no longer available.')
      }
      if (
        !Number.isSafeInteger(quantity) ||
        quantity < 1 ||
        quantity > item.availableQuantity
      ) {
        throw new Error(
          `Choose a quantity between 1 and ${item.availableQuantity}.`,
        )
      }
      if (quantity === item.quantity) {
        return true
      }
      const requestVersion = this.sessionVersion
      await this.mutateCart(
        () => cartService.updateItem(itemId, quantity),
        requestVersion,
      )
      return requestVersion === this.sessionVersion
    },

    async removeItem(itemId: number): Promise<boolean> {
      if (this.mutating || this.loading || this.checkoutInProgress) {
        return false
      }
      this.mutating = true
      this.error = ''
      const requestVersion = this.sessionVersion
      let itemDeleted = false
      try {
        await cartService.removeItem(itemId)
        itemDeleted = true
        if (requestVersion !== this.sessionVersion) {
          return false
        }
        await this.loadCart(true)
        return requestVersion === this.sessionVersion
      } catch (error: unknown) {
        if (requestVersion === this.sessionVersion) {
          if (itemDeleted) {
            this.loaded = false
            this.cart = null
            this.error =
              'The item was removed, but the updated cart could not be loaded.'
          } else {
            this.error = getApiErrorMessage(
              error,
              'Unable to remove this item from your cart.',
            )
          }
        }
        throw error
      } finally {
        if (requestVersion === this.sessionVersion) {
          this.mutating = false
        }
      }
    },

    async mutateCart(
      mutation: () => Promise<CartResponse>,
      requestVersion: number,
    ): Promise<void> {
      this.mutating = true
      this.error = ''
      try {
        const cart = await mutation()
        if (requestVersion === this.sessionVersion) {
          this.cart = cart
          this.loaded = true
        }
      } catch (error: unknown) {
        if (requestVersion === this.sessionVersion) {
          this.error = getApiErrorMessage(error, 'Unable to update your cart.')
        }
        throw error
      } finally {
        if (requestVersion === this.sessionVersion) {
          this.mutating = false
        }
      }
    },

    async checkout(): Promise<OrderResponse | null> {
      if (this.checkoutInProgress || this.loading || this.mutating || !this.canCheckout) {
        return null
      }

      this.checkoutInProgress = true
      this.error = ''
      const requestVersion = this.sessionVersion
      try {
        const order = await cartService.checkout()
        if (requestVersion !== this.sessionVersion) {
          return null
        }
        this.clearCart()
        return order
      } catch (error: unknown) {
        if (requestVersion === this.sessionVersion) {
          this.error = getApiErrorMessage(
            error,
            'Checkout could not be completed. Review your cart and try again.',
          )
        }
        throw error
      } finally {
        if (requestVersion === this.sessionVersion) {
          this.checkoutInProgress = false
        }
      }
    },

    clearCart(): void {
      // Bump sessionVersion so in-flight requests from the previous session can't overwrite cleared state.
      this.sessionVersion += 1
      cartLoadRequest = null
      this.cart = null
      this.loaded = false
      this.loading = false
      this.mutating = false
      this.checkoutInProgress = false
      this.error = ''
    },
  },
})
