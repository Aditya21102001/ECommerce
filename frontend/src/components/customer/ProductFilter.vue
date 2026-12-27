<script setup lang="ts">
import { computed, ref } from 'vue'
import Button from 'primevue/button'
import InputNumber from 'primevue/inputnumber'
import InputText from 'primevue/inputtext'
import Select from 'primevue/select'
import type { CategoryResponse, ProductFilters, ProductSort } from '../../types/catalog'

const props = withDefaults(
  defineProps<{
    categories: CategoryResponse[]
    loading?: boolean
  }>(),
  {
    loading: false,
  },
)

const emit = defineEmits<{
  apply: [filters: ProductFilters]
}>()

const sortOptions: Array<{ label: string; value: ProductSort }> = [
  { label: 'Newest first', value: 'createdAt,desc' },
  { label: 'Price: low to high', value: 'price,asc' },
  { label: 'Price: high to low', value: 'price,desc' },
  { label: 'Name: A to Z', value: 'name,asc' },
]

const searchName = ref('')
const categoryId = ref<number | null>(null)
const minPrice = ref<number | null>(null)
const maxPrice = ref<number | null>(null)
const sort = ref<ProductSort>('createdAt,desc')
const validationError = ref('')

const categoryOptions = computed(() => [
  { label: 'All categories', value: null },
  ...props.categories.map((category) => ({
    label: category.name,
    value: category.id,
  })),
])

function emitFilters(): void {
  emit('apply', {
    name: searchName.value.trim(),
    categoryId: categoryId.value,
    minPrice: minPrice.value,
    maxPrice: maxPrice.value,
    sort: sort.value,
  })
}

function applyFilters(): void {
  validationError.value = ''

  if (
    (minPrice.value !== null && minPrice.value < 0) ||
    (maxPrice.value !== null && maxPrice.value < 0)
  ) {
    validationError.value = 'Prices must be zero or greater.'
    return
  }
  if (
    minPrice.value !== null &&
    maxPrice.value !== null &&
    minPrice.value > maxPrice.value
  ) {
    validationError.value = 'Minimum price cannot exceed maximum price.'
    return
  }

  emitFilters()
}

function resetFilters(): void {
  searchName.value = ''
  categoryId.value = null
  minPrice.value = null
  maxPrice.value = null
  sort.value = 'createdAt,desc'
  validationError.value = ''
  emitFilters()
}
</script>

<template>
  <form
    class="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:p-5"
    @submit.prevent="applyFilters"
  >
    <div class="grid gap-4 sm:grid-cols-2 lg:grid-cols-6">
      <div class="flex flex-col gap-1.5 sm:col-span-2 lg:col-span-2">
        <label
          for="product-search"
          class="text-sm font-medium text-slate-700"
        >
          Search products
        </label>
        <InputText
          id="product-search"
          v-model="searchName"
          placeholder="Search by product name"
          autocomplete="off"
        />
      </div>

      <div class="flex flex-col gap-1.5">
        <label
          for="product-category"
          class="text-sm font-medium text-slate-700"
        >
          Category
        </label>
        <Select
          id="product-category"
          v-model="categoryId"
          :options="categoryOptions"
          option-label="label"
          option-value="value"
          placeholder="All categories"
          class="w-full"
        />
      </div>

      <div class="flex flex-col gap-1.5">
        <label
          for="product-min-price"
          class="text-sm font-medium text-slate-700"
        >
          Minimum price
        </label>
        <InputNumber
          id="product-min-price"
          v-model="minPrice"
          :min="0"
          :min-fraction-digits="0"
          :max-fraction-digits="2"
          input-class="w-full"
          placeholder="No minimum"
        />
      </div>

      <div class="flex flex-col gap-1.5">
        <label
          for="product-max-price"
          class="text-sm font-medium text-slate-700"
        >
          Maximum price
        </label>
        <InputNumber
          id="product-max-price"
          v-model="maxPrice"
          :min="0"
          :min-fraction-digits="0"
          :max-fraction-digits="2"
          input-class="w-full"
          placeholder="No maximum"
        />
      </div>

      <div class="flex flex-col gap-1.5">
        <label
          for="product-sort"
          class="text-sm font-medium text-slate-700"
        >
          Sort by
        </label>
        <Select
          id="product-sort"
          v-model="sort"
          :options="sortOptions"
          option-label="label"
          option-value="value"
          class="w-full"
        />
      </div>
    </div>

    <p
      v-if="validationError"
      role="alert"
      class="mt-3 text-sm text-red-700"
    >
      {{ validationError }}
    </p>

    <div class="mt-4 flex flex-wrap justify-end gap-2">
      <Button
        type="button"
        label="Reset"
        severity="secondary"
        outlined
        :disabled="loading"
        @click="resetFilters"
      />
      <Button
        type="submit"
        label="Apply filters"
        :loading="loading"
      />
    </div>
  </form>
</template>
