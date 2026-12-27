import type { SellerStatus } from '../types/auth'
import type { ProductStatus } from '../types/catalog'
import type { OrderResponse, OrderStatus } from '../types/commerce'

export type BadgeSeverity =
  | 'success'
  | 'info'
  | 'warn'
  | 'danger'
  | 'secondary'

const orderStatusLabels: Record<OrderStatus, string> = {
  PLACED: 'Placed',
  CONFIRMED: 'Confirmed',
  PROCESSING: 'Processing',
  SHIPPED: 'Shipped',
  DELIVERED: 'Delivered',
  CANCELLED: 'Cancelled',
  PARTIALLY_CANCELLED: 'Partially cancelled',
}

const orderStatusSeverities: Record<OrderStatus, BadgeSeverity> = {
  PLACED: 'info',
  CONFIRMED: 'info',
  PROCESSING: 'info',
  SHIPPED: 'info',
  DELIVERED: 'success',
  CANCELLED: 'danger',
  PARTIALLY_CANCELLED: 'warn',
}

const productStatusSeverities: Record<ProductStatus, BadgeSeverity> = {
  ACTIVE: 'success',
  DRAFT: 'info',
  INACTIVE: 'secondary',
  REJECTED: 'danger',
}

const sellerStatusSeverities: Record<SellerStatus, BadgeSeverity> = {
  APPROVED: 'success',
  PENDING: 'warn',
  REJECTED: 'danger',
  SUSPENDED: 'secondary',
}

const cancellableSellerStatuses = new Set<OrderStatus>([
  'PLACED',
  'CONFIRMED',
  'CANCELLED',
])

export function orderStatusLabel(status: OrderStatus): string {
  return orderStatusLabels[status]
}

export function orderStatusSeverity(status: OrderStatus): BadgeSeverity {
  return orderStatusSeverities[status]
}

export function productStatusSeverity(status: ProductStatus): BadgeSeverity {
  return productStatusSeverities[status]
}

export function sellerStatusSeverity(status: SellerStatus): BadgeSeverity {
  return sellerStatusSeverities[status]
}

export function canRequestCancellation(order: OrderResponse): boolean {
  return (
    order.type === 'CHECKOUT' &&
    order.paymentStatus === 'PENDING' &&
    order.sellerOrders.length > 0 &&
    order.sellerOrders.some((sellerOrder) => sellerOrder.status !== 'CANCELLED') &&
    order.sellerOrders.every((sellerOrder) =>
      cancellableSellerStatuses.has(sellerOrder.status),
    )
  )
}
