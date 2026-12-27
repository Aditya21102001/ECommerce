<script setup lang="ts">
import { onMounted, ref } from 'vue'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Paginator from 'primevue/paginator'
import ProductFilter from '../../components/customer/ProductFilter.vue'
import ProductGrid from '../../components/customer/ProductGrid.vue'
import { getApiErrorMessage } from '../../services/api'
import { productService } from '../../services/productService'
import type { CategoryResponse, ProductFilters, ProductResponse } from '../../types/catalog'
import type { PageResponse } from '../../types/common'

const PAGE_SIZE = 12
const DEFAULT_FILTERS: ProductFilters = {
  name: '',
  categoryId: null,
  minPrice: null,
  maxPrice: null,
  sort: 'createdAt,desc',
}

const pageResponse = ref<PageResponse<ProductResponse> | null>(null)
const activeFilters = ref<ProductFilters>({ ...DEFAULT_FILTERS })
const page = ref(0)
const loading = ref(false)
const productsError = ref('')
const categories = ref<CategoryResponse[]>([])
const categoriesLoading = ref(false)
const categoriesError = ref('')

let latestProductRequest = 0
let lastProductRequestKey = ''

function requestKey(): string {
  return JSON.stringify({
    filters: activeFilters.value,
    page: page.value,
    size: PAGE_SIZE,
  })
}

async function loadProducts(retry = false): Promise<void> {
  const key = requestKey()
  if (!retry && key === lastProductRequestKey) {
    return
  }
  lastProductRequestKey = key
  const requestId = ++latestProductRequest

  loading.value = true
  productsError.value = ''
  try {
    const result = await productService.getProducts(
      activeFilters.value,
      page.value,
      PAGE_SIZE,
    )
    if (requestId !== latestProductRequest) {
      return
    }

    pageResponse.value = result
  } catch (error: unknown) {
    if (requestId === latestProductRequest) {
      productsError.value = getApiErrorMessage(
        error,
        'Unable to load products. Please try again.',
      )
    }
  } finally {
    if (requestId === latestProductRequest) {
      loading.value = false
    }
  }
}

async function loadCategories(): Promise<void> {
  categoriesLoading.value = true
  categoriesError.value = ''
  try {
    categories.value = await productService.getCategories()
  } catch (error: unknown) {
    categoriesError.value = getApiErrorMessage(
      error,
      'Unable to load categories.',
    )
  } finally {
    categoriesLoading.value = false
  }
}

function applyFilters(filters: ProductFilters): void {
  activeFilters.value = filters
  page.value = 0
  void loadProducts()
}

function handlePageChange(event: { page: number }): void {
  if (event.page === page.value) {
    return
  }
  page.value = event.page
  void loadProducts()
}

onMounted(() => {
  void loadCategories()
  void loadProducts()
})
</script>

<template>
  <section class="space-y-6">
    <header class="rounded-2xl bg-gradient-to-br from-blue-950 via-blue-900 to-indigo-800 px-6 py-8 text-white shadow-sm sm:px-8 sm:py-10">
      <p class="text-sm font-semibold uppercase tracking-[0.16em] text-blue-200">
        ShopSphere marketplace
      </p>
      <h1 class="mt-3 max-w-3xl text-3xl font-bold tracking-tight sm:text-4xl">
        Find something you’ll love.
      </h1>
      <p class="mt-3 max-w-2xl leading-7 text-blue-100">
        Explore products from active, approved ShopSphere sellers.
      </p>
    </header>

    <div>
      <div class="mb-3 flex flex-wrap items-end justify-between gap-2">
        <div>
          <h2 class="text-xl font-semibold text-slate-950">
            Browse products
          </h2>
          <p class="mt-1 text-sm text-slate-600">
            Search, filter, and sort the current catalog.
          </p>
        </div>
        <p
          v-if="pageResponse && !loading && !productsError"
          class="text-sm text-slate-600"
          aria-live="polite"
        >
          {{ pageResponse.totalElements }} products
        </p>
      </div>

      <Message
        v-if="categoriesError"
        severity="warn"
        :closable="false"
        class="mb-4 w-full"
      >
        <div class="flex flex-wrap items-center justify-between gap-3">
          <span>{{ categoriesError }} Category filtering may be unavailable.</span>
          <Button
            type="button"
            label="Retry categories"
            severity="secondary"
            size="small"
            outlined
            :loading="categoriesLoading"
            @click="loadCategories"
          />
        </div>
      </Message>

      <ProductFilter
        :categories="categories"
        :loading="loading"
        @apply="applyFilters"
      />
    </div>

    <ProductGrid
      :products="pageResponse?.content ?? []"
      :loading="loading"
      :error="productsError"
      @retry="loadProducts(true)"
    />

    <Paginator
      v-if="pageResponse && pageResponse.totalPages > 1 && !productsError"
      :first="page * PAGE_SIZE"
      :rows="PAGE_SIZE"
      :total-records="pageResponse.totalElements"
      :disabled="loading"
      template="PrevPageLink PageLinks NextPageLink"
      aria-label="Product pages"
      @page="handlePageChange"
    />
  </section>
</template>
