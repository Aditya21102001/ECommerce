<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Paginator from 'primevue/paginator'
import Tag from 'primevue/tag'
import AppLoading from '../../components/common/AppLoading.vue'
import { getApiErrorMessage } from '../../services/api'
import { formatAmount, formatOrderDate } from '../../utils/format'
import { orderService } from '../../services/customerService'
import type { PageResponse } from '../../types/common'
import type { OrderResponse } from '../../types/commerce'
import {
  orderStatusLabel,
  orderStatusSeverity,
} from '../../utils/status'

const PAGE_SIZE = 10
const orders = ref<PageResponse<OrderResponse> | null>(null)
const page = ref(0)
const loading = ref(false)
const error = ref('')
let latestRequest = 0
let lastRequestKey = ''

async function loadOrders(retry = false): Promise<void> {
  const requestKey = `${page.value}:${PAGE_SIZE}`
  if (!retry && requestKey === lastRequestKey) {
    return
  }
  lastRequestKey = requestKey
  const requestId = ++latestRequest

  loading.value = true
  error.value = ''
  try {
    const result = await orderService.getOrders(page.value, PAGE_SIZE)
    if (requestId === latestRequest) {
      orders.value = result
    }
  } catch (requestError: unknown) {
    if (requestId === latestRequest) {
      error.value = getApiErrorMessage(
        requestError,
        'Unable to load your order history.',
      )
    }
  } finally {
    if (requestId === latestRequest) {
      loading.value = false
    }
  }
}

function changePage(event: { page: number }): void {
  if (event.page === page.value) {
    return
  }
  page.value = event.page
  void loadOrders()
}

onMounted(() => {
  void loadOrders()
})
</script>

<template>
  <section class="space-y-6">
    <header>
      <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
        Customer account
      </p>
      <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-950">
        My orders
      </h1>
      <p class="mt-2 text-slate-600">
        Review customer checkouts and the seller-specific orders within each one.
      </p>
    </header>

    <AppLoading
      v-if="loading && !orders"
      label="Loading your orders"
    />

    <div
      v-else-if="error && !orders"
      class="space-y-3"
    >
      <Message
        severity="error"
        :closable="false"
      >
        {{ error }}
      </Message>
      <Button
        type="button"
        label="Retry"
        severity="secondary"
        outlined
        @click="loadOrders(true)"
      />
    </div>

    <template v-else-if="orders">
      <div
        v-if="error"
        class="flex flex-col gap-3"
      >
        <Message
          severity="error"
          :closable="false"
        >
          {{ error }}
        </Message>
        <Button
          type="button"
          label="Retry"
          severity="secondary"
          outlined
          class="self-start"
          @click="loadOrders(true)"
        />
      </div>

      <AppLoading
        v-if="loading"
        label="Updating order history"
      />

      <div
        v-else-if="orders.content.length === 0"
        class="rounded-2xl border border-slate-200 bg-white p-8 text-center shadow-sm sm:p-12"
      >
        <h2 class="text-xl font-semibold text-slate-950">
          No orders yet
        </h2>
        <p class="mt-2 text-slate-600">
          Completed checkouts will appear here.
        </p>
        <RouterLink
          to="/customer"
          class="mt-5 inline-flex min-h-11 items-center rounded-lg bg-brand-600 px-5 py-2.5 font-semibold text-white hover:bg-brand-700"
        >
          Browse products
        </RouterLink>
      </div>

      <div
        v-else
        class="space-y-4"
      >
        <article
          v-for="order in orders.content"
          :key="order.id"
          class="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:p-5"
        >
          <div class="flex flex-col justify-between gap-3 sm:flex-row sm:items-start">
            <div>
              <p class="text-xs font-semibold uppercase tracking-wide text-slate-500">
                Customer checkout
              </p>
              <h2 class="mt-1 text-lg font-semibold text-slate-950">
                Order #{{ order.id }}
              </h2>
              <p class="mt-1 text-sm text-slate-600">
                Placed {{ formatOrderDate(order.createdAt) }} · Cash on delivery · {{ order.paymentStatus }}
              </p>
            </div>
            <div class="flex flex-wrap items-center gap-3">
              <Tag
                :value="orderStatusLabel(order.status)"
                :severity="orderStatusSeverity(order.status)"
              />
              <p class="font-semibold text-slate-950">
                {{ formatAmount(order.totalAmount, order.currency) }}
              </p>
            </div>
          </div>

          <div class="mt-4 border-t border-slate-100 pt-4">
            <h3 class="text-sm font-semibold text-slate-800">
              Seller-specific orders
            </h3>
            <p
              v-if="order.sellerOrders.length === 0"
              class="mt-2 text-sm text-slate-500"
            >
              No seller order details were returned.
            </p>
            <ul
              v-else
              class="mt-2 divide-y divide-slate-100"
            >
              <li
                v-for="sellerOrder in order.sellerOrders"
                :key="sellerOrder.id"
                class="flex flex-col gap-2 py-3 sm:flex-row sm:items-center sm:justify-between"
              >
                <div>
                  <p class="font-medium text-slate-900">
                    {{ sellerOrder.sellerName || 'Seller' }}
                    <span class="ml-1 text-xs font-normal text-slate-500">
                      seller order #{{ sellerOrder.id }}
                    </span>
                  </p>
                  <p class="mt-1 text-sm text-slate-600">
                    {{ sellerOrder.items.length }} line item{{ sellerOrder.items.length === 1 ? '' : 's' }}
                  </p>
                </div>
                <div class="flex items-center gap-3">
                  <Tag
                    :value="orderStatusLabel(sellerOrder.status)"
                    :severity="orderStatusSeverity(sellerOrder.status)"
                  />
                  <span class="text-sm font-medium text-slate-900">
                    {{ formatAmount(sellerOrder.totalAmount, sellerOrder.currency) }}
                  </span>
                </div>
              </li>
            </ul>
          </div>

          <div class="mt-3 flex justify-end border-t border-slate-100 pt-3">
            <RouterLink
              :to="{ name: 'customer-order-details', params: { orderId: order.id } }"
              class="inline-flex min-h-10 items-center font-semibold text-brand-700 hover:text-brand-800"
            >
              View order details
              <span
                aria-hidden="true"
                class="ml-1"
              >→</span>
            </RouterLink>
          </div>
        </article>
      </div>

      <Paginator
        v-if="orders.totalPages > 1"
        :first="page * PAGE_SIZE"
        :rows="PAGE_SIZE"
        :total-records="orders.totalElements"
        :disabled="loading"
        template="PrevPageLink PageLinks NextPageLink"
        aria-label="Order history pages"
        @page="changePage"
      />
    </template>
  </section>
</template>
