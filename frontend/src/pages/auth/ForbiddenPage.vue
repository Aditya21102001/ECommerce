<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { useAuthStore } from '../../stores/authStore'

const authStore = useAuthStore()
const message = computed(() => {
  if (authStore.user?.role === 'SELLER' && authStore.user.sellerStatus === 'PENDING') {
    return 'Your seller account is awaiting approval. Seller-only services are not available yet.'
  }
  if (authStore.user?.role === 'SELLER' && authStore.user.sellerStatus === 'REJECTED') {
    return 'Your seller application was rejected. Contact ShopSphere support for assistance.'
  }
  if (authStore.user?.role === 'SELLER' && authStore.user.sellerStatus === 'SUSPENDED') {
    return 'Your seller account is suspended. Contact ShopSphere support for assistance.'
  }
  return 'Your account does not have permission to access this page.'
})
</script>

<template>
  <section class="mx-auto max-w-2xl rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
    <p class="text-sm font-semibold uppercase tracking-wide text-red-700">
      Access restricted
    </p>
    <h1 class="mt-2 text-3xl font-semibold tracking-tight text-ink-950">
      You cannot access this page
    </h1>
    <p class="mt-4 leading-7 text-slate-600">
      {{ message }}
    </p>
    <RouterLink
      class="mt-6 inline-flex font-semibold text-brand-700 hover:text-brand-900"
      to="/"
    >
      Return to ShopSphere
    </RouterLink>
  </section>
</template>
