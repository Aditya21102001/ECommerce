import axios from 'axios'
import type { ApiErrorResponse } from '../types/auth'

const configuredBackendUrl = import.meta.env.VITE_API_BASE_URL?.trim() || window.location.origin

export const backendOrigin = configuredBackendUrl.replace(/\/+$/, '')

export const api = axios.create({
  baseURL: `${backendOrigin}/api`,
  headers: {
    Accept: 'application/json',
  },
})

export function getApiErrorMessage(
  error: unknown,
  fallback: string,
  statusMessages?: Partial<Record<number, string>>,
): string {
  if (axios.isAxiosError<ApiErrorResponse>(error)) {
    if (!error.response) {
      return 'Unable to reach ShopSphere. Check your connection and try again.'
    }
    const serverMessage = error.response.data?.message
    if (typeof serverMessage === 'string' && serverMessage.trim()) {
      return serverMessage
    }
    const mapped = statusMessages?.[error.response.status]
    if (mapped) return mapped
    if (error.response.status === 403) {
      return 'Your account does not have permission to do that.'
    }
  }
  if (error instanceof Error && error.message) {
    return error.message
  }
  return fallback
}
