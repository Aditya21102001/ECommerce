import axios from 'axios'
import { defineStore } from 'pinia'
import type {
  AuthRequest,
  AuthResponse,
  RegisterRequest,
  SellerRegisterRequest,
  UserResponse,
} from '../types/auth'
import { authService } from '../services/authService'
import { useCartStore } from './cartStore'
import {
  clearAuthToken,
  getAccessTokenExpiration,
  readStoredAuthToken,
  saveAuthToken,
} from '../services/authTokenStorage'

interface AuthState {
  user: UserResponse | null
  accessToken: string | null
  tokenType: string | null
  tokenExpiresAt: number | null
  initialized: boolean
  isInitializing: boolean
  sessionExpired: boolean
}

export const useAuthStore = defineStore('auth', {
  state: (): AuthState => ({
    user: null,
    accessToken: null,
    tokenType: null,
    tokenExpiresAt: null,
    initialized: false,
    isInitializing: false,
    sessionExpired: false,
  }),

  getters: {
    isAuthenticated: (state) =>
      Boolean(
        state.accessToken &&
          state.tokenExpiresAt &&
          state.tokenExpiresAt > Date.now() &&
          state.user?.active,
      ),
  },

  actions: {
    async initialize(): Promise<void> {
      if (this.initialized || this.isInitializing) {
        return
      }

      this.isInitializing = true
      try {
        const storedToken = readStoredAuthToken()
        if (!storedToken) {
          this.accessToken = null
          this.tokenType = null
          this.tokenExpiresAt = null
          this.user = null
          return
        }

        this.accessToken = storedToken.token
        this.tokenType = storedToken.tokenType
        this.tokenExpiresAt = getAccessTokenExpiration(storedToken.token)
        if (!this.tokenExpiresAt || this.tokenExpiresAt <= Date.now()) {
          this.expireSession()
          return
        }
        this.user = await authService.getCurrentUser()
      } catch (error) {
        if (axios.isAxiosError(error) && error.response?.status === 401) {
          this.expireSession()
          return
        }
        throw error
      } finally {
        this.isInitializing = false
        this.initialized = true
      }
    },

    async refreshUser(): Promise<void> {
      const token = this.accessToken
      const user = await authService.getCurrentUser()
      if (token && token === this.accessToken) this.user = user
    },

    async login(request: AuthRequest): Promise<UserResponse> {
      const response = await authService.login(request)
      this.setSession(response)
      return response.user
    },

    async registerCustomer(request: RegisterRequest): Promise<UserResponse> {
      const response = await authService.registerCustomer(request)
      this.setSession(response)
      return response.user
    },

    async registerSeller(request: SellerRegisterRequest): Promise<UserResponse> {
      const response = await authService.registerSeller(request)
      this.setSession(response)
      return response.user
    },

    setSession(response: AuthResponse): void {
      if (!response.token || !response.tokenType || !response.user) {
        throw new Error('The authentication response is missing required session data.')
      }

      const tokenExpiresAt = getAccessTokenExpiration(response.token)
      if (!tokenExpiresAt || tokenExpiresAt <= Date.now()) {
        throw new Error('The backend returned an invalid or expired access token.')
      }

      saveAuthToken({ token: response.token, tokenType: response.tokenType })
      useCartStore().clearCart()
      this.accessToken = response.token
      this.tokenType = response.tokenType
      this.tokenExpiresAt = tokenExpiresAt
      this.user = response.user
      this.initialized = true
      this.sessionExpired = false
    },

    clearSession(): void {
      useCartStore().clearCart()
      this.accessToken = null
      this.tokenType = null
      this.tokenExpiresAt = null
      this.user = null
      this.initialized = true
      clearAuthToken()
    },

    expireSession(): void {
      this.clearSession()
      this.sessionExpired = true
    },

    expireIfNeeded(): void {
      if (
        this.accessToken &&
        (!this.tokenExpiresAt || this.tokenExpiresAt <= Date.now())
      ) {
        this.expireSession()
      }
    },

    logout(): void {
      this.clearSession()
      this.sessionExpired = false
    },
  },
})
