import { api } from './client'
import type { Page } from '@/types/common'
import type {
  AssignmentAction, LifecycleAction, TicketActionInput, TicketDetail,
  TicketEvent, TicketInput, TicketQuery, TicketSummary,
} from '@/types/ticket'

export async function listTickets(workspaceId: number, params: TicketQuery) {
  const response = await api.get<Page<TicketSummary>>(`/workspaces/${workspaceId}/tickets`, {
    params,
    // status=OPEN&status=ASSIGNED bhejna hai, status[] nahi
    paramsSerializer: { indexes: null },
  })
  return response.data
}

export async function getTicket(workspaceId: number, id: number) {
  const response = await api.get<TicketDetail>(`/workspaces/${workspaceId}/tickets/${id}`)
  return response.data
}

export async function createTicket(workspaceId: number, input: TicketInput) {
  const response = await api.post<TicketDetail>(`/workspaces/${workspaceId}/tickets`, input)
  return response.data
}

export async function editTicket(workspaceId: number, id: number, input: Partial<TicketInput>) {
  const response = await api.patch<TicketDetail>(`/workspaces/${workspaceId}/tickets/${id}`, input)
  return response.data
}

export async function deleteTicket(workspaceId: number, id: number) {
  await api.delete(`/workspaces/${workspaceId}/tickets/${id}`)
}

export async function runTicketAction(workspaceId: number, id: number, action: AssignmentAction | LifecycleAction,
  input?: TicketActionInput) {
  const response = await api.post<TicketDetail>(`/workspaces/${workspaceId}/tickets/${id}/actions/${action}`, input)
  return response.data
}

export async function addComment(workspaceId: number, id: number, body: string) {
  const response = await api.post<TicketEvent>(`/workspaces/${workspaceId}/tickets/${id}/comments`, { body })
  return response.data
}

export async function listEvents(workspaceId: number, id: number, page: number) {
  const response = await api.get<Page<TicketEvent>>(`/workspaces/${workspaceId}/tickets/${id}/events`, {
    params: { page, size: 20 },
  })
  return response.data
}
