<script setup lang="ts">
const currentYear = new Date().getFullYear()
</script>

<template>
  <footer class="mt-auto border-t border-slate-200 bg-white">
    <div
      class="mx-auto flex max-w-7xl flex-col gap-2 px-4 py-5 text-sm text-slate-500 sm:flex-row sm:items-center sm:justify-between sm:px-6 lg:px-8"
    >
      <span class="font-semibold text-slate-700">ShopSphere</span>
      <span>&copy; {{ currentYear }} ShopSphere. All rights reserved.</span>
    </div>
  </footer>
</template>
