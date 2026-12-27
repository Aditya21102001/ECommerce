import type { ProductStatus } from './catalog'
import type { CurrencyAmount } from './common'

export interface MonthlySalesStatistic {
  month: string
  currency: string
  totalSales: number
  orderCount: number
}

export interface SellerDashboardResponse {
  totalProducts: number
  totalSalesByCurrency: CurrencyAmount[]
  totalOrders: number
  pendingOrders: number
  availableInventory: number
  totalEarningsByCurrency: CurrencyAmount[]
  availableEarningsByCurrency: CurrencyAmount[]
  monthlySales: MonthlySalesStatistic[]
}

export interface StoreResponse {
  id: number
  storeName: string
  slug: string
  description: string | null
  contactPhone: string | null
  createdAt: string
  updatedAt: string
}

export interface StoreRequest {
  storeName: string
  slug: string
  description: string | null
  contactPhone: string | null
}

export type SellerProductStatus = Exclude<ProductStatus, 'REJECTED'>

export interface SellerProductRequest {
  name: string
  sku: string
  description: string | null
  price: number
  currency: string
  status: SellerProductStatus
  categoryIds: [number]
  quantityOnHand: number
  imageUrl: string | null
}
