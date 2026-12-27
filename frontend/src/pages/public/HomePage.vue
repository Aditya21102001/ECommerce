<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template>
  <section class="rounded-2xl border border-slate-200 bg-white p-8 shadow-sm sm:p-12">
    <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
      ShopSphere marketplace
    </p>
    <h1 class="mt-3 text-3xl font-semibold tracking-tight text-slate-950 sm:text-4xl">
      Discover products from ShopSphere sellers.
    </h1>
    <p class="mt-4 max-w-2xl text-base leading-7 text-slate-600">
      Sign in with a customer account to search the catalog, compare products,
      and explore seller information.
    </p>
    <RouterLink
      to="/login?redirect=/customer"
      class="mt-6 inline-flex min-h-11 items-center rounded-lg bg-brand-600 px-5 py-2.5 font-semibold text-white transition hover:bg-brand-700"
    >
      Shop the marketplace
    </RouterLink>
    <RouterLink
      to="/register/seller"
      class="mt-4 inline-flex px-5 py-2 font-semibold text-brand-700"
    >
      Apply to sell
    </RouterLink>
  </section>
</template>
