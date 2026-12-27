<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import AppLoading from '../../components/common/AppLoading.vue'
import OrderSummary from '../../components/common/OrderSummary.vue'
import { useAppConfirm, useAppToast } from '../../composables/useFeedback'
import { getApiErrorMessage } from '../../services/api'
import { formatAmount, formatOrderDate } from '../../utils/format'
import { orderService } from '../../services/customerService'
import type { OrderResponse } from '../../types/commerce'
import {
  canRequestCancellation,
  orderStatusLabel,
  orderStatusSeverity,
} from '../../utils/status'

const route = useRoute()
const confirm = useAppConfirm()
const toast = useAppToast()
const order = ref<OrderResponse | null>(null)
const loading = ref(true)
const error = ref('')
const cancellationError = ref('')
const cancelling = ref(false)
const cancellationNeedsRefresh = ref(false)
let latestRequest = 0

const canCancel = computed(
  () =>
    !cancellationNeedsRefresh.value &&
    order.value !== null &&
    canRequestCancellation(order.value),
)

async function loadOrder(rawId: string | string[] | undefined): Promise<void> {
  const requestId = ++latestRequest
  const idText = Array.isArray(rawId) ? rawId[0] : rawId
  const orderId = Number(idText)

  order.value = null
  error.value = ''
  cancellationError.value = ''
  cancellationNeedsRefresh.value = false
  if (
    !idText ||
    !/^\d+$/.test(idText) ||
    !Number.isSafeInteger(orderId) ||
    orderId < 1
  ) {
    loading.value = false
    error.value = 'This order address is not valid.'
    return
  }

  loading.value = true
  try {
    const result = await orderService.getOrder(orderId)
    if (requestId === latestRequest) {
      order.value = result
    }
  } catch (requestError: unknown) {
    if (requestId === latestRequest) {
      error.value = getApiErrorMessage(
        requestError,
        'Unable to load this order.',
      )
    }
  } finally {
    if (requestId === latestRequest) {
      loading.value = false
    }
  }
}

function confirmCancellation(): void {
  if (!order.value || !canCancel.value || cancelling.value) {
    return
  }

  confirm.require({
    header: 'Cancel this order?',
    message: 'All remaining deliveries in this order will be cancelled.',
    acceptLabel: 'Cancel order',
    accept: () => {
      void cancelOrder()
    },
  })
}

async function cancelOrder(): Promise<void> {
  if (!order.value || cancelling.value) {
    return
  }

  const requestId = latestRequest
  cancelling.value = true
  cancellationError.value = ''
  try {
    const result = await orderService.cancelOrder(order.value.id)
    if (requestId !== latestRequest) return
    order.value = result
    toast.success('Your order was cancelled.')
  } catch (requestError: unknown) {
    if (requestId !== latestRequest) return
    cancellationError.value = getApiErrorMessage(
      requestError,
      'The order could not be cancelled.',
    )
    cancellationNeedsRefresh.value = true
  } finally {
    cancelling.value = false
  }
}

watch(
  () => route.params.orderId,
  (orderId) => {
    void loadOrder(orderId)
  },
  { immediate: true },
)
</script>

<template>
  <section class="space-y-5">
    <RouterLink
      :to="{ name: 'customer-orders' }"
      class="inline-flex min-h-10 items-center font-medium text-brand-700 hover:text-brand-800"
    >
      <span
        aria-hidden="true"
        class="mr-2"
      >←</span>
      Back to my orders
    </RouterLink>

    <AppLoading
      v-if="loading"
      label="Loading order details"
    />

    <div
      v-else-if="error"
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
        label="Try again"
        severity="secondary"
        outlined
        @click="loadOrder(route.params.orderId)"
      />
    </div>

    <template v-else-if="order">
      <header class="flex flex-col justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:flex-row sm:items-start">
        <div>
          <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
            Customer checkout
          </p>
          <h1 class="mt-1 text-2xl font-bold tracking-tight text-slate-950">
            Order #{{ order.id }}
          </h1>
          <p class="mt-2 text-sm text-slate-600">
            Placed {{ formatOrderDate(order.createdAt) }}
          </p>
        </div>
        <div class="flex flex-wrap items-center gap-3">
          <Tag
            :value="orderStatusLabel(order.status)"
            :severity="orderStatusSeverity(order.status)"
          />
          <p class="text-lg font-bold text-slate-950">
            {{ formatAmount(order.totalAmount, order.currency) }}
          </p>
        </div>
      </header>

      <Message
        v-if="cancellationError"
        severity="error"
        :closable="false"
      >
        <div class="flex flex-wrap items-center justify-between gap-3">
          <span>{{ cancellationError }}</span>
          <Button
            type="button"
            label="Refresh order status"
            severity="secondary"
            size="small"
            outlined
            @click="loadOrder(route.params.orderId)"
          />
        </div>
      </Message>

      <Button
        v-if="canCancel"
        label="Cancel order"
        severity="danger"
        outlined
        :loading="cancelling"
        @click="confirmCancellation"
      />
      <OrderSummary :order="order" />
    </template>
  </section>
</template>
