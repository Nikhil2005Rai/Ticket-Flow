import { api } from './client'
import type { AcceptedInvitation, CreatedInvitation, Invitation, InvitationPreview } from '@/types/invitation'
import type { MemberRole } from '@/types/workspace'

export async function listInvitations(workspaceId: number) {
  const response = await api.get<Invitation[]>(`/workspaces/${workspaceId}/invitations`)
  return response.data
}

export async function invite(workspaceId: number, role: MemberRole) {
  const response = await api.post<CreatedInvitation>(`/workspaces/${workspaceId}/invitations`, { role })
  return response.data
}

export async function revoke(workspaceId: number, id: number) {
  await api.post<void>(`/workspaces/${workspaceId}/invitations/${id}/revoke`)
}

export async function previewInvitation(token: string) {
  const response = await api.post<InvitationPreview>('/invitations/preview', { token })
  return response.data
}

export async function acceptInvitation(token: string) {
  const response = await api.post<AcceptedInvitation>('/invitations/accept', { token })
  return response.data
}
