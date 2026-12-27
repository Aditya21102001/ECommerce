<script setup lang="ts">
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import Button from 'primevue/button'
import Card from 'primevue/card'
import Tag from 'primevue/tag'
import type { ProductResponse } from '../../types/catalog'
import { getApiErrorMessage } from '../../services/api'
import { formatAmount } from '../../utils/format'
import { getProductImageUrl } from '../../services/productService'
import { useAppToast } from '../../composables/useFeedback'
import { useCartStore } from '../../stores/cartStore'

const props = defineProps<{
  product: ProductResponse
}>()
const cartStore = useCartStore()
const toast = useAppToast()
const addingToCart = ref(false)

const primaryImage = computed(() => props.product.images[0])
const imageSrc = computed(() => getProductImageUrl(primaryImage.value?.imageUrl))
const categoryName = computed(() => props.product.categories[0]?.name ?? '')
const priceLabel = computed(() =>
  formatAmount(props.product.price, props.product.currency),
)

async function addToCart(): Promise<void> {
  if (addingToCart.value || props.product.availableQuantity < 1) {
    return
  }
  addingToCart.value = true
  try {
    const added = await cartStore.addProduct(
      props.product.id,
      1,
      props.product.availableQuantity,
    )
    if (added) {
      toast.success(`${props.product.name} was added to your cart.`)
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
  <Card
    class="h-full overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm transition duration-200 hover:-translate-y-0.5 hover:shadow-md"
  >
    <template #header>
      <RouterLink
        :to="{ name: 'customer-product-details', params: { productId: product.id } }"
        :aria-label="`View ${product.name}`"
        class="block"
      >
        <div class="relative aspect-[4/3] overflow-hidden bg-slate-100">
          <img
            v-if="imageSrc"
            :src="imageSrc"
            :alt="primaryImage?.altText || product.name"
            loading="lazy"
            class="h-full w-full object-cover transition duration-300 hover:scale-105"
          >
          <div
            v-else
            class="grid h-full place-items-center text-sm text-slate-400"
          >
            Product image unavailable
          </div>
          <Tag
            v-if="product.availableQuantity === 0"
            value="Out of stock"
            severity="danger"
            class="absolute left-3 top-3"
          />
        </div>
      </RouterLink>
    </template>

    <template #content>
      <div class="flex min-h-36 flex-col">
        <p
          v-if="categoryName"
          class="text-xs font-medium uppercase tracking-wide text-slate-500"
        >
          {{ categoryName }}
        </p>
        <h2 class="mt-1 line-clamp-2 text-base font-semibold leading-6 text-ink-950">
          {{ product.name }}
        </h2>
        <p class="mt-2 text-sm text-slate-600">
          Sold by <span class="font-medium text-slate-800">{{ product.sellerName }}</span>
        </p>
        <p
          v-if="product.description"
          class="mt-2 line-clamp-2 text-sm leading-5 text-slate-600"
        >
          {{ product.description }}
        </p>
        <p class="mt-auto pt-4 text-lg font-bold text-ink-950">
          {{ priceLabel }}
        </p>
      </div>
    </template>

    <template #footer>
      <div class="flex flex-col gap-2">
        <Button
          type="button"
          label="Add to cart"
          class="w-full"
          :loading="addingToCart"
          :disabled="product.availableQuantity < 1 || cartStore.mutating"
          @click="addToCart"
        />
        <RouterLink
          :to="{ name: 'customer-product-details', params: { productId: product.id } }"
          class="inline-flex min-h-10 items-center justify-center font-semibold text-brand-700 hover:text-brand-800"
        >
          View product
          <span
            aria-hidden="true"
            class="ml-1"
          >→</span>
        </RouterLink>
      </div>
    </template>
  </Card>
</template>
