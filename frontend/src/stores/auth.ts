import { ref } from 'vue'
import { defineStore } from 'pinia'
import { authApi, type Credentials, type User } from '@/api/auth'
import type { ApiError } from '@/api/client'

export const useAuthStore = defineStore('auth', () => {
  const user = ref<User | null>(null)
  const ready = ref(false)
  const startupError = ref('')

  async function restoreSession() {
    try {
      user.value = await authApi.me()
    } catch (error) {
      const { code, message } = error as ApiError
      if (code !== 'UNAUTHORIZED') startupError.value = message
    }
    ready.value = !startupError.value
  }

  async function login(credentials: Credentials) {
    user.value = await authApi.login(credentials)
  }

  async function register(details: Credentials & { name: string }) {
    user.value = await authApi.register(details)
  }

  async function logout() {
    await authApi.logout()
    user.value = null
  }

  return { user, ready, startupError, restoreSession, login, register, logout }
})
