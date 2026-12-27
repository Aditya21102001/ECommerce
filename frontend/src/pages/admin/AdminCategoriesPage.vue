<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import AppCategoryDialog from '../../components/admin/AdminCategoryDialog.vue'
import AppDataTable from '../../components/common/AppDataTable.vue'
import AppLoading from '../../components/common/AppLoading.vue'
import AppSelectInput from '../../components/common/AppSelectInput.vue'
import { useAppConfirm, useAppToast } from '../../composables/useFeedback'
import { adminService } from '../../services/adminService'
import { getApiErrorMessage } from '../../services/api'
import { useAuthStore } from '../../stores/authStore'
import type { CategoryResponse } from '../../types/catalog'
import type { SelectInputOption } from '../../components/common/AppSelectInput.vue'
import type { AdminCategoryRequest } from '../../types/admin'

const authStore = useAuthStore()
const isAdmin = computed(() => authStore.user?.role === 'ADMIN')
const confirm = useAppConfirm()
const toast = useAppToast()
const parentCategories = ref<CategoryResponse[]>([])
const loading = ref(true)
const error = ref('')
const search = ref('')
const activeFilter = ref('ALL')
const dialogVisible = ref(false)
const selectedCategory = ref<CategoryResponse | null>(null)
const saving = ref(false)
const formError = ref('')
const changingStatusId = ref<number | null>(null)
const deletingCategoryId = ref<number | null>(null)

const activeOptions: SelectInputOption[] = [
  { label: 'All categories', value: 'ALL' },
  { label: 'Active', value: 'ACTIVE' },
  { label: 'Inactive', value: 'INACTIVE' },
]

const visibleCategories = computed(() => {
  const query = search.value.trim().toLocaleLowerCase()
  return parentCategories.value.filter((category) => {
    const matchesSearch =
      !query ||
      category.name.toLocaleLowerCase().includes(query) ||
      category.slug.toLocaleLowerCase().includes(query)
    const matchesActive =
      activeFilter.value === 'ALL' ||
      (activeFilter.value === 'ACTIVE' ? category.active : !category.active)
    return matchesSearch && matchesActive
  })
})

async function loadCategories(): Promise<void> {
  loading.value = true
  error.value = ''
  try {
    parentCategories.value = await adminService.getAllCategories()
  } catch (requestError: unknown) {
    error.value = getApiErrorMessage(
      requestError,
      'Unable to load categories.',
    )
  } finally {
    loading.value = false
  }
}

function openCreateDialog(): void {
  if (!isAdmin.value || loading.value || error.value) {
    return
  }
  selectedCategory.value = null
  formError.value = ''
  dialogVisible.value = true
}

function openEditDialog(category: CategoryResponse): void {
  if (!isAdmin.value || loading.value || error.value) {
    return
  }
  selectedCategory.value = category
  formError.value = ''
  dialogVisible.value = true
}

async function saveCategory(request: AdminCategoryRequest): Promise<void> {
  if (!isAdmin.value || saving.value) return
  saving.value = true
  formError.value = ''
  const editingCategory = selectedCategory.value
  try {
    if (editingCategory) {
      await adminService.updateCategory(editingCategory.id, request)
      toast.success(`${request.name} was updated.`)
    } else {
      await adminService.createCategory(request)
      toast.success(`${request.name} was created.`)
    }
    dialogVisible.value = false
    await loadCategories()
  } catch (requestError: unknown) {
    formError.value = getApiErrorMessage(
      requestError,
      'Unable to save this category.',
    )
    toast.error(formError.value)
  } finally {
    saving.value = false
  }
}

function setCategoryStatus(category: CategoryResponse): void {
  if (!isAdmin.value || changingStatusId.value !== null) return
  const active = !category.active
  const update = (): void => {
    void updateCategoryStatus(category, active)
  }
  if (!active) {
    confirm.require({
      header: 'Deactivate category?',
      message: `Deactivate "${category.name}"? It will no longer be available for new product assignments.`,
      acceptLabel: 'Deactivate',
      accept: update,
    })
  } else {
    update()
  }
}

async function updateCategoryStatus(
  category: CategoryResponse,
  active: boolean,
): Promise<void> {
  if (
    !isAdmin.value ||
    changingStatusId.value !== null ||
    deletingCategoryId.value !== null
  ) {
    return
  }
  changingStatusId.value = category.id
  try {
    await adminService.setCategoryActive(category.id, active)
    toast.success(`${category.name} is now ${active ? 'active' : 'inactive'}.`)
    await loadCategories()
  } catch (requestError: unknown) {
    toast.error(
      getApiErrorMessage(requestError, 'Unable to update category status.'),
    )
  } finally {
    changingStatusId.value = null
  }
}

function confirmDelete(category: CategoryResponse): void {
  if (!isAdmin.value || deletingCategoryId.value !== null) return
  confirm.require({
    header: 'Delete category permanently?',
    message: `Delete "${category.name}"? Only categories without products or subcategories can be deleted.`,
    acceptLabel: 'Delete category',
    accept: () => {
      void deleteCategory(category)
    },
  })
}

async function deleteCategory(category: CategoryResponse): Promise<void> {
  if (
    !isAdmin.value ||
    deletingCategoryId.value !== null ||
    changingStatusId.value !== null
  ) {
    return
  }
  deletingCategoryId.value = category.id
  try {
    await adminService.deleteCategory(category.id)
    toast.success(`${category.name} was deleted.`)
    await loadCategories()
  } catch (requestError: unknown) {
    toast.error(
      getApiErrorMessage(requestError, 'Unable to delete this category.'),
    )
  } finally {
    deletingCategoryId.value = null
  }
}

onMounted(() => {
  void loadCategories()
})
</script>

<template>
  <section class="space-y-6">
    <header class="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
      <div>
        <p class="text-sm font-semibold uppercase tracking-wide text-brand-700">
          Admin management
        </p>
        <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-950">
          Category management
        </h1>
        <p class="mt-2 text-slate-600">
          Create, edit, activate, deactivate, and delete product categories.
        </p>
      </div>
      <Button
        v-if="isAdmin"
        label="Create category"
        :disabled="loading || Boolean(error)"
        @click="openCreateDialog"
      />
    </header>

    <AppLoading
      v-if="loading"
      label="Loading categories"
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
        label="Retry"
        severity="secondary"
        outlined
        @click="loadCategories"
      />
    </div>
    <template v-else>
      <div class="grid gap-4 md:grid-cols-2">
        <div class="flex flex-col gap-1.5">
          <label
            for="admin-category-search"
            class="text-sm font-medium text-slate-700"
          >
            Search categories
          </label>
          <InputText
            id="admin-category-search"
            v-model="search"
            placeholder="Name or slug"
          />
        </div>
        <AppSelectInput
          id="admin-category-active"
          v-model="activeFilter"
          label="Status"
          :options="activeOptions"
        />
      </div>
      <AppDataTable
        :value="visibleCategories"
        data-key="id"
        :loading="loading"
        paginator
        empty-message="No categories match these filters."
      >
        <Column
          field="id"
          header="ID"
        />
        <Column
          field="name"
          header="Name"
        />
        <Column
          field="slug"
          header="Slug"
        />
        <Column header="Parent">
          <template #body="{ data }">
            {{ data.parentCategoryName ?? '—' }}
          </template>
        </Column>
        <Column header="Status">
          <template #body="{ data }">
            <Tag
              :value="data.active ? 'Active' : 'Inactive'"
              :severity="data.active ? 'success' : 'secondary'"
            />
          </template>
        </Column>
        <Column
          v-if="isAdmin"
          header="Actions"
        >
          <template #body="{ data }">
            <div class="flex flex-wrap gap-2">
              <Button
                label="Edit"
                severity="secondary"
                outlined
                size="small"
                :disabled="loading || Boolean(error)"
                @click="openEditDialog(data)"
              />
              <Button
                :label="data.active ? 'Deactivate' : 'Activate'"
                :severity="data.active ? 'warn' : 'success'"
                outlined
                size="small"
                :loading="changingStatusId === data.id"
                :disabled="changingStatusId !== null || deletingCategoryId !== null"
                @click="setCategoryStatus(data)"
              />
              <Button
                label="Delete"
                severity="danger"
                outlined
                size="small"
                :loading="deletingCategoryId === data.id"
                :disabled="deletingCategoryId !== null || changingStatusId !== null"
                @click="confirmDelete(data)"
              />
            </div>
          </template>
        </Column>
      </AppDataTable>
    </template>

    <AppCategoryDialog
      v-model:visible="dialogVisible"
      :category="selectedCategory"
      :parent-categories="parentCategories"
      :saving="saving"
      :error="formError"
      @submit="saveCategory"
    />
  </section>
</template>
