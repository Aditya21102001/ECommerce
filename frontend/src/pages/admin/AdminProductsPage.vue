<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import Dialog from 'primevue/dialog'
import InputNumber from 'primevue/inputnumber'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import AppDataTable from '../../components/common/AppDataTable.vue'
import AppLoading from '../../components/common/AppLoading.vue'
import AppSelectInput from '../../components/common/AppSelectInput.vue'
import { adminService } from '../../services/adminService'
import { getApiErrorMessage } from '../../services/api'
import { formatAmount, formatOrderDate } from '../../utils/format'
import { productStatusSeverity } from '../../utils/status'
import { getProductImageUrl } from '../../services/productService'
import { useAppConfirm, useAppToast } from '../../composables/useFeedback'
import { usePagedTable } from '../../composables/usePagedTable'
import { useAuthStore } from '../../stores/authStore'
import type { ProductResponse, ProductSort } from '../../types/catalog'
import type { AdminProductFilters } from '../../types/admin'
import type { SelectInputOption } from '../../components/common/AppSelectInput.vue'

const authStore = useAuthStore()
const isAdmin = computed(() => authStore.user?.role === 'ADMIN')
const validationError = ref('')
const statusFilter = ref('ALL')
const draftFilters = reactive<AdminProductFilters>({
  name: '',
  categoryId: null,
  minPrice: null,
  maxPrice: null,
  sellerId: null,
  sort: 'createdAt,desc',
})
const appliedFilters = ref<AdminProductFilters>({
  name: '',
  categoryId: null,
  minPrice: null,
  maxPrice: null,
  sellerId: null,
  sort: 'createdAt,desc',
})
const {
  result: productPage,
  page,
  pageSize,
  loading,
  error,
  load: loadProducts,
  changePage: onPage,
} = usePagedTable(
  (p, s) => adminService.getProducts(appliedFilters.value, p, s),
  { defaultSize: 20, fallbackError: 'Unable to load marketplace products.', clampOutOfRange: true },
)
const selectedProduct = ref<ProductResponse | null>(null)
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailError = ref('')
let detailRequestSequence = 0

const statusOptions: SelectInputOption[] = [
  { label: 'All product statuses', value: 'ALL' },
  { label: 'Draft', value: 'DRAFT' },
  { label: 'Active', value: 'ACTIVE' },
  { label: 'Inactive', value: 'INACTIVE' },
  { label: 'Rejected', value: 'REJECTED' },
]
const sortOptions: SelectInputOption[] = [
  { label: 'Newest first', value: 'createdAt,desc' },
  { label: 'Price: low to high', value: 'price,asc' },
  { label: 'Price: high to low', value: 'price,desc' },
  { label: 'Name: A to Z', value: 'name,asc' },
]

const visibleProducts = computed(() => {
  if (statusFilter.value === 'ALL') return productPage.value?.content ?? []
  return (productPage.value?.content ?? []).filter(
    (product) => product.status === statusFilter.value,
  )
})

function applyFilters(): void {
  validationError.value = ''
  if (
    draftFilters.minPrice !== null &&
    draftFilters.maxPrice !== null &&
    draftFilters.minPrice > draftFilters.maxPrice
  ) {
    validationError.value = 'Minimum price cannot exceed maximum price.'
    return
  }
  if (
    (draftFilters.categoryId !== null && draftFilters.categoryId < 1) ||
    (draftFilters.sellerId !== null && draftFilters.sellerId < 1) ||
    (draftFilters.minPrice !== null && draftFilters.minPrice < 0) ||
    (draftFilters.maxPrice !== null && draftFilters.maxPrice < 0)
  ) {
    validationError.value = 'IDs must be positive and prices must be zero or more.'
    return
  }
  appliedFilters.value = { ...draftFilters }
  page.value = 0
  void loadProducts()
}

function resetFilters(): void {
  Object.assign(draftFilters, {
    name: '',
    categoryId: null,
    minPrice: null,
    maxPrice: null,
    sellerId: null,
    sort: 'createdAt,desc' as ProductSort,
  })
  statusFilter.value = 'ALL'
  applyFilters()
}

async function openProductDetails(product: ProductResponse): Promise<void> {
  if (!isAdmin.value) return
  const sequence = ++detailRequestSequence
  selectedProduct.value = product
  detailVisible.value = true
  detailLoading.value = true
  detailError.value = ''
  try {
    const details = await adminService.getProduct(product.id)
    if (sequence === detailRequestSequence) selectedProduct.value = details
  } catch (requestError: unknown) {
    if (sequence === detailRequestSequence) {
      detailError.value = getApiErrorMessage(
        requestError,
        'Unable to load product details.',
      )
    }
  } finally {
    if (sequence === detailRequestSequence) detailLoading.value = false
  }
}

function closeDetails(): void {
  detailVisible.value = false
  detailRequestSequence += 1
}

function onDetailsVisibilityChange(visible: boolean): void {
  if (!visible) closeDetails()
}

const confirm = useAppConfirm()
const toast = useAppToast()
const rejecting = ref(false)

function confirmReject(product: ProductResponse) {
  confirm.require({
    header: 'Reject this product?',
    message: 'Shoppers will no longer see ' + product.name + '. The seller cannot edit a rejected listing.',
    acceptLabel: 'Reject',
    accept: async () => {
      rejecting.value = true
      try {
        await adminService.rejectProduct(product.id)
        closeDetails()
        toast.success('Product rejected.')
        await loadProducts()
      } catch (err) {
        toast.error(getApiErrorMessage(err, 'Could not reject the product.'))
      } finally {
        rejecting.value = false
      }
    },
  })
}

</script>

<template>
  <section class="space-y-6">
    <header>
      <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
        Admin management
      </p>
      <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-950">
        Product monitoring
      </h1>
      <p class="mt-2 text-slate-600">
        Inspect listings and reject products that should be removed from sale.
      </p>
    </header>

    <form
      class="space-y-4 rounded-2xl border border-slate-200 bg-white p-4 sm:p-5"
      @submit.prevent="applyFilters"
    >
      <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
        <div class="flex flex-col gap-1.5">
          <label
            for="admin-product-name"
            class="text-sm font-medium text-slate-700"
          >
            Product name
          </label>
          <InputText
            id="admin-product-name"
            v-model="draftFilters.name"
            placeholder="Search by name"
          />
        </div>
        <div class="flex flex-col gap-1.5">
          <label
            for="admin-product-category-id"
            class="text-sm font-medium text-slate-700"
          >
            Category ID
          </label>
          <InputNumber
            v-model="draftFilters.categoryId"
            input-id="admin-product-category-id"
            :min="1"
            :max-fraction-digits="0"
            :use-grouping="false"
            placeholder="Any category"
            class="w-full"
            input-class="w-full"
          />
        </div>
        <div class="flex flex-col gap-1.5">
          <label
            for="admin-product-seller-id"
            class="text-sm font-medium text-slate-700"
          >
            Seller ID
          </label>
          <InputNumber
            v-model="draftFilters.sellerId"
            input-id="admin-product-seller-id"
            :min="1"
            :max-fraction-digits="0"
            :use-grouping="false"
            placeholder="Any seller"
            class="w-full"
            input-class="w-full"
          />
        </div>
        <div class="flex flex-col gap-1.5">
          <label
            for="admin-product-min-price"
            class="text-sm font-medium text-slate-700"
          >
            Minimum price
          </label>
          <InputNumber
            v-model="draftFilters.minPrice"
            input-id="admin-product-min-price"
            :min="0"
            :min-fraction-digits="0"
            :max-fraction-digits="2"
            :use-grouping="false"
            placeholder="No minimum"
            class="w-full"
            input-class="w-full"
          />
        </div>
        <div class="flex flex-col gap-1.5">
          <label
            for="admin-product-max-price"
            class="text-sm font-medium text-slate-700"
          >
            Maximum price
          </label>
          <InputNumber
            v-model="draftFilters.maxPrice"
            input-id="admin-product-max-price"
            :min="0"
            :min-fraction-digits="0"
            :max-fraction-digits="2"
            :use-grouping="false"
            placeholder="No maximum"
            class="w-full"
            input-class="w-full"
          />
        </div>
        <AppSelectInput
          id="admin-product-sort"
          v-model="draftFilters.sort"
          label="Sort"
          :options="sortOptions"
        />
      </div>
      <AppSelectInput
        id="admin-product-status"
        v-model="statusFilter"
        label="Status filter (current page)"
        :options="statusOptions"
      />
      <Message
        v-if="validationError"
        severity="error"
        :closable="false"
      >
        {{ validationError }}
      </Message>
      <div class="flex flex-wrap justify-end gap-2">
        <Button
          type="button"
          label="Reset"
          severity="secondary"
          outlined
          @click="resetFilters"
        />
        <Button
          type="submit"
          label="Apply filters"
        />
      </div>
    </form>

    <Message
      v-if="error"
      severity="error"
      :closable="false"
    >
      <div class="flex flex-wrap items-center justify-between gap-3">
        <span>{{ error }}</span>
        <Button
          label="Retry"
          severity="secondary"
          outlined
          size="small"
          @click="loadProducts"
        />
      </div>
    </Message>
    <p class="text-sm text-slate-500">
      The status filter applies to this page.
    </p>
    <AppDataTable
      :value="visibleProducts"
      data-key="id"
      :loading="loading"
      :lazy="true"
      :first="page * pageSize"
      :rows="pageSize"
      :total-records="productPage?.totalElements ?? 0"
      empty-message="No products match these filters."
      @page="onPage"
    >
      <Column
        field="id"
        header="ID"
      />
      <Column header="Product">
        <template #body="{ data }">
          <div>
            <p class="font-medium text-slate-900">
              {{ data.name }}
            </p>
            <p class="text-xs text-slate-500">
              {{ data.sku }}
            </p>
          </div>
        </template>
      </Column>
      <Column
        field="sellerName"
        header="Seller"
      />
      <Column header="Category">
        <template #body="{ data }">
          {{ data.categories[0]?.name || 'Uncategorized' }}
        </template>
      </Column>
      <Column header="Price">
        <template #body="{ data }">
          {{ formatAmount(data.price, data.currency) }}
        </template>
      </Column>
      <Column header="Status">
        <template #body="{ data }">
          <Tag
            :value="data.status"
            :severity="productStatusSeverity(data.status)"
          />
        </template>
      </Column>
      <Column
        field="availableQuantity"
        header="Available"
      />
      <Column
        v-if="isAdmin"
        header="Details"
      >
        <template #body="{ data }">
          <Button
            label="View"
            severity="secondary"
            outlined
            size="small"
            @click="openProductDetails(data)"
          />
        </template>
      </Column>
    </AppDataTable>

    <Dialog
      :visible="detailVisible"
      :closable="!rejecting"
      :close-on-escape="!rejecting"
      modal
      header="Product details"
      :draggable="false"
      class="w-[min(56rem,calc(100vw-2rem))]"
      @update:visible="onDetailsVisibilityChange"
    >
      <AppLoading
        v-if="detailLoading"
        label="Loading product details"
      />
      <Message
        v-else-if="detailError"
        severity="error"
        :closable="false"
      >
        {{ detailError }}
      </Message>
      <div
        v-else-if="selectedProduct"
        class="space-y-5"
      >
        <div class="flex flex-wrap items-start justify-between gap-3">
          <div>
            <h2 class="text-xl font-semibold text-slate-950">
              {{ selectedProduct.name }}
            </h2>
            <p class="mt-1 text-sm text-slate-500">
              SKU {{ selectedProduct.sku }} · Seller {{ selectedProduct.sellerName }}
              (#{{ selectedProduct.sellerId }})
            </p>
          </div>
          <Tag
            :value="selectedProduct.status"
            :severity="productStatusSeverity(selectedProduct.status)"
          />
        </div>
        <div class="grid gap-3 sm:grid-cols-3">
          <div class="rounded-xl bg-slate-50 p-4">
            <p class="text-sm text-slate-500">
              Price
            </p>
            <p class="mt-1 font-semibold">
              {{ formatAmount(selectedProduct.price, selectedProduct.currency) }}
            </p>
          </div>
          <div class="rounded-xl bg-slate-50 p-4">
            <p class="text-sm text-slate-500">
              Available quantity
            </p>
            <p class="mt-1 font-semibold">
              {{ selectedProduct.availableQuantity }}
            </p>
          </div>
          <div class="rounded-xl bg-slate-50 p-4">
            <p class="text-sm text-slate-500">
              Category
            </p>
            <p class="mt-1 font-semibold">
              {{ selectedProduct.categories[0]?.name || 'Uncategorized' }}
            </p>
          </div>
        </div>
        <div>
          <h3 class="font-semibold text-slate-900">
            Description
          </h3>
          <p class="mt-1 whitespace-pre-wrap text-sm text-slate-600">
            {{ selectedProduct.description || 'No description provided.' }}
          </p>
        </div>
        <img
          v-if="selectedProduct.images[0]?.imageUrl"
          :src="getProductImageUrl(selectedProduct.images[0].imageUrl)"
          :alt="selectedProduct.name"
          class="h-48 w-48 rounded-lg object-contain"
        >
        <Button
          v-if="selectedProduct.status !== 'REJECTED'"
          label="Reject product"
          severity="danger"
          outlined
          :loading="rejecting"
          @click="confirmReject(selectedProduct)"
        />
        <div class="grid gap-2 text-xs text-slate-500 sm:grid-cols-2">
          <p>Created: {{ formatOrderDate(selectedProduct.createdAt) }}</p>
          <p>Updated: {{ formatOrderDate(selectedProduct.updatedAt) }}</p>
        </div>
      </div>
    </Dialog>
  </section>
</template>
