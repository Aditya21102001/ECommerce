<script setup lang="ts">
import { reactive, ref } from 'vue'
import Button from 'primevue/button'
import InputNumber from 'primevue/inputnumber'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Select from 'primevue/select'
import Textarea from 'primevue/textarea'
import type {
  CategoryResponse,
  ProductResponse,
} from '../../types/catalog'
import type {
  SellerProductRequest,
  SellerProductStatus,
} from '../../types/seller'

const props = defineProps<{
  product: ProductResponse | null
  categories: CategoryResponse[]
  submitting: boolean
  error: string
}>()

const emit = defineEmits<{
  save: [request: SellerProductRequest, image: File | null]
  cancel: []
}>()

const statuses: Array<{ label: string; value: SellerProductStatus }> = [
  { label: 'Draft', value: 'DRAFT' },
  { label: 'Active', value: 'ACTIVE' },
  { label: 'Inactive', value: 'INACTIVE' },
]

const product = props.product
const categoryId = product?.categories[0]?.id
const activeCategory = props.categories.find(category => category.id === categoryId)
const form = reactive({
  name: product?.name ?? '',
  sku: product?.sku ?? '',
  description: product?.description ?? '',
  price: product?.price ?? 0.01,
  currency: product?.currency ?? 'USD',
  status: product?.status === 'REJECTED' ? 'DRAFT' : (product?.status ?? 'DRAFT'),
  categoryId: activeCategory?.id ?? null,
  quantityOnHand: product?.availableQuantity ?? 0,
  imageUrl: product?.images[0]?.imageUrl ?? '',
})
const image = ref<File | null>(null)
const errors = ref<Record<string, string>>({})

function chooseImage(event: Event) {
  image.value = (event.target as HTMLInputElement).files?.[0] ?? null
}

function validateForm(): boolean {
  const nextErrors: Record<string, string> = {}
  const name = form.name.trim()
  const sku = form.sku.trim()
  const currency = form.currency.trim()
  const description = form.description.trim()

  if (name.length < 2 || name.length > 160) {
    nextErrors.name = 'Enter a product name between 2 and 160 characters.'
  }
  if (!sku || sku.length > 80) {
    nextErrors.sku = 'Enter an SKU with at most 80 characters.'
  }
  if (description.length > 4000) {
    nextErrors.description = 'Description must be at most 4000 characters.'
  }
  if (
    !Number.isFinite(form.price) ||
    form.price < 0.01 ||
    form.price > 9_999_999_999.99 ||
    Math.abs(form.price - Math.round(form.price * 100) / 100) > 1e-8
  ) {
    nextErrors.price = 'Enter a price of at least 0.01 with no more than 2 decimals.'
  }
  if (!/^[A-Z]{3}$/.test(currency)) {
    nextErrors.currency = 'Use a 3-letter uppercase currency code, such as USD.'
  }
  if (!form.categoryId) nextErrors.categoryId = 'Select an active category.'
  if (!Number.isInteger(form.quantityOnHand) || form.quantityOnHand < 0 || form.quantityOnHand > 2147483647) {
    nextErrors.stock = 'Enter a whole number of units between 0 and 2,147,483,647.'
  }
  if (image.value) {
    if (!['image/jpeg', 'image/png', 'image/gif', 'image/webp'].includes(image.value.type) ||
        image.value.size > 5 * 1024 * 1024) {
      nextErrors.image = 'Choose a JPEG, PNG, GIF or WebP file up to 5 MB.'
    }
  } else if (form.imageUrl.trim() && form.imageUrl.trim() !== product?.images[0]?.imageUrl) {
    try {
      const url = new URL(form.imageUrl.trim())
      if (!['https:', 'http:'].includes(url.protocol)) throw new Error()
    } catch {
      nextErrors.image = 'Enter a full HTTP or HTTPS image URL.'
    }
  }

  errors.value = nextErrors
  return Object.keys(nextErrors).length === 0
}

function submitForm(): void {
  if (props.submitting || !validateForm() || form.categoryId === null) return

  const request: SellerProductRequest = {
    name: form.name.trim(),
    sku: form.sku.trim(),
    description: form.description.trim() || null,
    price: form.price,
    currency: form.currency.trim(),
    status: form.status,
    categoryIds: [form.categoryId],
    quantityOnHand: form.quantityOnHand,
    imageUrl: image.value ? null : form.imageUrl.trim() || (product?.images[0] ? '' : null),
  }
  emit('save', request, image.value)
}
</script>

<template>
  <form
    class="space-y-5"
    @submit.prevent="submitForm"
  >
    <div class="grid gap-4 sm:grid-cols-2">
      <div class="flex flex-col gap-1.5 sm:col-span-2">
        <label
          for="seller-product-name"
          class="text-sm font-medium text-slate-700"
        >
          Product name
        </label>
        <InputText
          id="seller-product-name"
          v-model="form.name"
          required
          minlength="2"
          maxlength="160"
          :invalid="Boolean(errors.name)"
          :disabled="submitting"
          aria-describedby="seller-product-name-error"
        />
        <small
          v-if="errors.name"
          id="seller-product-name-error"
          class="text-sm text-red-700"
        >
          {{ errors.name }}
        </small>
      </div>

      <div class="flex flex-col gap-1.5">
        <label
          for="seller-product-sku"
          class="text-sm font-medium text-slate-700"
        >
          SKU
        </label>
        <InputText
          id="seller-product-sku"
          v-model="form.sku"
          required
          maxlength="80"
          :invalid="Boolean(errors.sku)"
          :disabled="submitting"
          aria-describedby="seller-product-sku-error"
        />
        <small
          v-if="errors.sku"
          id="seller-product-sku-error"
          class="text-sm text-red-700"
        >
          {{ errors.sku }}
        </small>
      </div>

      <div class="flex flex-col gap-1.5">
        <label
          for="seller-product-status"
          class="text-sm font-medium text-slate-700"
        >
          Status
        </label>
        <Select
          id="seller-product-status"
          v-model="form.status"
          :options="statuses"
          option-label="label"
          option-value="value"
          :disabled="submitting"
          class="w-full"
        />
      </div>

      <div class="flex flex-col gap-1.5">
        <label
          for="seller-product-price"
          class="text-sm font-medium text-slate-700"
        >
          Price
        </label>
        <InputNumber
          v-model="form.price"
          input-id="seller-product-price"
          :min="0.01"
          :max="9999999999.99"
          :min-fraction-digits="2"
          :max-fraction-digits="2"
          :use-grouping="false"
          :invalid="Boolean(errors.price)"
          :disabled="submitting"
          class="w-full"
          input-class="w-full"
        />
        <small
          v-if="errors.price"
          class="text-sm text-red-700"
        >
          {{ errors.price }}
        </small>
      </div>

      <div class="flex flex-col gap-1.5">
        <label
          for="seller-product-currency"
          class="text-sm font-medium text-slate-700"
        >
          Currency
        </label>
        <InputText
          id="seller-product-currency"
          v-model="form.currency"
          required
          minlength="3"
          maxlength="3"
          pattern="[A-Z]{3}"
          autocapitalize="characters"
          :invalid="Boolean(errors.currency)"
          :disabled="submitting"
        />
        <small
          v-if="errors.currency"
          class="text-sm text-red-700"
        >
          {{ errors.currency }}
        </small>
      </div>

      <div class="flex flex-col gap-1.5 sm:col-span-2">
        <label
          for="seller-product-categories"
          class="text-sm font-medium text-slate-700"
        >
          Category
        </label>
        <Select
          id="seller-product-categories"
          v-model="form.categoryId"
          :options="categories"
          option-label="name"
          option-value="id"
          filter
          placeholder="Select an active category"
          :invalid="Boolean(errors.categoryId)"
          :disabled="submitting"
          class="w-full"
        />
        <small
          v-if="errors.categoryId"
          class="text-sm text-red-700"
        >
          {{ errors.categoryId }}
        </small>
        <small
          v-if="categoryId && !activeCategory"
          class="text-amber-800"
        >
          The previous category is inactive. Select a new one to save.
        </small>
      </div>

      <div class="flex flex-col gap-1.5 sm:col-span-2">
        <label
          for="seller-product-description"
          class="text-sm font-medium text-slate-700"
        >
          Description
        </label>
        <Textarea
          id="seller-product-description"
          v-model="form.description"
          rows="4"
          maxlength="4000"
          :invalid="Boolean(errors.description)"
          :disabled="submitting"
          class="w-full"
        />
        <small
          v-if="errors.description"
          class="text-sm text-red-700"
        >
          {{ errors.description }}
        </small>
      </div>

      <div class="flex flex-col gap-1.5">
        <label
          for="seller-product-stock"
          class="text-sm font-medium text-slate-700"
        >Stock quantity</label>
        <InputNumber
          v-model="form.quantityOnHand"
          input-id="seller-product-stock"
          :min="0"
          :max="2147483647"
          :max-fraction-digits="0"
          :use-grouping="false"
          :disabled="submitting"
          input-class="w-full"
        />
        <small
          v-if="errors.stock"
          class="text-red-700"
        >{{ errors.stock }}</small>
      </div>
      <div class="flex min-w-0 flex-col gap-1.5">
        <label
          for="image-url"
          class="text-sm font-medium text-slate-700"
        >Image URL (optional)</label>
        <InputText
          id="image-url"
          v-model="form.imageUrl"
          maxlength="1024"
          :disabled="submitting || !!image"
          placeholder="https://..."
        />
        <label
          for="product-file"
          class="text-sm text-slate-600"
        >Or upload one image up to 5 MB</label>
        <input
          id="product-file"
          type="file"
          accept="image/jpeg,image/png,image/gif,image/webp"
          class="w-full text-sm file:mr-2 file:rounded file:bg-brand-50 file:p-2 file:text-brand-700"
          :disabled="submitting"
          @change="chooseImage"
        >
        <small
          v-if="errors.image"
          class="text-red-700"
        >{{ errors.image }}</small>
      </div>
    </div>

    <Message
      v-if="error"
      severity="error"
      :closable="false"
    >
      {{ error }}
    </Message>

    <div class="flex justify-end gap-3 border-t border-slate-100 pt-4">
      <Button
        type="button"
        label="Cancel"
        severity="secondary"
        outlined
        :disabled="submitting"
        @click="emit('cancel')"
      />
      <Button
        type="submit"
        :label="product ? 'Save product' : 'Create product'"
        :loading="submitting"
      />
    </div>
  </form>
</template>
