<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Skeleton from 'primevue/skeleton'
import Textarea from 'primevue/textarea'
import UserMenu from '@/components/UserMenu.vue'
import { createWorkspace, roleLabels } from '@/api/workspaces'
import type { ApiError } from '@/api/client'
import { useWorkspaceStore } from '@/stores/workspace'

const store = useWorkspaceStore()
const router = useRouter()
const visible = ref(false)
const name = ref('')
const description = ref('')
const saving = ref(false)
const error = ref<ApiError | null>(null)

void store.load()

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
    await router.push(`/w/${created.slug}/members`)
  } catch (failure) {
    error.value = failure as ApiError
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="min-h-screen bg-slate-50 text-sm text-slate-900">
    <header class="h-14 border-b border-slate-200 bg-white">
      <div class="mx-auto flex h-full max-w-5xl items-center justify-between px-6">
        <div class="flex items-center gap-2 font-semibold">
          <i class="pi pi-ticket text-slate-500" aria-hidden="true"></i> TicketFlow
        </div>
        <UserMenu />
      </div>
    </header>
    <main class="mx-auto max-w-5xl p-6">
      <div class="mb-5 flex flex-wrap items-center justify-between gap-3">
        <h1 class="text-xl font-semibold">Workspaces</h1>
        <Button v-if="store.items.length" label="Create workspace" icon="pi pi-plus" @click="visible = true" />
      </div>
      <Skeleton v-if="store.loading" height="6rem" />
      <div v-else-if="store.error" class="grid justify-items-start gap-3">
        <Message severity="error">{{ store.error }}</Message>
        <Button label="Try again" @click="store.load()" />
      </div>
      <div
        v-else-if="!store.items.length"
        class="grid justify-items-center gap-4 rounded-lg border border-slate-200 bg-white px-6 py-12"
      >
        <i class="pi pi-building text-slate-500" aria-hidden="true"></i>
        <p class="text-slate-600">You haven’t joined a workspace yet.</p>
        <Button label="Create workspace" icon="pi pi-plus" @click="visible = true" />
      </div>
      <ul v-else class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        <li v-for="item in store.items" :key="item.id" class="min-w-0">
          <RouterLink
            :to="`/w/${item.slug}${item.role === 'AGENT' ? '' : '/members'}`"
            class="block h-full rounded-lg border border-slate-200 bg-white p-5 hover:border-blue-600 focus-visible:outline-blue-600"
          >
            <div class="mb-2 flex items-center justify-between text-slate-500">
              <span class="text-xs tracking-wide uppercase">{{ roleLabels[item.role] }}</span>
              <i class="pi pi-arrow-right" aria-hidden="true"></i>
            </div>
            <h2 class="font-semibold wrap-anywhere">{{ item.name }}</h2>
            <p v-if="item.description" class="mt-1 line-clamp-2 wrap-anywhere text-slate-600">{{ item.description }}</p>
          </RouterLink>
        </li>
      </ul>
    </main>
    <Dialog
      v-model:visible="visible"
      modal
      header="Create workspace"
      class="mx-4 w-full max-w-md rounded-lg shadow-sm"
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
        </div>
        <div class="grid gap-1.5">
          <label for="description" class="font-medium">Description <span class="font-normal text-slate-500">(optional)</span></label>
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
