import axios from 'axios'

export interface ApiError {
  code: string
  message: string
  fieldErrors: Record<string, string>
}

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
    return Promise.reject(apiError(error))
  })
}
