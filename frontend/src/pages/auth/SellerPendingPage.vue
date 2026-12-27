<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import Button from 'primevue/button'
import { useAppToast } from '../../composables/useFeedback'
import { getAuthErrorMessage } from '../../services/authService'
import { useAuthStore } from '../../stores/authStore'

const authStore = useAuthStore()
const router = useRouter()
const toast = useAppToast()
const checking = ref(false)

async function checkStatus() {
  checking.value = true
  try {
    await authStore.refreshUser()
    if (authStore.user?.sellerStatus === 'APPROVED') {
      await router.replace({ name: 'seller-home' })
    } else {
      toast.info('Application status refreshed.')
    }
  } catch (error) {
    toast.error(getAuthErrorMessage(error, 'Could not check your application.'))
  } finally {
    checking.value = false
  }
}

const statusMessage = computed(() => {
  switch (authStore.user?.sellerStatus) {
    case 'PENDING':
      return 'Your seller application is awaiting approval. Seller tools will be available after approval.'
    case 'REJECTED':
      return 'Your seller application was rejected. Contact ShopSphere support for more information.'
    case 'SUSPENDED':
      return 'Your seller account is suspended. Contact ShopSphere support for assistance.'
    default:
      return 'Seller tools are not currently available for this account.'
  }
})
</script>

<template>
  <section class="mx-auto max-w-2xl rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
    <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
      Seller application
    </p>
    <h1 class="mt-2 text-3xl font-semibold tracking-tight text-ink-950">
      Account status
    </h1>
    <p class="mt-4 leading-7 text-slate-600">
      {{ statusMessage }}
    </p>
    <Button
      class="mt-5"
      label="Check status"
      :loading="checking"
      @click="checkStatus"
    />
  </section>
</template>
