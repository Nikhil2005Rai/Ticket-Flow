import type { Priority, Status } from '@/api/tickets'

export const tones = {
  slate: 'bg-slate-100 text-slate-800 dark:bg-slate-500/15 dark:text-slate-300',
  sky: 'bg-sky-100 text-sky-800 dark:bg-sky-500/15 dark:text-sky-300',
  amber: 'bg-amber-100 text-amber-800 dark:bg-amber-500/15 dark:text-amber-300',
  red: 'bg-red-100 text-red-800 dark:bg-red-500/15 dark:text-red-300',
  green: 'bg-green-100 text-green-800 dark:bg-green-500/15 dark:text-green-300',
  violet: 'bg-violet-100 text-violet-800 dark:bg-violet-500/15 dark:text-violet-300',
  cyan: 'bg-cyan-100 text-cyan-800 dark:bg-cyan-500/15 dark:text-cyan-300',
  orange: 'bg-orange-100 text-orange-800 dark:bg-orange-500/15 dark:text-orange-300',
  teal: 'bg-teal-100 text-teal-800 dark:bg-teal-500/15 dark:text-teal-300',
  rose: 'bg-rose-100 text-rose-800 dark:bg-rose-500/15 dark:text-rose-300',
  lime: 'bg-lime-100 text-lime-800 dark:bg-lime-500/15 dark:text-lime-300',
  closed: 'bg-slate-100 text-slate-950 dark:bg-slate-500/15 dark:text-slate-100 ring-1 ring-inset ring-slate-500/30',
}

type TagStyle = { value: string; severity: string; class: string }

export const statuses: Record<Status, TagStyle> = {
  OPEN: { value: 'Open', severity: 'secondary', class: tones.slate },
  ASSIGNED: { value: 'Assigned', severity: 'info', class: tones.sky },
  ACCEPTED: { value: 'Accepted', severity: 'info', class: tones.cyan },
  IN_PROGRESS: { value: 'In progress', severity: 'secondary', class: tones.violet },
  ON_HOLD: { value: 'On hold', severity: 'warn', class: tones.amber },
  RESOLVED: { value: 'Resolved', severity: 'success', class: tones.green },
  CLOSED: { value: 'Closed', severity: 'secondary', class: tones.closed },
}

export const statusBars: Record<Status, string> = {
  OPEN: 'bg-slate-400/70',
  ASSIGNED: 'bg-sky-500/70',
  ACCEPTED: 'bg-cyan-500/70',
  IN_PROGRESS: 'bg-violet-500/70',
  ON_HOLD: 'bg-amber-500/70',
  RESOLVED: 'bg-green-500/70',
  CLOSED: 'bg-slate-600/70',
}

export const priorities: Record<Priority, TagStyle> = {
  LOW: { value: 'Low', severity: 'secondary', class: tones.slate },
  MEDIUM: { value: 'Medium', severity: 'info', class: tones.sky },
  HIGH: { value: 'High', severity: 'warn', class: tones.orange },
  CRITICAL: { value: 'Critical', severity: 'danger', class: tones.red },
}

export const statusOptions = Object.entries(statuses).map(([value, item]) => ({ value, label: item.value }))
export const priorityOptions = Object.entries(priorities).map(([value, item]) => ({ value, label: item.value }))

export const assignmentLabels = { assign: 'Assign', reassign: 'Reassign', unassign: 'Unassign' }

export const roleTones = { OWNER: tones.teal, ADMIN: tones.violet, AGENT: tones.sky }

export const memberStatuses = {
  active: { value: 'Active', severity: 'success', class: tones.green },
  inactive: { value: 'Inactive', severity: 'secondary', class: tones.slate },
}

export const invitationStatuses = {
  PENDING: { value: 'Pending', severity: 'info', class: tones.sky },
  ACCEPTED: { value: 'Accepted', severity: 'success', class: tones.green },
  EXPIRED: { value: 'Expired', severity: 'warn', class: tones.amber },
  REVOKED: { value: 'Revoked', severity: 'secondary', class: tones.slate },
}
