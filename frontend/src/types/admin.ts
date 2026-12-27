import type { SellerStatus } from './auth'
import type { ProductFilters } from './catalog'
import type { OrderStatus } from './commerce'
import type { CurrencyAmount } from './common'
import type { StoreResponse } from './seller'

export interface AdminOrderStatusStatistic {
  status: OrderStatus
  orderCount: number
}

export interface AdminDashboardResponse {
  totalUsers: number
  totalSellers: number
  pendingSellerApplications: number
  totalProducts: number
  totalOrders: number
  netSalesByCurrency: CurrencyAmount[]
  platformCommissionByCurrency: CurrencyAmount[]
  orderStatistics: AdminOrderStatusStatistic[]
}

export interface AdminSellerResponse {
  id: number
  userId: number
  fullName: string
  email: string
  businessName: string
  legalBusinessName: string | null
  taxIdentifier: string | null
  status: SellerStatus
  rejectionReason: string | null
  reviewedAt: string | null
  store: StoreResponse | null
}

export interface AdminCategoryRequest {
  name: string
  slug: string
  description: string | null
  parentCategoryId: number | null
}

export interface AdminSellerRejectionRequest {
  reason: string
}

export interface AdminProductFilters extends ProductFilters {
  sellerId: number | null
}

export interface AdminStoreResponse extends StoreResponse {
  sellerId: number
  businessName: string
}
