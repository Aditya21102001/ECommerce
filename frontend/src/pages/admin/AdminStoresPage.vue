<script setup lang="ts">
import { ref, onMounted } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import Message from 'primevue/message'
import AppDataTable from '../../components/common/AppDataTable.vue'
import { adminService } from '../../services/adminService'
import { getApiErrorMessage } from '../../services/api'
import type { AdminStoreResponse } from '../../types/admin'

const stores = ref<AdminStoreResponse[]>([])
const loading = ref(true)
const error = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    stores.value = await adminService.getStores()
  } catch (err) {
    error.value = getApiErrorMessage(err, 'Could not load stores.')
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<template>
  <section class="space-y-5">
    <h1 class="text-3xl font-bold tracking-tight">
      Stores
    </h1>
    <Message
      v-if="error"
      severity="error"
      :closable="false"
    >
      {{ error }}
      <Button
        label="Retry"
        text
        @click="load"
      />
    </Message>
    <AppDataTable
      v-else
      :value="stores"
      data-key="id"
      paginator
      :loading="loading"
      empty-message="No stores created yet."
    >
      <Column
        field="storeName"
        header="Store"
      />
      <Column
        field="slug"
        header="Slug"
      />
      <Column
        field="sellerId"
        header="Seller #"
      />
      <Column
        field="businessName"
        header="Business"
      />
      <Column
        field="contactPhone"
        header="Phone"
      />
      <Column
        field="description"
        header="Description"
      />
    </AppDataTable>
  </section>
</template>
