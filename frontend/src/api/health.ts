import { api } from './client'
import type { HealthResponse } from '@/types/common'

export async function checkHealth() {
  const { data } = await api.get<HealthResponse>('/health', { timeout: 5000 })
  return data.status === 'ok'
}
