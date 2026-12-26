<script setup lang="ts">
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import { computed, nextTick, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import Button from 'primevue/button'
import ConfirmDialog from 'primevue/confirmdialog'
import Message from 'primevue/message'
import Skeleton from 'primevue/skeleton'
import Tag from 'primevue/tag'
import Textarea from 'primevue/textarea'
import { useConfirm } from 'primevue/useconfirm'
import { errorMessage } from '@/api/client'
import { addComment, deleteTicket, getTicket, listEvents } from '@/api/tickets'
import type { AssignmentAction, TicketDetail, TicketEvent } from '@/types/ticket'
import type { Workspace } from '@/types/workspace'
import AssignmentDialog from '@/components/AssignmentDialog.vue'
import CategoryLabel from '@/components/CategoryLabel.vue'
import LifecycleActions from '@/components/LifecycleActions.vue'
import TicketDialog from '@/components/TicketDialog.vue'
import { useRelativeTime } from '@/composables/useRelativeTime'
import { formatDateTime } from '@/dates'
import { assignmentLabels, priorities, statuses } from '@/statusUi'
import { useWorkspaceStore } from '@/stores/workspace'

const relativeTime = useRelativeTime()
const props = defineProps<{ workspace: Workspace }>()
const route = useRoute()
const router= useRouter()
const confirm = useConfirm()
const store = useWorkspaceStore()
const workspaceId = props.workspace.id
const ticketId =  Number(route.params.id)
const ticket = ref<TicketDetail>()
const events = ref<TicketEvent[]>([])
const loading = ref(true)
const historyLoading = ref(false)
const editing= ref(false)
const assignment = ref<AssignmentAction>()
const actions = computed(() => ticket.value?.allowedActions.filter(
  (action): action is AssignmentAction => Object.hasOwn(assignmentLabels, action),
) ?? [])
const changing = ref(false)
const comment = ref('')
const posting = ref(false)
const commentError = ref('')
const deleting = ref(false)
const deleteError = ref('')
const busy = computed(() => changing.value || posting.value || deleting.value)
const error= ref('')
const historyError = ref('')
const nextPage = ref(0)
const more = ref(false)
const section = computed(() => {
  if(props.workspace.role === 'AGENT') return 'my-tickets'
  return route.query.from === 'queue' ? 'queue' : 'tickets'
})
const back = computed(() => ({
  path: `/w/${props.workspace.slug}/${section.value}`,
  query: { ...route.query, from: undefined },
}))
const backLabels = { 'my-tickets': 'Back to my tickets', queue: 'Back to queue', tickets: 'Back to tickets' }

const activity: Record<TicketEvent['eventType'], { icon: string; text: string }> = {
  CREATED: { icon: 'pi-plus', text: 'created the ticket' },
  UPDATED: { icon: 'pi-pencil', text: 'updated the ticket' },
  ASSIGNED: { icon: 'pi-user-plus', text: 'assigned the ticket to' },
  UNASSIGNED: { icon: 'pi-user-minus', text: 'unassigned the ticket from' },
  ACCEPTED: { icon: 'pi-check', text: 'accepted the ticket' },
  DECLINED: { icon: 'pi-times', text: 'declined the ticket' },
  STARTED: { icon: 'pi-play', text: 'started work' },
  HELD: { icon: 'pi-pause', text: 'put the ticket on hold' },
  RESUMED: { icon: 'pi-play', text: 'resumed work' },
  RESOLVED: { icon: 'pi-check-circle', text: 'resolved the ticket' },
  CLOSED: { icon: 'pi-lock', text: 'closed the ticket' },
  REOPENED: { icon: 'pi-lock-open', text: 'reopened the ticket' },
  COMMENT_ADDED: { icon: 'pi-comment', text: 'commented' },
}

function activityText(event: TicketEvent) {
  const text = activity[event.eventType].text
  const fallback = 'a former member'
  if(event.eventType === 'ASSIGNED') {
    return text + ' ' + (event.assigneeName ?? fallback)
  }
  if (event.eventType === 'UNASSIGNED') {
    const oldAgent = event.previousAssigneeName ?? fallback
    return text + ' ' + oldAgent
  }
  return text
}

const dateLabels = {
  createdAt: 'Created', assignedAt: 'Assigned', acceptedAt: 'Accepted', startedAt: 'Started',
  resolvedAt: 'Resolved', closedAt: 'Closed', updatedAt: 'Updated',
}
const fieldNames: Record<string, string> = {
  title: 'title', description: 'description', priority: 'priority', categoryId: 'category',
  customerName: 'customer name', customerEmail: 'customer email', dueAt: 'due date',
}
let historyRequest = 0

function changedFields(fields: string[]){
  return fields.map(field => fieldNames[field] ?? field).join(', ')
}

function mergeEvents(page: TicketEvent[]) {
  // naya comment pehle hi add kar diya tha, next page pe dobara aa sakta hai
  const unqiueEvents =  new Map<number, TicketEvent>()
  for (const event of [...events.value, ...page]) unqiueEvents.set(event.id, event)
  events.value = [...unqiueEvents.values()].sort((a, b) => Date.parse(a.createdAt) - Date.parse(b.createdAt) || a.id - b.id)
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await getTicket(workspaceId,ticketId)
    if (workspaceId !== store.current?.id) return
    ticket.value= result
    void history(0)
  } catch (failure) {
    error.value = errorMessage(failure)
  } finally {
    loading.value = false
    if (route.hash === '#ticket-comment' && workspaceId === store.current?.id) {
      await nextTick()
      document.getElementById('ticket-comment')?.focus()
    }
  }
}

async function history(page: number) {
  const version = ++historyRequest
  historyLoading.value = true
  historyError.value = ''
  try {
    const result = await listEvents(workspaceId, ticketId, page)
    if(version !== historyRequest || workspaceId !== store.current?.id) return
    mergeEvents(result.items)
    nextPage.value =  page + 1
    more.value = nextPage.value < result.totalPages
  } catch (failure) {
    if (version === historyRequest) historyError.value = errorMessage(failure)
  } finally {
    if (version === historyRequest) historyLoading.value = false
  }
}

async function postComment() {
  if(!comment.value.trim() || busy.value || historyLoading.value) return
  posting.value = true
  commentError.value = ''
  try {
    const event = await addComment(workspaceId,ticketId, comment.value.trim())
    if (workspaceId !== store.current?.id) return
    comment.value = ''

    events.value.push(event)
  } catch (failure) {
    commentError.value = errorMessage(failure)
  } finally {
    posting.value = false
  }
}

function confirmDelete() {
  confirm.require({
    header: `Delete ticket #${ticketId}?`,
    message: 'This permanently removes the ticket, all comments and its activity history. This cannot be undone.',
    defaultFocus: 'reject',
    rejectLabel: 'Cancel',
    rejectProps: { severity: 'secondary', outlined: true },
    acceptLabel: 'Delete ticket',
    acceptProps: { severity: 'danger' },
    accept: async () => {
      const path = route.path
      deleting.value= true
      deleteError.value = ''
      try {
        await deleteTicket(workspaceId, ticketId)
        if (route.path === path) await router.replace(back.value)
      } catch (failure) {
        deleteError.value = errorMessage(failure)
      } finally {
        deleting.value = false
      }
    },
  })
}

function saved(result: TicketDetail) {
  if (props.workspace.role === 'AGENT' && !result.assignee) {
    void router.replace(back.value)
    return
  }
  assignment.value = undefined
  editing.value = false
  ticket.value = result
  events.value = []
  nextPage.value = 0
  more.value = false
  void history(0)
}

void load()
</script>

<template>
  <div class="min-w-0">
    <RouterLink :to="back" class="mb-4 inline-flex items-center gap-2 justify-self-start font-medium text-accent hover:text-accent-hover hover:underline">
      <i class="pi pi-arrow-left text-xs" aria-hidden="true"></i>
      {{ backLabels[section] }}
    </RouterLink>
    <Skeleton v-if="loading" height="12rem" />
    <div v-else-if="error" class="grid justify-items-start gap-3">
      <Message severity="error">{{ error }}</Message>
      <Button severity="secondary" outlined label="Try again" @click="load" />
    </div>
    <template v-else-if="ticket">
      <PageHeader :title="`#${ticket.id} ${ticket.title}`">
        <div class="mt-2 flex gap-2">
          <Tag v-bind="statuses[ticket.status]" />
          <Tag v-bind="priorities[ticket.priority]" />
        </div>
      </PageHeader>
      <div class="grid min-w-0 items-start gap-5 lg:grid-cols-3">
        <div class="grid min-w-0 gap-5 lg:col-span-2">
          <section class="grid gap-4 rounded-md border border-border bg-surface p-5">
            <div>
              <h2 class="mb-2 text-sm font-semibold">Description</h2>
              <p class="wrap-anywhere whitespace-pre-wrap">{{ ticket.description }}</p>
            </div>
            <div class="border-t border-border pt-4">
              <h2 class="mb-2 text-sm font-semibold">Customer</h2>
              <p class="font-medium wrap-anywhere">{{ ticket.customerName }}</p>
              <p v-if="ticket.customerEmail" class="wrap-anywhere text-muted-copy">{{ ticket.customerEmail }}</p>
            </div>
          </section>
          <section v-if="ticket.resolutionSummary" class="rounded-md border border-border bg-surface p-5">
            <h2 class="mb-2 text-sm font-semibold">Resolution summary</h2>
            <p class="wrap-anywhere whitespace-pre-wrap">{{ ticket.resolutionSummary }}</p>
          </section>
          <section class="rounded-md border border-border bg-surface p-5">
            <h2 class="mb-5 text-sm font-semibold">Activity</h2>
            <ol v-if="events.length" class="ml-3 border-l border-border">
              <li v-for="event in events" :key="event.id" class="relative pb-6 pl-6 last:pb-0">
                <span class="absolute top-0.5 -left-3 grid size-6 place-items-center rounded-full bg-subtle text-muted-copy">
                  <i class="pi text-xs" :class="activity[event.eventType].icon" aria-hidden="true"></i>
                </span>
                <div class="flex flex-wrap items-center gap-2">
                  <UserAvatar :name="event.actor?.name ?? 'System'" />
                  <p class="min-w-32 flex-1 wrap-anywhere">
                    <span class="font-medium">{{ event.actor?.name ?? 'System' }}</span>
                    <span class="ml-1 text-muted-copy">{{ activityText(event) }}</span>
                  </p>
                  <time class="text-xs text-muted-copy" :datetime="event.createdAt"
                    :title="formatDateTime(event.createdAt)">{{ relativeTime(event.createdAt) }}</time>
                </div>
                <p v-if="event.payload.reason || event.payload.summary || event.payload.body"
                  class="mt-2 wrap-anywhere whitespace-pre-wrap text-muted-copy"
                  :class="{ 'rounded-md border border-border bg-page p-3': event.payload.body }"
                >{{ event.payload.reason ?? event.payload.summary ?? event.payload.body }}</p>
                <p v-if="event.payload.changed?.length" class="mt-1 text-muted-copy">
                  Changed {{ changedFields(event.payload.changed) }}
                </p>
              </li>
            </ol>
            <Skeleton v-if="historyLoading" height="3rem" />
            <div v-else-if="historyError" class="mt-3 grid justify-items-start gap-2">
              <Message severity="error">{{ historyError }}</Message>
              <Button label="Retry" severity="secondary" outlined :disabled="busy" @click="history(nextPage)" />
            </div>
            <Button v-else-if="more" class="mt-4" label="Load more" severity="secondary" outlined :disabled="busy" @click="history(nextPage)" />
            <EmptyState v-else-if="!events.length" icon="pi-history" title="No activity yet" description="Changes and comments will appear here." />
            <form v-if="ticket.allowedActions.includes('comment')" class="sticky bottom-0 mt-5 grid bg-surface pb-2 gap-2 border-t border-border pt-4" @submit.prevent="postComment">
              <label for="ticket-comment" class="font-medium">Add a comment</label>
              <Textarea
                id="ticket-comment" v-model="comment" rows="3" maxlength="2000" required
                :disabled="busy" :invalid="!!commentError" class="min-w-0 resize-y" placeholder="Write a comment…"
              />
              <Message v-if="commentError" severity="error" variant="simple">{{ commentError }}</Message>
              <div class="flex items-center justify-between gap-2">
                <span class="text-xs text-muted-copy">{{ comment.length }} / 2000</span>
                <Button type="submit" label="Send comment" icon="pi pi-send" :loading="posting"
                  :disabled="busy || historyLoading || !comment.trim()" />
              </div>
            </form>
          </section>
        </div>
        <aside class="grid min-w-0 lg:sticky lg:top-6 gap-4 rounded-md border border-border bg-surface p-5">
          <div class="flex items-center justify-between gap-2">
            <h2 class="text-sm font-semibold">Ticket details</h2>
            <Button v-if="ticket.allowedActions.includes('edit')" label="Edit" icon="pi pi-pencil" text severity="secondary" :disabled="busy" @click="editing = true" />
          </div>
          <div v-if="actions.length" class="flex flex-wrap gap-2">
            <Button
              v-for="action in actions" :key="action" :label="assignmentLabels[action]" :disabled="busy"
              :severity="action === 'unassign' ? 'secondary' : 'primary'" :outlined="action === 'unassign'"
              :icon="action === 'unassign' ? 'pi pi-user-minus' : 'pi pi-user-plus'" @click="assignment = action"
            />
          </div>
          <LifecycleActions :workspace-id="workspaceId" :ticket="ticket" :disabled="posting || deleting"
            @pending="changing = $event" @saved="saved" />
          <dl class="grid grid-cols-[auto_minmax(0,1fr)] items-center border-t border-border pt-4 gap-x-4 gap-y-3 wrap-anywhere [&_dt]:text-muted-copy">
            <dt>Category</dt><dd><CategoryLabel :category="ticket.category" /></dd>
            <dt>Assignee</dt>
            <dd class="flex items-center gap-2">
              <UserAvatar v-if="ticket.assignee" :name="ticket.assignee.name" />
              {{ ticket.assignee?.name ?? 'Unassigned' }}
            </dd>
            <dt>Due</dt>
            <dd :class="{ 'font-medium text-overdue': ticket.overdue }">
              <i v-if="ticket.overdue" class="pi pi-clock text-xs" aria-label="Overdue" title="Overdue"></i>
              {{ ticket.dueAt ? formatDateTime(ticket.dueAt) : 'No due date' }}
            </dd>
            <dt>Created by</dt><dd>{{ ticket.creator.name }}</dd>
            <template v-for="(label, field) in dateLabels" :key="field">
              <template v-if="ticket[field]">
                <dt>{{ label }}</dt><dd>{{ formatDateTime(ticket[field]) }}</dd>
              </template>
            </template>
          </dl>
          <div v-if="ticket.allowedActions.includes('delete')" class="grid justify-items-start gap-2 border-t border-border pt-4">
            <Message v-if="deleteError" severity="error">{{ deleteError }}</Message>
            <Button label="Delete ticket" icon="pi pi-trash" severity="danger" outlined
              :loading="deleting" :disabled="busy" @click="confirmDelete" />
            <ConfirmDialog class="mx-4 max-w-md rounded-md shadow-sm" />
          </div>
        </aside>
      </div>
      <TicketDialog v-if="editing" :workspace="workspace" :ticket="ticket" @close="editing = false" @saved="saved" />
      <AssignmentDialog
        v-if="assignment" :workspace-id="workspaceId" :ticket="ticket" :action="assignment"
        @close="assignment = undefined" @saved="saved"
      />
    </template>
  </div>
</template>
