import { api } from './client'
import type { TicketSummary } from './tickets'
import type { MemberRole, Role } from './workspaces'

export interface Member {
  id: number
  userId: number
  name: string
  email: string
  role: Role
  active: boolean
  available: boolean
  joinedAt: string
  currentTicket: { id: number; title: string } | null
}

export interface Membership extends Pick<Member, 'id' | 'role' | 'available' | 'active'> {
  currentTicket: Pick<TicketSummary, 'id' | 'title' | 'status'> | null
}

export async function listMembers(workspaceId: number, assignable = false) {
  const response = await api.get<Member[]>(`/workspaces/${workspaceId}/members`, { params: { assignable } })
  return response.data
}

export async function myMembership(workspaceId: number, signal: AbortSignal) {
  const response = await api.get<Membership>(`/workspaces/${workspaceId}/members/me`, { signal })
  return response.data
}

export async function setAvailability(workspaceId: number, available: boolean) {
  await api.patch(`/workspaces/${workspaceId}/members/me/availability`, { available })
}

export async function changeRole(workspaceId: number, id: number, role: MemberRole) {
  const response = await api.patch<Member>(`/workspaces/${workspaceId}/members/${id}/role`, { role })
  return response.data
}

export async function setActive(workspaceId: number, id: number, active: boolean) {
  const response = await api.patch<Member>(`/workspaces/${workspaceId}/members/${id}/active`, { active })
  return response.data
}
