import axios from 'axios'
import type { ProductFilters, ProductImage, ProductResponse } from '../types/catalog'
import type { OrderResponse, OrderStatus, SellerEarningResponse } from '../types/commerce'
import type { PageResponse } from '../types/common'
import type {
  SellerDashboardResponse,
  SellerProductRequest,
  StoreRequest,
  StoreResponse,
} from '../types/seller'
import { api } from './api'
import { productSearchParams } from './productService'

export const sellerService = {
  async getDashboard(): Promise<SellerDashboardResponse> {
    const { data } = await api.get<SellerDashboardResponse>('/seller/me/dashboard')
    return data
  },

  async getEarnings(page: number, size: number): Promise<PageResponse<SellerEarningResponse>> {
    const { data } = await api.get<PageResponse<SellerEarningResponse>>('/seller/me/earnings', {
      params: { page, size },
    })
    return data
  },

  async getStore(): Promise<StoreResponse | null> {
    try {
      const { data } = await api.get<StoreResponse>('/seller/me/store')
      return data
    } catch (error) {
      if (axios.isAxiosError(error) && error.response?.status === 404) return null
      throw error
    }
  },

  async createStore(request: StoreRequest): Promise<StoreResponse> {
    const { data } = await api.post<StoreResponse>('/seller/me/store', request)
    return data
  },

  async updateStore(request: StoreRequest): Promise<StoreResponse> {
    const { data } = await api.put<StoreResponse>('/seller/me/store', request)
    return data
  },

  async getProducts(
    filters: ProductFilters,
    page: number,
    size: number,
  ): Promise<PageResponse<ProductResponse>> {
    const params = productSearchParams(filters, page, size)
    const { data } = await api.get<PageResponse<ProductResponse>>('/seller/me/products', { params })
    return data
  },

  async getProduct(productId: number): Promise<ProductResponse> {
    const { data } = await api.get<ProductResponse>(`/seller/me/products/${productId}`)
    return data
  },

  async createProduct(request: SellerProductRequest): Promise<ProductResponse> {
    const { data } = await api.post<ProductResponse>('/seller/me/products', request)
    return data
  },

  async updateProduct(
    productId: number,
    request: SellerProductRequest,
  ): Promise<ProductResponse> {
    const { data } = await api.put<ProductResponse>(`/seller/me/products/${productId}`, request)
    return data
  },

  async deactivateProduct(productId: number): Promise<void> {
    await api.delete(`/seller/me/products/${productId}`)
  },

  async uploadImage(productId: number, file: File): Promise<ProductImage> {
    const formData = new FormData()
    formData.append('file', file)
    const { data } = await api.post<ProductImage>(
      `/seller/me/products/${productId}/images`,
      formData,
    )
    return data
  },

  async getOrders(page: number, size: number): Promise<PageResponse<OrderResponse>> {
    const { data } = await api.get<PageResponse<OrderResponse>>('/seller/me/orders', {
      params: { page, size, sort: 'createdAt,desc' },
    })
    return data
  },

  async getOrder(orderId: number): Promise<OrderResponse> {
    const { data } = await api.get<OrderResponse>(`/seller/me/orders/${orderId}`)
    return data
  },

  async updateOrderStatus(orderId: number, status: OrderStatus): Promise<OrderResponse> {
    const { data } = await api.patch<OrderResponse>(
      `/seller/me/orders/${orderId}/status`,
      { status },
    )
    return data
  },

  async cancelOrder(orderId: number): Promise<OrderResponse> {
    const { data } = await api.post<OrderResponse>(`/seller/me/orders/${orderId}/cancel`)
    return data
  },
}
