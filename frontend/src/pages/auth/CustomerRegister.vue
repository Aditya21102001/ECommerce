<script setup lang="ts">
import { reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import Button from 'primevue/button'
import AppTextInput from '../../components/common/AppTextInput.vue'
import { useAppToast } from '../../composables/useFeedback'
import { getAuthErrorMessage } from '../../services/authService'
import { useAuthStore } from '../../stores/authStore'
import type { RegisterRequest } from '../../types/auth'
import { homeRouteForUser } from '../../utils/auth'
import { validateEmail, validateFullName, validatePassword } from '../../utils/auth'

const authStore = useAuthStore()
const router = useRouter()
const toast = useAppToast()

const form = reactive({
  fullName: '',
  email: '',
  password: '',
  confirmPassword: '',
})
const errors = reactive({
  fullName: '',
  email: '',
  password: '',
  confirmPassword: '',
})
const formError = ref('')
const isSubmitting = ref(false)

function validate(): boolean {
  errors.fullName = validateFullName(form.fullName)
  errors.email = validateEmail(form.email)
  errors.password = validatePassword(form.password, true)
  errors.confirmPassword = form.confirmPassword
    ? form.confirmPassword === form.password
      ? ''
      : 'Passwords do not match.'
    : 'Confirm your password.'

  return Object.values(errors).every((error) => !error)
}

async function submit(): Promise<void> {
  formError.value = ''
  if (!validate()) {
    return
  }

  isSubmitting.value = true
  try {
    const request: RegisterRequest = {
      fullName: form.fullName.trim(),
      email: form.email.trim(),
      password: form.password,
    }
    const user = await authStore.registerCustomer(request)
    toast.success('Your customer account is ready.')
    await router.replace(homeRouteForUser(user))
  } catch (error) {
    formError.value = getAuthErrorMessage(error, 'Unable to create your account. Please try again.')
  } finally {
    isSubmitting.value = false
  }
}
</script>

<template>
  <section class="mx-auto max-w-lg rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
    <header class="mb-6">
      <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
        Join ShopSphere
      </p>
      <h1 class="mt-2 text-3xl font-semibold tracking-tight text-ink-950">
        Create a customer account
      </h1>
      <p class="mt-2 text-sm leading-6 text-slate-600">
        Use your details to create a customer account.
      </p>
    </header>

    <p
      v-if="formError"
      role="alert"
      class="mb-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800"
    >
      {{ formError }}
    </p>

    <form
      class="space-y-5"
      novalidate
      @submit.prevent="submit"
    >
      <AppTextInput
        id="customer-full-name"
        v-model="form.fullName"
        label="Full name"
        autocomplete="name"
        :maxlength="80"
        required
        :error="errors.fullName"
      />
      <AppTextInput
        id="customer-email"
        v-model="form.email"
        label="Email address"
        type="email"
        autocomplete="email"
        :maxlength="254"
        required
        :error="errors.email"
      />
      <AppTextInput
        id="customer-password"
        v-model="form.password"
        label="Password"
        type="password"
        autocomplete="new-password"
        :maxlength="72"
        required
        :error="errors.password"
      />
      <AppTextInput
        id="customer-confirm-password"
        v-model="form.confirmPassword"
        label="Confirm password"
        type="password"
        autocomplete="new-password"
        :maxlength="72"
        required
        :error="errors.confirmPassword"
      />
      <Button
        type="submit"
        :label="isSubmitting ? 'Creating account…' : 'Create customer account'"
        :disabled="isSubmitting"
        class="w-full"
      />
    </form>

    <p class="mt-6 border-t border-slate-100 pt-5 text-sm text-slate-600">
      Already have an account?
      <RouterLink
        class="font-semibold text-brand-700 hover:text-brand-900"
        to="/login"
      >
        Sign in
      </RouterLink>
    </p>
  </section>
</template>
