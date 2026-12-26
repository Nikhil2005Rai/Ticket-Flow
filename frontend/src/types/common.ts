export interface ApiError {
  code: string
  message: string
  fieldErrors: Record<string, string>
}

export interface Page<T> {
  items: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface HealthResponse {
  status: string
}

export type Theme = 'light' | 'dark' | 'system'

export interface TagStyle {
  value: string
  severity: string
  class: string
}
