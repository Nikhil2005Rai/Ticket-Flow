<script setup lang="ts">
import EmptyState from '@/components/EmptyState.vue'
import { computed, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import Button from 'primevue/button'
import DatePicker from 'primevue/datepicker'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Select from 'primevue/select'
import Skeleton from 'primevue/skeleton'
import Textarea from 'primevue/textarea'
import { listCategories } from '@/api/categories'
import { apiError } from '@/api/client'
import { createTicket, editTicket } from '@/api/tickets'
import type { Category } from '@/types/category'
import type { ApiError } from '@/types/common'
import type { TicketDetail, TicketInput } from '@/types/ticket'
import type { Workspace } from '@/types/workspace'
import { priorityOptions } from '@/statusUi'
import { useWorkspaceList } from '@/composables/useWorkspaceList'
import { useWorkspaceStore } from '@/stores/workspace'

const props = defineProps<{ workspace: Workspace; ticket?: TicketDetail }>()
const emit = defineEmits<{ close: []; saved: [ticket: TicketDetail] }>()
const store = useWorkspaceStore()
const original= props.ticket
const form = reactive({
  title: original?.title ?? '',
  description: original?.description ?? '',
  priority: original?.priority ?? 'MEDIUM',
  categoryId: original?.category.id,
  customerName: original?.customerName ?? '',
  customerEmail: original?.customerEmail ?? '',
  due: original?.dueAt ? new Date(original.dueAt) : null,
})
const { rows, loading, error: loadError, load } = useWorkspaceList(props.workspace.id, id => listCategories(id, true))
const categories = computed(() => {
  // purani category inactive bhi ho toh edit karte waqt naam dikhna chahiye
  const oldCatagoryId = original?.category.id
  return rows.value.filter(category => category.active || category.id === oldCatagoryId)
})
const saving = ref(false)
const error = ref<ApiError | null>(null)
const fields = computed(() => error.value?.fieldErrors ?? {})

function startOfToday() {
  const date= new Date()
  date.setHours(0,0, 0, 0)
  return date
}

const today = ref(startOfToday())
const originalDue = original?.dueAt ?? null
// purani due date nikal gayi ho tab bhi title edit kar sakte hain
const unchangedDue = computed(() => originalDue !== null && form.due?.getTime() === Date.parse(originalDue))
const pastDate = computed(() => form.due && form.due < today.value && !unchangedDue.value)

async function save() {
  if (saving.value || !form.categoryId) return
  today.value = startOfToday()
  if (pastDate.value) return
  saving.value =  true
  error.value = null
  try {
    const input: TicketInput = {
      title: form.title.trim(),
      description: form.description.trim(),
      categoryId: form.categoryId,
      priority: form.priority,
      customerName: form.customerName.trim(),
      customerEmail: form.customerEmail.trim() || null,
      dueAt: unchangedDue.value ? originalDue : form.due?.toISOString() ?? null,
    }

    const result =  original
      ? await editTicket(props.workspace.id, original.id, input)
      : await createTicket(props.workspace.id, input)
    if(store.current?.id === props.workspace.id) emit('saved', result)
  } catch (failure) {
    error.value = apiError(failure)
  } finally {
    saving.value = false
  }
}

void load()
</script>

<template>
  <Dialog
    visible modal :header="original ? `Edit ticket #${original.id}` : 'Create ticket'"
    :draggable="false" :closable="!saving" :close-on-escape="!saving"
    class="mx-4 w-full max-w-xl rounded-md shadow-sm" @update:visible="emit('close')"
  >
    <Skeleton v-if="loading" height="10rem" />
    <div v-else-if="loadError" class="grid justify-items-start gap-3">
      <Message severity="error">{{ loadError }}</Message>
      <Button label="Try again" @click="load" />
    </div>
    <EmptyState v-else-if="!categories.length" icon="pi-tag" title="No active categories"
      description="Add or reactivate a category before creating a ticket.">
      <RouterLink :to="`/w/${workspace.slug}/categories`" class="font-medium text-accent hover:text-accent-hover hover:underline">
        Manage categories
      </RouterLink>
    </EmptyState>
    <form v-else class="grid min-w-0 gap-4 text-sm sm:grid-cols-2" @submit.prevent="save">
      <Message v-if="error" severity="error" class="sm:col-span-2">{{ error.message }}</Message>
      <div class="grid min-w-0 gap-1.5 sm:col-span-2">
        <label for="ticket-title" class="font-medium">Title</label>
        <InputText id="ticket-title" v-model="form.title" class="min-w-0" maxlength="150" required autofocus :invalid="!!fields.title" />
        <Message v-if="fields.title" severity="error" variant="simple">{{ fields.title }}</Message>
      </div>
      <div class="grid min-w-0 gap-1.5 sm:col-span-2">
        <label for="ticket-description" class="font-medium">Description</label>
        <Textarea id="ticket-description" v-model="form.description" class="min-w-0 resize-y" rows="4" maxlength="65535" required :invalid="!!fields.description" />
        <Message v-if="fields.description" severity="error" variant="simple">{{ fields.description }}</Message>
        <p v-else class="text-xs text-muted-copy">Describe the issue and what the customer needs.</p>
      </div>
      <div class="grid min-w-0 content-start gap-1.5">
        <label for="ticket-category" class="font-medium">Category</label>
        <Select
          input-id="ticket-category" v-model="form.categoryId" :options="categories" option-value="id"
          :option-label="(category: Category) => category.active ? category.name : category.name + ' (inactive)'"
          :option-disabled="(category: Category) => !category.active" placeholder="Select category" :invalid="!!fields.categoryId"
          class="min-w-0"
        />
        <Message v-if="fields.categoryId" severity="error" variant="simple">{{ fields.categoryId }}</Message>
      </div>
      <div class="grid min-w-0 content-start gap-1.5">
        <label for="ticket-priority" class="font-medium">Priority</label>
        <Select input-id="ticket-priority" v-model="form.priority" :options="priorityOptions" option-label="label" option-value="value" :invalid="!!fields.priority" />
        <Message v-if="fields.priority" severity="error" variant="simple">{{ fields.priority }}</Message>
      </div>
      <div class="grid min-w-0 content-start gap-1.5">
        <label for="customer-name" class="font-medium">Customer name</label>
        <InputText id="customer-name" v-model="form.customerName" maxlength="100" required :invalid="!!fields.customerName" class="min-w-0" />
        <Message v-if="fields.customerName" severity="error" variant="simple">{{ fields.customerName }}</Message>
      </div>
      <div class="grid min-w-0 content-start gap-1.5">
        <label for="customer-email" class="font-medium">Customer email <span class="font-normal text-muted-copy">(optional)</span></label>
        <InputText id="customer-email" v-model="form.customerEmail" type="email" maxlength="255" :invalid="!!fields.customerEmail" class="min-w-0" />
        <Message v-if="fields.customerEmail" severity="error" variant="simple">{{ fields.customerEmail }}</Message>
      </div>
      <div class="grid min-w-0 gap-1.5 sm:col-span-2">
        <label for="ticket-due" class="font-medium">Due date and time <span class="font-normal text-muted-copy">(optional)</span></label>
        <DatePicker
          input-id="ticket-due" v-model="form.due" show-time hour-format="12" show-clear show-icon
          :min-date="today" @show="today = startOfToday()"
          date-format="dd M yy" :manual-input="false" placeholder="No due date" :invalid="!!pastDate || !!fields.dueAt"
          class="min-w-0" input-class="min-w-0"
        />
        <Message v-if="pastDate" severity="error" variant="simple">Choose today or a future date.</Message>
        <Message v-else-if="fields.dueAt" severity="error" variant="simple">{{ fields.dueAt }}</Message>
        <p v-else class="text-xs text-muted-copy">Enter the deadline in your local time.</p>
      </div>
      <div class="flex justify-end gap-2 sm:col-span-2">
        <Button label="Cancel" severity="secondary" outlined :disabled="saving" @click="emit('close')" />
        <Button
          type="submit" :label="original ? 'Save changes' : 'Create ticket'"
          :disabled="saving || !form.categoryId || !form.title.trim() || !form.description.trim() || !form.customerName.trim()" :loading="saving"
        />
      </div>
    </form>
  </Dialog>
</template>
