<script setup lang="ts">
import ProgressSpinner from 'primevue/progressspinner'

withDefaults(
  defineProps<{
    label?: string
    fullScreen?: boolean
  }>(),
  {
    label: 'Loading',
    fullScreen: false,
  },
)
</script>

<template>
  <div
    role="status"
    aria-live="polite"
    :class="[
      'flex flex-col items-center justify-center gap-3 text-sm text-slate-600',
      fullScreen ? 'min-h-[60vh]' : 'py-8',
    ]"
  >
    <ProgressSpinner
      aria-hidden="true"
      style="width: 2rem; height: 2rem"
      stroke-width="5"
    />
    <span>{{ label }}</span>
  </div>
</template>
