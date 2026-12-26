import type { Priority, Status } from './ticket'

interface PersonalDashboard {
  byStatus: Record<Status, number>
  overdue: number
}

interface WorkspaceDashboard extends PersonalDashboard {
  byPriorityOpenAndActive: Record<Priority, number>
  queueSize: number
  agents: { available: number; busy: number; total: number }
}

export type Dashboard = PersonalDashboard | WorkspaceDashboard
