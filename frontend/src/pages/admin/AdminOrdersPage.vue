<script setup lang="ts">
import { ref } from 'vue'
import Dialog from 'primevue/dialog'
import OrderSummary from '../../components/common/OrderSummary.vue'
import { orderStatusLabel, orderStatusSeverity } from '../../utils/status'
import type { OrderResponse } from '../../types/commerce'
import Button from 'primevue/button'
import Column from 'primevue/column'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import AppDataTable from '../../components/common/AppDataTable.vue'
import { usePagedTable } from '../../composables/usePagedTable'
import { adminService } from '../../services/adminService'
import { formatAmount, formatDate } from '../../utils/format'

const selected = ref<OrderResponse | null>(null)
const { result, loading, error, load, changePage } = usePagedTable(adminService.getOrders)
</script>

<template>
  <section class="space-y-5">
    <header>
      <h1 class="text-3xl font-bold tracking-tight">
        Orders
      </h1>
      <p class="mt-2 text-slate-600">
        View each checkout and its deliveries by seller.
      </p>
    </header>
    <Message
      v-if="error"
      severity="error"
      :closable="false"
    >
      {{ error }}
      <Button
        label="Retry"
        text
        @click="load"
      />
    </Message>
    <AppDataTable
      v-else
      :value="result?.content ?? []"
      data-key="id"
      lazy
      paginator
      :loading="loading"
      :first="(result?.page ?? 0) * (result?.size ?? 10)"
      :rows="result?.size ?? 10"
      :total-records="result?.totalElements ?? 0"
      empty-message="No orders have been placed."
      @page="changePage"
    >
      <Column
        field="id"
        header="Order #"
      />
      <Column header="Placed">
        <template #body="{ data }">
          {{ formatDate(data.createdAt) }}
        </template>
      </Column>
      <Column
        field="shippingAddress.recipientName"
        header="Recipient"
      />
      <Column header="Status">
        <template #body="{ data }">
          <Tag
            :value="orderStatusLabel(data.status)"
            :severity="orderStatusSeverity(data.status)"
          />
        </template>
      </Column>
      <Column
        field="paymentStatus"
        header="COD"
      />
      <Column header="Total">
        <template #body="{ data }">
          {{ formatAmount(data.totalAmount, data.currency) }}
        </template>
      </Column>
      <Column header="Details">
        <template #body="{ data }">
          <Button
            label="View"
            size="small"
            outlined
            @click="selected = data"
          />
        </template>
      </Column>
    </AppDataTable>
    <Dialog
      modal
      :visible="!!selected"
      :header="'Order #' + selected?.id"
      :draggable="false"
      class="w-[min(62rem,calc(100vw-2rem))]"
      @update:visible="selected = null"
    >
      <OrderSummary
        v-if="selected"
        :order="selected"
      />
    </Dialog>
  </section>
</template>
