import { api } from './client'

export interface User {
  id: number
  name: string
  email: string
}

export interface Credentials {
  email: string
  password: string
}

export const authApi = {
  async csrf() {
    await api.get<void>('/auth/csrf')
  },
  async me() {
    const response = await api.get<User>('/auth/me')
    return response.data
  },
  async login(credentials: Credentials) {
    const response = await api.post<User>('/auth/login', credentials)
    return response.data
  },
  async register(details: Credentials & { name: string }) {
    const response = await api.post<User>('/auth/register', details)
    return response.data
  },
  async logout() {
    await api.post<void>('/auth/logout')
  },
}
