<script setup lang="ts">
import Tag from 'primevue/tag'
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Skeleton from 'primevue/skeleton'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import StatCard from '@/components/StatCard.vue'
import { errorMessage } from '@/api/client'
import { getDashboard } from '@/api/dashboard'
import { listTickets } from '@/api/tickets'
import type { Dashboard } from '@/types/dashboard'
import type { Status, TicketSummary } from '@/types/ticket'
import type { Workspace } from '@/types/workspace'
import { priorities, statusBars, statuses, tones } from '@/statusUi'
import { useWorkspaceStore } from '@/stores/workspace'

const props = defineProps<{ workspace: Workspace }>()
const store = useWorkspaceStore()
const data= ref<Dashboard>()
const loading = ref(true)
const error = ref('')
const base = computed(() => `/w/${props.workspace.slug}`)
const team = computed(() => {
  if (data.value && 'agents' in data.value) return data.value
})
const total = computed(() => {
  if (!data.value) return 0
  let totlTickets= 0
  for(const count of Object.values(data.value.byStatus)) totlTickets += count
  return totlTickets
})
const cards = computed(() => {
  if (!data.value) return []
  const { byStatus, overdue } = data.value
  if (team.value) {
    const { agents, queueSize } = team.value

    return [
      { label: 'Open', value: byStatus.OPEN, icon: 'pi-folder-open', iconTone: tones.teal, caption: `${total.value} tickets in total` },
      { label: 'In progress', value: byStatus.IN_PROGRESS, icon: 'pi-play-circle', iconTone: tones.violet, caption: `${byStatus.ON_HOLD} on hold` },
      { label: 'Overdue', value: overdue, icon: 'pi-clock', iconTone: tones.red, caption: 'Past the due date' },
      { label: 'Queue size', value: queueSize, icon: 'pi-inbox', iconTone: tones.amber, caption: 'Awaiting assignment' },
      { label: 'Agents', value: `${agents.available} / ${agents.busy}`, icon: 'pi-users', iconTone: tones.sky,
        caption: `Available / busy · ${agents.total} total` },
    ]
  }
  return [
    { label: 'Assigned', value: byStatus.ASSIGNED, icon: 'pi-ticket', iconTone: tones.sky },
    { label: 'In progress', value: byStatus.IN_PROGRESS, icon: 'pi-play-circle', iconTone: tones.violet },
    { label: 'On hold', value: byStatus.ON_HOLD, icon: 'pi-pause-circle', iconTone: tones.amber },
    { label: 'Overdue', value: overdue, icon: 'pi-clock', iconTone: tones.red },
  ]
})
const statusOrder = Object.keys(statuses) as Status[]
const priorityOrder = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW'] as const
const attention = ref<TicketSummary[]>([])
const attentionLoading = ref(false)
const attentionError = ref('')

function overdueTickets(id: number){
  if(!data.value?.overdue) return
  return listTickets(id, {
    view: team.value ? 'all' : 'mine', overdue: true,
    sort: 'dueAt', dir: 'asc', page: 0, size: 10,
  })
}

function criticalTickets(id: number) {
  if (!team.value?.queueSize || !team.value.byPriorityOpenAndActive.CRITICAL) return
  return listTickets(id, {
    view: 'queue', priority: ['CRITICAL'],
    sort: 'createdAt', dir: 'asc', page: 0, size: 10,
  })
}

function attentionList(critical: TicketSummary[], overdue: TicketSummary[]) {
  // critical ticket overdue bhi ho sakta hai, list me do baar nahi dikhana
  const critcalIds =  critical.map(item => item.id)
  const otherOverdue = overdue.filter(ticket => !critcalIds.includes(ticket.id))
  return [...critical.slice(0, 3), ...otherOverdue, ...critical.slice(3)].slice(0, 6)
}

async function loadAttention() {
  if (!data.value) return
  const id= props.workspace.id
  attentionLoading.value = true
  attentionError.value = ''
  try {
    const [overdue, critical] = await Promise.all([
      overdueTickets(id), criticalTickets(id)
    ])
    if(store.current?.id !== id) return
    attention.value = attentionList(critical?.items ?? [], overdue?.items ?? [])
  } catch (failure) {
    if (store.current?.id === id) attentionError.value = errorMessage(failure)
  } finally {
    attentionLoading.value = false
  }
}

async function load() {
  const id = props.workspace.id
  loading.value = true
  error.value = ''
  try {
    const result = await getDashboard(id)
    if (store.current?.id !== id) return
    data.value = result

    void loadAttention()
  } catch (failure) {
    if (store.current?.id === id) error.value = errorMessage(failure)
  } finally {
    loading.value = false
  }
}

void load()
</script>

<template>
  <div class="min-w-0">
    <PageHeader title="Dashboard" :subtitle="workspace.role === 'AGENT' ? 'Your ticket activity in ' + workspace.name : 'Ticket activity in ' + workspace.name">
      <template #actions>
        <RouterLink :to="`${base}/${workspace.role === 'AGENT' ? 'my-tickets' : 'tickets'}`"
          class="inline-flex items-center gap-2 font-medium text-accent hover:text-accent-hover hover:underline">
          {{ workspace.role === 'AGENT' ? 'My tickets' : 'View tickets' }}
          <i class="pi pi-arrow-right text-xs" aria-hidden="true"></i>
        </RouterLink>
      </template>
    </PageHeader>
    <Skeleton v-if="loading" height="12rem" aria-label="Loading dashboard" />
    <div v-else-if="error" class="grid justify-items-start gap-3">
      <Message severity="error">{{ error }}</Message>
      <Button label="Try again" severity="secondary" outlined @click="load" />
    </div>
    <template v-else-if="data">
      <div class="mb-5 grid grid-cols-2 gap-4" :class="team ? 'xl:grid-cols-5' : 'lg:grid-cols-4'">
        <StatCard v-for="card in cards" :key="card.label" v-bind="card" />
      </div>
      <div class="grid gap-5 lg:grid-cols-2">
        <section class="rounded-md border border-border bg-surface p-5">
          <h2 class="text-sm font-semibold">{{ team ? 'Tickets by status' : 'My tickets by status' }}</h2>
          <EmptyState v-if="!total" icon="pi-ticket" title="No tickets yet"
            :description="team ? 'Create a ticket to see the status breakdown.' : 'Your assignments will appear here.'" />
          <ul v-else class="mt-5 grid gap-4">
            <li v-for="status in statusOrder" :key="status" class="grid grid-cols-[6rem_1fr_2rem] items-center gap-3">
              <span class="text-muted-copy">{{ statuses[status].value }}</span>
              <div class="h-2 rounded-full bg-subtle">
                <div class="h-full w-(--portion) rounded-full" :class="statusBars[status]"
                  :style="{ '--portion': (data.byStatus[status] / total * 100) + '%' }"></div>
              </div>
              <span class="text-right font-medium tabular-nums">{{ data.byStatus[status] }}</span>
            </li>
          </ul>
          <div v-if="team" class="mt-6 border-t border-border pt-4">
            <h3 class="text-xs font-medium tracking-wide text-muted-copy uppercase">Open and active by priority</h3>
            <ul class="mt-2 flex flex-wrap gap-2">
              <li v-for="priority in priorityOrder" :key="priority">
                <Tag v-bind="priorities[priority]" class="tabular-nums"
                  :value="priorities[priority].value + ' ' + team.byPriorityOpenAndActive[priority]" />
              </li>
            </ul>
          </div>
        </section>
        <section class="min-w-0 rounded-md border border-border bg-surface p-5">
          <h2 class="text-sm font-semibold">Needs attention</h2>
          <p class="mt-1 text-xs text-muted-copy">
            {{ team ? 'Critical unassigned tickets and overdue work' : 'Your overdue tickets' }}
          </p>
          <Skeleton v-if="attentionLoading" class="mt-5" height="6rem" />
          <div v-else-if="attentionError" class="mt-4 grid justify-items-start gap-3">
            <Message severity="error">{{ attentionError }}</Message>
            <Button label="Try again" severity="secondary" outlined @click="loadAttention" />
          </div>
          <EmptyState v-else-if="!attention.length" icon="pi-check-circle" title="Nothing needs attention"
            :description="team ? 'No overdue or critical unassigned tickets.' : 'You have no overdue tickets.'" />
          <ul v-else class="mt-3 divide-y divide-border">
            <li v-for="item in attention" :key="item.id">
              <RouterLink :to="`${base}/tickets/${item.id}`"
                class="-mx-2 flex items-center justify-between gap-3 rounded-md px-2 py-3 group transition-colors hover:bg-subtle">
                <div class="min-w-0">
                  <p class="truncate font-medium group-hover:underline"><span class="text-muted-copy">#{{ item.id }}</span> {{ item.title }}</p>
                  <p class="mt-1 flex flex-wrap gap-2 text-xs">
                    <span v-if="!item.assignee && item.priority === 'CRITICAL'" class="text-muted-copy">Critical · Unassigned</span>
                    <span v-if="item.overdue" class="text-overdue"><i class="pi pi-clock text-xs" aria-hidden="true"></i> Overdue</span>
                  </p>
                </div>
                <i class="pi pi-chevron-right text-xs text-muted-copy" aria-hidden="true"></i>
              </RouterLink>
            </li>
          </ul>
        </section>
      </div>
    </template>
  </div>
</template>
