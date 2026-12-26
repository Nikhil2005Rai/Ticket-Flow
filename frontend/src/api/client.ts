import axios from 'axios'
import type { ApiError } from '@/types/common'

export function apiError(error: unknown): ApiError {
  if (axios.isAxiosError<ApiError>(error) && error.response?.data?.code) {
    return error.response.data
  }
  return {
    code: 'NETWORK_ERROR',
    message: 'Could not reach TicketFlow. Check your connection and try again.',
    fieldErrors: {},
  }
}

export function errorMessage(error: unknown) {
  const { message, fieldErrors } = apiError(error)
  return Object.values(fieldErrors)[0] ?? message
}

export const api = axios.create({
  baseURL: '/api',
  withCredentials: true,
  withXSRFToken: false,
})

export function handleUnauthorized(onUnauthorized: () => void) {
  api.interceptors.response.use(undefined, (error: unknown) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      onUnauthorized()
    }
    return Promise.reject(error)
  })
}
