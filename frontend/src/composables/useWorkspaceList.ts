import { ref, shallowRef } from 'vue'
import type { ApiError } from '@/api/client'
import { useWorkspaceStore } from '@/stores/workspace'

export function useWorkspaceList<T>(workspaceId: number, fetchRows: (id: number) => Promise<T[]>) {
  const store = useWorkspaceStore()
  const rows = shallowRef<T[]>([])
  const loading = ref(false)
  const error = ref('')
  let request = 0

  async function load() {
    const version = ++request
    loading.value = true
    error.value = ''
    try {
      const result = await fetchRows(workspaceId)
      // A retry or workspace switch can finish before this request.
      if (version === request && store.current?.id === workspaceId) rows.value = result
    } catch (failure) {
      if (version === request && store.current?.id === workspaceId) error.value = (failure as ApiError).message
    } finally {
      if (version === request) loading.value = false
    }
  }

  return { rows, loading, error, load }
}
