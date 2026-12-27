<script setup lang="ts">
import { computed, ref } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import AppDataTable from '../../components/common/AppDataTable.vue'
import AppLoading from '../../components/common/AppLoading.vue'
import AppSelectInput from '../../components/common/AppSelectInput.vue'
import { useAppConfirm, useAppToast } from '../../composables/useFeedback'
import { usePagedTable } from '../../composables/usePagedTable'
import { useAuthStore } from '../../stores/authStore'
import { adminService } from '../../services/adminService'
import { getApiErrorMessage } from '../../services/api'
import type { UserResponse } from '../../types/auth'
import type { SelectInputOption } from '../../components/common/AppSelectInput.vue'

const authStore = useAuthStore()
const confirm = useAppConfirm()
const toast = useAppToast()
const isAdmin = computed(() => authStore.user?.role === 'ADMIN')
const {
  result: usersPage,
  page,
  pageSize,
  loading,
  error,
  load: loadUsers,
  changePage: onPage,
} = usePagedTable(adminService.getUsers, {
  defaultSize: 20,
  fallbackError: 'Unable to load users.',
  clampOutOfRange: true,
})
const search = ref('')
const roleFilter = ref('ALL')
const activeFilter = ref('ALL')
const updatingUserId = ref<number | null>(null)

const roleOptions: SelectInputOption[] = [
  { label: 'All roles', value: 'ALL' },
  { label: 'Admin', value: 'ADMIN' },
  { label: 'Seller', value: 'SELLER' },
  { label: 'Customer', value: 'CUSTOMER' },
]
const activeOptions: SelectInputOption[] = [
  { label: 'All account states', value: 'ALL' },
  { label: 'Active', value: 'ACTIVE' },
  { label: 'Inactive', value: 'INACTIVE' },
]

const visibleUsers = computed(() => {
  const query = search.value.trim().toLocaleLowerCase()
  return (usersPage.value?.content ?? []).filter((user) => {
    const matchesSearch =
      !query ||
      user.fullName.toLocaleLowerCase().includes(query) ||
      user.email.toLocaleLowerCase().includes(query) ||
      String(user.id).includes(query)
    const matchesRole = roleFilter.value === 'ALL' || user.role === roleFilter.value
    const matchesStatus =
      activeFilter.value === 'ALL' ||
      (activeFilter.value === 'ACTIVE' ? user.active : !user.active)
    return matchesSearch && matchesRole && matchesStatus
  })
})

function changeUserStatus(user: UserResponse): void {
  if (!isAdmin.value || updatingUserId.value !== null) return
  if (user.id === authStore.user?.id) {
    toast.warn('You cannot deactivate your own administrator account.')
    return
  }

  const active = !user.active
  const update = (): void => {
    void saveUserStatus(user, active)
  }

  if (!active) {
    confirm.require({
      header: 'Deactivate account?',
      message: `Deactivate ${user.fullName}'s ${user.role.toLowerCase()} account? They will be signed out.`,
      acceptLabel: 'Deactivate',
      accept: update,
    })
  } else {
    update()
  }
}

async function saveUserStatus(
  user: UserResponse,
  active: boolean,
): Promise<void> {
  if (!isAdmin.value || updatingUserId.value !== null) return
  updatingUserId.value = user.id
  try {
    await adminService.setUserActive(user.id, active)
    toast.success(
      `${user.fullName}'s account is now ${active ? 'active' : 'inactive'}.`,
    )
    await loadUsers()
  } catch (requestError: unknown) {
    toast.error(
      getApiErrorMessage(requestError, 'Unable to update account status.'),
    )
  } finally {
    updatingUserId.value = null
  }
}

function accountSeverity(active: boolean): 'success' | 'secondary' {
  return active ? 'success' : 'secondary'
}

</script>

<template>
  <section class="space-y-6">
    <header>
      <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
        Admin management
      </p>
      <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-950">
        User management
      </h1>
      <p class="mt-2 text-slate-600">
        Review user roles and manage account access.
      </p>
    </header>

    <AppLoading
      v-if="loading && !usersPage"
      label="Loading users"
    />
    <div
      v-else-if="error && !usersPage"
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
        @click="loadUsers"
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
      <div class="grid gap-4 md:grid-cols-3">
        <div class="flex flex-col gap-1.5">
          <label
            for="admin-user-search"
            class="text-sm font-medium text-slate-700"
          >
            Search this page
          </label>
          <InputText
            id="admin-user-search"
            v-model="search"
            placeholder="Name, email, or ID"
          />
        </div>
        <AppSelectInput
          id="admin-user-role"
          v-model="roleFilter"
          label="Role"
          :options="roleOptions"
        />
        <AppSelectInput
          id="admin-user-active"
          v-model="activeFilter"
          label="Account status"
          :options="activeOptions"
        />
      </div>
      <p class="text-sm text-slate-500">
        Search and filters apply to the currently loaded server page. Use the
        table paginator to browse all users.
      </p>
      <AppDataTable
        :value="visibleUsers"
        data-key="id"
        :loading="loading"
        :lazy="true"
        :first="page * pageSize"
        :rows="pageSize"
        :total-records="usersPage?.totalElements ?? 0"
        empty-message="No users match these filters on this page."
        @page="onPage"
      >
        <Column
          field="id"
          header="ID"
        />
        <Column
          field="fullName"
          header="Name"
        />
        <Column
          field="email"
          header="Email"
        />
        <Column header="Role">
          <template #body="{ data }">
            <div class="flex flex-wrap items-center gap-2">
              <Tag
                :value="data.role"
                severity="info"
              />
              <Tag
                v-if="data.role === 'SELLER' && data.sellerStatus"
                :value="data.sellerStatus"
                :severity="data.sellerStatus === 'APPROVED' ? 'success' : 'warn'"
              />
            </div>
          </template>
        </Column>
        <Column header="Account">
          <template #body="{ data }">
            <Tag
              :value="data.active ? 'Active' : 'Inactive'"
              :severity="accountSeverity(data.active)"
            />
          </template>
        </Column>
        <Column
          v-if="isAdmin"
          header="Actions"
        >
          <template #body="{ data }">
            <Button
              :label="data.active ? 'Deactivate' : 'Activate'"
              :severity="data.active ? 'danger' : 'success'"
              :outlined="!data.active"
              size="small"
              :loading="updatingUserId === data.id"
              :disabled="updatingUserId !== null || data.id === authStore.user?.id"
              @click="changeUserStatus(data)"
            />
            <span
              v-if="data.id === authStore.user?.id"
              class="ml-2 text-xs text-slate-500"
            >
              Current account
            </span>
          </template>
        </Column>
      </AppDataTable>
    </template>
  </section>
</template>
