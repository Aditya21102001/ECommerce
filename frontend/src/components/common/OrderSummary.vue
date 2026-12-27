<script setup lang="ts">
import type { OrderResponse } from '../../types/commerce'
import { formatAmount } from '../../utils/format'
import OrderStatusTracker from '../customer/OrderStatusTracker.vue'

defineProps<{ order: OrderResponse }>()
</script>

<template>
  <div class="grid items-start gap-5 lg:grid-cols-[minmax(0,1fr)_20rem]">
    <section class="space-y-4">
      <h2 class="text-lg font-semibold text-slate-950">
        Seller orders and items
      </h2>
      <article
        v-for="sellerOrder in order.sellerOrders"
        :key="sellerOrder.id"
        class="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm"
      >
        <header class="flex flex-col justify-between gap-2 border-b border-slate-100 p-4 sm:flex-row sm:items-center">
          <div>
            <h3 class="font-semibold text-slate-950">
              {{ sellerOrder.sellerName || 'Seller' }}
            </h3>
            <p class="mt-1 text-sm text-slate-600">
              Seller order #{{ sellerOrder.id }} · {{ sellerOrder.paymentStatus }}
            </p>
          </div>
          <p class="font-semibold text-slate-950">
            {{ formatAmount(sellerOrder.totalAmount, sellerOrder.currency) }}
          </p>
        </header>
        <OrderStatusTracker
          class="p-4"
          :status="sellerOrder.status"
        />
        <ul class="divide-y divide-slate-100">
          <li
            v-for="item in sellerOrder.items"
            :key="item.id"
            class="flex flex-col justify-between gap-2 p-4 sm:flex-row sm:items-center"
          >
            <div>
              <p class="font-medium text-slate-900">
                {{ item.productName }}
              </p>
              <p class="mt-1 text-sm text-slate-500">
                SKU {{ item.productSku }} · Qty {{ item.quantity }} ·
                {{ formatAmount(item.unitPrice, sellerOrder.currency) }} each
              </p>
            </div>
            <p class="font-medium text-slate-900">
              {{ formatAmount(item.lineTotal, sellerOrder.currency) }}
            </p>
          </li>
          <li
            v-if="sellerOrder.items.length === 0"
            class="p-4 text-sm text-slate-500"
          >
            No items were returned for this seller order.
          </li>
        </ul>
      </article>
    </section>

    <aside class="space-y-5">
      <section class="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
        <h2 class="text-lg font-semibold text-slate-950">
          Delivery address
        </h2>
        <p class="mt-3 text-sm leading-6 text-slate-700">
          {{ order.shippingAddress.recipientName }}<br>
          {{ order.shippingAddress.addressLine1 }}
          <template v-if="order.shippingAddress.addressLine2">
            , {{ order.shippingAddress.addressLine2 }}
          </template><br>
          {{ order.shippingAddress.city }}, {{ order.shippingAddress.region }}
          {{ order.shippingAddress.postalCode }}<br>
          {{ order.shippingAddress.country }}<br>
          {{ order.shippingAddress.phone }}
        </p>
      </section>

      <section class="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
        <h2 class="text-lg font-semibold text-slate-950">
          Order total
        </h2>
        <p class="mt-3 text-xl font-bold text-slate-950">
          {{ formatAmount(order.totalAmount, order.currency) }}
        </p>
        <p class="mt-2 text-xs leading-5 text-slate-500">
          Cash on delivery · {{ order.paymentStatus }}
        </p>
      </section>
    </aside>
  </div>
</template>
