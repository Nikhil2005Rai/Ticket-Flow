import { api } from './client'
import type { Credentials, Registration, User } from '@/types/auth'

export const authApi = {
  async me() {
    const response = await api.get<User>('/auth/me')
    return response.data
  },
  async login(credentials: Credentials) {
    const response = await api.post<User>('/auth/login', credentials)
    return response.data
  },
  async register(details: Registration) {
    const response = await api.post<User>('/auth/register', details)
    return response.data
  },
  async logout() {
    await api.post<void>('/auth/logout')
  },
}
