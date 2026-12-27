<script setup lang="ts">
import { computed, ref } from 'vue'
import EyeIcon from '@primevue/icons/eye'
import EyeSlashIcon from '@primevue/icons/eyeslash'
import InputText from 'primevue/inputtext'

const props = withDefaults(
  defineProps<{
    id: string
    label: string
    type?: string
    placeholder?: string
    autocomplete?: string
    maxlength?: number | undefined
    error?: string
    required?: boolean
    disabled?: boolean
  }>(),
  {
    type: 'text',
    placeholder: '',
    autocomplete: 'off',
    maxlength: undefined,
    error: '',
    required: false,
    disabled: false,
  },
)

const model = defineModel<string>({ default: '' })
const showPassword = ref(false)

const isPassword = computed(() => props.type === 'password')
const resolvedType = computed(() => (isPassword.value && showPassword.value ? 'text' : props.type))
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
    <div
      v-if="isPassword"
      class="relative"
    >
      <InputText
        :id="id"
        v-model="model"
        :type="resolvedType"
        :placeholder="placeholder"
        :autocomplete="autocomplete"
        :maxlength="maxlength"
        :required="required"
        :disabled="disabled"
        :invalid="Boolean(error)"
        :aria-invalid="Boolean(error)"
        :aria-describedby="error ? `${id}-error` : undefined"
        class="password-input w-full pr-11"
      />
      <button
        type="button"
        :disabled="disabled"
        :aria-pressed="showPassword"
        :aria-controls="id"
        :aria-describedby="`${id}-toggle-warning`"
        aria-label="Show password"
        class="absolute inset-y-0 right-0 flex w-11 items-center justify-center rounded-r-md text-slate-500 transition-colors hover:text-slate-700 focus-visible:outline-2 focus-visible:outline-offset-[-2px] focus-visible:outline-brand-600 disabled:cursor-not-allowed disabled:opacity-50"
        @click="showPassword = !showPassword"
      >
        <EyeSlashIcon
          v-if="showPassword"
          aria-hidden="true"
          class="h-4 w-4"
        />
        <EyeIcon
          v-else
          aria-hidden="true"
          class="h-4 w-4"
        />
      </button>
      <span
        :id="`${id}-toggle-warning`"
        class="sr-only"
      >
        Warning: this will display your password on the screen.
      </span>
    </div>
    <InputText
      v-else
      :id="id"
      v-model="model"
      :type="type"
      :placeholder="placeholder"
      :autocomplete="autocomplete"
      :maxlength="maxlength"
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

<style scoped>
/* Hide Edge/IE built-in password reveal & clear icons so users don't see duplicate buttons. */
.password-input::-ms-reveal,
.password-input::-ms-clear {
  display: none;
}
</style>
