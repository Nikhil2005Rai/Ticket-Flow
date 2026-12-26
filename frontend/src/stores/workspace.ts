import { computed, ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { listWorkspaces } from '@/api/workspaces'
import { errorMessage } from '@/api/client'
import type { Membership } from '@/types/member'
import type { WorkspaceListItem } from '@/types/workspace'
import { useAuthStore } from './auth'

export const useWorkspaceStore = defineStore('workspace', () => {
  const auth = useAuthStore()
  const items = ref<WorkspaceListItem[]>([])
  const currentSlug = ref('')
  const current = computed(() => items.value.find((item) => item.slug === currentSlug.value))
  const membership = ref<Membership>()
  const loading = ref(false)
  const error = ref('')
  let request = 0

  watch(() => auth.user?.id, () => {
    request++
    items.value = []
    membership.value = undefined
    currentSlug.value = ''
    error.value = ''
    loading.value = false
  })

  async function load(slug = '') {
    // jaldi jaldi workspace switch kiya toh pehli request ka response baad me bhi aa sakta hai
    const id = ++request
    if (slug !== currentSlug.value) membership.value = undefined
    loading.value = true
    error.value = ''
    currentSlug.value = slug
    try {
      const joinedWorkspces = await listWorkspaces()
      if (id === request) items.value = joinedWorkspces
    } catch (failure) {
      if (id === request) error.value = errorMessage(failure)
    } finally {
      if (id === request) loading.value = false
    }
  }

  return { items, current, membership, loading, error, load }
})
