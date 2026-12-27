<script setup lang="ts">
import { computed, ref } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import Textarea from 'primevue/textarea'
import AppDataTable from '../../components/common/AppDataTable.vue'
import AppLoading from '../../components/common/AppLoading.vue'
import AppSelectInput from '../../components/common/AppSelectInput.vue'
import { useAppConfirm, useAppToast } from '../../composables/useFeedback'
import { usePagedTable } from '../../composables/usePagedTable'
import { adminService } from '../../services/adminService'
import { getApiErrorMessage } from '../../services/api'
import { sellerStatusSeverity } from '../../utils/status'
import { useAuthStore } from '../../stores/authStore'
import type { SelectInputOption } from '../../components/common/AppSelectInput.vue'
import type { AdminSellerResponse } from '../../types/admin'

const authStore = useAuthStore()
const isAdmin = computed(() => authStore.user?.role === 'ADMIN')
const confirm = useAppConfirm()
const toast = useAppToast()
const {
  result: sellersPage,
  page,
  pageSize,
  loading,
  error,
  load: loadSellers,
  changePage: onPage,
} = usePagedTable(adminService.getSellers, {
  defaultSize: 20,
  fallbackError: 'Unable to load seller applications.',
  clampOutOfRange: true,
})
const search = ref('')
const statusFilter = ref('ALL')
const reviewingSellerId = ref<number | null>(null)
const rejectionDialogVisible = ref(false)
const rejectionTarget = ref<AdminSellerResponse | null>(null)
const rejectionReason = ref('')
const rejectionError = ref('')
const rejectionSaving = ref(false)

const statusOptions: SelectInputOption[] = [
  { label: 'All application statuses', value: 'ALL' },
  { label: 'Pending', value: 'PENDING' },
  { label: 'Approved', value: 'APPROVED' },
  { label: 'Rejected', value: 'REJECTED' },
  { label: 'Suspended', value: 'SUSPENDED' },
]

const visibleSellers = computed(() => {
  const query = search.value.trim().toLocaleLowerCase()
  return (sellersPage.value?.content ?? []).filter((seller) => {
    const matchesSearch =
      !query ||
      seller.fullName.toLocaleLowerCase().includes(query) ||
      seller.email.toLocaleLowerCase().includes(query) ||
      seller.businessName.toLocaleLowerCase().includes(query)
    const matchesStatus =
      statusFilter.value === 'ALL' || seller.status === statusFilter.value
    return matchesSearch && matchesStatus
  })
})

function approveSeller(seller: AdminSellerResponse): void {
  if (!isAdmin.value || seller.status !== 'PENDING' || reviewingSellerId.value !== null) {
    return
  }
  confirm.require({
    header: 'Approve seller application?',
    message: `Approve ${seller.businessName} for ${seller.fullName}?`,
    acceptLabel: 'Approve',
    accept: () => {
      void performApproval(seller)
    },
  })
}

async function performApproval(seller: AdminSellerResponse): Promise<void> {
  if (
    !isAdmin.value ||
    seller.status !== 'PENDING' ||
    reviewingSellerId.value !== null
  ) {
    return
  }
  reviewingSellerId.value = seller.id
  try {
    await adminService.approveSeller(seller.id)
    toast.success(`${seller.businessName} has been approved.`)
    await loadSellers()
  } catch (requestError: unknown) {
    toast.error(
      getApiErrorMessage(requestError, 'Unable to approve this seller.'),
    )
  } finally {
    reviewingSellerId.value = null
  }
}

function openRejectionDialog(seller: AdminSellerResponse): void {
  if (!isAdmin.value || seller.status !== 'PENDING' || reviewingSellerId.value !== null) {
    return
  }
  rejectionTarget.value = seller
  rejectionReason.value = ''
  rejectionError.value = ''
  rejectionDialogVisible.value = true
}

function confirmRejection(): void {
  const seller = rejectionTarget.value
  const reason = rejectionReason.value.trim()
  if (!seller || !isAdmin.value || rejectionSaving.value) return
  if (reason.length < 3 || reason.length > 500) {
    rejectionError.value = 'Enter a rejection reason between 3 and 500 characters.'
    return
  }
  rejectionError.value = ''
  confirm.require({
    header: 'Reject seller application?',
    message: `Reject ${seller.businessName}? This application can no longer be reviewed as pending. Reason: ${reason}`,
    acceptLabel: 'Reject application',
    accept: () => {
      void performRejection(seller, reason)
    },
  })
}

async function performRejection(
  seller: AdminSellerResponse,
  reason: string,
): Promise<void> {
  if (
    !isAdmin.value ||
    seller.status !== 'PENDING' ||
    reviewingSellerId.value !== null ||
    rejectionSaving.value
  ) {
    return
  }
  rejectionSaving.value = true
  reviewingSellerId.value = seller.id
  rejectionError.value = ''
  try {
    await adminService.rejectSeller(seller.id, { reason })
    rejectionDialogVisible.value = false
    toast.success(`${seller.businessName}'s application was rejected.`)
    await loadSellers()
  } catch (requestError: unknown) {
    rejectionError.value = getApiErrorMessage(
      requestError,
      'Unable to reject this seller application.',
    )
    toast.error(rejectionError.value)
  } finally {
    rejectionSaving.value = false
    reviewingSellerId.value = null
  }
}

</script>

<template>
  <section class="space-y-6">
    <header>
      <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
        Admin management
      </p>
      <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-950">
        Seller applications
      </h1>
      <p class="mt-2 text-slate-600">
        Review applications and approve or reject pending sellers.
      </p>
    </header>

    <AppLoading
      v-if="loading && !sellersPage"
      label="Loading sellers"
    />
    <div
      v-else-if="error && !sellersPage"
      class="space-y-3"
    >
      <Message
        severity="error"
        :closable="false"
      >
        {{ error }}
      </Message>
      <Button
        label="Retry"
        severity="secondary"
        outlined
        @click="loadSellers"
      />
    </div>
    <template v-else>
      <Message
        v-if="error"
        severity="error"
        :closable="false"
      >
        {{ error }}
      </Message>
      <div class="grid gap-4 md:grid-cols-2">
        <div class="flex flex-col gap-1.5">
          <label
            for="admin-seller-search"
            class="text-sm font-medium text-slate-700"
          >
            Search this page
          </label>
          <InputText
            id="admin-seller-search"
            v-model="search"
            placeholder="Seller, business, or email"
          />
        </div>
        <AppSelectInput
          id="admin-seller-status"
          v-model="statusFilter"
          label="Application status"
          :options="statusOptions"
        />
      </div>
      <p class="text-sm text-slate-500">
        Search and status filtering apply to the current server page. Approval
        and rejection are available only for pending applications.
      </p>
      <AppDataTable
        :value="visibleSellers"
        data-key="id"
        :loading="loading"
        :lazy="true"
        :first="page * pageSize"
        :rows="pageSize"
        :total-records="sellersPage?.totalElements ?? 0"
        empty-message="No seller applications match these filters on this page."
        @page="onPage"
      >
        <Column
          field="id"
          header="ID"
        />
        <Column header="Seller">
          <template #body="{ data }">
            <div>
              <p class="font-medium text-slate-900">
                {{ data.fullName }}
              </p>
              <p class="text-xs text-slate-500">
                {{ data.email }}
              </p>
            </div>
          </template>
        </Column>
        <Column header="Business">
          <template #body="{ data }">
            <div>
              <p class="font-medium text-slate-900">
                {{ data.businessName }}
              </p>
              <p
                v-if="data.legalBusinessName"
                class="text-xs text-slate-500"
              >
                {{ data.legalBusinessName }}
              </p>
            </div>
          </template>
        </Column>
        <Column header="Store">
          <template #body="{ data }">
            {{ data.store?.storeName ?? 'Not created' }}
          </template>
        </Column>
        <Column header="Status">
          <template #body="{ data }">
            <Tag
              :value="data.status"
              :severity="sellerStatusSeverity(data.status)"
            />
            <p
              v-if="data.rejectionReason"
              class="mt-1 max-w-56 text-xs text-slate-500"
            >
              {{ data.rejectionReason }}
            </p>
          </template>
        </Column>
        <Column
          v-if="isAdmin"
          header="Actions"
        >
          <template #body="{ data }">
            <div
              v-if="data.status === 'PENDING'"
              class="flex flex-wrap gap-2"
            >
              <Button
                label="Approve"
                size="small"
                :loading="reviewingSellerId === data.id"
                :disabled="reviewingSellerId !== null"
                @click="approveSeller(data)"
              />
              <Button
                label="Reject"
                severity="danger"
                outlined
                size="small"
                :disabled="reviewingSellerId !== null"
                @click="openRejectionDialog(data)"
              />
            </div>
            <span
              v-else
              class="text-xs text-slate-500"
            >
              No action for this status
            </span>
          </template>
        </Column>
      </AppDataTable>
    </template>

    <Dialog
      v-model:visible="rejectionDialogVisible"
      modal
      header="Reject seller application"
      :draggable="false"
      class="w-[min(34rem,calc(100vw-2rem))]"
    >
      <form
        class="space-y-4"
        @submit.prevent="confirmRejection"
      >
        <p class="text-sm text-slate-600">
          Provide a reason for rejecting
          <strong>{{ rejectionTarget?.businessName }}</strong>.
        </p>
        <div class="flex flex-col gap-1.5">
          <label
            for="admin-seller-rejection-reason"
            class="text-sm font-medium text-slate-700"
          >
            Rejection reason
          </label>
          <Textarea
            id="admin-seller-rejection-reason"
            v-model="rejectionReason"
            rows="4"
            minlength="3"
            maxlength="500"
            required
            :disabled="rejectionSaving"
            class="w-full"
          />
          <small class="text-right text-slate-500">
            {{ rejectionReason.trim().length }}/500 (minimum 3 characters)
          </small>
        </div>
        <Message
          v-if="rejectionError"
          severity="error"
          :closable="false"
        >
          {{ rejectionError }}
        </Message>
        <div class="flex justify-end gap-2">
          <Button
            type="button"
            label="Cancel"
            severity="secondary"
            outlined
            :disabled="rejectionSaving"
            @click="rejectionDialogVisible = false"
          />
          <Button
            type="submit"
            label="Continue"
            severity="danger"
            :loading="rejectionSaving"
          />
        </div>
      </form>
    </Dialog>
  </section>
</template>
