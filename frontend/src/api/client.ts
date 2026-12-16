import axios from 'axios'

export interface ApiError {
  code: string
  message: string
  fieldErrors: Record<string, string>
  requestId: string
}

export function apiError(error: unknown): ApiError {
  if (axios.isAxiosError<ApiError>(error) && error.response?.data?.code) {
    return error.response.data
  }
  return {
    code: 'NETWORK_ERROR',
    message: 'Could not reach TicketFlow. Check your connection and try again.',
    fieldErrors: {},
    requestId: '',
  }
}

export const api = axios.create({
  baseURL: '/api',
  withCredentials: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
})

export function handleUnauthorized(onUnauthorized: () => void) {
  api.interceptors.response.use(undefined, (error: unknown) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      onUnauthorized()
    }
    return Promise.reject(apiError(error))
  })
}
