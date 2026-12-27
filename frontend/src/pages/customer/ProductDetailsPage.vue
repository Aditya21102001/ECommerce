<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import Button from 'primevue/button'
import InputNumber from 'primevue/inputnumber'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import AppLoading from '../../components/common/AppLoading.vue'
import { useAppToast } from '../../composables/useFeedback'
import { getApiErrorMessage } from '../../services/api'
import { formatAmount } from '../../utils/format'
import { getProductImageUrl, productService } from '../../services/productService'
import type { ProductResponse } from '../../types/catalog'
import { useCartStore } from '../../stores/cartStore'

const route = useRoute()
const product = ref<ProductResponse | null>(null)
const loading = ref(true)
const error = ref('')
const quantity = ref(1)
const addingToCart = ref(false)
const cartStore = useCartStore()
const toast = useAppToast()
let latestRequest = 0

const imageSrc = computed(() => getProductImageUrl(product.value?.images[0]?.imageUrl))

const priceLabel = computed(() =>
  product.value
    ? formatAmount(product.value.price, product.value.currency)
    : '',
)

const categoryName = computed(() => product.value?.categories[0]?.name)

async function loadProduct(rawId: string | string[] | undefined): Promise<void> {
  const requestId = ++latestRequest
  const idText = Array.isArray(rawId) ? rawId[0] : rawId
  const productId = Number(idText)

  product.value = null
  error.value = ''
  if (
    !idText ||
    !/^\d+$/.test(idText) ||
    !Number.isSafeInteger(productId) ||
    productId < 1
  ) {
    loading.value = false
    error.value = 'This product address is not valid.'
    return
  }

  loading.value = true
  try {
    const result = await productService.getProduct(productId)
    if (requestId === latestRequest) {
      product.value = result
      quantity.value = 1
    }
  } catch (requestError: unknown) {
    if (requestId === latestRequest) {
      error.value = getApiErrorMessage(
        requestError,
        'Unable to load this product.',
      )
    }
  } finally {
    if (requestId === latestRequest) {
      loading.value = false
    }
  }
}

watch(
  () => route.params.productId,
  (productId) => {
    void loadProduct(productId)
  },
  { immediate: true },
)

async function addToCart(): Promise<void> {
  if (!product.value || addingToCart.value) {
    return
  }
  addingToCart.value = true
  try {
    const added = await cartStore.addProduct(
      product.value.id,
      quantity.value ?? 0,
      product.value.availableQuantity,
    )
    if (added) {
      toast.success(`${product.value.name} was added to your cart.`)
    }
  } catch (error: unknown) {
    toast.error(
      getApiErrorMessage(error, 'Unable to add this product to your cart.'),
    )
  } finally {
    addingToCart.value = false
  }
}
</script>

<template>
  <section class="space-y-5">
    <RouterLink
      to="/customer"
      class="inline-flex min-h-10 items-center font-medium text-brand-700 hover:text-brand-800"
    >
      <span
        aria-hidden="true"
        class="mr-2"
      >←</span>
      Back to products
    </RouterLink>

    <AppLoading
      v-if="loading"
      label="Loading product details"
    />

    <div
      v-else-if="error"
      class="flex flex-col items-start gap-4"
    >
      <Message
        severity="error"
        :closable="false"
        class="w-full"
      >
        {{ error }}
      </Message>
      <Button
        type="button"
        label="Try again"
        severity="secondary"
        outlined
        @click="loadProduct(route.params.productId)"
      />
    </div>

    <article
      v-else-if="product"
      class="grid gap-6 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:p-6 lg:grid-cols-2 lg:gap-10 lg:p-8"
    >
      <div class="space-y-3">
        <div class="grid aspect-square max-h-[34rem] place-items-center overflow-hidden rounded-xl bg-slate-100">
          <img
            v-if="imageSrc"
            :src="imageSrc"
            :alt="product.images[0]?.altText || product.name"
            class="h-full w-full object-contain"
          >
          <p
            v-else
            class="text-sm text-slate-500"
          >
            Product image unavailable
          </p>
        </div>
      </div>

      <div class="flex flex-col">
        <p
          v-if="categoryName"
          class="text-sm font-semibold uppercase tracking-wide text-brand-700"
        >
          {{ categoryName }}
        </p>
        <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-950">
          {{ product.name }}
        </h1>
        <p class="mt-4 text-2xl font-bold text-slate-950">
          {{ priceLabel }}
        </p>
        <Tag
          :value="product.availableQuantity > 0 ? 'In stock' : 'Out of stock'"
          :severity="product.availableQuantity > 0 ? 'success' : 'danger'"
          class="mt-4 w-fit"
        />
        <p
          v-if="product.availableQuantity > 0"
          class="mt-2 text-sm text-slate-600"
        >
          {{ product.availableQuantity }} available
        </p>
        <div
          v-if="product.availableQuantity > 0"
          class="mt-5 flex flex-wrap items-end gap-3"
        >
          <div class="flex flex-col gap-1">
            <label
              for="product-quantity"
              class="text-sm font-medium text-slate-700"
            >
              Quantity
            </label>
            <InputNumber
              id="product-quantity"
              v-model="quantity"
              :min="1"
              :max="product.availableQuantity"
              :step="1"
              :max-fraction-digits="0"
              show-buttons
              button-layout="horizontal"
              :disabled="cartStore.mutating"
            />
          </div>
          <Button
            type="button"
            label="Add to cart"
            :loading="addingToCart"
            :disabled="cartStore.mutating"
            @click="addToCart"
          />
        </div>

        <section class="mt-7 border-t border-slate-200 pt-5">
          <h2 class="text-sm font-semibold uppercase tracking-wide text-slate-500">
            Seller information
          </h2>
          <p class="mt-2 font-medium text-slate-900">
            {{ product.sellerName }}
          </p>
        </section>

        <section class="mt-7 border-t border-slate-200 pt-5">
          <h2 class="text-lg font-semibold text-slate-950">
            Description
          </h2>
          <p class="mt-2 whitespace-pre-line leading-7 text-slate-600">
            {{ product.description || 'No description provided.' }}
          </p>
        </section>
      </div>
    </article>
  </section>
</template>
