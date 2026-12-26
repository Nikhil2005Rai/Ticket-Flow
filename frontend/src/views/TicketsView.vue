<script setup lang="ts">
import EmptyState from '@/components/EmptyState.vue'
import PageHeader from '@/components/PageHeader.vue'
import TableSkeleton from '@/components/TableSkeleton.vue'
import TableTime from '@/components/TableTime.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import Column from 'primevue/column'
import DataTable from 'primevue/datatable'
import DatePicker from 'primevue/datepicker'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import MultiSelect from 'primevue/multiselect'
import Select from 'primevue/select'
import Skeleton from 'primevue/skeleton'
import Tag from 'primevue/tag'
import { listCategories } from '@/api/categories'
import { errorMessage } from '@/api/client'
import { getTicket, listTickets } from '@/api/tickets'
import type { Page } from '@/types/common'
import type { TicketDetail, TicketQuery, TicketSummary } from '@/types/ticket'
import type { Workspace } from '@/types/workspace'
import CategoryLabel from '@/components/CategoryLabel.vue'
import LifecycleActions from '@/components/LifecycleActions.vue'
import TicketDialog from '@/components/TicketDialog.vue'
import { useTicketFilters } from '@/composables/useTicketFilters'
import { useRelativeTime } from '@/composables/useRelativeTime'
import { formatDateTime } from '@/dates'
import { priorities, priorityOptions, statuses, statusOptions } from '@/statusUi'
import { useWorkspaceList } from '@/composables/useWorkspaceList'
import { useWorkspaceStore } from '@/stores/workspace'

const relativeTime = useRelativeTime()
const props = defineProps<{ workspace: Workspace }>()
const store = useWorkspaceStore()
const router= useRouter()
const route = useRoute()
const queue = computed(() => route.name === 'queue')
const mine = computed(() => route.name === 'my-tickets')
const assignment = computed(() => mine.value ? store.membership?.currentTicket : undefined)
// undefined matlab abhi pata nahi, null matlab koi ticket nahi hai
const activeId = computed(() => assignment.value && assignment.value.id)
const current= ref<TicketDetail>()
const heading = computed(() => {
  if(mine.value) return 'My tickets'
  if (queue.value) return 'Queue'
  return 'Tickets'
})
const { filters, change, search, searchFor, reset, sortBy, fromDate, throughDate, setDate } = useTicketFilters()
const hasFilters = computed(() => {
  const filter = filters.value
  if (search.value.trim() || filter.q) return true
  if (!queue.value && filter.status?.length) return true
  if (filter.priority?.length || filter.categoryId?.length) return true
  if (filter.createdFrom || filter.createdTo) return true

  return filter.overdue !== undefined
})
const emptyTitle = computed(() => {
  if (mine.value) return 'No past tickets'
  if(hasFilters.value) return 'No matching tickets'
  return queue.value ? 'The queue is empty' : 'No tickets yet'
})
const detailQuery = computed(() => {
  if (queue.value) return { ...route.query, from: 'queue' }
  return route.query
})
const results = ref<Page<TicketSummary>>()
const subtitle = computed(() => {
  if (mine.value) return 'Your current assignment and ticket history.'
  const count = results.value?.totalElements
  let prefix = ''
  if (count !== undefined) {
    const label = count === 1 ? 'ticket' : 'tickets'
    prefix = `${count} ${label} · `
  }
  if (queue.value) return prefix + 'Unassigned, ordered by priority'
  if (hasFilters.value) return prefix + 'Filtered results'
  return prefix + 'All workspace tickets'
})
const { rows: categories, error: categoryError, load: loadCategories } =
  useWorkspaceList(props.workspace.id, id => listCategories(id, true))
const loading = ref(true)
const error = ref('')
const creating = ref(false)
const base = computed(() => `/w/${props.workspace.slug}/tickets`)
const overdueOptions = [{ label: 'Overdue', value: true }, { label: 'Not overdue', value: false }]
let request = 0

function ticketQuery(): TicketQuery {
  const query =  { ...filters.value }
  if (queue.value) {
    query.view = 'queue'
    query.status = ['OPEN']
  } else if (mine.value) {
    // the current ticket already has its own card
    query.view= 'mine'
    query.status = ['RESOLVED','CLOSED']
  }
  return query
}

async function load() {
  if(mine.value && !store.membership) return
  const requestVerison = ++request
  const id= props.workspace.id
  const ticketId = activeId.value
  if (current.value?.id !== ticketId) current.value = undefined
  loading.value = true
  error.value = ''
  try {
    const [data, active] = await Promise.all([
      listTickets(id,ticketQuery()),
      ticketId ? getTicket(id, ticketId) : undefined,
    ])
    if (store.current?.id !== id || requestVerison !== request) return
    current.value =  active
    // last page ka akela ticket delete hua toh pichle page pe jaana padega
    if (data.page > 0 && data.page >= data.totalPages) {
      change({ page: Math.max(0, data.totalPages - 1) })
      return
    }
    results.value = data
  } catch (failure) {
    if (requestVerison === request) {
      error.value = errorMessage(failure)
      current.value = undefined
      results.value = undefined
    }
  } finally {
    if (requestVerison === request) loading.value = false
  }
}

function retry(){
  if (!mine.value) void loadCategories()
  void load()
}

function worked(ticket: TicketDetail) {
  current.value = activeId.value === ticket.id ? ticket : undefined
  if (!current.value && filters.value.page) change({})
}

function created(ticket: TicketSummary) {
  creating.value = false
  void router.push({ path: `${base.value}/${ticket.id}`, query: route.query })
}

if (!mine.value) void loadCategories()
watch([filters, activeId, () => assignment.value?.status], load, { immediate: true })
</script>

<template>
  <div class="min-w-0">
    <PageHeader :title="heading" :subtitle="subtitle">
      <template v-if="!mine && !queue" #actions>
        <Button label="Create ticket" icon="pi pi-plus" @click="creating = true" />
      </template>
    </PageHeader>
    <template v-if="mine">
      <section v-if="!error" class="mb-6 grid gap-3 rounded-md border border-border bg-surface p-5">
        <h2 class="text-sm font-semibold">Current ticket</h2>
        <template v-if="current">
          <div class="flex flex-wrap items-center gap-2">
            <RouterLink :to="{ path: `${base}/${current.id}`, query: route.query }"
              class="font-semibold wrap-anywhere text-accent hover:text-accent-hover hover:underline"
            >#{{ current.id }} {{ current.title }}</RouterLink>
            <Tag v-bind="statuses[current.status]" />
            <Tag v-bind="priorities[current.priority]" />
          </div>
          <div class="flex flex-wrap items-center gap-x-4 gap-y-1 text-muted-copy">
            <span v-if="current.assignee" class="inline-flex items-center gap-2">
              <UserAvatar :name="current.assignee.name" />{{ current.assignee.name }}
            </span>
            <span class="wrap-anywhere">{{ current.customerName }}</span>
            <CategoryLabel :category="current.category" />
            <span v-if="current.dueAt" :class="{ 'text-overdue': current.overdue }">
              <i v-if="current.overdue" class="pi pi-clock text-xs" aria-label="Overdue"></i>
              Due {{ formatDateTime(current.dueAt) }}
            </span>
          </div>
          <p class="line-clamp-3 wrap-anywhere whitespace-pre-wrap">{{ current.description }}</p>
          <div class="flex flex-wrap items-center justify-between gap-3 border-t border-border pt-3">
            <LifecycleActions :workspace-id="workspace.id" :ticket="current" :disabled="loading" @saved="worked" />
            <RouterLink v-if="current.allowedActions.includes('comment')"
              :to="{ path: `${base}/${current.id}`, query: route.query, hash: '#ticket-comment' }"
              class="inline-flex items-center gap-2 font-medium text-accent hover:text-accent-hover hover:underline"
            ><i class="pi pi-comment text-xs" aria-hidden="true"></i>Comment</RouterLink>
          </div>
        </template>
        <Skeleton v-else-if="loading" height="4rem" />
        <EmptyState v-else icon="pi-inbox" title="No current ticket" description="New assignments will appear here." />
      </section>
      <h2 v-if="!error" class="mb-3 text-sm font-semibold">Ticket history</h2>
    </template>
    <div v-else class="mb-4 grid min-w-0 gap-2 rounded-md border border-border bg-surface p-3 sm:grid-cols-2 xl:grid-cols-4">
      <InputText
        :model-value="search" type="search" placeholder="Search tickets or customers" aria-label="Search tickets or customers"
        maxlength="255" class="min-w-0" @update:model-value="searchFor"
      />
      <MultiSelect
        v-if="!queue"
        aria-label="Status" placeholder="Status" :model-value="filters.status" :options="statusOptions"
        option-label="label" option-value="value" show-clear :max-selected-labels="1" selected-items-label="{0} statuses"
        class="min-w-0" @update:model-value="change({ status: $event || undefined })"
      />
      <MultiSelect
        aria-label="Priority" placeholder="Priority" :model-value="filters.priority" :options="priorityOptions"
        option-label="label" option-value="value" show-clear :max-selected-labels="1" selected-items-label="{0} priorities"
        class="min-w-0" @update:model-value="change({ priority: $event || undefined })"
      />
      <MultiSelect
        aria-label="Category" placeholder="Category" :model-value="filters.categoryId" :options="categories"
        option-label="name" option-value="id" show-clear :max-selected-labels="1" selected-items-label="{0} categories"
        class="min-w-0" @update:model-value="change({ categoryId: $event || undefined })"
      />
      <Select
        aria-label="Overdue" placeholder="Any due date" :model-value="filters.overdue" :options="overdueOptions"
        option-label="label" option-value="value" show-clear class="min-w-0"
        @update:model-value="change({ overdue: $event == null ? undefined : String($event) })"
      />
      <DatePicker
        aria-label="Created from" placeholder="Created from" :model-value="fromDate" :max-date="throughDate ?? undefined"
        date-format="dd M yy" show-icon show-clear :manual-input="false" input-class="min-w-0" class="min-w-0"
        @update:model-value="setDate('createdFrom', $event)"
      />
      <DatePicker
        aria-label="Created through" placeholder="Created through" :model-value="throughDate" :min-date="fromDate ?? undefined"
        date-format="dd M yy" show-icon show-clear :manual-input="false" input-class="min-w-0" class="min-w-0"
        @update:model-value="setDate('createdTo', $event)"
      />
      <Button v-if="hasFilters" label="Clear filters" icon="pi pi-filter-slash" text class="justify-self-start" @click="reset" />
    </div>
    <div v-if="error || categoryError" class="mb-4 flex flex-wrap items-center gap-3">
      <Message severity="error">{{ error || categoryError }}</Message>
      <Button label="Try again" severity="secondary" outlined :disabled="loading" @click="retry" />
    </div>
    <DataTable v-if="!error"
      lazy paginator data-key="id" size="small" :value="results?.items ?? []" :loading="loading"
      :first="filters.page * filters.size" :rows="filters.size" :total-records="results?.totalElements ?? 0"
      :rows-per-page-options="[10, 20, 50, 100]" :sort-field="queue ? undefined : filters.sort" :sort-order="filters.dir === 'asc' ? 1 : -1"
      :always-show-paginator="!!results?.totalElements"
      class="compact-table min-w-0 overflow-hidden rounded-md border border-border bg-surface"
      table-style="min-width: 54rem"
      @page="change({ page: $event.rows === filters.size ? $event.page : 0, size: $event.rows })"
      @sort="sortBy($event.sortField, $event.sortOrder)"
    >
      <template #loading><TableSkeleton /></template>
      <template #empty>
        <EmptyState v-if="!loading && !error" icon="pi-ticket" :title="emptyTitle"
          :description="mine ? 'Resolved and closed tickets will appear here.' : hasFilters ? 'Try clearing a filter or changing your search.'
            : queue ? 'All open tickets have been assigned.' : 'Create a ticket to start tracking a request.'" />
      </template>
      <Column field="title" header="Ticket" :sortable="!queue">
        <template #body="{ data }: { data: TicketSummary }">
          <RouterLink
            :to="{ path: `${base}/${data.id}`, query: detailQuery }"
            class="block min-w-40 max-w-xs font-medium wrap-anywhere text-text hover:underline"
          >
            <span class="text-muted-copy">#{{ data.id }}</span> {{ data.title }}
          </RouterLink>
          <span class="block max-w-xs text-xs wrap-anywhere text-muted-copy">{{ data.customerName }}</span>
        </template>
      </Column>
      <Column field="status" header="Status" :sortable="!queue">
        <template #body="{ data }: { data: TicketSummary }">
          <Tag v-bind="statuses[data.status]" />
        </template>
      </Column>
      <Column field="priority" header="Priority" :sortable="!queue">
        <template #body="{ data }: { data: TicketSummary }">
          <Tag v-bind="priorities[data.priority]" />
        </template>
      </Column>
      <Column header="Category">
        <template #body="{ data }: { data: TicketSummary }"><CategoryLabel :category="data.category" class="min-w-24 max-w-40" /></template>
      </Column>
      <Column field="dueAt" header="Due" :sortable="!queue">
        <template #body="{ data }: { data: TicketSummary }">
          <TableTime v-if="data.dueAt" :value="data.dueAt" :overdue="data.overdue" />
          <span v-else>—</span>
        </template>
      </Column>
      <Column field="updatedAt" header="Updated" :sortable="!queue">
        <template #body="{ data }: { data: TicketSummary }">
          <time class="whitespace-nowrap" :datetime="data.updatedAt" :title="formatDateTime(data.updatedAt)">{{ relativeTime(data.updatedAt) }}</time>
        </template>
      </Column>
    </DataTable>
    <TicketDialog v-if="creating" :workspace="workspace" @close="creating = false" @saved="created" />
  </div>
</template>
