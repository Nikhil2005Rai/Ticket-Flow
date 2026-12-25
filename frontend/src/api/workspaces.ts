import { api } from './client'
import type { Membership } from './members'

export type Role = 'OWNER' | 'ADMIN' | 'AGENT'
export type MemberRole = Exclude<Role, 'OWNER'>
export const roleLabels: Record<Role, string> = { OWNER: 'Owner', ADMIN: 'Admin', AGENT: 'Agent' }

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
  | { role: 'AGENT'; stats: Record<string, never>; myCurrentTicket: Membership['currentTicket'] }
)

export async function listWorkspaces() {
  const response = await api.get<WorkspaceListItem[]>('/workspaces')
  return response.data
}

export async function createWorkspace(name: string, description: string) {
  const response = await api.post<Workspace>('/workspaces', { name, description })
  return response.data
}

export async function updateWorkspace(id: number, name: string, description: string) {
  const response = await api.patch<Workspace>(`/workspaces/${id}`, { name, description })
  return response.data
}

export async function deleteWorkspace(id: number) {
  await api.delete(`/workspaces/${id}`)
}
