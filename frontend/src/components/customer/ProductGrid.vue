<script setup lang="ts">
import Button from 'primevue/button'
import Message from 'primevue/message'
import AppLoading from '../common/AppLoading.vue'
import ProductCard from '../common/ProductCard.vue'
import type { ProductResponse } from '../../types/catalog'

defineProps<{
  products: ProductResponse[]
  loading: boolean
  error: string
}>()

const emit = defineEmits<{
  retry: []
}>()
</script>

<template>
  <AppLoading
    v-if="loading"
    label="Loading products"
  />

  <div
    v-else-if="error"
    class="flex flex-col items-center gap-3 py-8"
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
      @click="emit('retry')"
    />
  </div>

  <Message
    v-else-if="products.length === 0"
    severity="info"
    :closable="false"
  >
    No products match these filters. Try changing your search or price range.
  </Message>

  <div
    v-else
    class="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4"
  >
    <ProductCard
      v-for="product in products"
      :key="product.id"
      :product="product"
    />
  </div>
</template>
