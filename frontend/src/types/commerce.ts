export interface CartItemResponse {
  itemId: number
  productId: number
  productName: string
  sku: string
  sellerId: number
  sellerName: string
  quantity: number
  unitPrice: number
  currency: string
  lineSubtotal: number
  availableQuantity: number
  available: boolean
}

export interface CartCurrencyTotal {
  currency: string
  subtotal: number
  total: number
}

export interface CartResponse {
  cartId: number
  items: CartItemResponse[]
  totals: CartCurrencyTotal[]
  allItemsAvailable: boolean
}

export interface OrderItemResponse {
  id: number
  productId: number
  productName: string
  productSku: string
  unitPrice: number
  quantity: number
  lineTotal: number
}

export interface DeliveryAddress {
  recipientName: string
  phone: string
  addressLine1: string
  addressLine2: string | null
  city: string
  region: string
  postalCode: string
  country: string
}

export type OrderType = 'CHECKOUT' | 'SELLER_SUBORDER'

export type OrderStatus =
  | 'PLACED'
  | 'CONFIRMED'
  | 'PROCESSING'
  | 'SHIPPED'
  | 'DELIVERED'
  | 'CANCELLED'
  | 'PARTIALLY_CANCELLED'

export interface OrderResponse {
  id: number
  type: OrderType
  parentOrderId: number | null
  sellerId: number | null
  sellerName: string | null
  status: OrderStatus
  paymentMethod: 'COD'
  paymentStatus: 'PENDING' | 'PAID' | 'CANCELLED'
  totalAmount: number
  currency: string
  items: OrderItemResponse[]
  sellerOrders: OrderResponse[]
  shippingAddress: DeliveryAddress
  createdAt: string
}

interface OrderItemRecord {
  id: number
  sellerOrderId: number
  orderItemId: number
  sellerId: number
  currency: string
  createdAt: string
}

export interface CommissionResponse extends OrderItemRecord {
  sellerName: string
  ratePercentage: number
  amount: number
  status: 'EARNED'
}

export interface SellerEarningResponse extends OrderItemRecord {
  grossAmount: number
  commissionAmount: number
  netAmount: number
  status: 'AVAILABLE'
}
