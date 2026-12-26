import type { Category } from './category'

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

export type CurrentTicket = Pick<TicketSummary, 'id' | 'title' | 'status'> | null

export interface TicketActionInput {
  memberId?: number
  reason?: string
  resolutionSummary?: string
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
