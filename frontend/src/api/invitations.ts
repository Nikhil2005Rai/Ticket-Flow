import { api } from './client'
import type { MemberRole } from './workspaces'

export interface Invitation {
  id: number
  role: MemberRole
  status: 'PENDING' | 'REVOKED' | 'ACCEPTED' | 'EXPIRED'
  createdAt: string
  expiresAt: string
}

export interface Preview {
  role: MemberRole
  workspaceName: string
  status: Invitation['status']
}

interface Created {
  id: number
  role: MemberRole
  token: string
  expiresAt: string
}

export async function listInvitations(workspaceId: number) {
  const response = await api.get<Invitation[]>(`/workspaces/${workspaceId}/invitations`)
  return response.data
}

export async function invite(workspaceId: number, role: MemberRole) {
  const response = await api.post<Created>(`/workspaces/${workspaceId}/invitations`, { role })
  return response.data
}

export async function revoke(workspaceId: number, id: number) {
  await api.post<void>(`/workspaces/${workspaceId}/invitations/${id}/revoke`)
}

export async function previewInvitation(token: string) {
  const response = await api.post<Preview>('/invitations/preview', { token })
  return response.data
}

export async function acceptInvitation(token: string) {
  const response = await api.post<{ workspaceId: number; slug: string }>('/invitations/accept', { token })
  return response.data
}
