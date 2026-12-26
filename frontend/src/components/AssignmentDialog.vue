<script setup lang="ts">
import EmptyState from '@/components/EmptyState.vue'
import { computed, ref } from 'vue'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import Message from 'primevue/message'
import Select from 'primevue/select'
import Skeleton from 'primevue/skeleton'
import Textarea from 'primevue/textarea'
import { apiError } from '@/api/client'
import { listMembers } from '@/api/members'
import { runTicketAction } from '@/api/tickets'
import type { ApiError } from '@/types/common'
import type { Member } from '@/types/member'
import type { AssignmentAction, TicketDetail } from '@/types/ticket'
import { assignmentLabels } from '@/statusUi'
import { useWorkspaceList } from '@/composables/useWorkspaceList'
import { useWorkspaceStore } from '@/stores/workspace'

const props = defineProps<{ workspaceId: number; ticket: TicketDetail; action: AssignmentAction }>()
const emit = defineEmits<{ close: []; saved: [ticket: TicketDetail] }>()
const store = useWorkspaceStore()
const needsAgent = props.action !== 'unassign'
const needsReason = props.action !== 'assign'
const label = assignmentLabels[props.action]
const { rows: members, loading, error: loadError, load: loadAgents } =
  useWorkspaceList(props.workspaceId, id => listMembers(id, true))
const memberId = ref<number>()
const reason = ref('')
const saving = ref(false)
const error = ref<ApiError>()
const fields = computed(() => error.value?.fieldErrors ?? {})
const ready = computed(() => {
  if (needsAgent && !memberId.value) return false
  if (needsReason && !reason.value.trim()) return false
  return true
})

function load() {
  error.value = undefined
  memberId.value = undefined
  void loadAgents()
}

async function save() {
  if (loading.value || saving.value || !ready.value) return
  saving.value = true
  error.value = undefined
  try {
    const input = {
      memberId: memberId.value,
      reason: needsReason ? reason.value.trim() : undefined
    }
    const updatedTickt = await runTicketAction(props.workspaceId, props.ticket.id, props.action, input)
    if (props.workspaceId === store.current?.id) emit('saved', updatedTickt)
  } catch (failure) {
    error.value = apiError(failure)
  } finally {
    saving.value = false
  }
}

if (needsAgent) load()
</script>

<template>
  <Dialog
    visible modal :header="`${label} ticket #${ticket.id}`" :draggable="false"
    :closable="!saving" :close-on-escape="!saving" class="mx-4 w-full max-w-md rounded-md shadow-sm"
    @update:visible="emit('close')"
  >
    <form class="grid min-w-0 gap-4 text-sm" @submit.prevent="save">
      <p v-if="ticket.assignee" class="wrap-anywhere text-muted-copy">
        Currently assigned to <span class="font-medium text-text">{{ ticket.assignee.name }}</span>
      </p>
      <Skeleton v-if="loading" height="4rem" />
      <div v-else-if="loadError || (needsAgent && !members.length)" class="grid justify-items-center gap-3 py-3">
        <Message v-if="loadError" severity="error">{{ loadError }}</Message>
        <EmptyState v-else icon="pi-users" title="No available agents" description="Refresh when an agent is free to take a ticket." />
        <Button type="button" label="Refresh agents" severity="secondary" outlined @click="load" />
      </div>
      <div v-else-if="needsAgent" class="grid min-w-0 gap-1.5">
        <label for="assignment-agent" class="font-medium">{{ action === 'assign' ? 'Agent' : 'New agent' }}</label>
        <Select
          v-model="memberId" input-id="assignment-agent" placeholder="Select an available agent" :options="members"
          option-label="name" option-value="id" :disabled="saving" :invalid="!!fields.memberId" class="min-w-0"
        >
          <template #option="{ option }: { option: Member }">
            <div class="grid gap-0.5">
              <span>{{ option.name }}</span>
              <span class="text-xs text-muted-copy">{{ option.email }}</span>
            </div>
          </template>
        </Select>
        <Message v-if="fields.memberId" severity="error" variant="simple">{{ fields.memberId }}</Message>
        <p v-else class="text-xs text-muted-copy">Only available agents without an active ticket are shown.</p>
      </div>
      <div v-if="needsReason" class="grid min-w-0 gap-1.5">
        <label for="assignment-reason" class="font-medium">Reason</label>
        <Textarea
          id="assignment-reason" v-model="reason" required rows="3" maxlength="2000"
          class="min-w-0 resize-y" :disabled="saving" :invalid="!!fields.reason"
        />
        <Message v-if="fields.reason" severity="error" variant="simple">{{ fields.reason }}</Message>
      </div>
      <div v-if="error" class="grid justify-items-start gap-2">
        <Message severity="error">{{ error.message }}</Message>
        <Button v-if="needsAgent" label="Refresh agents" type="button" severity="secondary" text @click="load" />
      </div>
      <div class="flex justify-end gap-2">
        <Button type="button" label="Cancel" severity="secondary" outlined :disabled="saving" @click="emit('close')" />
        <Button type="submit" :label="label" :disabled="!ready || saving || loading" :loading="saving" />
      </div>
    </form>
  </Dialog>
</template>
