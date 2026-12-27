<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Select from 'primevue/select'
import Textarea from 'primevue/textarea'
import type { CategoryResponse } from '../../types/catalog'
import type { AdminCategoryRequest } from '../../types/admin'

const props = defineProps<{
  category: CategoryResponse | null
  parentCategories: CategoryResponse[]
  saving: boolean
  error: string
}>()
const visible = defineModel<boolean>('visible', { default: false })
const emit = defineEmits<{
  submit: [request: AdminCategoryRequest]
}>()

const form = reactive({
  name: '',
  slug: '',
  description: '',
  parentCategoryId: null as number | null,
})
const validationError = reactive({ message: '' })

const parentOptions = computed(() => [
  { label: 'No parent category', id: null as number | null },
  ...props.parentCategories
    .filter((category) => category.id !== props.category?.id)
    .map((category) => ({
      label: `${category.name} (#${category.id})${category.active ? '' : ' — inactive'}`,
      id: category.id,
    })),
])

watch(
  () => [visible.value, props.category] as const,
  ([isVisible, category]) => {
    if (!isVisible) return
    form.name = category?.name ?? ''
    form.slug = category?.slug ?? ''
    form.description = category?.description ?? ''
    form.parentCategoryId = category?.parentCategoryId ?? null
    validationError.message = ''
  },
)

function submit(): void {
  if (props.saving) return
  const name = form.name.trim()
  const slug = form.slug.trim()
  const description = form.description.trim()

  if (name.length < 2 || name.length > 100) {
    validationError.message = 'Name must contain 2–100 characters.'
    return
  }
  if (!/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(slug) || slug.length > 120 || slug.length < 2) {
    validationError.message =
      'Slug must be 2–120 lowercase letters or numbers separated by single hyphens.'
    return
  }
  if (description.length > 500) {
    validationError.message = 'Description must be 500 characters or fewer.'
    return
  }
  if (form.parentCategoryId === props.category?.id) {
    validationError.message = 'A category cannot be its own parent.'
    return
  }

  validationError.message = ''
  emit('submit', {
    name,
    slug,
    description: description || null,
    parentCategoryId: form.parentCategoryId,
  })
}
</script>

<template>
  <Dialog
    v-model:visible="visible"
    modal
    :header="category ? 'Edit category' : 'Create category'"
    :draggable="false"
    class="w-[min(42rem,calc(100vw-2rem))]"
  >
    <form
      class="space-y-4"
      @submit.prevent="submit"
    >
      <div class="flex flex-col gap-1.5">
        <label
          for="admin-category-name"
          class="text-sm font-medium text-slate-700"
        >
          Category name
        </label>
        <InputText
          id="admin-category-name"
          v-model="form.name"
          minlength="2"
          maxlength="100"
          required
          :disabled="saving"
        />
      </div>
      <div class="flex flex-col gap-1.5">
        <label
          for="admin-category-slug"
          class="text-sm font-medium text-slate-700"
        >
          URL slug
        </label>
        <InputText
          id="admin-category-slug"
          v-model="form.slug"
          minlength="2"
          maxlength="120"
          pattern="[a-z0-9]+(?:-[a-z0-9]+)*"
          required
          :disabled="saving"
          autocapitalize="off"
        />
        <small class="text-slate-500">
          Use lowercase letters and numbers separated by single hyphens.
        </small>
      </div>
      <div class="flex flex-col gap-1.5">
        <label
          for="admin-category-description"
          class="text-sm font-medium text-slate-700"
        >
          Description
        </label>
        <Textarea
          id="admin-category-description"
          v-model="form.description"
          rows="4"
          maxlength="500"
          :disabled="saving"
          class="w-full"
        />
        <small class="text-right text-slate-500">
          {{ form.description.length }}/500
        </small>
      </div>
      <div class="flex flex-col gap-1.5">
        <label
          for="admin-category-parent"
          class="text-sm font-medium text-slate-700"
        >
          Parent category
        </label>
        <Select
          id="admin-category-parent"
          v-model="form.parentCategoryId"
          :options="parentOptions"
          option-label="label"
          option-value="id"
          placeholder="No parent category"
          :disabled="saving"
          class="w-full"
        />
      </div>
      <Message
        v-if="validationError.message"
        severity="error"
        :closable="false"
      >
        {{ validationError.message }}
      </Message>
      <Message
        v-if="error"
        severity="error"
        :closable="false"
      >
        {{ error }}
      </Message>
      <div class="flex justify-end gap-2 border-t border-slate-100 pt-4">
        <Button
          type="button"
          label="Cancel"
          severity="secondary"
          outlined
          :disabled="saving"
          @click="visible = false"
        />
        <Button
          type="submit"
          :label="category ? 'Save changes' : 'Create category'"
          :loading="saving"
        />
      </div>
    </form>
  </Dialog>
</template>
