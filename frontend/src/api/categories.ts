import { api } from './client'
import type { Category, CategoryInput, CategoryUpdate } from '@/types/category'

export async function listCategories(workspaceId: number, includeInactive = false) {
  const response = await api.get<Category[]>(`/workspaces/${workspaceId}/categories`, {
    params: { includeInactive },
  })
  return response.data
}

export async function createCategory(workspaceId: number, input: CategoryInput) {
  const response = await api.post<Category>(`/workspaces/${workspaceId}/categories`, input)
  return response.data
}

export async function editCategory(workspaceId: number, id: number, input: CategoryUpdate) {
  const response = await api.patch<Category>(`/workspaces/${workspaceId}/categories/${id}`, input)
  return response.data
}

export async function deleteCategory(workspaceId: number, id: number) {
  await api.delete(`/workspaces/${workspaceId}/categories/${id}`)
}
