import type { MemberRole } from './workspace'

export interface Invitation {
  id: number
  role: MemberRole
  status: 'PENDING' | 'REVOKED' | 'ACCEPTED' | 'EXPIRED'
  createdAt: string
  expiresAt: string
}

export interface InvitationPreview {
  role: MemberRole
  workspaceName: string
  status: Invitation['status']
}

export interface CreatedInvitation {
  id: number
  role: MemberRole
  token: string
  expiresAt: string
}

export interface AcceptedInvitation {
  workspaceId: number
  slug: string
}
