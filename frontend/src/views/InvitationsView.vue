<script setup lang="ts">
import TableSkeleton from '@/components/TableSkeleton.vue'
import { invitationStatuses, roleTones } from '@/statusUi'
import TableTime from '@/components/TableTime.vue'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import { ref } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import ConfirmDialog from 'primevue/confirmdialog'
import DataTable from 'primevue/datatable'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import { useConfirm } from 'primevue/useconfirm'
import InviteDialog from '@/components/InviteDialog.vue'
import { errorMessage } from '@/api/client'
import { listInvitations, revoke } from '@/api/invitations'
import { roleLabels } from '@/api/workspaces'
import type { Invitation } from '@/types/invitation'
import type { Workspace } from '@/types/workspace'
import { useWorkspaceList } from '@/composables/useWorkspaceList'
import { useWorkspaceStore } from '@/stores/workspace'

const props = defineProps<{ workspace: Workspace }>()
const store = useWorkspaceStore()
const confirm = useConfirm()
const { rows, loading, error, load } = useWorkspaceList(props.workspace.id, listInvitations)
const pending = ref(false)

async function removeLink(invitation: Invitation) {
  if (pending.value) return
  const workspaceId = props.workspace.id
  pending.value = true
  error.value = ''
  try {
    await revoke(workspaceId, invitation.id)
    if (store.current?.id === workspaceId) {
      await load()
    }
  } catch (failure) {
    error.value = errorMessage(failure)
  } finally {
    pending.value = false
  }
}

function confirmRevoke(invitation: Invitation) {
  const roleName = roleLabels[invitation.role]
  confirm.require({
    header: 'Revoke invitation?',
    message: `The ${roleName} link for invitation #${invitation.id} will stop working.`,
    rejectLabel: 'Cancel',
    rejectProps: { severity: 'secondary', outlined: true },
    acceptLabel: 'Revoke',
    accept: () => removeLink(invitation),
  })
}

void load()
</script>

<template>
  <div class="grid min-w-0">
    <PageHeader title="Invitations" subtitle="Track shared links and revoke pending invitations.">
      <template #actions>
        <InviteDialog :workspace="workspace" @created="load" />
      </template>
    </PageHeader>
    <ConfirmDialog class="mx-4 max-w-md rounded-md shadow-sm" />
    <div v-if="error" class="grid justify-items-start gap-3">
      <Message severity="error">{{ error }}</Message>
      <Button label="Reload invitations" :disabled="loading || pending" @click="load" />
    </div>
    <DataTable
      v-if="!error || rows.length"
      :value="rows"
      :loading="loading"
      data-key="id"
      size="small"
      class="compact-table min-w-0 overflow-hidden rounded-md border border-border bg-surface"
      table-style="min-width: 42rem"
    >
      <template #loading><TableSkeleton /></template>
      <template #empty>
        <EmptyState v-if="!loading && !error" icon="pi-envelope" title="No invitations yet" description="Create an invitation to share a join link." />
      </template>
      <Column header="Invitation">
        <template #body="{ data }: { data: Invitation }">
          <Tag severity="secondary" :class="roleTones[data.role]" :value="roleLabels[data.role]" />
          <span class="ml-2 text-muted-copy">#{{ data.id }}</span>
        </template>
      </Column>
      <Column header="Status">
        <template #body="{ data }: { data: Invitation }">
          <Tag v-bind="invitationStatuses[data.status]" />
        </template>
      </Column>
      <Column header="Created">
        <template #body="{ data }: { data: Invitation }"><TableTime date-only :value="data.createdAt" /></template>
      </Column>
      <Column header="Expires">
        <template #body="{ data }: { data: Invitation }"><TableTime date-only :value="data.expiresAt" /></template>
      </Column>
      <Column header="Action">
        <template #body="{ data }: { data: Invitation }">
          <Button
            v-if="data.status === 'PENDING'"
            label="Revoke"
            size="small"
            severity="secondary"
            outlined
            :disabled="pending || loading"
            @click="confirmRevoke(data)"
          />
        </template>
      </Column>
    </DataTable>
  </div>
</template>
