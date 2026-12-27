<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import Button from 'primevue/button'
import Column from 'primevue/column'
import Dialog from 'primevue/dialog'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import AppDataTable from '../../components/common/AppDataTable.vue'
import SellerProductForm from '../../components/seller/SellerProductForm.vue'
import ProductFilter from '../../components/customer/ProductFilter.vue'
import { useAppConfirm, useAppToast } from '../../composables/useFeedback'
import { usePagedTable } from '../../composables/usePagedTable'
import { getApiErrorMessage } from '../../services/api'
import { formatAmount } from '../../utils/format'
import { productStatusSeverity } from '../../utils/status'
import { productService } from '../../services/productService'
import { sellerService } from '../../services/sellerService'
import type { CategoryResponse, ProductFilters, ProductResponse } from '../../types/catalog'
import type { SellerProductRequest } from '../../types/seller'

const confirm = useAppConfirm()
const toast = useAppToast()
const categories = ref<CategoryResponse[]>([])
const categoriesLoading = ref(true)
const categoriesError = ref('')
const filters = ref<ProductFilters>({
  name: '',
  categoryId: null,
  minPrice: null,
  maxPrice: null,
  sort: 'createdAt,desc',
})
const {
  result: productPage,
  page,
  pageSize,
  loading: productsLoading,
  error: productsError,
  load: loadProducts,
  changePage: onPage,
} = usePagedTable(
  (p, s) => sellerService.getProducts(filters.value, p, s),
  { defaultSize: 20, fallbackError: 'Unable to load your products.', clampOutOfRange: true },
)
const formVisible = ref(false)
const formProduct = ref<ProductResponse | null>(null)
const formError = ref('')
const productSaving = ref(false)
const openingEditId = ref<number | null>(null)
const deactivatingId = ref<number | null>(null)

async function loadCategories(): Promise<void> {
  categoriesLoading.value = true
  categoriesError.value = ''
  try {
    categories.value = await productService.getCategories()
  } catch (requestError: unknown) {
    categoriesError.value = getApiErrorMessage(
      requestError,
      'Unable to load active product categories.',
    )
  } finally {
    categoriesLoading.value = false
  }
}

const hasStore = ref<boolean | null>(null)
const storeError = ref('')

async function checkStore() {
  storeError.value = ''
  try {
    hasStore.value = Boolean(await sellerService.getStore())
  } catch (error) {
    storeError.value = getApiErrorMessage(error, 'Could not check your store.')
  }
}

onMounted(() => {
  void checkStore()
  void loadCategories()
})

function applyFilters(nextFilters: ProductFilters): void {
  filters.value = nextFilters
  page.value = 0
  void loadProducts()
}

function openCreateForm(): void {
  formProduct.value = null
  formError.value = ''
  formVisible.value = true
}

async function openEditForm(product: ProductResponse): Promise<void> {
  openingEditId.value = product.id
  formError.value = ''
  try {
    formProduct.value = await sellerService.getProduct(product.id)
    formVisible.value = true
  } catch (requestError: unknown) {
    toast.error(
      getApiErrorMessage(requestError, 'Unable to load this product for editing.'),
    )
  } finally {
    openingEditId.value = null
  }
}

async function saveProduct(request: SellerProductRequest, image: File | null): Promise<void> {
  if (productSaving.value) return
  productSaving.value = true
  formError.value = ''
  try {
    const existing = formProduct.value
    const saved = existing
      ? await sellerService.updateProduct(existing.id, request)
      : await sellerService.createProduct(request)
    let uploaded = true
    if (image) {
      try {
        await sellerService.uploadImage(saved.id, image)
      } catch (error) {
        uploaded = false
        toast.warn(getApiErrorMessage(error, 'Edit the product to retry the upload.'), 'Product saved without the new image')
      }
    }
    if (uploaded) toast.success(existing ? 'Product updated.' : 'Product created.')
    formVisible.value = false
    await loadProducts()
  } catch (requestError: unknown) {
    formError.value = getApiErrorMessage(
      requestError,
      'Unable to save this product.',
    )
  } finally {
    productSaving.value = false
  }
}

function confirmDeactivation(product: ProductResponse): void {
  if (product.status === 'INACTIVE' || deactivatingId.value !== null) return

  confirm.require({
    header: 'Deactivate product?',
    message: `${product.name} will be hidden from shoppers. Existing orders will be preserved.`,
    acceptLabel: 'Deactivate',
    accept: () => {
      void deactivateProduct(product)
    },
  })
}

async function deactivateProduct(product: ProductResponse): Promise<void> {
  deactivatingId.value = product.id
  try {
    await sellerService.deactivateProduct(product.id)
    toast.success('Product marked inactive.')
    await loadProducts()
  } catch (requestError: unknown) {
    toast.error(
      getApiErrorMessage(requestError, 'Unable to deactivate this product.'),
    )
  } finally {
    deactivatingId.value = null
  }
}

const tableProducts = computed(() => productPage.value?.content ?? [])
const totalProducts = computed(() => productPage.value?.totalElements ?? 0)
</script>

<template>
  <section class="space-y-6">
    <header class="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
      <div>
        <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
          Seller workspace
        </p>
        <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-950">
          Products and stock
        </h1>
        <p class="mt-2 text-slate-600">
          Edit a listing to change its stock, price or image.
        </p>
      </div>
      <div class="flex flex-wrap gap-2">
        <Button
          type="button"
          label="Add product"
          :disabled="!hasStore || categoriesLoading || categories.length === 0"
          @click="openCreateForm"
        />
        <RouterLink to="/seller">
          <Button
            type="button"
            label="Dashboard"
            severity="secondary"
            outlined
          />
        </RouterLink>
      </div>
    </header>

    <Message
      v-if="storeError"
      severity="error"
      :closable="false"
    >
      {{ storeError }}
      <Button
        label="Retry"
        text
        @click="checkStore"
      />
    </Message>
    <Message
      v-else-if="hasStore === false"
      severity="info"
      :closable="false"
    >
      <RouterLink
        class="font-semibold underline"
        to="/seller/store"
      >Create your store</RouterLink>
      before adding a product.
    </Message>
    <Message
      v-if="categoriesError"
      severity="error"
      :closable="false"
    >
      <div class="flex flex-wrap items-center justify-between gap-3">
        <span>{{ categoriesError }}</span>
        <Button
          type="button"
          label="Retry categories"
          size="small"
          severity="secondary"
          outlined
          @click="loadCategories"
        />
      </div>
    </Message>
    <Message
      v-else-if="!categoriesLoading && categories.length === 0"
      severity="warn"
      :closable="false"
    >
      No active categories are available. Ask an administrator to add or activate
      categories before creating products.
    </Message>

    <ProductFilter
      :categories="categories"
      :loading="productsLoading || categoriesLoading"
      @apply="applyFilters"
    />

    <Message
      v-if="productsError"
      severity="error"
      :closable="false"
    >
      <div class="flex flex-wrap items-center justify-between gap-3">
        <span>{{ productsError }}</span>
        <Button
          type="button"
          label="Retry products"
          size="small"
          severity="secondary"
          outlined
          @click="loadProducts"
        />
      </div>
    </Message>

    <AppDataTable
      :value="tableProducts"
      data-key="id"
      lazy
      paginator
      scrollable
      :first="page * pageSize"
      :rows="pageSize"
      :total-records="totalProducts"
      :loading="productsLoading"
      empty-message="No products match these filters."
      @page="onPage"
    >
      <Column
        field="name"
        header="Product"
      />
      <Column
        field="sku"
        header="SKU"
      />
      <Column header="Category">
        <template #body="{ data }">
          <span class="text-sm">{{ data.categories[0]?.name || 'Uncategorized' }}</span>
        </template>
      </Column>
      <Column header="Price">
        <template #body="{ data }">
          {{ formatAmount(data.price, data.currency) }}
        </template>
      </Column>
      <Column header="Available stock">
        <template #body="{ data }">
          {{ data.availableQuantity }}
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
        header="Actions"
        :exportable="false"
      >
        <template #body="{ data }">
          <span
            v-if="data.status === 'REJECTED'"
            class="text-sm text-slate-500"
          >Locked</span>
          <div
            v-else
            class="flex min-w-max items-center gap-1"
          >
            <Button
              type="button"
              label="Edit"
              text
              size="small"
              aria-label="Edit product"
              :loading="openingEditId === data.id"
              :disabled="
                openingEditId !== null ||
                  deactivatingId !== null ||
                  categoriesLoading ||
                  Boolean(categoriesError) ||
                  categories.length === 0
              "
              @click="openEditForm(data)"
            />
            <Button
              type="button"
              label="Deactivate"
              text
              size="small"
              severity="danger"
              aria-label="Deactivate product"
              :disabled="
                data.status === 'INACTIVE' ||
                  openingEditId !== null ||
                  deactivatingId !== null
              "
              :loading="deactivatingId === data.id"
              @click="confirmDeactivation(data)"
            />
          </div>
        </template>
      </Column>
    </AppDataTable>

    <Dialog
      v-model:visible="formVisible"
      :closable="!productSaving"
      :close-on-escape="!productSaving"
      modal
      :header="formProduct ? 'Edit product' : 'Add product'"
      :draggable="false"
      class="w-[min(56rem,calc(100vw-2rem))]"
    >
      <SellerProductForm
        v-if="formVisible"
        :product="formProduct"
        :categories="categories"
        :submitting="productSaving"
        :error="formError"
        @save="saveProduct"
        @cancel="formVisible = false"
      />
    </Dialog>
  </section>
</template>
