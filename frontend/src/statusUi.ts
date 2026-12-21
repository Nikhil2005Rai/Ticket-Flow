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

type TagStyle = { label: string; severity: string; tone: string }

export const statuses: Record<Status, TagStyle & { bar: string }> = {
  OPEN: { label: 'Open', severity: 'secondary', tone: tones.slate, bar: 'bg-slate-400/70' },
  ASSIGNED: { label: 'Assigned', severity: 'info', tone: tones.sky, bar: 'bg-sky-500/70' },
  ACCEPTED: { label: 'Accepted', severity: 'info', tone: tones.cyan, bar: 'bg-cyan-500/70' },
  IN_PROGRESS: { label: 'In progress', severity: 'secondary', tone: tones.violet, bar: 'bg-violet-500/70' },
  ON_HOLD: { label: 'On hold', severity: 'warn', tone: tones.amber, bar: 'bg-amber-500/70' },
  RESOLVED: { label: 'Resolved', severity: 'success', tone: tones.green, bar: 'bg-green-500/70' },
  CLOSED: { label: 'Closed', severity: 'secondary', tone: tones.closed, bar: 'bg-slate-600/70' },
}

export const priorities: Record<Priority, TagStyle> = {
  LOW: { label: 'Low', severity: 'secondary', tone: tones.slate },
  MEDIUM: { label: 'Medium', severity: 'info', tone: tones.sky },
  HIGH: { label: 'High', severity: 'warn', tone: tones.orange },
  CRITICAL: { label: 'Critical', severity: 'danger', tone: tones.red },
}

export const statusOptions = Object.entries(statuses).map(([value, item]) => ({ value, label: item.label }))
export const priorityOptions = Object.entries(priorities).map(([value, item]) => ({ value, label: item.label }))
