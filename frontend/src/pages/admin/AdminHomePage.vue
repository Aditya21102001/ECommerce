<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import AppLoading from '../../components/common/AppLoading.vue'
import DashboardCards from '../../components/common/DashboardCards.vue'
import { adminService } from '../../services/adminService'
import { getApiErrorMessage } from '../../services/api'
import type { AdminDashboardResponse } from '../../types/admin'

const dashboard = ref<AdminDashboardResponse | null>(null)
const loading = ref(true)
const error = ref('')

async function loadDashboard() {
  loading.value = true
  error.value = ''
  try {
    dashboard.value = await adminService.getDashboard()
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
        Admin dashboard
      </p>
      <h1 class="mt-2 text-3xl font-bold tracking-tight">
        Marketplace overview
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
      <RouterLink
        class="inline-flex font-semibold text-brand-700"
        to="/admin/sellers"
      >
        Pending seller applications ({{ dashboard.pendingSellerApplications }})
      </RouterLink>
      <DashboardCards
        :counts="[
          { label: 'Users', value: dashboard.totalUsers, to: '/admin/users' },
          { label: 'Sellers', value: dashboard.totalSellers, to: '/admin/sellers' },
          { label: 'Products', value: dashboard.totalProducts, to: '/admin/products' },
          { label: 'Orders', value: dashboard.totalOrders, to: '/admin/orders' },
        ]"
        :amounts="[
          { label: 'Delivered sales', values: dashboard.netSalesByCurrency, to: '/admin/seller-earnings' },
          { label: 'Platform commissions', values: dashboard.platformCommissionByCurrency, to: '/admin/commissions' },
        ]"
      />
    </template>
  </section>
</template>
