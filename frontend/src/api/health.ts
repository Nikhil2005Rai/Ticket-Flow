import { api } from './client'

export async function checkHealth() {
  const { data } = await api.get<{ status: string }>('/health', { timeout: 5000 })
  return data.status === 'ok'
}
