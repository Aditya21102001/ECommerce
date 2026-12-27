import type { RouteLocationRaw } from 'vue-router'
import type { UserResponse } from '../types/auth'

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

export function homeRouteForUser(user: UserResponse): RouteLocationRaw {
  switch (user.role) {
    case 'ADMIN':
      return { name: 'admin-home' }
    case 'SELLER':
      return user.sellerStatus === 'APPROVED'
        ? { name: 'seller-home' }
        : { name: 'seller-pending' }
    case 'CUSTOMER':
      return { name: 'customer-home' }
  }
}

export function safeInternalRedirect(value: unknown): string | null {
  if (
    typeof value !== 'string' ||
    !value.startsWith('/') ||
    value.startsWith('//') ||
    value.startsWith('/\\')
  ) {
    return null
  }
  return value
}

export function validateFullName(value: string): string {
  if (!value.trim()) return 'Enter your full name.'
  if (value.length < 2 || value.length > 80) return 'Full name must be between 2 and 80 characters.'
  return ''
}

export function validateEmail(value: string): string {
  const email = value.trim()
  if (!email) return 'Enter your email address.'
  if (email.length > 254) return 'Email address must be 254 characters or fewer.'
  if (!EMAIL_PATTERN.test(email)) return 'Enter a valid email address.'
  return ''
}

export function validatePassword(value: string, registration = false): string {
  if (!value) return 'Enter your password.'
  if (registration && value.length < 8) return 'Password must be at least 8 characters.'
  if (value.length > 72 || new TextEncoder().encode(value).length > 72) {
    return 'Password must not exceed 72 characters or 72 UTF-8 bytes.'
  }
  return ''
}

export function validateBusinessName(value: string): string {
  if (!value.trim()) return 'Enter your business name.'
  if (value.length < 2 || value.length > 120) return 'Business name must be between 2 and 120 characters.'
  return ''
}

export function validateOptionalLength(value: string, label: string, maxLength: number): string {
  return value.length > maxLength ? `${label} must be ${maxLength} characters or fewer.` : ''
}
