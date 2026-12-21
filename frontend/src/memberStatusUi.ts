import { tones } from './statusUi'

export const roleTones = { OWNER: tones.teal, ADMIN: tones.violet, AGENT: tones.sky }

export const memberStatuses = {
  active: { value: 'Active', severity: 'success', class: tones.green },
  inactive: { value: 'Inactive', severity: 'secondary', class: tones.slate },
}
