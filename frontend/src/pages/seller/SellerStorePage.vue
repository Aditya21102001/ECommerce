<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Textarea from 'primevue/textarea'
import AppLoading from '../../components/common/AppLoading.vue'
import { useAppToast } from '../../composables/useFeedback'
import { getApiErrorMessage } from '../../services/api'
import { sellerService } from '../../services/sellerService'
import { formatOrderDate } from '../../utils/format'
import type { StoreRequest, StoreResponse } from '../../types/seller'

const toast = useAppToast()
const store = ref<StoreResponse | null>(null)
const loading = ref(true)
const submitting = ref(false)
const error = ref('')
const formError = ref('')

const form = reactive({
  storeName: '',
  slug: '',
  description: '',
  contactPhone: '',
})

function setFormValues(value: StoreResponse | null): void {
  form.storeName = value?.storeName ?? ''
  form.slug = value?.slug ?? ''
  form.description = value?.description ?? ''
  form.contactPhone = value?.contactPhone ?? ''
}

async function loadStore(): Promise<void> {
  loading.value = true
  error.value = ''
  try {
    store.value = await sellerService.getStore()
    setFormValues(store.value)
  } catch (requestError: unknown) {
    error.value = getApiErrorMessage(
      requestError,
      'Unable to load your store profile.',
    )
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadStore()
})

function resetForm(): void {
  setFormValues(store.value)
  formError.value = ''
}

async function saveStore(): Promise<void> {
  if (submitting.value) {
    return
  }

  submitting.value = true
  formError.value = ''
  const request: StoreRequest = {
    storeName: form.storeName.trim(),
    slug: form.slug.trim(),
    description: form.description.trim() || null,
    contactPhone: form.contactPhone.trim() || null,
  }

  try {
    store.value = store.value
      ? await sellerService.updateStore(request)
      : await sellerService.createStore(request)
    setFormValues(store.value)
    toast.success('Your store profile has been saved.')
  } catch (requestError: unknown) {
    formError.value = getApiErrorMessage(
      requestError,
      'Unable to save your store profile.',
    )
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="mx-auto max-w-3xl space-y-6">
    <header>
      <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
        Seller workspace
      </p>
      <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-950">
        Store profile
      </h1>
      <p class="mt-2 text-slate-600">
        Manage the store information returned by ShopSphere.
      </p>
    </header>

    <AppLoading
      v-if="loading"
      label="Loading your store profile"
    />

    <div
      v-else-if="error"
      class="space-y-3"
    >
      <Message
        severity="error"
        :closable="false"
      >
        {{ error }}
      </Message>
      <Button
        type="button"
        label="Retry"
        severity="secondary"
        outlined
        @click="loadStore"
      />
    </div>

    <form
      v-else
      class="space-y-5 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-7"
      @submit.prevent="saveStore"
    >
      <Message
        v-if="!store"
        severity="info"
        :closable="false"
      >
        You have not created a store profile yet. Save this form to create one.
      </Message>

      <div class="flex flex-col gap-1.5">
        <label
          for="store-name"
          class="text-sm font-medium text-slate-700"
        >
          Store name
        </label>
        <InputText
          id="store-name"
          v-model="form.storeName"
          minlength="2"
          maxlength="120"
          autocomplete="organization"
          required
          :disabled="submitting"
        />
      </div>

      <div class="flex flex-col gap-1.5">
        <label
          for="store-slug"
          class="text-sm font-medium text-slate-700"
        >
          Store URL slug
        </label>
        <InputText
          id="store-slug"
          v-model="form.slug"
          minlength="2"
          maxlength="140"
          pattern="[a-z0-9]+(?:-[a-z0-9]+)*"
          autocapitalize="off"
          autocomplete="off"
          required
          :disabled="submitting"
        />
        <small class="text-slate-500">
          Use lowercase letters and numbers separated by single hyphens.
        </small>
      </div>

      <div class="flex flex-col gap-1.5">
        <label
          for="store-description"
          class="text-sm font-medium text-slate-700"
        >
          Description <span class="font-normal text-slate-500">(optional)</span>
        </label>
        <Textarea
          id="store-description"
          v-model="form.description"
          rows="5"
          maxlength="1000"
          :disabled="submitting"
          class="w-full"
        />
        <small class="text-right text-slate-500">
          {{ form.description.length }}/1000
        </small>
      </div>

      <div class="flex flex-col gap-1.5">
        <label
          for="store-phone"
          class="text-sm font-medium text-slate-700"
        >
          Contact phone <span class="font-normal text-slate-500">(optional)</span>
        </label>
        <InputText
          id="store-phone"
          v-model="form.contactPhone"
          maxlength="30"
          type="tel"
          autocomplete="tel"
          :disabled="submitting"
        />
      </div>

      <Message
        v-if="formError"
        severity="error"
        :closable="false"
      >
        {{ formError }}
      </Message>

      <div class="flex flex-wrap justify-end gap-3 border-t border-slate-100 pt-4">
        <Button
          v-if="store"
          type="button"
          label="Reset changes"
          severity="secondary"
          outlined
          :disabled="submitting"
          @click="resetForm"
        />
        <Button
          type="submit"
          :label="store ? 'Save changes' : 'Create store profile'"
          :loading="submitting"
        />
      </div>
    </form>

    <p
      v-if="store && !loading"
      class="text-xs text-slate-500"
    >
      Last updated {{ formatOrderDate(store.updatedAt) }}.
    </p>
  </section>
</template>
