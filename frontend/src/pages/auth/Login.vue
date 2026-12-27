<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import AppTextInput from '../../components/common/AppTextInput.vue'
import { useAppToast } from '../../composables/useFeedback'
import { useAuthStore } from '../../stores/authStore'
import { getAuthErrorMessage } from '../../services/authService'
import { safeInternalRedirect, homeRouteForUser } from '../../utils/auth'
import { validateEmail, validatePassword } from '../../utils/auth'

defineOptions({ name: 'LoginPage' })

const authStore = useAuthStore()
const route = useRoute()
const router = useRouter()
const toast = useAppToast()

const form = reactive({
  email: '',
  password: '',
})
const errors = reactive({
  email: '',
  password: '',
})
const formError = ref('')
const isSubmitting = ref(false)

const sessionNotice = computed(() => {
  if (route.query.reason === 'session-check-failed') {
    return 'We could not verify your previous session. Please sign in again.'
  }
  if (route.query.reason === 'session-expired' || authStore.sessionExpired) {
    return 'Your session expired. Please sign in again.'
  }
  return ''
})

function validate(): boolean {
  errors.email = validateEmail(form.email)
  errors.password = validatePassword(form.password)
  return !errors.email && !errors.password
}

async function submit(): Promise<void> {
  formError.value = ''
  if (!validate()) {
    return
  }

  isSubmitting.value = true
  try {
    const user = await authStore.login({
      email: form.email.trim(),
      password: form.password,
    })
    toast.success('You are signed in.')

    const redirect = safeInternalRedirect(route.query.redirect)
    await router.replace(redirect ?? homeRouteForUser(user))
  } catch (error) {
    formError.value = getAuthErrorMessage(error, 'Unable to sign in. Please try again.')
  } finally {
    isSubmitting.value = false
  }
}
</script>

<template>
  <section class="mx-auto max-w-lg rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
    <header class="mb-6">
      <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
        Welcome back
      </p>
      <h1 class="mt-2 text-3xl font-semibold tracking-tight text-ink-950">
        Sign in
      </h1>
      <p class="mt-2 text-sm leading-6 text-slate-600">
        Sign in to continue to your ShopSphere account.
      </p>
    </header>

    <p
      v-if="sessionNotice"
      role="status"
      class="mb-4 rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900"
    >
      {{ sessionNotice }}
    </p>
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
        id="login-email"
        v-model="form.email"
        label="Email address"
        type="email"
        autocomplete="email"
        :maxlength="254"
        required
        :error="errors.email"
      />
      <AppTextInput
        id="login-password"
        v-model="form.password"
        label="Password"
        type="password"
        autocomplete="current-password"
        :maxlength="72"
        required
        :error="errors.password"
      />
      <Button
        type="submit"
        :label="isSubmitting ? 'Signing in…' : 'Sign in'"
        :disabled="isSubmitting"
        class="w-full"
      />
    </form>

    <div class="mt-6 space-y-2 border-t border-slate-100 pt-5 text-sm text-slate-600">
      <p>
        New to ShopSphere?
        <RouterLink
          class="font-semibold text-brand-700 hover:text-brand-900"
          to="/register/customer"
        >
          Create a customer account
        </RouterLink>
      </p>
      <p>
        Selling on ShopSphere?
        <RouterLink
          class="font-semibold text-brand-700 hover:text-brand-900"
          to="/register/seller"
        >
          Apply as a seller
        </RouterLink>
      </p>
      <p class="pt-1 text-xs leading-5 text-slate-500">
        Administrators can sign in with their existing accounts.
      </p>
    </div>
  </section>
</template>
