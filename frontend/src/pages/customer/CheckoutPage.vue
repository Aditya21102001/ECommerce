<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import CustomerProfile from '../../components/customer/CustomerProfile.vue'
import OrderSummary from '../../components/common/OrderSummary.vue'
import AppLoading from '../../components/common/AppLoading.vue'
import { getApiErrorMessage } from '../../services/api'
import { formatAmount } from '../../utils/format'
import { useCartStore } from '../../stores/cartStore'
import type {
  DeliveryAddress,
  OrderResponse,
} from '../../types/commerce'

const cartStore = useCartStore()
const deliveryAddress = ref<DeliveryAddress | null>(null)
const submitting = ref(false)
const checkoutError = ref('')
const completedOrder = ref<OrderResponse | null>(null)

async function loadCart(): Promise<void> {
  try {
    await cartStore.loadCart()
  } catch (error: unknown) {
    cartStore.error = getApiErrorMessage(error, 'Unable to load your cart.')
  }
}

onMounted(loadCart)

async function submitCheckout(): Promise<void> {
  if (submitting.value || cartStore.checkoutInProgress) {
    return
  }
  if (!deliveryAddress.value) {
    checkoutError.value = 'Save a delivery address to continue.'
    return
  }
  if (!cartStore.canCheckout) {
    checkoutError.value = 'Resolve unavailable items and currency restrictions before checkout.'
    return
  }

  submitting.value = true
  checkoutError.value = ''
  try {
    completedOrder.value = await cartStore.checkout()
    if (!completedOrder.value) {
      checkoutError.value = cartStore.error || 'Checkout could not be completed.'
    }
  } catch (error: unknown) {
    checkoutError.value = getApiErrorMessage(
      error,
      'Checkout could not be completed. Review your cart and try again.',
    )
    try {
      await cartStore.loadCart(true)
      if (cartStore.cart?.items.length === 0) {
        checkoutError.value =
          'We could not confirm the response and your cart is now empty. Checkout may have completed. Check your order history before trying again.'
      }
    } catch (refreshError: unknown) {
      cartStore.error = getApiErrorMessage(
        refreshError,
        'The checkout failed and the current cart could not be refreshed.',
      )
    }
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="space-y-6">
    <header>
      <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
        Secure checkout
      </p>
      <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-950">
        Checkout
      </h1>
    </header>

    <AppLoading
      v-if="!completedOrder && !cartStore.loaded && (cartStore.loading || !cartStore.error)"
      label="Preparing checkout"
    />

    <div
      v-else-if="cartStore.error && !cartStore.loaded"
      class="space-y-3"
    >
      <Message
        severity="error"
        :closable="false"
      >
        {{ cartStore.error }}
      </Message>
      <Button
        type="button"
        label="Retry"
        severity="secondary"
        outlined
        @click="loadCart"
      />
    </div>

    <article
      v-else-if="completedOrder"
      class="space-y-6 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-8"
    >
      <div>
        <p class="text-sm font-semibold uppercase tracking-wide text-emerald-700">
          Order confirmed
        </p>
        <h2 class="mt-2 text-2xl font-bold">
          Order #{{ completedOrder.id }} placed
        </h2>
        <p class="mt-2 text-slate-600">
          Pay each seller in cash when their items arrive.
        </p>
      </div>
      <OrderSummary :order="completedOrder" />
      <div class="flex flex-wrap items-center justify-between gap-3 border-t border-slate-200 pt-5">
        <div class="flex flex-wrap gap-3">
          <RouterLink
            :to="{
              name: 'customer-order-details',
              params: { orderId: completedOrder.id },
            }"
            class="inline-flex min-h-11 items-center rounded-lg bg-brand-600 px-5 py-2.5 font-semibold text-white hover:bg-brand-700"
          >
            View order details
          </RouterLink>
          <RouterLink
            to="/customer/orders"
            class="inline-flex min-h-11 items-center rounded-lg border border-slate-300 px-5 py-2.5 font-semibold text-slate-700 hover:bg-slate-50"
          >
            View my orders
          </RouterLink>
          <RouterLink
            to="/customer"
            class="inline-flex min-h-11 items-center rounded-lg bg-brand-600 px-5 py-2.5 font-semibold text-white hover:bg-brand-700"
          >
            Continue shopping
          </RouterLink>
        </div>
      </div>
    </article>

    <div
      v-else-if="!cartStore.cart?.items.length && cartStore.loaded"
      class="rounded-2xl border border-slate-200 bg-white p-8 text-center shadow-sm"
    >
      <Message
        v-if="checkoutError"
        severity="error"
        :closable="false"
        class="mb-5 text-left"
      >
        {{ checkoutError }}
      </Message>
      <h2 class="text-xl font-semibold text-slate-950">
        Your cart is empty
      </h2>
      <RouterLink
        to="/customer"
        class="mt-4 inline-flex min-h-11 items-center rounded-lg bg-brand-600 px-5 py-2.5 font-semibold text-white hover:bg-brand-700"
      >
        Browse products
      </RouterLink>
    </div>

    <div
      v-else
      class="grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_20rem]"
    >
      <div class="space-y-5">
        <Message
          v-if="checkoutError"
          severity="error"
          :closable="false"
        >
          {{ checkoutError }}
        </Message>
        <Message
          v-if="cartStore.error"
          severity="error"
          :closable="false"
        >
          {{ cartStore.error }}
        </Message>

        <Message
          v-if="cartStore.cart && !cartStore.cart.allItemsAvailable"
          severity="warn"
          :closable="false"
        >
          The cart has items that are unavailable or exceed current stock. Return to your cart to resolve them.
          <RouterLink
            to="/customer/cart"
            class="ml-1 font-semibold underline"
          >
            Review cart
          </RouterLink>
        </Message>
        <Message
          v-if="cartStore.cart && cartStore.cart.totals.length > 1"
          severity="warn"
          :closable="false"
        >
          Each order must use one currency. Remove products in other currencies first.
        </Message>

        <CustomerProfile
          v-model="deliveryAddress"
          checkout
          :disabled="submitting"
        />
      </div>

      <aside class="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
        <h2 class="text-lg font-semibold text-slate-950">
          Order summary
        </h2>
        <ul
          v-if="cartStore.cart"
          class="mt-4 divide-y divide-slate-100"
        >
          <li
            v-for="item in cartStore.cart.items"
            :key="item.itemId"
            class="flex justify-between gap-3 py-3 text-sm"
          >
            <span class="text-slate-700">
              {{ item.productName }} × {{ item.quantity }}<br><small>{{ item.sellerName }}</small>
            </span>
            <span class="shrink-0 font-medium text-slate-950">
              {{ formatAmount(item.lineSubtotal, item.currency) }}
            </span>
          </li>
        </ul>

        <div
          v-for="total in cartStore.cart?.totals ?? []"
          :key="total.currency"
          class="space-y-2 border-t border-slate-200 pt-4"
        >
          <div class="flex justify-between gap-3 text-sm text-slate-600">
            <span>Subtotal</span>
            <span>{{ formatAmount(total.subtotal, total.currency) }}</span>
          </div>
          <div class="flex justify-between gap-3 font-semibold text-slate-950">
            <span>Order total</span>
            <span>{{ formatAmount(total.total, total.currency) }}</span>
          </div>
        </div>

        <p class="mt-3 text-xs leading-5 text-slate-500">
          Cash on delivery. Pay each seller when your items arrive.
        </p>

        <p
          v-if="deliveryAddress"
          class="mt-4 rounded-lg bg-slate-50 p-3 text-sm leading-5 text-slate-600"
        >
          Deliver to <span class="font-medium text-slate-900">{{ deliveryAddress.recipientName }}</span><br>
          {{ deliveryAddress.city }}, {{ deliveryAddress.region }}
        </p>

        <Button
          type="button"
          label="Place order"
          class="mt-5 w-full"
          :loading="submitting || cartStore.checkoutInProgress"
          :disabled="!cartStore.canCheckout || !deliveryAddress || submitting || cartStore.mutating || cartStore.loading"
          @click="submitCheckout"
        />
        <p
          v-if="!deliveryAddress"
          class="mt-2 text-center text-xs text-slate-500"
        >
          Save a delivery address to place your order.
        </p>
        <RouterLink
          to="/customer/cart"
          class="mt-3 inline-flex w-full justify-center py-2 text-sm font-medium text-brand-700 hover:text-brand-800"
        >
          Return to cart
        </RouterLink>
      </aside>
    </div>
  </section>
</template>
