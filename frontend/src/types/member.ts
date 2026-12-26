import type { CurrentTicket, TicketSummary } from './ticket'
import type { Role } from './workspace'

export interface Member {
  id: number
  userId: number
  name: string
  email: string
  role: Role
  active: boolean
  available: boolean
  joinedAt: string
  currentTicket: Pick<TicketSummary, 'id' | 'title'> | null
}

export interface Membership extends Pick<Member, 'id' | 'role' | 'available' | 'active'> {
  currentTicket: CurrentTicket
}
