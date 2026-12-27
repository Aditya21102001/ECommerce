<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import AppLoading from '../../components/common/AppLoading.vue'
import { useAppConfirm, useAppToast } from '../../composables/useFeedback'
import { formatAmount } from '../../utils/format'
import type { CartItemResponse } from '../../types/commerce'
import { useCartStore } from '../../stores/cartStore'

const cartStore = useCartStore()
const confirm = useAppConfirm()
const toast = useAppToast()
const router = useRouter()

const sellerGroups = computed(() => {
  const groupedItems = new Map<number, CartItemResponse[]>()
  for (const item of cartStore.cart?.items ?? []) {
    const items = groupedItems.get(item.sellerId) ?? []
    items.push(item)
    groupedItems.set(item.sellerId, items)
  }
  return [...groupedItems.entries()].map(([sellerId, items]) => ({
    sellerId,
    sellerName: items[0]?.sellerName ?? 'Seller',
    items,
  }))
})

function refreshCart(force = false): void {
  void cartStore.loadCart(force).catch((error: unknown) => {
    console.error('Unable to refresh the customer cart.', error)
  })
}

onMounted(() => {
  refreshCart()
})

async function changeQuantity(
  item: CartItemResponse,
  direction: -1 | 1,
): Promise<void> {
  let nextQuantity = item.quantity + direction
  if (direction === -1 && item.quantity > item.availableQuantity) {
    nextQuantity = item.availableQuantity
  }

  try {
    await cartStore.updateQuantity(item.itemId, nextQuantity)
  } catch {
    toast.error(cartStore.error || 'Unable to update this quantity.')
  }
}

async function setAvailableQuantity(item: CartItemResponse): Promise<void> {
  try {
    await cartStore.updateQuantity(item.itemId, item.availableQuantity)
  } catch {
    toast.error(cartStore.error || 'Unable to update this quantity.')
  }
}

function requestRemove(item: CartItemResponse): void {
  confirm.require({
    header: 'Remove item',
    message: `Remove ${item.productName} from your cart?`,
    acceptLabel: 'Remove',
    accept: () => {
      void removeItem(item)
    },
  })
}

async function removeItem(item: CartItemResponse): Promise<void> {
  try {
    const removed = await cartStore.removeItem(item.itemId)
    if (removed) {
      toast.success(`${item.productName} was removed from your cart.`)
    }
  } catch {
    toast.error(cartStore.error || 'Unable to remove this item.')
  }
}

function openCheckout(): void {
  void router.push({ name: 'customer-checkout' })
}
</script>

<template>
  <section class="space-y-6">
    <header>
      <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
        Your ShopSphere basket
      </p>
      <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-950">
        Shopping cart
      </h1>
    </header>

    <AppLoading
      v-if="cartStore.loading && !cartStore.loaded"
      label="Loading your cart"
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
        @click="refreshCart(true)"
      />
    </div>

    <div
      v-else-if="!cartStore.cart?.items.length"
      class="rounded-2xl border border-slate-200 bg-white p-8 text-center shadow-sm sm:p-12"
    >
      <h2 class="text-xl font-semibold text-slate-950">
        Your cart is empty
      </h2>
      <p class="mt-2 text-slate-600">
        Browse the marketplace to find something you love.
      </p>
      <RouterLink
        to="/customer"
        class="mt-5 inline-flex min-h-11 items-center rounded-lg bg-brand-600 px-5 py-2.5 font-semibold text-white hover:bg-brand-700"
      >
        Browse products
      </RouterLink>
    </div>

    <template v-else>
      <Message
        v-if="cartStore.error"
        severity="error"
        :closable="false"
      >
        {{ cartStore.error }}
      </Message>

      <Message
        v-if="!cartStore.cart.allItemsAvailable"
        severity="warn"
        :closable="false"
      >
        Some items are unavailable or exceed current stock. Update quantities or remove them before checkout.
      </Message>

      <Message
        v-if="cartStore.cart.totals.length > 1"
        severity="warn"
        :closable="false"
      >
        Each order must use one currency. Remove products in other currencies to continue.
      </Message>

      <div class="grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_20rem]">
        <div class="space-y-5">
          <section
            v-for="group in sellerGroups"
            :key="group.sellerId"
            class="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm"
          >
            <h2 class="border-b border-slate-200 px-4 py-3 text-sm font-semibold text-slate-900 sm:px-5">
              Sold by {{ group.sellerName }}
            </h2>
            <ul class="divide-y divide-slate-100">
              <li
                v-for="item in group.items"
                :key="item.itemId"
                class="flex flex-col gap-4 p-4 sm:flex-row sm:items-center sm:justify-between sm:px-5"
              >
                <div class="min-w-0">
                  <h3 class="font-semibold text-slate-950">
                    {{ item.productName }}
                  </h3>
                  <p class="mt-1 text-sm text-slate-500">
                    SKU {{ item.sku }}
                  </p>
                  <p class="mt-1 text-sm text-slate-700">
                    {{ formatAmount(item.unitPrice, item.currency) }} each
                  </p>
                  <p
                    v-if="!item.available"
                    class="mt-2 text-sm font-medium text-red-700"
                    role="status"
                  >
                    <template v-if="item.availableQuantity === 0">
                      Currently unavailable
                    </template>
                    <template v-else-if="item.quantity > item.availableQuantity">
                      Only {{ item.availableQuantity }} available
                    </template>
                    <template v-else>
                      Product is no longer available for purchase
                    </template>
                  </p>
                </div>

                <div class="flex flex-wrap items-center gap-3">
                  <div class="flex items-center rounded-lg border border-slate-300">
                    <Button
                      type="button"
                      label="-"
                      text
                      rounded
                      :aria-label="`Decrease ${item.productName} quantity`"
                      :disabled="cartStore.mutating || item.availableQuantity === 0 || item.quantity === 1"
                      @click="changeQuantity(item, -1)"
                    />
                    <span
                      class="min-w-8 text-center font-medium"
                      aria-live="polite"
                    >
                      {{ item.quantity }}
                    </span>
                    <Button
                      type="button"
                      label="+"
                      text
                      rounded
                      :aria-label="`Increase ${item.productName} quantity`"
                      :disabled="cartStore.mutating || item.quantity >= item.availableQuantity"
                      @click="changeQuantity(item, 1)"
                    />
                  </div>
                  <Button
                    v-if="item.quantity > item.availableQuantity && item.availableQuantity > 0"
                    type="button"
                    label="Set to available"
                    severity="warn"
                    size="small"
                    outlined
                    :disabled="cartStore.mutating"
                    @click="setAvailableQuantity(item)"
                  />
                  <Button
                    type="button"
                    label="Remove"
                    severity="danger"
                    text
                    :disabled="cartStore.mutating"
                    @click="requestRemove(item)"
                  />
                  <p class="w-full text-right font-semibold text-slate-950 sm:w-auto">
                    {{ formatAmount(item.lineSubtotal, item.currency) }}
                  </p>
                </div>
              </li>
            </ul>
          </section>
        </div>

        <aside class="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 class="text-lg font-semibold text-slate-950">
            Order summary
          </h2>
          <div
            v-for="total in cartStore.cart.totals"
            :key="total.currency"
            class="mt-4 space-y-2 border-b border-slate-100 pb-4"
          >
            <div class="flex justify-between gap-3 text-sm text-slate-600">
              <span>Subtotal</span>
              <span>{{ formatAmount(total.subtotal, total.currency) }}</span>
            </div>
            <div class="flex justify-between gap-3 font-semibold text-slate-950">
              <span>Cart total</span>
              <span>{{ formatAmount(total.total, total.currency) }}</span>
            </div>
          </div>
          <p class="mt-3 text-xs leading-5 text-slate-500">
            Check your delivery address at checkout. Pay in cash on delivery.
          </p>
          <Button
            type="button"
            label="Continue to checkout"
            class="mt-5 w-full"
            :disabled="!cartStore.canCheckout || cartStore.mutating"
            @click="openCheckout"
          />
          <RouterLink
            to="/customer"
            class="mt-3 inline-flex w-full justify-center py-2 text-sm font-medium text-brand-700 hover:text-brand-800"
          >
            Continue shopping
          </RouterLink>
        </aside>
      </div>
    </template>
  </section>
</template>
