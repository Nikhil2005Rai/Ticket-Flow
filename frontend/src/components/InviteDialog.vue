<script setup lang="ts">
import { computed, ref } from 'vue'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Select from 'primevue/select'
import { invite } from '@/api/invitations'
import type { ApiError } from '@/api/client'
import { roleLabels, type MemberRole, type Workspace } from '@/api/workspaces'
import { useWorkspaceStore } from '@/stores/workspace'

const props = defineProps<{ workspace: Workspace }>()
const emit = defineEmits<{ created: [] }>()
const store = useWorkspaceStore()
const roles = computed(() => props.workspace.role === 'OWNER' ? ['AGENT', 'ADMIN'] : ['AGENT'])
const visible = ref(false)
const role = ref<MemberRole>('AGENT')
const link = ref('')
const pending = ref(false)
const copied = ref(false)
const error = ref('')

function clear() {
  link.value = ''
  copied.value = false
  error.value = ''
  role.value = 'AGENT'
}

async function generate() {
  if (pending.value || link.value) return
  const id = props.workspace.id
  pending.value = true
  error.value = ''
  try {
    const result = await invite(id, role.value)
    if (store.current?.id !== id) return
    link.value = `${window.location.origin}/invite/${result.token}`
    emit('created')
  } catch (failure) {
    const problem = failure as ApiError
    error.value = problem.fieldErrors.role ?? problem.message
  } finally {
    pending.value = false
  }
}

async function copy() {
  pending.value = true
  error.value = ''
  try {
    await navigator.clipboard.writeText(link.value)
    copied.value = true
  } catch {
    error.value = 'Select the link and copy it manually.'
  } finally {
    pending.value = false
  }
}
</script>

<template>
  <Button icon="pi pi-user-plus" label="Invite" @click="visible = true" />
  <Dialog
    v-model:visible="visible"
    modal
    :header="link ? 'Invitation created' : 'Invite a member'"
    :draggable="false"
    :closable="!pending"
    :close-on-escape="!pending"
    class="mx-4 w-full max-w-md rounded-md shadow-sm"
    @hide="clear"
  >
    <div class="grid gap-4 text-sm text-muted-copy">
      <Message v-if="error" severity="error">{{ error }}</Message>
      <template v-if="!link">
        <p class="wrap-anywhere">Create a single-use link to join <strong>{{ workspace.name }}</strong>. It expires in 24 hours.</p>
        <div class="grid gap-1.5">
          <label for="invite-role" class="font-medium text-text">Role</label>
          <Select
            v-model="role"
            input-id="invite-role"
            :options="roles"
            :option-label="(value: MemberRole) => roleLabels[value]"
            :disabled="pending || roles.length === 1"
          />
        </div>
        <div class="flex justify-end gap-2">
          <Button label="Cancel" severity="secondary" outlined :disabled="pending" @click="visible = false" />
          <Button label="Create link" :loading="pending" :disabled="pending" @click="generate" />
        </div>
      </template>
      <template v-else>
        <p>Copy this link now. You won’t be able to view it again after closing this dialog.</p>
        <div class="grid min-w-0 gap-1.5">
          <label for="invite-link" class="font-medium text-text">{{ roleLabels[role] }} invitation link</label>
          <InputText id="invite-link" class="min-w-0" readonly :model-value="link" />
        </div>
        <div class="flex justify-end gap-2">
          <Button label="Done" severity="secondary" outlined :disabled="pending" @click="visible = false" />
          <Button :label="copied ? 'Copied' : 'Copy link'" :icon="copied ? 'pi pi-check' : 'pi pi-copy'" :disabled="pending" @click="copy" />
        </div>
      </template>
    </div>
  </Dialog>
</template>
