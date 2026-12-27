export type AuthRole = 'ADMIN' | 'SELLER' | 'CUSTOMER'

export type SellerStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'SUSPENDED'

export interface UserResponse {
  id: number
  fullName: string
  email: string
  role: AuthRole
  sellerStatus: SellerStatus | null
  active: boolean
}

export interface AuthResponse {
  token: string
  tokenType: string
  user: UserResponse
}

export interface AuthRequest {
  email: string
  password: string
}

export interface RegisterRequest extends AuthRequest {
  fullName: string
}

export interface SellerRegisterRequest extends RegisterRequest {
  businessName: string
  legalBusinessName?: string
  taxIdentifier?: string
}

export interface ApiErrorResponse {
  timestamp: string
  status: number
  error: string
  message: string
}
