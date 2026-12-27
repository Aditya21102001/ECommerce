import type { UserResponse } from '../types/auth'
import type { CartResponse, DeliveryAddress, OrderResponse } from '../types/commerce'
import type { PageResponse } from '../types/common'
import { api } from './api'

export interface UserProfile extends UserResponse {
  deliveryAddress: DeliveryAddress | null
}

export const userService = {
  async getProfile(): Promise<UserProfile> {
    const { data } = await api.get<UserProfile>('/users/me')
    return data
  },

  async saveDeliveryAddress(profile: UserProfile, address: DeliveryAddress | null): Promise<UserProfile> {
    const { data } = await api.put<UserProfile>('/users/me', {
      fullName: profile.fullName,
      email: profile.email,
      deliveryAddress: address,
      clearDeliveryAddress: address === null,
    })
    return data
  },
}

export const cartService = {
  async getCart(): Promise<CartResponse> {
    const { data } = await api.get<CartResponse>('/customer/me/cart')
    return data
  },

  async addItem(productId: number, quantity: number): Promise<CartResponse> {
    const { data } = await api.post<CartResponse>('/customer/me/cart/items', { productId, quantity })
    return data
  },

  async updateItem(itemId: number, quantity: number): Promise<CartResponse> {
    const { data } = await api.patch<CartResponse>(`/customer/me/cart/items/${itemId}`, { quantity })
    return data
  },

  async removeItem(itemId: number): Promise<void> {
    await api.delete(`/customer/me/cart/items/${itemId}`)
  },

  async checkout(): Promise<OrderResponse> {
    const { data } = await api.post<OrderResponse>('/customer/me/checkout')
    return data
  },
}

export const orderService = {
  async getOrders(page: number, size: number): Promise<PageResponse<OrderResponse>> {
    const { data } = await api.get<PageResponse<OrderResponse>>('/customer/me/orders', {
      params: { page, size, sort: 'createdAt,desc' },
    })
    return data
  },

  async getOrder(orderId: number): Promise<OrderResponse> {
    const { data } = await api.get<OrderResponse>(`/customer/me/orders/${orderId}`)
    return data
  },

  async cancelOrder(orderId: number): Promise<OrderResponse> {
    const { data } = await api.post<OrderResponse>(`/customer/me/orders/${orderId}/cancel`)
    return data
  },
}
