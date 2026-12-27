import type {
  CategoryResponse,
  ProductFilters,
  ProductResponse,
} from '../types/catalog'
import type { PageResponse } from '../types/common'
import { api, backendOrigin } from './api'

export function productSearchParams(filters: ProductFilters, page: number, size: number) {
  return {
    page,
    size,
    name: filters.name.trim() || undefined,
    categoryId: filters.categoryId,
    minPrice: filters.minPrice,
    maxPrice: filters.maxPrice,
    sort: filters.sort,
  }
}

export const productService = {
  async getProducts(
    filters: ProductFilters,
    page: number,
    size: number,
  ): Promise<PageResponse<ProductResponse>> {
    const params = productSearchParams(filters, page, size)
    const { data } = await api.get<PageResponse<ProductResponse>>('/products', {
      params,
    })
    return data
  },

  async getProduct(productId: number): Promise<ProductResponse> {
    const { data } = await api.get<ProductResponse>(`/products/${productId}`)
    return data
  },

  async getCategories(): Promise<CategoryResponse[]> {
    const { data } = await api.get<CategoryResponse[]>('/categories')
    return data
  },
}

export function getProductImageUrl(imageUrl?: string): string {
  if (!imageUrl?.trim()) return ''
  try {
    const url = new URL(imageUrl, backendOrigin + '/')
    return ['http:', 'https:'].includes(url.protocol) ? url.href : ''
  } catch {
    return ''
  }
}
