import { api } from './client'
import type { Role, Workspace, WorkspaceListItem } from '@/types/workspace'

export const roleLabels: Record<Role, string> = { OWNER: 'Owner', ADMIN: 'Admin', AGENT: 'Agent' }

export async function listWorkspaces() {
  const response = await api.get<WorkspaceListItem[]>('/workspaces')
  return response.data
}

export async function createWorkspace(name: string, description: string) {
  const response = await api.post<Workspace>('/workspaces', { name, description })
  return response.data
}

export async function updateWorkspace(id: number, name: string, description: string) {
  const response = await api.patch<Workspace>(`/workspaces/${id}`, { name, description })
  return response.data
}

export async function deleteWorkspace(id: number) {
  await api.delete(`/workspaces/${id}`)
}
