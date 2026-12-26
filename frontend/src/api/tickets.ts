import { api } from './client'
import type { Category } from './categories'

export type Status = 'OPEN' | 'ASSIGNED' | 'ACCEPTED' | 'IN_PROGRESS' | 'ON_HOLD' | 'RESOLVED' | 'CLOSED'
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
export type SortField = 'createdAt' | 'priority' | 'status' | 'dueAt' | 'updatedAt' | 'title'

export interface TicketQuery {
  view?: 'all' | 'queue' | 'mine'
  q?: string
  status?: Status[]
  priority?: Priority[]
  categoryId?: number[]
  overdue?: boolean
  createdFrom?: string
  createdTo?: string
  sort: SortField
  dir: 'asc' | 'desc'
  page: number
  size: number
}

export interface Page<T> {
  items: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface TicketInput {
  title: string
  description: string
  categoryId: number
  priority: Priority
  customerName: string
  customerEmail: string | null
  dueAt: string | null
}

interface Person {
  memberId: number
  name: string
}

export interface TicketSummary {
  id: number
  title: string
  priority: Priority
  status: Status
  category: Pick<Category, 'id' | 'name' | 'color'>
  customerName: string
  assignee: Person | null
  dueAt: string | null
  overdue: boolean
  createdAt: string
  updatedAt: string
}

export type AssignmentAction = 'assign' | 'unassign' | 'reassign'
export type LifecycleAction = 'accept' | 'decline' | 'start' | 'hold' | 'resume' | 'resolve' | 'close' | 'reopen'
export type TicketAction = 'edit' | 'delete' | 'comment' | AssignmentAction | LifecycleAction

export interface TicketDetail extends TicketSummary {
  description: string
  customerEmail: string | null
  creator: Person
  assignedAt: string | null
  acceptedAt: string | null
  startedAt: string | null
  resolvedAt: string | null
  closedAt: string | null
  resolutionSummary: string | null
  allowedActions: TicketAction[]
}

export interface TicketEvent {
  assigneeName: string | null
  previousAssigneeName: string | null
  id: number
  eventType: 'CREATED' | 'UPDATED' | 'ASSIGNED' | 'UNASSIGNED'
    | 'ACCEPTED' | 'DECLINED' | 'STARTED' | 'HELD' | 'RESUMED' | 'RESOLVED' | 'CLOSED' | 'REOPENED' | 'COMMENT_ADDED'
  payload: {
    changed?: string[]
    assigneeMemberId?: number
    previousAssigneeMemberId?: number
    reason?: string
    summary?: string
    body?: string
  }
  actor: Person | null
  createdAt: string
}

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
  input?: { memberId?: number; reason?: string; resolutionSummary?: string }) {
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
