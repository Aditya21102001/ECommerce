<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { formatAmount } from '../../utils/format'

defineProps<{
  counts: { label: string; value: number; to: string }[]
  amounts: { label: string; values: { currency: string; amount: number }[]; to: string }[]
}>()
</script>

<template>
  <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
    <RouterLink
      v-for="card in counts"
      :key="card.label"
      :to="card.to"
      class="rounded-xl border border-slate-200 bg-white p-5 shadow-sm hover:border-blue-400"
    >
      <p class="text-sm font-medium text-slate-600">{{ card.label }}</p>
      <p class="mt-2 text-3xl font-bold">{{ card.value.toLocaleString() }}</p>
    </RouterLink>
  </div>
  <div class="grid gap-4 sm:grid-cols-2">
    <RouterLink
      v-for="card in amounts"
      :key="card.label"
      :to="card.to"
      class="rounded-xl border border-blue-100 bg-brand-50 p-5 hover:border-blue-400"
    >
      <h2 class="font-semibold text-brand-700">{{ card.label }}</h2>
      <p
        v-for="total in card.values"
        :key="total.currency"
        class="mt-2 text-xl font-bold"
      >
        {{ formatAmount(total.amount, total.currency) }}
      </p>
      <p
        v-if="!card.values.length"
        class="mt-2 text-sm text-slate-600"
      >No deliveries yet.</p>
    </RouterLink>
  </div>
</template>
