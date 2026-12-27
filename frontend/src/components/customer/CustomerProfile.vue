<script setup lang="ts">
import { onMounted, ref } from 'vue'
import Dialog from 'primevue/dialog'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import AppLoading from '../common/AppLoading.vue'
import { useAppConfirm, useAppToast } from '../../composables/useFeedback'
import { userService, type UserProfile } from '../../services/customerService'
import { getApiErrorMessage } from '../../services/api'
import type { DeliveryAddress } from '../../types/commerce'

defineProps<{ checkout?: boolean; disabled?: boolean }>()
const address = defineModel<DeliveryAddress | null>({ default: null })
const profile = ref<UserProfile | null>(null)
const confirm = useAppConfirm()
const toast = useAppToast()
const loading = ref(true)
const loadError = ref('')
const showAddressForm = ref(false)
const savingAddress = ref(false)
const addressFormError = ref('')
const newAddress = ref<DeliveryAddress | null>(null)

async function loadProfile() {
  loading.value = true
  loadError.value = ''
  try {
    profile.value = await userService.getProfile()
    address.value = profile.value.deliveryAddress
  } catch (error) {
    loadError.value = getApiErrorMessage(error, 'Unable to load your profile.')
  } finally {
    loading.value = false
  }
}
onMounted(loadProfile)

function openForm() {
  addressFormError.value = ''
  newAddress.value = address.value ? { ...address.value } : {
    recipientName: profile.value?.fullName ?? '',
    phone: '',
    addressLine1: '',
    addressLine2: '',
    city: '',
    region: '',
    postalCode: '',
    country: '',
  }
  showAddressForm.value = true
}

async function saveAddress(value: DeliveryAddress | null) {
  if (!profile.value || savingAddress.value) return
  savingAddress.value = true
  addressFormError.value = ''
  try {
    profile.value = await userService.saveDeliveryAddress(profile.value, value)
    address.value = profile.value.deliveryAddress
    showAddressForm.value = false
    toast.success(value ? 'Address saved.' : 'Address deleted.')
  } catch (error) {
    if (value) addressFormError.value = getApiErrorMessage(error, 'Could not save your address.')
    else toast.error(getApiErrorMessage(error, 'Could not delete your address.'))
  } finally {
    savingAddress.value = false
  }
}

function remove() {
  confirm.require({
    header: 'Delete address?',
    message: 'Remove your saved delivery address? Existing orders will keep their delivery details.',
    acceptLabel: 'Delete',
    accept: () => saveAddress(null),
  })
}
</script>

<template>
  <section class="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <h2
        v-if="checkout"
        class="text-lg font-semibold"
      >
        Delivery address
      </h2>
      <h1
        v-else
        class="text-2xl font-bold"
      >
        Delivery profile
      </h1>
      <Button
        :label="address ? 'Edit address' : 'Add address'"
        outlined
        size="small"
        :disabled="disabled || loading || savingAddress || !!loadError"
        @click="openForm"
      />
    </div>
    <AppLoading
      v-if="loading"
      label="Loading your profile"
    />
    <Message
      v-else-if="loadError"
      severity="error"
      :closable="false"
    >
      {{ loadError }}
      <Button
        label="Retry"
        text
        @click="loadProfile"
      />
    </Message>
    <template v-else>
      <p
        v-if="!checkout"
        class="break-words text-sm text-slate-600"
      >
        {{ profile?.fullName }} · {{ profile?.email }}
      </p>
      <p
        v-if="!address"
        class="text-sm text-slate-600"
      >
        Add a delivery address to use at checkout.
      </p>
      <div
        v-else
        class="rounded-xl border border-slate-200 p-4 text-sm leading-6 break-words text-slate-700"
      >
        <strong>{{ address.recipientName }}</strong>
        <br>{{ address.addressLine1 }} {{ address.addressLine2 }}
        <br>{{ address.city }}, {{ address.region }} {{ address.postalCode }}
        <br>{{ address.country }} · {{ address.phone }}
        <div
          v-if="!checkout"
          class="mt-2"
        >
          <Button
            label="Delete"
            size="small"
            severity="danger"
            text
            :disabled="savingAddress"
            @click="remove"
          />
        </div>
      </div>
    </template>
    <Dialog
      v-model:visible="showAddressForm"
      modal
      :closable="!savingAddress"
      :close-on-escape="!savingAddress"
      :draggable="false"
      :header="address ? 'Edit address' : 'Add address'"
      class="w-[min(40rem,calc(100vw-2rem))]"
    >
      <form
        v-if="newAddress"
        class="mt-5 space-y-4"
        @submit.prevent="saveAddress(newAddress)"
      >
        <div class="grid gap-4 sm:grid-cols-2">
          <div class="flex flex-col gap-1.5">
            <label
              for="address-recipient"
              class="text-sm font-medium text-slate-700"
            >Recipient name</label>
            <InputText
              id="address-recipient"
              v-model="newAddress.recipientName"
              maxlength="100"
              autocomplete="name"
              required
              :disabled="savingAddress"
            />
          </div>
          <div class="flex flex-col gap-1.5">
            <label
              for="address-phone"
              class="text-sm font-medium text-slate-700"
            >Phone</label>
            <InputText
              id="address-phone"
              v-model="newAddress.phone"
              maxlength="30"
              type="tel"
              autocomplete="tel"
              required
              :disabled="savingAddress"
            />
          </div>
          <div class="flex flex-col gap-1.5">
            <label
              for="address-line1"
              class="text-sm font-medium text-slate-700"
            >Address line 1</label>
            <InputText
              id="address-line1"
              v-model="newAddress.addressLine1"
              maxlength="200"
              autocomplete="address-line1"
              required
              :disabled="savingAddress"
            />
          </div>
          <div class="flex flex-col gap-1.5 sm:col-span-2">
            <label
              for="address-line2"
              class="text-sm font-medium text-slate-700"
            >
              Address line 2 <span class="font-normal text-slate-500">(optional)</span>
            </label>
            <InputText
              id="address-line2"
              v-model="newAddress.addressLine2"
              maxlength="200"
              autocomplete="address-line2"
              :disabled="savingAddress"
            />
          </div>
          <div class="flex flex-col gap-1.5">
            <label
              for="address-city"
              class="text-sm font-medium text-slate-700"
            >City</label>
            <InputText
              id="address-city"
              v-model="newAddress.city"
              maxlength="80"
              autocomplete="address-level2"
              required
              :disabled="savingAddress"
            />
          </div>
          <div class="flex flex-col gap-1.5">
            <label
              for="address-region"
              class="text-sm font-medium text-slate-700"
            >State / region</label>
            <InputText
              id="address-region"
              v-model="newAddress.region"
              maxlength="80"
              autocomplete="address-level1"
              required
              :disabled="savingAddress"
            />
          </div>
          <div class="flex flex-col gap-1.5">
            <label
              for="address-postal"
              class="text-sm font-medium text-slate-700"
            >Postal code</label>
            <InputText
              id="address-postal"
              v-model="newAddress.postalCode"
              maxlength="20"
              autocomplete="postal-code"
              required
              :disabled="savingAddress"
            />
          </div>
          <div class="flex flex-col gap-1.5">
            <label
              for="address-country"
              class="text-sm font-medium text-slate-700"
            >Country</label>
            <InputText
              id="address-country"
              v-model="newAddress.country"
              maxlength="80"
              autocomplete="country-name"
              required
              :disabled="savingAddress"
            />
          </div>
        </div>

        <Message
          v-if="addressFormError"
          severity="error"
          :closable="false"
        >
          {{ addressFormError }}
        </Message>

        <Button
          type="submit"
          label="Save address"
          :loading="savingAddress"
        />
      </form>
    </Dialog>
  </section>
</template>
