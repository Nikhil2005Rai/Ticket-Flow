<script setup lang="ts">
import { computed, ref } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import Badge from 'primevue/badge'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Select from 'primevue/select'
import Skeleton from 'primevue/skeleton'
import Toast from 'primevue/toast'
import ToggleSwitch from 'primevue/toggleswitch'
import type { ApiError } from '@/api/client'
import { setAvailability } from '@/api/members'
import ThemeToggle from '@/components/ThemeToggle.vue'
import TicketFlowLogo from '@/components/TicketFlowLogo.vue'
import UserMenu from '@/components/UserMenu.vue'
import { useAssignmentWatcher } from '@/composables/useAssignmentWatcher'
import { useWorkspaceStore } from '@/stores/workspace'

const props = defineProps<{ slug: string }>()
const route = useRoute()
const router = useRouter()
const store = useWorkspaceStore()
const workspace = computed(() => store.current)
const base = computed(() => `/w/${props.slug}`)
const saving = ref(false)
const availabilityError = ref('')
const dashboard = { path: 'dashboard', label: 'Dashboard', icon: 'pi-th-large' }
const agentLinks = [dashboard, { path: 'my-tickets', label: 'My tickets', icon: 'pi-ticket' }]
const workLinks = [
  dashboard,
  { path: 'tickets', label: 'Tickets', icon: 'pi-ticket' },
  { path: 'queue', label: 'Queue', icon: 'pi-inbox' },
]
const manageLinks = [
  { path: 'members', label: 'Members', icon: 'pi-users' },
  { path: 'invitations', label: 'Invitations', icon: 'pi-envelope' },
  { path: 'categories', label: 'Categories', icon: 'pi-tag' },
]
const settings = { path: 'settings', label: 'Settings', icon: 'pi-cog' }

const sections = computed(() => {
  const role = workspace.value?.role
  if (!role || role === 'AGENT') {
    return [{ name: 'Work', items: agentLinks }]
  }
  const managment = [...manageLinks]
  if (role === 'OWNER') managment.push(settings)
  return [
    { name: 'Work', items: workLinks },
    { name: 'Manage', items: managment },
  ]
})

const currentPage = computed(() => {
  if (route.name === 'ticket-detail') return 'Ticket #' + route.params.id
  const path = route.path.replace(/\/$/, '')
  for (const section of sections.value) {
    for (const link of section.items) {
      if (path === `${base.value}/${link.path}`) return link.label
    }
  }
})

async function load() {
  await store.load(props.slug)
}

async function toggle(available: boolean) {
  const current = workspace.value
  if (!current || saving.value) return
  saving.value = true
  availabilityError.value = ''
  try {
    await setAvailability(current.id, available)
    if (store.current?.id === current.id) {
      current.available = available
      if (store.membership) store.membership.available = available
    }
  } catch (failure) {
    const problem = failure as ApiError
    if (store.current?.id === current.id) availabilityError.value = problem.fieldErrors.available ?? problem.message
  } finally {
    saving.value = false
  }
}

function switchWorkspace(slug: string) {
  const item = store.items.find((entry) => entry.slug === slug)
  if (!item || item.slug === props.slug) return
  // naye workspace me role alag ho sakta hai, same page tabhi rakho jab access ho
  const links = item.role === 'AGENT' ? agentLinks : [...workLinks, ...manageLinks]
  let page = 'dashboard'
  for (const link of links) {
    if (route.path === `${base.value}/${link.path}`) {
      page = link.path
      break
    }
  }
  void router.push(`/w/${slug}/${page}`)
}

void load()
const { awaitingAcceptance, pollError } = useAssignmentWatcher()
</script>

<template>
  <div class="min-h-screen bg-page text-sm text-text md:flex">
    <Toast v-if="workspace?.role === 'AGENT'" group="assignments" position="top-right"
      :pt="{ message: 'border-border bg-accent-soft dark:bg-surface shadow-none backdrop-filter-none' }">
      <template #message="{ message }">
        <div class="min-w-0 flex-1 text-sm wrap-anywhere text-text">
          <p>{{ message.summary }}</p>
          <RouterLink v-if="message.detail" :to="`${base}/tickets/${message.detail}`"
            class="font-medium text-accent hover:text-accent-hover hover:underline"
          >Open ticket</RouterLink>
        </div>
      </template>
    </Toast>
    <aside class="border-b border-border bg-sidebar text-nav-title [&_a:focus-visible]:outline-indicator md:w-60 md:shrink-0 md:border-r md:border-b-0">
      <RouterLink to="/workspaces" class="flex h-14 items-center gap-2.5 px-6 text-base font-semibold">
        <TicketFlowLogo /> TicketFlow
      </RouterLink>
      <nav aria-label="Workspace" class="flex flex-wrap items-start gap-3 p-3 md:flex-col md:items-stretch">
        <RouterLink to="/workspaces" class="flex items-center gap-3 rounded-md px-3 py-2 text-nav transition-colors hover:bg-nav-hover">
          <i class="pi pi-building" aria-hidden="true"></i> Workspaces
        </RouterLink>
        <template v-if="workspace && !store.loading && !store.error">
          <section v-for="section in sections" :key="section.name" class="flex flex-wrap items-center gap-1 md:grid">
            <h2 class="px-3 py-2 text-xs font-medium tracking-wide text-nav-label uppercase">{{ section.name }}</h2>
            <RouterLink
              v-for="link in section.items"
              :key="link.path"
              :to="`${base}/${link.path}`"
              class="relative flex items-center gap-3 rounded-md px-3 py-2 text-nav transition-colors hover:bg-nav-hover"
              active-class="bg-nav-active! font-medium text-nav-title! before:absolute before:inset-y-2 before:left-0 before:w-0.5 before:bg-indicator"
            >
              <i class="pi" :class="link.icon" aria-hidden="true"></i>{{ link.label }}
              <Badge v-if="link.path === 'my-tickets' && awaitingAcceptance" value="1" size="small"
                class="ml-auto bg-accent text-accent-contrast"
                aria-label="1 ticket awaiting acceptance" />
            </RouterLink>
          </section>
        </template>
      </nav>
    </aside>
    <div class="min-w-0 flex-1">
      <header class="flex min-h-14 flex-wrap items-center gap-3 border-b border-border bg-surface px-6 py-1">
        <span class="mr-auto hidden font-medium lg:block">{{ currentPage }}</span>
        <Select
          aria-label="Switch workspace"
          class="mr-auto min-w-32 max-w-xs flex-1 lg:mr-0 lg:max-w-52"
          :model-value="workspace?.slug"
          :options="store.items"
          option-label="name"
          option-value="slug"
          placeholder="Select workspace"
          :disabled="store.loading"
          @update:model-value="switchWorkspace"
        />
        <label v-if="!store.loading && !store.error && workspace?.role === 'AGENT'" class="flex items-center gap-2 text-muted-copy">
          <ToggleSwitch
            aria-label="Available" :model-value="workspace.available" :disabled="saving"
            @update:model-value="toggle"
          />
          <span class="size-2 rounded-full" :class="workspace.available ? 'bg-available' : 'bg-unavailable'" aria-hidden="true"></span>
          Available
        </label>
        <div class="flex items-center gap-2">
          <ThemeToggle />
          <UserMenu />
        </div>
      </header>
      <main class="mx-auto max-w-7xl p-6">
        <Message v-if="availabilityError" severity="error" class="mb-4">{{ availabilityError }}</Message>
        <Message v-if="pollError" severity="error" class="mb-4">{{ pollError }} Retrying automatically.</Message>
        <Skeleton v-if="store.loading" height="6rem" />
        <div v-else-if="store.error" class="grid justify-items-start gap-3">
          <Message severity="error">{{ store.error }}</Message>
          <Button label="Try again" @click="load" />
        </div>
        <Message v-else-if="!workspace" severity="error">Workspace not found.</Message>
        <RouterView v-else-if="currentPage" :key="route.path" :workspace="workspace" />
        <Message v-else severity="error">You don't have access to this page.</Message>
      </main>
    </div>
  </div>
</template>
