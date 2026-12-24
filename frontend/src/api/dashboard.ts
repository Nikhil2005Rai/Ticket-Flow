import { api } from './client'
import type { Priority, Status } from './tickets'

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

export async function getDashboard(id: number) {
  const response = await api.get<Dashboard>(`/workspaces/${id}/dashboard`)
  return response.data
}
