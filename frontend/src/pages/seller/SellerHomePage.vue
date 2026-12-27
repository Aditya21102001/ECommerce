<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import AppLoading from '../../components/common/AppLoading.vue'
import DashboardCards from '../../components/common/DashboardCards.vue'
import { sellerService } from '../../services/sellerService'
import { getApiErrorMessage } from '../../services/api'
import type { SellerDashboardResponse } from '../../types/seller'

const dashboard = ref<SellerDashboardResponse | null>(null)
const storeName = ref('')
const loading = ref(true)
const error = ref('')

async function loadDashboard() {
  loading.value = true
  error.value = ''
  try {
    const [data, store] = await Promise.all([sellerService.getDashboard(), sellerService.getStore()])
    dashboard.value = data
    storeName.value = store?.storeName ?? ''
  } catch (err) {
    error.value = getApiErrorMessage(err, 'Could not load your dashboard.')
  } finally {
    loading.value = false
  }
}
onMounted(loadDashboard)
</script>

<template>
  <section class="space-y-6">
    <header>
      <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
        Seller dashboard
      </p>
      <h1 class="mt-2 text-3xl font-bold tracking-tight">
        {{ storeName || 'Store overview' }}
      </h1>
    </header>
    <AppLoading
      v-if="loading"
      label="Loading dashboard"
    />
    <Message
      v-else-if="error"
      severity="error"
      :closable="false"
    >
      {{ error }}
      <Button
        label="Retry"
        text
        @click="loadDashboard"
      />
    </Message>
    <template v-else-if="dashboard">
      <Message
        v-if="!storeName"
        severity="info"
        :closable="false"
      >
        Your application is approved.
        <RouterLink
          to="/seller/store"
          class="font-semibold underline"
        >Create your store</RouterLink>
        to start selling.
      </Message>
      <DashboardCards
        :counts="[
          { label: 'Products', value: dashboard.totalProducts, to: '/seller/products' },
          { label: 'Units in stock', value: dashboard.availableInventory, to: '/seller/products' },
          { label: 'Orders', value: dashboard.totalOrders, to: '/seller/orders' },
          { label: 'Pending orders', value: dashboard.pendingOrders, to: '/seller/orders' },
        ]"
        :amounts="[
          { label: 'Delivered sales', values: dashboard.totalSalesByCurrency, to: '/seller/earnings' },
          { label: 'Available earnings', values: dashboard.availableEarningsByCurrency, to: '/seller/earnings' },
        ]"
      />
    </template>
  </section>
</template>
