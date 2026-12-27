<script setup lang="ts">
import Button from 'primevue/button'
import Column from 'primevue/column'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import AppDataTable from '../../components/common/AppDataTable.vue'
import { usePagedTable } from '../../composables/usePagedTable'
import { adminService } from '../../services/adminService'
import { formatAmount, formatDate } from '../../utils/format'
import { sellerService } from '../../services/sellerService'
import { useAuthStore } from '../../stores/authStore'

const admin = useAuthStore().user?.role === 'ADMIN'
const { result, loading, error, load, changePage } = usePagedTable(
  admin ? adminService.getEarnings : sellerService.getEarnings,
)
</script>

<template>
  <section class="space-y-5">
    <header>
      <h1 class="text-3xl font-bold tracking-tight">
        {{ admin ? 'Seller earnings' : 'My earnings' }}
      </h1>
      <p class="mt-2 text-slate-600">
        Each delivered item shows the sale amount, platform commission and net earnings.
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
      empty-message="No earnings recorded yet."
      @page="changePage"
    >
      <Column
        v-if="admin"
        field="sellerId"
        header="Seller #"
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
      <Column header="Gross">
        <template #body="{ data }">
          {{ formatAmount(data.grossAmount, data.currency) }}
        </template>
      </Column>
      <Column header="Commission">
        <template #body="{ data }">
          {{ formatAmount(data.commissionAmount, data.currency) }}
        </template>
      </Column>
      <Column header="Net">
        <template #body="{ data }">
          <strong>{{ formatAmount(data.netAmount, data.currency) }}</strong>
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
