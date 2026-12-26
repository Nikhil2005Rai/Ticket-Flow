<script setup lang="ts">
import Tag from 'primevue/tag'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import { computed, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Skeleton from 'primevue/skeleton'
import Textarea from 'primevue/textarea'
import ThemeToggle from '@/components/ThemeToggle.vue'
import TicketFlowLogo from '@/components/TicketFlowLogo.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import UserMenu from '@/components/UserMenu.vue'
import { createWorkspace, roleLabels } from '@/api/workspaces'
import { apiError } from '@/api/client'
import type { ApiError } from '@/types/common'
import { useRelativeTime } from '@/composables/useRelativeTime'
import { formatDateTime } from '@/dates'
import { roleTones, statuses, tones } from '@/statusUi'
import { useAuthStore } from '@/stores/auth'
import { useWorkspaceStore } from '@/stores/workspace'

const auth = useAuthStore()
const store = useWorkspaceStore()
const router = useRouter()
const relativeTime = useRelativeTime()
const search = ref('')
const visible = ref(false)
const name = ref('')
const description = ref('')
const saving = ref(false)
const error = ref<ApiError | null>(null)

void store.load()

const hour = new Date().getHours()
let period = 'evening'
if (hour < 12) period = 'morning'
else if (hour < 18) period = 'afternoon'

const firstName = computed(() => auth.user?.name.trim().split(/\s+/)[0])
const workspaces = computed(() => {
  // copy sort karo warna upar switcher ka order bhi badal jayega
  const sorted = [...store.items]
  sorted.sort((a,b) => {
    const left = a.lastActivityAt ? Date.parse(a.lastActivityAt) : -Infinity
    const right = b.lastActivityAt ? Date.parse(b.lastActivityAt) : -Infinity
    const diffrence = right - left
    if (diffrence) return diffrence
    return a.name.localeCompare(b.name)
  })
  return sorted
})
const searchable = computed(() => workspaces.value.length > 6)
const filtered = computed(() => {
  const query = search.value.trim().toLowerCase()
  if (!searchable.value || !query) return workspaces.value
  return workspaces.value.filter(item => item.name.toLowerCase().includes(query))
})

function tickets(count: number) {
  return count === 1 ? 'ticket' : 'tickets'
}

const attention = computed(() => {
  const waiting = []
  const overdue = []
  let overdueCount = 0

  for (const workspace of workspaces.value) {
    const { id, name, slug } = workspace
    if (workspace.role === 'AGENT') {
      const ticket = workspace.myCurrentTicket
      if (ticket?.status !== 'ASSIGNED') continue
      waiting.push({
        id, name, link: `/w/${slug}/tickets/${ticket.id}`,
        label: `Ticket #${ticket.id} is waiting for you`, icon: 'pi-inbox', tone: tones.amber,
      })
    } else {
      const count = workspace.stats.overdue
      if (!count) continue
      overdueCount += count
      overdue.push({
        id, name, link: `/w/${slug}/tickets?overdue=true`,
        label: `${count} overdue ${tickets(count)}`, icon: 'pi-clock', tone: tones.red,
      })
    }
  }
  return { items: [...waiting, ...overdue], waitingCount: waiting.length, overdueCount }
})

const summary = computed(() => {
  if (store.loading || store.error) return
  const count = store.items.length
  const workspaceLabel = count === 1 ? 'workspace' : 'workspaces'
  const parts = [`${count} ${workspaceLabel}`]
  const { waitingCount, overdueCount } = attention.value
  if (waitingCount) parts.push(`${waitingCount} ${tickets(waitingCount)} waiting for you`)
  if (overdueCount) parts.push(`${overdueCount} overdue ${tickets(overdueCount)}`)
  return parts.join(', ')
})

function reset() {
  name.value = ''
  description.value = ''
  error.value = null
}

async function create() {
  if (saving.value) return
  saving.value = true
  error.value = null
  try {
    const created = await createWorkspace(name.value.trim(), description.value.trim())
    await router.push(`/w/${created.slug}/dashboard`)
  } catch (failure) {
    error.value = apiError(failure)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="min-h-screen bg-page text-sm text-text">
    <header class="h-14 border-b border-border bg-surface">
      <div class="mx-auto flex h-full max-w-7xl items-center justify-between px-6">
        <div class="flex items-center gap-2 font-semibold">
          <TicketFlowLogo /> TicketFlow
        </div>
        <div class="flex items-center gap-2">
          <ThemeToggle />
          <UserMenu />
        </div>
      </div>
    </header>
    <main class="mx-auto max-w-7xl p-6">
      <PageHeader :title="`Good ${period}, ${firstName}`" :subtitle="summary">
        <Skeleton v-if="store.loading" class="mt-1" width="14rem" height="1.25rem" />
        <template #actions>
          <Button v-if="store.loading || (store.items.length && !store.error)" label="Create workspace"
            icon="pi pi-plus" :disabled="store.loading" @click="visible = true" />
        </template>
      </PageHeader>
      <div v-if="store.loading" role="status" aria-label="Loading workspaces" class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
        <div v-for="n in store.items.length || 3" :key="n" class="min-h-52 rounded-md border border-border bg-surface p-5">
          <div class="flex items-center gap-3">
            <Skeleton size="2.5rem" />
            <Skeleton width="45%" />
            <Skeleton class="ml-auto" width="3.5rem" height="1.5rem" />
          </div>
          <div class="mt-3 grid h-10 gap-2">
            <Skeleton width="90%" />
            <Skeleton width="60%" />
          </div>
          <div class="mt-4 grid gap-4 border-t border-border pt-4">
            <Skeleton width="85%" />
            <Skeleton width="35%" height="0.75rem" />
          </div>
        </div>
      </div>
      <Message v-else-if="store.error" severity="error">
        <div class="flex flex-wrap items-center gap-3">
          {{ store.error }}
          <Button label="Retry" icon="pi pi-refresh" severity="secondary" outlined @click="store.load()" />
        </div>
      </Message>
      <EmptyState v-else-if="!store.items.length" class="min-h-80 content-center rounded-md border border-border bg-surface px-5"
        icon="pi-building" title="Create your first workspace" description="Or open an invitation link you received to join a team.">
        <Button label="Create workspace" icon="pi pi-plus" @click="visible = true" />
      </EmptyState>
      <template v-else>
        <section v-if="attention.items.length" class="mb-7" aria-labelledby="attention-title">
          <h2 id="attention-title" class="mb-3 font-semibold">Needs your attention</h2>
          <ul class="grid gap-2">
            <li v-for="item in attention.items.slice(0, 4)" :key="item.id">
              <RouterLink :to="item.link"
                class="flex items-center gap-3 rounded-md border border-border bg-surface px-4 py-3 transition-colors hover:border-accent"
              >
                <span class="grid size-8 shrink-0 place-items-center rounded-md" :class="item.tone">
                  <i class="pi" :class="item.icon" aria-hidden="true"></i>
                </span>
                <span class="wrap-anywhere">{{ item.label }} in <strong class="font-semibold">{{ item.name }}</strong></span>
                <i class="pi pi-arrow-right ml-auto text-xs text-muted-copy" aria-hidden="true"></i>
              </RouterLink>
            </li>
          </ul>
          <p v-if="attention.items.length > 4" class="mt-2 text-xs text-muted-copy">and {{ attention.items.length - 4 }} more</p>
        </section>

        <section aria-labelledby="workspaces-title">
          <div class="mb-3 flex flex-wrap items-center justify-between gap-3">
            <h2 id="workspaces-title" class="font-semibold">Your workspaces</h2>
            <InputText v-if="searchable" v-model="search" type="search" aria-label="Search workspaces"
              placeholder="Search workspaces" class="w-full sm:w-64" />
          </div>
          <EmptyState v-if="!filtered.length" icon="pi-search" title="No matching workspaces" description="Try a different workspace name.">
            <Button label="Clear search" text @click="search = ''" />
          </EmptyState>
          <ul class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            <li v-for="item in filtered" :key="item.id" class="min-w-0">
              <RouterLink :to="`/w/${item.slug}/dashboard`"
                class="flex h-full min-h-52 flex-col rounded-md border border-border bg-surface p-5 transition-colors hover:border-accent focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent">
                <div class="flex items-center gap-3">
                  <UserAvatar :name="item.name" workspace />
                  <h3 class="line-clamp-2 min-w-0 text-base font-semibold wrap-anywhere" :title="item.name">{{ item.name }}</h3>
                  <Tag severity="secondary" class="ml-auto shrink-0" :class="roleTones[item.role]" :value="roleLabels[item.role]" />
                </div>
                <p class="mt-3 line-clamp-2 min-h-10 wrap-anywhere text-muted-copy">{{ item.description }}</p>
                <div class="mt-auto pt-4">
                  <div class="flex min-h-10 items-center gap-2 border-t border-border pt-3 text-xs">
                    <template v-if="item.role !== 'AGENT'">
                      <div class="flex flex-wrap items-center gap-x-4 gap-y-2 font-medium tabular-nums">
                        <span class="flex items-center gap-1.5"><i class="pi pi-ticket text-muted-copy" aria-hidden="true"></i>{{ item.stats.activeTickets }} active</span>
                        <span class="flex items-center gap-1.5" :class="item.stats.overdue ? 'text-overdue' : 'text-muted-copy'">
                          <i class="pi pi-clock" aria-hidden="true"></i>{{ item.stats.overdue }} overdue
                        </span>
                        <span class="flex items-center gap-1.5">
                          <i class="pi pi-users text-muted-copy" aria-hidden="true"></i>{{ item.stats.memberCount }} {{ item.stats.memberCount === 1 ? 'member' : 'members' }}
                        </span>
                      </div>
                    </template>
                    <template v-else-if="item.myCurrentTicket">
                      <span class="truncate font-medium" :title="item.myCurrentTicket.title">Working on #{{ item.myCurrentTicket.id }} {{ item.myCurrentTicket.title }}</span>
                      <Tag class="ml-auto shrink-0" v-bind="statuses[item.myCurrentTicket.status]" />
                    </template>
                    <template v-else>
                      <span>No active ticket</span>
                      <span class="ml-auto flex items-center gap-1.5">
                        <span class="size-2 rounded-full" :class="item.available ? 'bg-available' : 'bg-unavailable'"></span>
                        {{ item.available ? 'Available' : 'Unavailable' }}
                      </span>
                    </template>
                  </div>
                  <p class="mt-3 text-xs text-muted-copy">
                    <time v-if="item.lastActivityAt" :datetime="item.lastActivityAt" :title="formatDateTime(item.lastActivityAt)">
                      Last active {{ relativeTime(item.lastActivityAt).toLowerCase() }}
                    </time>
                    <template v-else>No activity yet</template>
                  </p>
                </div>
              </RouterLink>
            </li>
            <li>
              <button type="button" class="flex h-full min-h-52 w-full flex-col items-center justify-center gap-1 rounded-md border border-dashed border-muted/60 p-5 transition-colors hover:border-accent"
                @click="visible = true">
                <span class="mb-2 grid size-10 place-items-center rounded-md bg-accent-soft text-accent"><i class="pi pi-plus" aria-hidden="true"></i></span>
                <span class="font-semibold">Create workspace</span>
                <span class="text-muted-copy">Start a new team space</span>
              </button>
            </li>
          </ul>
        </section>
      </template>
    </main>
    <Dialog
      v-model:visible="visible"
      modal
      header="Create workspace"
      class="mx-4 w-full max-w-md rounded-md shadow-sm"
      :draggable="false"
      :closable="!saving"
      :close-on-escape="!saving"
      @hide="reset"
    >
      <form class="grid gap-4 text-sm" @submit.prevent="create">
        <Message v-if="error" severity="error">{{ error.message }}</Message>
        <div class="grid gap-1.5">
          <label for="workspace-name" class="font-medium">Workspace name</label>
          <InputText id="workspace-name" v-model="name" required autofocus maxlength="100" :invalid="!!error?.fieldErrors.name" />
          <Message v-if="error?.fieldErrors.name" variant="simple" severity="error">
            {{ error.fieldErrors.name }}
          </Message>
          <p v-else class="text-xs text-muted-copy">Choose a name your team will recognize.</p>
        </div>
        <div class="grid gap-1.5">
          <label for="description" class="font-medium">Description <span class="font-normal text-muted-copy">(optional)</span></label>
          <Textarea id="description" v-model="description" rows="3" maxlength="500" class="resize-y" />
          <Message v-if="error?.fieldErrors.description" variant="simple" severity="error">
            {{ error.fieldErrors.description }}
          </Message>
        </div>
        <div class="flex justify-end gap-2">
          <Button label="Cancel" severity="secondary" outlined :disabled="saving" @click="visible = false" />
          <Button label="Create workspace" type="submit" :loading="saving" :disabled="saving || !name.trim()" />
        </div>
      </form>
    </Dialog>
  </div>
</template>
