import { tones } from './statusUi'

export const invitationStatuses = {
  PENDING: { value: 'Pending', severity: 'info', class: tones.sky },
  ACCEPTED: { value: 'Accepted', severity: 'success', class: tones.green },
  EXPIRED: { value: 'Expired', severity: 'warn', class: tones.amber },
  REVOKED: { value: 'Revoked', severity: 'secondary', class: tones.slate },
}
