<script setup lang="ts">
import { computed, ref } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Select from 'primevue/select'
import Tag from 'primevue/tag'
import AppDataTable from '../../components/common/AppDataTable.vue'
import AppLoading from '../../components/common/AppLoading.vue'
import OrderStatusTracker from '../../components/customer/OrderStatusTracker.vue'
import { useAppConfirm, useAppToast } from '../../composables/useFeedback'
import { usePagedTable } from '../../composables/usePagedTable'
import { getApiErrorMessage } from '../../services/api'
import { formatAmount, formatOrderDate, formatShippingAddress } from '../../utils/format'
import { sellerService } from '../../services/sellerService'
import type { OrderResponse, OrderStatus } from '../../types/commerce'
import {
  orderStatusLabel,
  orderStatusSeverity,
} from '../../utils/status'

const orderStatuses: OrderStatus[] = [
  'PLACED',
  'CONFIRMED',
  'PROCESSING',
  'SHIPPED',
  'DELIVERED',
  'CANCELLED',
]
const statusOptions = [
  { label: 'All statuses', value: null },
  ...orderStatuses.map((status) => ({
    label: orderStatusLabel(status),
    value: status,
  })),
]
const nextOrderStatus: Partial<Record<OrderStatus, OrderStatus>> = {
  PLACED: 'CONFIRMED',
  CONFIRMED: 'PROCESSING',
  PROCESSING: 'SHIPPED',
  SHIPPED: 'DELIVERED',
}
const cancellableStatuses = new Set<OrderStatus>([
  'PLACED',
  'CONFIRMED',
])

const confirm = useAppConfirm()
const toast = useAppToast()
const {
  result: orderPage,
  page,
  pageSize,
  loading,
  error,
  load: loadOrders,
  changePage: onPage,
} = usePagedTable(sellerService.getOrders, {
  defaultSize: 20,
  fallbackError: 'Unable to load seller orders.',
})
const searchText = ref('')
const selectedStatus = ref<OrderStatus | null>(null)
const selectedOrder = ref<OrderResponse | null>(null)
const selectedOrderId = ref<number | null>(null)
const detailsVisible = ref(false)
const detailsLoading = ref(false)
const detailsError = ref('')
const actionError = ref('')
const updatingOrder = ref(false)
let detailsRequestSequence = 0

const visibleOrders = computed(() => {
  const search = searchText.value.trim().toLocaleLowerCase()
  return (orderPage.value?.content ?? []).filter((order) => {
    if (selectedStatus.value && order.status !== selectedStatus.value) {
      return false
    }
    if (!search) return true

    const searchableText = [
      String(order.id),
      order.status,
      order.shippingAddress.recipientName,
      order.shippingAddress.phone,
      order.shippingAddress.addressLine1,
      order.shippingAddress.addressLine2 ?? '',
      order.shippingAddress.city,
      order.shippingAddress.region,
      order.shippingAddress.postalCode,
      order.shippingAddress.country,
      ...order.items.flatMap((item) => [
        item.productName,
        item.productSku,
      ]),
    ]
      .join(' ')
      .toLocaleLowerCase()
    return searchableText.includes(search)
  })
})

const nextStatus = computed(() => {
  if (!selectedOrder.value) return null
  return nextOrderStatus[selectedOrder.value.status] ?? null
})

const canCancelSelectedOrder = computed(
  () =>
    selectedOrder.value !== null &&
    cancellableStatuses.has(selectedOrder.value.status),
)

async function refreshOrderDetails(): Promise<void> {
  const orderId = selectedOrderId.value
  if (orderId === null) return

  const requestSequence = ++detailsRequestSequence
  detailsLoading.value = true
  detailsError.value = ''
  try {
    const response = await sellerService.getOrder(orderId)
    if (
      requestSequence === detailsRequestSequence &&
      selectedOrderId.value === orderId
    ) {
      selectedOrder.value = response
    }
  } catch (requestError: unknown) {
    if (requestSequence === detailsRequestSequence) {
      detailsError.value = getApiErrorMessage(
        requestError,
        'Unable to load order details.',
      )
    }
  } finally {
    if (requestSequence === detailsRequestSequence) detailsLoading.value = false
  }
}

async function openOrderDetails(order: OrderResponse): Promise<void> {
  selectedOrderId.value = order.id
  selectedOrder.value = null
  actionError.value = ''
  detailsVisible.value = true
  await refreshOrderDetails()
}

function closeOrderDetails(): void {
  detailsVisible.value = false
  selectedOrderId.value = null
  selectedOrder.value = null
  detailsRequestSequence += 1
}

function applyUpdate(order: OrderResponse) {
  if (selectedOrderId.value === order.id) selectedOrder.value = order
  const rows = orderPage.value?.content
  const index = rows?.findIndex(row => row.id === order.id) ?? -1
  if (rows && index >= 0) rows[index] = order
}

function requestAdvance() {
  if (nextStatus.value !== 'DELIVERED') {
    void advanceOrderStatus()
    return
  }
  confirm.require({
    header: 'Confirm delivery and payment?',
    message: 'Confirm that the customer received this delivery and paid in cash. Earnings will be recorded.',
    acceptLabel: 'Confirm delivery',
    accept: () => { void advanceOrderStatus() },
  })
}

async function advanceOrderStatus(): Promise<void> {
  const order = selectedOrder.value
  const status = nextStatus.value
  if (
    !order ||
    !status ||
    updatingOrder.value ||
    detailsLoading.value ||
    detailsError.value
  ) {
    return
  }

  updatingOrder.value = true
  actionError.value = ''
  try {
    applyUpdate(await sellerService.updateOrderStatus(order.id, status))
    toast.success(`Order moved to ${orderStatusLabel(status)}.`)
  } catch (requestError: unknown) {
    actionError.value = getApiErrorMessage(
      requestError,
      'Unable to update this order status.',
    )
    toast.error(actionError.value)
  } finally {
    if (actionError.value) await refreshOrderDetails()
    updatingOrder.value = false
  }
}

function confirmOrderCancellation(): void {
  const order = selectedOrder.value
  if (
    !order ||
    !canCancelSelectedOrder.value ||
    updatingOrder.value ||
    detailsLoading.value ||
    detailsError.value
  ) {
    return
  }

  confirm.require({
    header: 'Cancel seller order?',
    message:
      'This cancels your delivery and restores its stock.',
    acceptLabel: 'Cancel order',
    accept: () => {
      void cancelOrder(order)
    },
  })
}

async function cancelOrder(order: OrderResponse): Promise<void> {
  if (
    updatingOrder.value ||
    !selectedOrder.value ||
    selectedOrder.value.id !== order.id ||
    !cancellableStatuses.has(order.status)
  ) {
    return
  }

  updatingOrder.value = true
  actionError.value = ''
  try {
    applyUpdate(await sellerService.cancelOrder(order.id))
    toast.success('Seller order cancelled.')
  } catch (requestError: unknown) {
    actionError.value = getApiErrorMessage(
      requestError,
      'Unable to cancel this seller order.',
    )
    toast.error(actionError.value)
  } finally {
    if (actionError.value) await refreshOrderDetails()
    updatingOrder.value = false
  }
}

function itemSummary(order: OrderResponse): string {
  const names = order.items.slice(0, 2).map(({ productName }) => productName)
  const remaining = order.items.length - names.length
  return `${names.join(', ')}${remaining > 0 ? ` +${remaining} more` : ''}`
}
</script>

<template>
  <section class="space-y-6">
    <header>
      <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
        Seller workspace
      </p>
      <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-950">
        Received orders
      </h1>
      <p class="mt-2 text-slate-600">
        Process your seller-specific orders and view their shipping details.
      </p>
    </header>

    <Message
      severity="info"
      :closable="false"
    >
      Search and status filters apply to this page.
    </Message>

    <div class="grid gap-4 sm:grid-cols-[minmax(0,1fr)_16rem]">
      <div class="flex flex-col gap-1.5">
        <label
          for="seller-order-search"
          class="text-sm font-medium text-slate-700"
        >
          Search this page
        </label>
        <InputText
          id="seller-order-search"
          v-model="searchText"
          placeholder="Order ID, item, recipient or shipping details"
          autocomplete="off"
        />
      </div>
      <div class="flex flex-col gap-1.5">
        <label
          for="seller-order-status"
          class="text-sm font-medium text-slate-700"
        >
          Filter by status
        </label>
        <Select
          id="seller-order-status"
          v-model="selectedStatus"
          :options="statusOptions"
          option-label="label"
          option-value="value"
          class="w-full"
        />
      </div>
    </div>

    <Message
      v-if="error"
      severity="error"
      :closable="false"
    >
      <div class="flex flex-wrap items-center justify-between gap-3">
        <span>{{ error }}</span>
        <Button
          type="button"
          label="Retry"
          severity="secondary"
          outlined
          @click="loadOrders"
        />
      </div>
    </Message>

    <AppDataTable
      :value="visibleOrders"
      data-key="id"
      lazy
      paginator
      scrollable
      :first="page * pageSize"
      :rows="pageSize"
      :total-records="orderPage?.totalElements ?? 0"
      :loading="loading"
      :empty-message="
        searchText || selectedStatus
          ? 'No orders match these filters on this page.'
          : 'No seller orders have been received.'
      "
      @page="onPage"
    >
      <Column
        field="id"
        header="Order"
      />
      <Column header="Items">
        <template #body="{ data }">
          <span class="max-w-64 text-sm">{{ itemSummary(data) || 'No items' }}</span>
        </template>
      </Column>
      <Column header="Recipient">
        <template #body="{ data }">
          {{ data.shippingAddress.recipientName }}
        </template>
      </Column>
      <Column header="Status">
        <template #body="{ data }">
          <Tag
            :value="orderStatusLabel(data.status)"
            :severity="orderStatusSeverity(data.status)"
          />
        </template>
      </Column>
      <Column header="Total">
        <template #body="{ data }">
          {{ formatAmount(data.totalAmount, data.currency) }}
        </template>
      </Column>
      <Column header="Received">
        <template #body="{ data }">
          {{ formatOrderDate(data.createdAt) }}
        </template>
      </Column>
      <Column header="Details">
        <template #body="{ data }">
          <Button
            type="button"
            label="View"
            text
            @click="openOrderDetails(data)"
          />
        </template>
      </Column>
    </AppDataTable>

    <Dialog
      :visible="detailsVisible"
      :closable="!updatingOrder"
      :close-on-escape="!updatingOrder"
      modal
      :header="selectedOrderId ? `Seller order #${selectedOrderId}` : 'Order details'"
      :draggable="false"
      class="w-[min(60rem,calc(100vw-2rem))]"
      @update:visible="(visible: boolean) => !visible && closeOrderDetails()"
    >
      <AppLoading
        v-if="detailsLoading && !selectedOrder"
        label="Loading order details"
      />
      <div
        v-else-if="detailsError && !selectedOrder"
        class="space-y-3"
      >
        <Message
          severity="error"
          :closable="false"
        >
          {{ detailsError }}
        </Message>
        <Button
          type="button"
          label="Retry"
          severity="secondary"
          outlined
          @click="refreshOrderDetails"
        />
      </div>
      <div
        v-else-if="selectedOrder"
        class="space-y-6"
      >
        <Message
          v-if="detailsError"
          severity="error"
          :closable="false"
        >
          {{ detailsError }}
        </Message>
        <div class="flex flex-wrap items-start justify-between gap-4">
          <div>
            <p class="text-sm text-slate-500">
              Checkout #{{ selectedOrder.parentOrderId }} · Received
              {{ formatOrderDate(selectedOrder.createdAt) }}
            </p>
            <p class="mt-2 text-xl font-semibold text-slate-950">
              {{ formatAmount(selectedOrder.totalAmount, selectedOrder.currency) }}
            </p>
          </div>
          <Tag
            :value="orderStatusLabel(selectedOrder.status)"
            :severity="orderStatusSeverity(selectedOrder.status)"
          />
        </div>

        <p class="text-sm text-slate-600">
          Cash on delivery · {{ selectedOrder.paymentStatus }}
        </p>
        <OrderStatusTracker :status="selectedOrder.status" />

        <section>
          <h3 class="font-semibold text-slate-950">
            Items in this seller order
          </h3>
          <ul class="mt-3 divide-y divide-slate-100 rounded-xl border border-slate-200">
            <li
              v-for="item in selectedOrder.items"
              :key="item.id"
              class="flex flex-col gap-2 p-4 sm:flex-row sm:items-center sm:justify-between"
            >
              <div>
                <p class="font-medium text-slate-900">
                  {{ item.productName }}
                </p>
                <p class="mt-1 text-sm text-slate-500">
                  SKU {{ item.productSku }} · Quantity {{ item.quantity }}
                </p>
              </div>
              <p class="font-medium text-slate-900">
                {{ formatAmount(item.lineTotal, selectedOrder.currency) }}
              </p>
            </li>
          </ul>
        </section>

        <section class="rounded-xl border border-slate-200 p-4">
          <h3 class="font-semibold text-slate-950">
            Shipping information
          </h3>
          <p class="mt-2 font-medium text-slate-900">
            {{ selectedOrder.shippingAddress.recipientName }}
          </p>
          <p class="mt-1 text-sm text-slate-600">
            {{ selectedOrder.shippingAddress.phone }}
          </p>
          <p class="mt-1 text-sm text-slate-600">
            {{ formatShippingAddress(selectedOrder.shippingAddress) }}
          </p>
          <p class="mt-3 text-xs text-slate-500">
            The seller-order response includes the shipping recipient and
            address, but does not expose the customer's account email or profile.
          </p>
        </section>

        <Message
          v-if="actionError"
          severity="error"
          :closable="false"
        >
          {{ actionError }}
        </Message>
        <Message
          v-if="canCancelSelectedOrder"
          severity="warn"
          :closable="false"
        >
          You can cancel this order until processing begins.
        </Message>

        <div class="flex flex-wrap justify-end gap-3 border-t border-slate-100 pt-4">
          <Button
            v-if="nextStatus"
            type="button"
            :label="`Mark ${orderStatusLabel(nextStatus).toLowerCase()}`"
            :loading="updatingOrder"
            :disabled="updatingOrder || detailsLoading || Boolean(detailsError)"
            @click="requestAdvance"
          />
          <Button
            v-if="canCancelSelectedOrder"
            type="button"
            label="Cancel seller order"
            severity="danger"
            outlined
            :loading="updatingOrder"
            :disabled="updatingOrder || detailsLoading || Boolean(detailsError)"
            @click="confirmOrderCancellation"
          />
          <Button
            type="button"
            label="Close"
            severity="secondary"
            outlined
            :disabled="updatingOrder"
            @click="closeOrderDetails"
          />
        </div>
      </div>
    </Dialog>
  </section>
</template>
