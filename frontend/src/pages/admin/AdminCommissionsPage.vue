<script setup lang="ts">
import Button from 'primevue/button'
import Column from 'primevue/column'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import AppDataTable from '../../components/common/AppDataTable.vue'
import { usePagedTable } from '../../composables/usePagedTable'
import { adminService } from '../../services/adminService'
import { formatAmount, formatDate } from '../../utils/format'

const { result, loading, error, load, changePage } = usePagedTable(adminService.getCommissions)
</script>

<template>
  <section class="space-y-5">
    <header>
      <h1 class="text-3xl font-bold tracking-tight">
        Platform commissions
      </h1>
      <p class="mt-2 text-slate-600">
        Commission is recorded for each delivered order item.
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
      empty-message="No commissions recorded yet."
      @page="changePage"
    >
      <Column
        field="sellerName"
        header="Seller"
      />
      <Column
        field="sellerOrderId"
        header="Order #"
      />
      <Column
        field="orderItemId"
        header="Item #"
      />
      <Column header="Recorded">
        <template #body="{ data }">
          {{ formatDate(data.createdAt) }}
        </template>
      </Column>
      <Column header="Rate">
        <template #body="{ data }">
          {{ data.ratePercentage }}%
        </template>
      </Column>
      <Column header="Amount">
        <template #body="{ data }">
          {{ formatAmount(data.amount, data.currency) }}
        </template>
      </Column>
      <Column header="Status">
        <template #body="{ data }">
          <Tag
            severity="success"
            :value="data.status"
          />
        </template>
      </Column>
    </AppDataTable>
  </section>
</template>
