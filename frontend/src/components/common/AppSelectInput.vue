<script setup lang="ts">
import Select from 'primevue/select'

export interface SelectInputOption {
  label: string
  value: string | number
}

withDefaults(
  defineProps<{
    id: string
    label: string
    options: SelectInputOption[]
    placeholder?: string
    error?: string
    required?: boolean
    disabled?: boolean
  }>(),
  {
    placeholder: 'Select an option',
    error: '',
    required: false,
    disabled: false,
  },
)

const model = defineModel<string | number | null>({ default: null })
</script>

<template>
  <div class="flex flex-col gap-1.5">
    <label
      :for="id"
      class="text-sm font-medium text-slate-700"
    >
      {{ label }}
      <span
        v-if="required"
        aria-hidden="true"
        class="text-red-600"
      >*</span>
    </label>
    <Select
      :id="id"
      v-model="model"
      :options="options"
      option-label="label"
      option-value="value"
      :placeholder="placeholder"
      :required="required"
      :disabled="disabled"
      :invalid="Boolean(error)"
      :aria-invalid="Boolean(error)"
      :aria-describedby="error ? `${id}-error` : undefined"
      class="w-full"
    />
    <small
      v-if="error"
      :id="`${id}-error`"
      class="text-sm text-red-700"
    >
      {{ error }}
    </small>
  </div>
</template>
