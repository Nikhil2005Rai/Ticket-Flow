import type { CurrentTicket } from './ticket'

export type Role = 'OWNER' | 'ADMIN' | 'AGENT'
export type MemberRole = Exclude<Role, 'OWNER'>

export interface Workspace {
  id: number
  name: string
  slug: string
  description: string | null
  role: Role
  available: boolean
}

interface WorkspaceStats {
  memberCount: number
  activeTickets: number
  queueSize: number
  overdue: number
}

export type WorkspaceListItem = Workspace & { lastActivityAt: string | null } & (
  | { role: 'OWNER' | 'ADMIN'; stats: WorkspaceStats; myCurrentTicket: null }
  | { role: 'AGENT'; stats: Record<string, never>; myCurrentTicket: CurrentTicket }
)
