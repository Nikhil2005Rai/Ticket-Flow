import { computed, ref, watch } from 'vue'
import { useToast } from 'primevue/usetoast'
import type { ApiError } from '@/api/client'
import { myMembership, type Membership } from '@/api/members'
import { useWorkspaceStore } from '@/stores/workspace'

type CurrentTicket = Membership['currentTicket']

export function useAssignmentWatcher(){
  const store = useWorkspaceStore()
  const toast= useToast()
  const pollError = ref('')
  const agentWorkspace = computed(() =>
    !store.loading && !store.error && store.current?.role === 'AGENT' ? store.current.id : undefined)
  const awaitingAcceptance = computed(() =>
    agentWorkspace.value !== undefined && store.membership?.currentTicket?.status === 'ASSIGNED')

  watch(awaitingAcceptance, (waiting, _, onCleanup) => {
    if (!waiting) return
    const title= document.title
    document.title = `(1) ${title}`
    onCleanup(() => { document.title = title })
  })

  function notifyChange(previous: CurrentTicket | undefined, ticket: CurrentTicket) {
    // The first poll sets the baseline.
    if(previous === undefined || previous?.id === ticket?.id) return

    toast.removeGroup('assignments')
    const toastOptions = { group: 'assignments', severity: 'info', life: 10000 } as const
    if (ticket) {
      toast.add({
        ...toastOptions,
        summary: `Ticket #${ticket.id} was assigned to you: ${ticket.title}`,
        detail: ticket.id,
      })
    } else if (previous && ['ASSIGNED', 'ACCEPTED', 'IN_PROGRESS', 'ON_HOLD'].includes(previous.status)) {
      toast.add({ ...toastOptions, summary: `Ticket #${previous.id} was taken off you` })
    }
  }

  watch(agentWorkspace, (id, _, onCleanup) => {
    if (id === undefined) return
    let timer: number | undefined
    let request: AbortController | undefined

    const poll = async () => {
      request?.abort()
      if (document.hidden || agentWorkspace.value !== id) return
      request = new AbortController()
      const { signal } = request
      const prevTiket = store.membership?.currentTicket
      try {
        const me =  await myMembership(id, signal)
        if (signal.aborted || agentWorkspace.value !== id || document.hidden) return
        if(!me.active || me.role !== 'AGENT') {
          void store.load(store.current?.slug)
          return
        }
        // beech me agent ne accept kar liya toh purane response se status wapas ASSIGNED ho jayega
        if (store.membership?.currentTicket !== prevTiket) return
        store.membership = me
        pollError.value = ''
        notifyChange(prevTiket, me.currentTicket)
      } catch (failure) {
        if(signal.aborted || agentWorkspace.value !== id) return
        const problem = failure as ApiError
        if (problem.code === 'WORKSPACE_NOT_FOUND') void store.load(store.current?.slug)
        else if (!store.membership) pollError.value = problem.message
      }
    }

    function visibilityChanged() {
      window.clearInterval(timer)
      void poll()
      if (!document.hidden) timer = window.setInterval(poll,15000)
    }

    document.addEventListener('visibilitychange', visibilityChanged)
    visibilityChanged()
    onCleanup(() => {
      window.clearInterval(timer)
      request?.abort()
      document.removeEventListener('visibilitychange', visibilityChanged)
      store.membership = undefined
      pollError.value = ''
    })
  }, { immediate: true })

  return { awaitingAcceptance, pollError }
}
