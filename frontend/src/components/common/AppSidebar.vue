<script setup lang="ts">
import { RouterLink } from 'vue-router'
import type { NavigationItem } from '../../types/common'

defineProps<{ heading: string; items: NavigationItem[] }>()
</script>

<template>
  <aside class="hidden h-fit w-52 shrink-0 rounded-xl border border-slate-200 bg-white p-4 md:block lg:w-60">
    <h2 class="mb-3 px-3 text-xs font-semibold uppercase tracking-wide text-slate-500">
      {{ heading }}
    </h2>

    <nav
      aria-label="Workspace navigation"
      class="flex flex-col gap-1"
    >
      <RouterLink
        v-for="item in items"
        :key="item.label"
        :to="item.to"
        class="rounded-lg px-3 py-2.5 text-sm font-medium text-slate-600 transition hover:bg-slate-100 hover:text-ink-950"
        exact-active-class="!bg-brand-50 !text-brand-700"
      >
        {{ item.label }}
      </RouterLink>
    </nav>
  </aside>
</template>
