<script setup lang="ts">
import { reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import Button from 'primevue/button'
import AppTextInput from '../../components/common/AppTextInput.vue'
import { useAppToast } from '../../composables/useFeedback'
import { getAuthErrorMessage } from '../../services/authService'
import { useAuthStore } from '../../stores/authStore'
import type { SellerRegisterRequest } from '../../types/auth'
import { homeRouteForUser } from '../../utils/auth'
import {
  validateBusinessName,
  validateEmail,
  validateFullName,
  validateOptionalLength,
  validatePassword,
} from '../../utils/auth'

const authStore = useAuthStore()
const router = useRouter()
const toast = useAppToast()

const form = reactive({
  fullName: '',
  email: '',
  password: '',
  confirmPassword: '',
  businessName: '',
  legalBusinessName: '',
  taxIdentifier: '',
})
const errors = reactive({
  fullName: '',
  email: '',
  password: '',
  confirmPassword: '',
  businessName: '',
  legalBusinessName: '',
  taxIdentifier: '',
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
  errors.businessName = validateBusinessName(form.businessName)
  errors.legalBusinessName = validateOptionalLength(
    form.legalBusinessName,
    'Legal business name',
    150,
  )
  errors.taxIdentifier = validateOptionalLength(form.taxIdentifier, 'Tax identifier', 50)

  return Object.values(errors).every((error) => !error)
}

async function submit(): Promise<void> {
  formError.value = ''
  if (!validate()) {
    return
  }

  isSubmitting.value = true
  try {
    const legalBusinessName = form.legalBusinessName.trim()
    const taxIdentifier = form.taxIdentifier.trim()
    const request: SellerRegisterRequest = {
      fullName: form.fullName.trim(),
      email: form.email.trim(),
      password: form.password,
      businessName: form.businessName.trim(),
      ...(legalBusinessName ? { legalBusinessName } : {}),
      ...(taxIdentifier ? { taxIdentifier } : {}),
    }
    const user = await authStore.registerSeller(request)

    if (user.sellerStatus === 'PENDING') {
      toast.info('Your application was submitted and is awaiting approval.', 'Application received')
    } else {
      toast.success('Your seller account is ready.')
    }
    await router.replace(homeRouteForUser(user))
  } catch (error) {
    formError.value = getAuthErrorMessage(error, 'Unable to submit your application. Please try again.')
  } finally {
    isSubmitting.value = false
  }
}
</script>

<template>
  <section class="mx-auto max-w-2xl rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
    <header class="mb-6">
      <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
        Sell on ShopSphere
      </p>
      <h1 class="mt-2 text-3xl font-semibold tracking-tight text-ink-950">
        Create a seller account
      </h1>
      <p class="mt-2 text-sm leading-6 text-slate-600">
        Tell us about yourself and your business to submit a seller application.
      </p>
    </header>

    <p class="mb-5 rounded-lg border border-blue-200 bg-blue-50 px-4 py-3 text-sm leading-6 text-blue-900">
      Seller applications require approval. You can sign in after submitting and view your application status.
    </p>
    <p
      v-if="formError"
      role="alert"
      class="mb-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800"
    >
      {{ formError }}
    </p>

    <form
      class="grid gap-5 sm:grid-cols-2"
      novalidate
      @submit.prevent="submit"
    >
      <AppTextInput
        id="seller-full-name"
        v-model="form.fullName"
        label="Full name"
        autocomplete="name"
        :maxlength="80"
        required
        :error="errors.fullName"
      />
      <AppTextInput
        id="seller-email"
        v-model="form.email"
        label="Email address"
        type="email"
        autocomplete="email"
        :maxlength="254"
        required
        :error="errors.email"
      />
      <AppTextInput
        id="seller-password"
        v-model="form.password"
        label="Password"
        type="password"
        autocomplete="new-password"
        :maxlength="72"
        required
        :error="errors.password"
      />
      <AppTextInput
        id="seller-confirm-password"
        v-model="form.confirmPassword"
        label="Confirm password"
        type="password"
        autocomplete="new-password"
        :maxlength="72"
        required
        :error="errors.confirmPassword"
      />
      <AppTextInput
        id="seller-business-name"
        v-model="form.businessName"
        label="Business name"
        autocomplete="organization"
        :maxlength="120"
        required
        :error="errors.businessName"
      />
      <AppTextInput
        id="seller-legal-business-name"
        v-model="form.legalBusinessName"
        label="Legal business name"
        autocomplete="organization"
        :maxlength="150"
        :error="errors.legalBusinessName"
      />
      <AppTextInput
        id="seller-tax-identifier"
        v-model="form.taxIdentifier"
        label="Tax identifier"
        :maxlength="50"
        :error="errors.taxIdentifier"
      />
      <div class="flex items-end">
        <Button
          type="submit"
          :label="isSubmitting ? 'Submitting application…' : 'Submit seller application'"
          :disabled="isSubmitting"
          class="w-full"
        />
      </div>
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
