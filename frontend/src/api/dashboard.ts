import { api } from './client'
import type { Dashboard } from '@/types/dashboard'

export async function getDashboard(id: number) {
  const response = await api.get<Dashboard>(`/workspaces/${id}/dashboard`)
  return response.data
}
