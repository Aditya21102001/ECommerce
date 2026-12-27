<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template>
  <main class="grid min-h-screen place-items-center bg-slate-50 px-4 text-center">
    <section>
      <p class="text-sm font-semibold uppercase tracking-wide text-indigo-600">
        404
      </p>
      <h1 class="mt-2 text-3xl font-semibold tracking-tight text-slate-950">
        Page not found
      </h1>
      <RouterLink
        class="mt-5 inline-block font-medium text-indigo-700 hover:text-indigo-900"
        to="/"
      >
        Return to ShopSphere
      </RouterLink>
    </section>
  </main>
</template>
