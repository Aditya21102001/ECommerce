import type {
  AdminCategoryRequest,
  AdminDashboardResponse,
  AdminProductFilters,
  AdminSellerRejectionRequest,
  AdminSellerResponse,
  AdminStoreResponse,
} from '../types/admin'
import type { UserResponse } from '../types/auth'
import type { CategoryResponse, ProductResponse } from '../types/catalog'
import type {
  CommissionResponse,
  OrderResponse,
  SellerEarningResponse,
} from '../types/commerce'
import type { PageResponse, SpringPageResponse } from '../types/common'
import { api } from './api'
import { productSearchParams } from './productService'

function normalizePage<T>(response: SpringPageResponse<T>): PageResponse<T> {
  return {
    content: response.content,
    page: response.number,
    size: response.size,
    totalElements: response.totalElements,
    totalPages: response.totalPages,
    first: response.first,
    last: response.last,
  }
}

async function getSpringPage<T>(
  path: string,
  page: number,
  size: number,
  sort: string,
): Promise<PageResponse<T>> {
  const { data } = await api.get<SpringPageResponse<T>>(path, {
    params: { page, size, sort },
  })
  return normalizePage(data)
}

export const adminService = {
  async getDashboard(): Promise<AdminDashboardResponse> {
    const { data } = await api.get<AdminDashboardResponse>('/admin/dashboard')
    return data
  },

  getUsers(page: number, size: number): Promise<PageResponse<UserResponse>> {
    return getSpringPage('/admin/users', page, size, 'id,asc')
  },

  async setUserActive(userId: number, active: boolean): Promise<UserResponse> {
    const { data } = await api.patch<UserResponse>(
      `/admin/users/${userId}/status`,
      { active },
    )
    return data
  },

  getSellers(page: number, size: number): Promise<PageResponse<AdminSellerResponse>> {
    return getSpringPage('/admin/sellers', page, size, 'id,asc')
  },

  async getStores(): Promise<AdminStoreResponse[]> {
    const stores: AdminStoreResponse[] = []
    let page = 0
    let last = false
    while (!last) {
      const sellers = await this.getSellers(page, 100)
      for (const seller of sellers.content) {
        if (seller.store) {
          stores.push({ ...seller.store, sellerId: seller.id, businessName: seller.businessName })
        }
      }
      last = sellers.last
      page += 1
    }
    return stores
  },

  async approveSeller(sellerId: number): Promise<AdminSellerResponse> {
    const { data } = await api.post<AdminSellerResponse>(`/admin/sellers/${sellerId}/approve`)
    return data
  },

  async rejectSeller(
    sellerId: number,
    request: AdminSellerRejectionRequest,
  ): Promise<AdminSellerResponse> {
    const { data } = await api.post<AdminSellerResponse>(
      `/admin/sellers/${sellerId}/reject`,
      request,
    )
    return data
  },

  getCategories(page: number, size: number): Promise<PageResponse<CategoryResponse>> {
    return getSpringPage('/admin/categories', page, size, 'name,asc')
  },

  async getAllCategories(): Promise<CategoryResponse[]> {
    const pageSize = 100
    const firstPage = await this.getCategories(0, pageSize)
    const categories = [...firstPage.content]
    for (let page = 1; page < firstPage.totalPages; page += 1) {
      const response = await this.getCategories(page, pageSize)
      categories.push(...response.content)
    }
    return categories
  },

  async createCategory(request: AdminCategoryRequest): Promise<CategoryResponse> {
    const { data } = await api.post<CategoryResponse>('/admin/categories', request)
    return data
  },

  async updateCategory(
    categoryId: number,
    request: AdminCategoryRequest,
  ): Promise<CategoryResponse> {
    const { data } = await api.put<CategoryResponse>(`/admin/categories/${categoryId}`, request)
    return data
  },

  async setCategoryActive(categoryId: number, active: boolean): Promise<CategoryResponse> {
    const { data } = await api.patch<CategoryResponse>(
      `/admin/categories/${categoryId}/status`,
      { active },
    )
    return data
  },

  async deleteCategory(categoryId: number): Promise<void> {
    await api.delete(`/admin/categories/${categoryId}`)
  },

  async getProducts(
    filters: AdminProductFilters,
    page: number,
    size: number,
  ): Promise<PageResponse<ProductResponse>> {
    const params = { ...productSearchParams(filters, page, size), sellerId: filters.sellerId }
    const { data } = await api.get<PageResponse<ProductResponse>>('/admin/products', { params })
    return data
  },

  async getProduct(productId: number): Promise<ProductResponse> {
    const { data } = await api.get<ProductResponse>(`/admin/products/${productId}`)
    return data
  },

  async rejectProduct(productId: number): Promise<ProductResponse> {
    const { data } = await api.post<ProductResponse>(`/admin/products/${productId}/reject`)
    return data
  },

  async getOrders(page: number, size: number): Promise<PageResponse<OrderResponse>> {
    const { data } = await api.get<PageResponse<OrderResponse>>('/admin/orders', {
      params: { page, size },
    })
    return data
  },

  async getCommissions(page: number, size: number): Promise<PageResponse<CommissionResponse>> {
    const { data } = await api.get<PageResponse<CommissionResponse>>('/admin/commissions', {
      params: { page, size },
    })
    return data
  },

  async getEarnings(page: number, size: number): Promise<PageResponse<SellerEarningResponse>> {
    const { data } = await api.get<PageResponse<SellerEarningResponse>>('/admin/seller-earnings', {
      params: { page, size, sort: 'createdAt,desc' },
    })
    return data
  },
}
