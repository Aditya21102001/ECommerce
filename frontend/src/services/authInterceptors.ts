import axios from 'axios'
import type { RouteLocationRaw } from 'vue-router'
import { useAuthStore } from '../stores/authStore'
import { pinia } from '../stores'
import { router } from '../router'
import type { ApiErrorResponse } from '../types/auth'
import { api } from './api'
import { readStoredAuthToken } from './authTokenStorage'

const publicAuthEndpoints = [
  '/auth/login',
  '/auth/register',
  '/auth/register/customer',
  '/auth/register/seller',
]

let interceptorsInstalled = false

function isPublicAuthEndpoint(url: string | undefined): boolean {
  if (!url) {
    return false
  }

  const path = url.split('?')[0] ?? url
  return publicAuthEndpoints.some((endpoint) => path.endsWith(endpoint))
}

function redirect(route: RouteLocationRaw): void {
  void router.replace(route).catch((error: unknown) => {
    console.error('Unable to redirect after an authentication response.', error)
  })
}

export function installAuthInterceptors(): void {
  if (interceptorsInstalled) {
    return
  }
  interceptorsInstalled = true

  api.interceptors.request.use((config) => {
    const storedToken = readStoredAuthToken()
    if (storedToken && !isPublicAuthEndpoint(config.url)) {
      config.headers.set(
        'Authorization',
        `${storedToken.tokenType} ${storedToken.token}`,
      )
    }
    return config
  })

  api.interceptors.response.use(
    (response) => response,
    async (error: unknown) => {
      if (!axios.isAxiosError<ApiErrorResponse>(error)) {
        return Promise.reject(error)
      }

      const status = error.response?.status
      const url = error.config?.url
      if (isPublicAuthEndpoint(url)) {
        return Promise.reject(error)
      }

      // Ignore a late 401 from a request that used an older token after the user signed in again.
      const currentToken = readStoredAuthToken()
      const sentToken = error.config?.headers.get('Authorization')
      if (sentToken && (!currentToken || sentToken !== currentToken.tokenType + ' ' + currentToken.token)) {
        return Promise.reject(error)
      }
      const authStore = useAuthStore(pinia)
      if (status === 401) {
        const hadSession = Boolean(currentToken || authStore.isAuthenticated)
        if (hadSession) {
          authStore.expireSession()
        } else {
          authStore.clearSession()
        }

        const currentRoute = router.currentRoute.value
        if (hadSession && !authStore.isInitializing && !currentRoute.meta.guestOnly) {
          redirect({
            name: 'login',
            query: {
              reason: 'session-expired',
              redirect: currentRoute.fullPath,
            },
          })
        }
      } else if (status === 403 && router.currentRoute.value.name !== 'forbidden') {
        redirect({ name: 'forbidden' })
      }

      return Promise.reject(error)
    },
  )
}
