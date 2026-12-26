export interface CategoryInput {
  name: string
  color: string
  description: string
}

export interface Category {
  id: number
  name: string
  color: string
  description: string | null
  active: boolean
}

export type CategoryUpdate = Partial<CategoryInput & { active: boolean }>
