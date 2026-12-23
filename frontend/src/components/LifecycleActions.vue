<script setup lang="ts">
import { computed, ref } from 'vue'
import Button from 'primevue/button'
import ConfirmDialog from 'primevue/confirmdialog'
import Message from 'primevue/message'
import Textarea from 'primevue/textarea'
import { useConfirm } from 'primevue/useconfirm'
import type { ApiError } from '@/api/client'
import { runTicketAction, type LifecycleAction, type TicketDetail } from '@/api/tickets'
import { useWorkspaceStore } from '@/stores/workspace'

const props = defineProps<{ ticket: TicketDetail; workspaceId: number; disabled?: boolean }>()
const emit = defineEmits<{ saved: [ticket: TicketDetail]; pending: [value: boolean] }>()
const store= useWorkspaceStore()
const confirm = useConfirm()
const labels: Record<LifecycleAction, string> = {
  accept: 'Accept', decline: 'Decline', start: 'Start', hold: 'Hold',
  resume: 'Resume', resolve: 'Resolve', close: 'Close', reopen: 'Reopen',
}
const actions = computed(() => props.ticket.allowedActions.filter(
  (action): action is LifecycleAction => Object.hasOwn(labels, action),
))
const pending = ref<LifecycleAction>()
const text = ref('')
const field = ref<'reason' | 'resolutionSummary'>()
const error =  ref('')
const missingInput = computed(() => !!field.value && !text.value.trim())

function choose(action: LifecycleAction) {
  if(pending.value || props.disabled) return
  error.value = ''
  text.value = ''
  field.value = undefined
  let message: string

  switch (action) {
    case 'accept':
    case 'start':
    case 'resume':
      void submit(action)
      return
    case 'decline':
      field.value = 'reason'
      message = 'The ticket will return to the queue and leave My tickets.'
      break
    case 'hold':
      field.value = 'reason'
      message = 'The ticket will stay assigned to you while it is on hold.'
      break
    case 'resolve':
      field.value = 'resolutionSummary'
      message = 'Summarize how you resolved this ticket.'
      break
    case 'close':
      message = 'This ticket will become read-only until it is reopened.'
      break
    case 'reopen':
      field.value = 'reason'
      message = 'This clears the current resolution and returns the ticket to the queue without an assignee.'
      break
  }

  confirm.require({
    group: 'lifecycle',
    header: `${labels[action]} ticket #${props.ticket.id}?`,
    message,
    rejectLabel: 'Cancel',
    rejectProps: { severity: 'secondary', outlined: true },
    acceptLabel: labels[action],
    acceptProps: { get disabled() { return missingInput.value } },
    accept: () => void submit(action),
  })
}

function actionInput(){
  if(field.value === 'reason') return { reason: text.value.trim() }
  if (field.value === 'resolutionSummary') return { resolutionSummary: text.value.trim() }
}

async function submit(action: LifecycleAction) {
  if (pending.value || props.disabled || missingInput.value) return
  pending.value = action
  emit('pending', true)
  try {
    const ticket = await runTicketAction(props.workspaceId, props.ticket.id, action, actionInput())
    if(store.current?.id !== props.workspaceId) return
    // resolve ke baad assignee rehta hai par ticket ab current nahi hai
    if (store.membership?.currentTicket?.id === ticket.id) {
      const { id, title, status } = ticket
      store.membership.currentTicket = ticket.assignee && !ticket.resolvedAt ? { id, title, status } : null
    }
    emit('saved', ticket)
  } catch (failure) {
    const problem = failure as ApiError
    error.value = problem.fieldErrors.reason ?? problem.fieldErrors.resolutionSummary ?? problem.message
  } finally {
    pending.value= undefined
    emit('pending', false)
  }
}
</script>

<template>
  <div v-if="actions.length" class="flex flex-wrap items-center gap-2">
    <Button
      v-for="action in actions" :key="action" :label="labels[action]"
      :severity="['decline', 'hold'].includes(action) ? 'secondary' : 'primary'"
      :outlined="['decline', 'hold'].includes(action)"
      :loading="pending === action" :disabled="disabled || !!pending" @click="choose(action)"
    />
    <Message v-if="error" severity="error" class="w-full">{{ error }}</Message>
    <ConfirmDialog group="lifecycle" :draggable="false" class="mx-4 w-full max-w-md rounded-md shadow-sm">
      <template #message="{ message }">
        <div class="grid w-full min-w-0 gap-3 text-sm">
          <p class="text-muted-copy">{{ message.message }}</p>
          <div v-if="field" class="grid min-w-0 gap-1.5">
            <label for="lifecycle-input" class="font-medium">
              {{ field === 'reason' ? 'Reason' : 'Resolution summary' }}
            </label>
            <Textarea
              id="lifecycle-input" v-model="text" rows="4" class="min-w-0 resize-y"
              required autofocus :maxlength="field === 'reason' ? 2000 : 65535"
            />
          </div>
        </div>
      </template>
    </ConfirmDialog>
  </div>
</template>
