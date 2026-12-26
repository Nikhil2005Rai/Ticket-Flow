<script setup lang="ts">
import TableSkeleton from '@/components/TableSkeleton.vue'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import { ref } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import ConfirmDialog from 'primevue/confirmdialog'
import DataTable from 'primevue/datatable'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import Textarea from 'primevue/textarea'
import { useConfirm } from 'primevue/useconfirm'
import { createCategory, deleteCategory, editCategory, listCategories } from '@/api/categories'
import { apiError } from '@/api/client'
import type { Category } from '@/types/category'
import type { ApiError } from '@/types/common'
import type { Workspace } from '@/types/workspace'
import CategoryLabel from '@/components/CategoryLabel.vue'
import { useWorkspaceList } from '@/composables/useWorkspaceList'
import { useWorkspaceStore } from '@/stores/workspace'

const props = defineProps<{ workspace: Workspace }>()
const store = useWorkspaceStore()
const confirm = useConfirm()
const { rows, loading, error, load } = useWorkspaceList(props.workspace.id, id => listCategories(id, true))
const visible = ref(false)
const saving = ref(false)
const formError = ref<ApiError | null>(null)
const editingId = ref<number | null>(null)
const defaultColor = getComputedStyle(document.documentElement).getPropertyValue('--category-default').trim()
const blank = () => ({ name: '', description: '', color: defaultColor })
const draft = ref(blank())

function open(category?: Category) {
  editingId.value = category?.id ?? null
  if (category) {
    draft.value = {
      name: category.name, color: category.color,
      description: category.description ?? ''
    }
  } else {
    draft.value = blank()
  }
  formError.value = null
  visible.value = true
}

async function save() {
  if (saving.value) return
  const id = props.workspace.id
  saving.value = true
  formError.value = null
  try {
    const categoryInpt = { ...draft.value }
    categoryInpt.name = categoryInpt.name.trim()
    if (editingId.value) await editCategory(id, editingId.value, categoryInpt)
    else await createCategory(id, categoryInpt)
    visible.value = false
    if (store.current?.id === id) await load()
  } catch (failure) {
    formError.value = apiError(failure)
  } finally {
    saving.value = false
  }
}

function confirmDelete(category: Category) {
  confirm.require({
    header: 'Delete category?',
    message: `Delete “${category.name}” permanently? Categories used by tickets can only be deactivated.`,
    defaultFocus: 'reject',
    rejectLabel: 'Cancel',
    rejectProps: { severity: 'secondary', outlined: true },
    acceptLabel: 'Delete',
    acceptProps: { severity: 'danger' },
    accept: () => changeCategory(category, 'delete'),
  })
}

async function changeCategory(category: Category, action: 'toggle' | 'delete') {
  if (saving.value) return
  const id = props.workspace.id
  saving.value = true
  error.value = ''
  try {
    if (action === 'delete') {
      await deleteCategory(id, category.id)
      rows.value = rows.value.filter(row => row.id !== category.id)
    } else {
      const updated = await editCategory(id, category.id, { active: !category.active })
      if (store.current?.id === id) rows.value = rows.value.map((row) => row.id === updated.id ? updated : row)
    }
  } catch (failure) {
    error.value = apiError(failure).message
  } finally {
    saving.value = false
  }
}

void load()
</script>

<template>
  <div class="grid min-w-0">
    <PageHeader title="Categories" subtitle="Organize tickets by the type of help requested.">
      <template #actions>
        <Button v-if="rows.length" label="Add category" icon="pi pi-plus" :disabled="saving || loading" @click="open()" />
      </template>
    </PageHeader>
    <ConfirmDialog class="mx-4 max-w-md rounded-md shadow-sm" />
    <div v-if="error" class="flex flex-wrap items-center gap-3">
      <Message severity="error">{{ error }}</Message>
      <Button label="Reload" severity="secondary" outlined :disabled="loading || saving" @click="load" />
    </div>
    <EmptyState v-if="!loading && !error && !rows.length" class="rounded-md border border-border bg-surface px-5"
      icon="pi-tag" title="No categories yet" description="Add a category to start creating tickets.">
      <Button label="Add category" icon="pi pi-plus" @click="open()" />
    </EmptyState>
    <DataTable
      v-else-if="!error || rows.length"
      :value="rows"
      :loading="loading"
      data-key="id"
      size="small"
      class="min-w-0 overflow-hidden rounded-md border border-border bg-surface"
      table-style="min-width: 40rem"
    >
      <template #loading><TableSkeleton /></template>
      <Column header="Category">
        <template #body="{ data }: { data: Category }">
          <CategoryLabel :category="data" class="font-medium"
            :class="data.active ? 'text-text' : 'text-muted-copy'" />
        </template>
      </Column>
      <Column header="Description">
        <template #body="{ data }: { data: Category }">
          <p class="max-w-md py-2 wrap-anywhere"
            :class="data.active ? 'text-text/80' : 'text-muted-copy'">{{ data.description || '—' }}</p>
        </template>
      </Column>
      <Column header="Status">
        <template #body="{ data }: { data: Category }">
          <Tag :value="data.active ? 'Active' : 'Inactive'" severity="secondary" />
        </template>
      </Column>
      <Column header="Actions">
        <template #body="{ data }: { data: Category }">
          <div class="flex gap-2">
            <Button label="Edit" size="small" severity="secondary" outlined :disabled="saving || loading" @click="open(data)" />
            <Button
              :label="data.active ? 'Deactivate' : 'Reactivate'"
              size="small" severity="secondary" outlined :disabled="saving || loading" @click="changeCategory(data, 'toggle')"
            />
            <Button label="Delete" size="small" severity="danger" text :disabled="saving || loading" @click="confirmDelete(data)" />
          </div>
        </template>
      </Column>
    </DataTable>
    <Dialog
      v-model:visible="visible" modal :header="editingId ? 'Edit category' : 'Add category'"
      :draggable="false" :closable="!saving" :close-on-escape="!saving"
      class="mx-4 w-full max-w-md rounded-md shadow-sm" @hide="draft = blank()"
    >
      <form class="grid gap-4 text-sm" @submit.prevent="save">
        <Message v-if="formError && !Object.keys(formError.fieldErrors).length" severity="error">
          {{ formError.message }}
        </Message>
        <div class="grid gap-1.5">
          <label for="category-name" class="font-medium">Name</label>
          <InputText id="category-name" v-model="draft.name" autofocus required maxlength="80" :invalid="!!formError?.fieldErrors.name" />
          <Message v-if="formError?.fieldErrors.name" severity="error" variant="simple">{{ formError.fieldErrors.name }}</Message>
        </div>
        <div class="grid gap-1.5">
          <label for="category-color" class="font-medium">Color</label>
          <div class="flex items-center gap-3">
            <input v-model="draft.color" aria-label="Choose color" type="color" class="size-8 cursor-pointer rounded-md border border-border bg-surface p-0.5" />
            <InputText id="category-color" v-model="draft.color" required maxlength="7" :placeholder="defaultColor" class="min-w-0 flex-1" :invalid="!!formError?.fieldErrors.color" />
          </div>
          <Message v-if="formError?.fieldErrors.color" severity="error" variant="simple">{{ formError.fieldErrors.color }}</Message>
          <p v-else class="text-xs text-muted-copy">Choose a color or enter a six-digit hex code.</p>
        </div>
        <div class="grid gap-1.5">
          <label for="category-description" class="font-medium">Description <span class="font-normal text-muted-copy">(optional)</span></label>
          <Textarea id="category-description" v-model="draft.description" rows="3" maxlength="500" class="resize-y" />
          <Message v-if="formError?.fieldErrors.description" severity="error" variant="simple">{{ formError.fieldErrors.description }}</Message>
        </div>
        <div class="flex justify-end gap-2">
          <Button label="Cancel" severity="secondary" outlined :disabled="saving" @click="visible = false" />
          <Button type="submit" :label="editingId ? 'Save changes' : 'Add category'" :loading="saving" :disabled="saving || !draft.name.trim()" />
        </div>
      </form>
    </Dialog>
  </div>
</template>
