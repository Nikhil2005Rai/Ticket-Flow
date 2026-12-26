import { api } from './client'
import type { Member, Membership } from '@/types/member'
import type { MemberRole } from '@/types/workspace'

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
