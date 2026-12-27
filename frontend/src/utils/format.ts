import type { DeliveryAddress } from '../types/commerce'

export function formatAmount(price: number, currency: string): string {
  const formattedAmount = new Intl.NumberFormat(undefined, {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(price)

  return `${currency} ${formattedAmount}`
}

export function formatDate(value: string): string {
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString()
}

export function formatOrderDate(value: string): string {
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString()
}

export function formatShippingAddress(address: DeliveryAddress): string {
  return [
    address.addressLine1,
    address.addressLine2,
    `${address.city}, ${address.region} ${address.postalCode}`,
    address.country,
  ]
    .filter(Boolean)
    .join(', ')
}
