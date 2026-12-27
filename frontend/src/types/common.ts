import type { RouteLocationRaw } from 'vue-router'

export interface CurrencyAmount {
  currency: string
  amount: number
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export interface SpringPageResponse<T> {
  content: T[]
  number: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export interface NavigationItem {
  label: string
  to: RouteLocationRaw
}

export type WorkspaceRole = 'Admin' | 'Seller' | 'Customer'
