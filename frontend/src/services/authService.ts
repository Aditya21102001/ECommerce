import type {
  AuthRequest,
  AuthResponse,
  RegisterRequest,
  SellerRegisterRequest,
  UserResponse,
} from '../types/auth'
import { api, getApiErrorMessage } from './api'

const AUTH_STATUS_MESSAGES: Partial<Record<number, string>> = {
  401: 'Invalid email or password.',
  403: 'This account does not have permission to continue.',
  409: 'An account with this email already exists.',
}

export const authService = {
  async login(request: AuthRequest): Promise<AuthResponse> {
    const { data } = await api.post<AuthResponse>('/auth/login', request)
    return data
  },

  async registerCustomer(request: RegisterRequest): Promise<AuthResponse> {
    const { data } = await api.post<AuthResponse>('/auth/register/customer', request)
    return data
  },

  async registerSeller(request: SellerRegisterRequest): Promise<AuthResponse> {
    const { data } = await api.post<AuthResponse>('/auth/register/seller', request)
    return data
  },

  async getCurrentUser(): Promise<UserResponse> {
    const { data } = await api.get<UserResponse>('/auth/me')
    return data
  },
}

export function getAuthErrorMessage(error: unknown, fallback: string): string {
  return getApiErrorMessage(error, fallback, AUTH_STATUS_MESSAGES)
}
