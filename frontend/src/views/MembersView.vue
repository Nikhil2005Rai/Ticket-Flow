<script setup lang="ts">
import { memberStatuses } from '@/statusUi'
import { formatDate, formatDateTime } from '@/dates'
import TableSkeleton from '@/components/TableSkeleton.vue'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import Button from 'primevue/button'
import Column from 'primevue/column'
import ConfirmDialog from 'primevue/confirmdialog'
import DataTable from 'primevue/datatable'
import Message from 'primevue/message'
import Select from 'primevue/select'
import Tag from 'primevue/tag'
import { useConfirm } from 'primevue/useconfirm'
import InviteDialog from '@/components/InviteDialog.vue'
import type { ApiError } from '@/api/client'
import { changeRole, listMembers, setActive, type Member } from '@/api/members'
import { roleLabels, type MemberRole, type Workspace } from '@/api/workspaces'
import { useWorkspaceList } from '@/composables/useWorkspaceList'
import { useWorkspaceStore } from '@/stores/workspace'

const props = defineProps<{ workspace: Workspace }>()
const store = useWorkspaceStore()
const confirm = useConfirm()
const { rows, loading, error, load } = useWorkspaceList(props.workspace.id, listMembers)
const pending = ref(false)
const roles = [{ value: 'ADMIN', label: 'Admin' }, { value: 'AGENT', label: 'Agent' }]

const availabilityDots = {
  Busy: 'bg-busy',
  Available: 'bg-available',
  Unavailable: 'bg-unavailable',
}

function getAvailability(member: Member) {
  if (member.currentTicket) return 'Busy'
  if (member.active && member.available) return 'Available'
  return 'Unavailable'
}

async function update(member: Member, role?: MemberRole) {
  if (pending.value) return
  const id = props.workspace.id
  pending.value = true
  error.value = ''
  try {
    let updated: Member
    if (role) {
      updated = await changeRole(id, member.id, role)
    } else {
      const newStaus = !member.active
      updated = await setActive(id,member.id,newStaus)
    }

    if (store.current?.id === id) {
      rows.value = rows.value.map(row => row.id === member.id ? updated : row)
    }
  } catch (failure) {
    const problem = failure as ApiError
    error.value = problem.fieldErrors.role ?? problem.fieldErrors.active ?? problem.message
  } finally {
    pending.value = false
  }
}

function confirmAccess(member: Member) {
  const action = member.active ? 'Deactivate' : 'Reactivate'
  confirm.require({
    header: `${action} member?`,
    message: `${action} ${member.name} in ${props.workspace.name}?`,
    rejectLabel: 'Cancel',
    rejectProps: { severity: 'secondary', outlined: true },
    acceptLabel: action,
    accept: () => update(member),
  })
}

void load()
</script>

<template>
  <div class="grid min-w-0">
    <PageHeader title="Members" subtitle="Manage workspace roles and see who’s available.">
      <template #actions>
        <InviteDialog :workspace="workspace" />
      </template>
    </PageHeader>
    <ConfirmDialog class="mx-4 max-w-md rounded-md shadow-sm" />
    <div v-if="error" class="grid justify-items-start gap-3">
      <Message severity="error">{{ error }}</Message>
      <Button label="Reload members" :disabled="loading || pending" @click="load" />
    </div>
    <DataTable
      v-if="!error || rows.length"
      :value="rows"
      data-key="id"
      :loading="loading"
      size="small"
      class="min-w-0 overflow-hidden rounded-md border border-border bg-surface"
      table-style="min-width: 40rem"
    >
      <template #loading><TableSkeleton /></template>
      <template #empty>
        <EmptyState v-if="!loading && !error" icon="pi-users" title="No members found" description="Invite someone to join this workspace." />
      </template>
      <Column header="Member">
        <template #body="{ data }: { data: Member }">
          <div class="flex items-center gap-3">
            <UserAvatar :name="data.name" />
            <div class="min-w-28 max-w-xs wrap-anywhere">
              <div class="font-medium text-text">{{ data.name }}</div>
              <div class="text-xs text-muted-copy">{{ data.email }}</div>
            </div>
          </div>
        </template>
      </Column>
      <Column header="Role">
        <template #body="{ data }: { data: Member }">
          <Select
            v-if="workspace.role === 'OWNER' && data.role !== 'OWNER'"
            :aria-label="`Role for ${data.name}`"
            :model-value="data.role"
            :options="roles"
            option-label="label"
            option-value="value"
            :disabled="pending || loading"
            class="w-28"
            @update:model-value="update(data, $event)"
          />
          <span v-else>{{ roleLabels[data.role] }}</span>
        </template>
      </Column>
      <Column header="Status">
        <template #body="{ data }: { data: Member }">
          <Tag v-bind="data.active ? memberStatuses.active : memberStatuses.inactive" />
        </template>
      </Column>
      <Column header="Availability">
        <template #body="{ data }: { data: Member }">
          <span v-if="data.role !== 'AGENT'" class="text-muted-copy">—</span>
          <span v-else class="inline-flex items-center gap-2">
            <span class="size-2 rounded-full" aria-hidden="true" :class="availabilityDots[getAvailability(data)]" />
            {{ getAvailability(data) }}
          </span>
        </template>
      </Column>
      <Column header="Current ticket">
        <template #body="{ data }: { data: Member }">
          <RouterLink
            v-if="data.currentTicket" :to="`/w/${workspace.slug}/tickets/${data.currentTicket.id}`"
            :title="data.currentTicket.title"
            class="block max-w-40 truncate text-accent hover:text-accent-hover hover:underline"
          >
            #{{ data.currentTicket.id }} {{ data.currentTicket.title }}
          </RouterLink>
          <span v-else class="text-muted-copy">—</span>
        </template>
      </Column>
      <Column header="Joined">
        <template #body="{ data }: { data: Member }">
          <time class="whitespace-nowrap" :datetime="data.joinedAt" :title="formatDateTime(data.joinedAt)">{{ formatDate(data.joinedAt) }}</time>
        </template>
      </Column>
      <Column header="Access">
        <template #body="{ data }: { data: Member }">
          <Button
            v-if="data.role === 'AGENT' || (workspace.role === 'OWNER' && data.role === 'ADMIN')"
            :label="data.active ? 'Deactivate' : 'Reactivate'"
            severity="secondary"
            outlined
            size="small"
            :disabled="pending || loading"
            @click="confirmAccess(data)"
          />
        </template>
      </Column>
    </DataTable>
  </div>
</template>
