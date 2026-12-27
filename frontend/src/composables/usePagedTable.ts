import { onMounted, ref, shallowRef } from 'vue'
import { getApiErrorMessage } from '../services/api'
import type { PageResponse } from '../types/common'

export interface UsePagedTableOptions {
  defaultSize?: number
  fallbackError?: string
  clampOutOfRange?: boolean
}

export function usePagedTable<T>(
  fetchPage: (page: number, size: number) => Promise<PageResponse<T>>,
  options: UsePagedTableOptions = {},
) {
  const result = shallowRef<PageResponse<T>>()
  const page = ref(0)
  const pageSize = ref(options.defaultSize ?? 10)
  const loading = ref(true)
  const error = ref('')
  const fallbackError = options.fallbackError ?? 'Could not load these records.'
  let requestId = 0

  async function load(): Promise<void> {
    const id = ++requestId
    loading.value = true
    error.value = ''
    try {
      let response = await fetchPage(page.value, pageSize.value)
      if (id !== requestId) return
      if (options.clampOutOfRange) {
        if (response.totalPages > 0 && page.value >= response.totalPages) {
          page.value = response.totalPages - 1
          response = await fetchPage(page.value, pageSize.value)
        } else if (response.totalPages === 0 && page.value !== 0) {
          page.value = 0
          response = await fetchPage(page.value, pageSize.value)
        }
      }
      if (id === requestId) result.value = response
    } catch (err) {
      if (id === requestId) error.value = getApiErrorMessage(err, fallbackError)
    } finally {
      if (id === requestId) loading.value = false
    }
  }

  function changePage(event: { page: number; rows: number }): void {
    page.value = event.page
    pageSize.value = event.rows
    void load()
  }

  onMounted(() => {
    void load()
  })

  return { result, page, pageSize, loading, error, load, changePage }
}
