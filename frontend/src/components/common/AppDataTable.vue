<script setup lang="ts">
import DataTable, { type DataTablePageEvent, type DataTableProps } from 'primevue/datatable'
import AppLoading from './AppLoading.vue'

type TableConfiguration = Pick<
  DataTableProps<object>,
  | 'alwaysShowPaginator'
  | 'currentPageReportTemplate'
  | 'paginator'
  | 'paginatorTemplate'
  | 'removableSort'
  | 'rows'
  | 'rowsPerPageOptions'
  | 'stripedRows'
>

const standardDataTableConfiguration: TableConfiguration = {
  alwaysShowPaginator: false,
  currentPageReportTemplate: 'Showing {first} to {last} of {totalRecords}',
  paginator: true,
  paginatorTemplate: 'PrevPageLink PageLinks NextPageLink RowsPerPageDropdown CurrentPageReport',
  removableSort: true,
  rows: 10,
  rowsPerPageOptions: [10, 20, 50],
  stripedRows: true,
}

withDefaults(
  defineProps<{
    value: readonly unknown[]
    dataKey?: string | undefined
    loading?: boolean
    emptyMessage?: string
    paginator?: boolean
    rows?: number | undefined
    first?: number
    totalRecords?: number | undefined
    lazy?: boolean
    scrollable?: boolean
  }>(),
  {
    dataKey: undefined,
    loading: false,
    paginator: true,
    emptyMessage: 'No records found.',
    rows: undefined,
    first: 0,
    totalRecords: undefined,
    lazy: false,
    scrollable: false,
  },
)

const emit = defineEmits<{
  page: [event: DataTablePageEvent]
}>()
</script>

<template>
  <DataTable
    v-bind="standardDataTableConfiguration"
    :value="value"
    :data-key="dataKey"
    :loading="loading"
    :paginator="paginator"
    :rows="rows ?? standardDataTableConfiguration.rows"
    :first="first"
    :total-records="totalRecords ?? value.length"
    :lazy="lazy"
    :scrollable="scrollable"
    class="overflow-hidden rounded-xl border border-slate-200"
    @page="emit('page', $event)"
  >
    <template #empty>
      <slot name="empty">
        <p class="py-4 text-center text-sm text-slate-500">
          {{ emptyMessage }}
        </p>
      </slot>
    </template>
    <template #loading>
      <AppLoading label="Loading records" />
    </template>
    <slot />
  </DataTable>
</template>
