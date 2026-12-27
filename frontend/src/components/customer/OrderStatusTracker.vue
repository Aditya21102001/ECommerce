<script setup lang="ts">
import { computed } from 'vue'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import type { OrderStatus } from '../../types/commerce'
import {
  orderStatusLabel,
  orderStatusSeverity,
} from '../../utils/status'

const props = defineProps<{
  status: OrderStatus
}>()

const stages: OrderStatus[] = [
  'PLACED',
  'CONFIRMED',
  'PROCESSING',
  'SHIPPED',
  'DELIVERED',
]

const currentStage = computed(() => stages.indexOf(props.status))
const terminalStatus = computed(
  () =>
    props.status === 'CANCELLED' ||
    props.status === 'PARTIALLY_CANCELLED',
)
</script>

<template>
  <div class="space-y-3">
    <div class="flex flex-wrap items-center gap-2">
      <span class="text-sm font-medium text-slate-700">Current status</span>
      <Tag
        :value="orderStatusLabel(status)"
        :severity="orderStatusSeverity(status)"
      />
    </div>

    <Message
      v-if="terminalStatus"
      severity="warn"
      :closable="false"
      class="w-full"
    >
      {{ status === 'CANCELLED' ? 'This order was cancelled.' : 'Part of this order was cancelled.' }}
    </Message>
    <ol
      v-else
      class="grid grid-cols-2 gap-2 sm:grid-cols-5"
      aria-label="Order fulfillment stages"
    >
      <li
        v-for="(stage, index) in stages"
        :key="stage"
        class="rounded-lg border px-3 py-2 text-sm"
        :class="[
          index <= currentStage
            ? 'border-brand-200 bg-brand-50 text-brand-800'
            : 'border-slate-200 bg-white text-slate-500',
        ]"
        :aria-current="index === currentStage ? 'step' : undefined"
      >
        {{ orderStatusLabel(stage) }}
      </li>
    </ol>
  </div>
</template>
