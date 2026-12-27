const AUTH_TOKEN_STORAGE_KEY = 'shopsphere.auth'

export interface StoredAuthToken {
  token: string
  tokenType: string
}

export function getAccessTokenExpiration(token: string): number | null {
  const encodedPayload = token.split('.')[1]
  if (!encodedPayload) {
    return null
  }

  const base64Payload = encodedPayload
    .replace(/-/g, '+')
    .replace(/_/g, '/')
    .padEnd(Math.ceil(encodedPayload.length / 4) * 4, '=')

  try {
    // This only expires the local UI session; Spring Security validates the JWT.
    const bytes = Uint8Array.from(atob(base64Payload), (character) =>
      character.charCodeAt(0),
    )
    const claims: unknown = JSON.parse(new TextDecoder().decode(bytes))
    if (
      typeof claims === 'object' &&
      claims !== null &&
      'exp' in claims &&
      typeof claims.exp === 'number'
    ) {
      return claims.exp * 1000
    }
  } catch (error) {
    if (!(error instanceof DOMException) && !(error instanceof SyntaxError)) {
      throw error
    }
  }

  return null
}

function isStoredAuthToken(value: unknown): value is StoredAuthToken {
  if (typeof value !== 'object' || value === null) {
    return false
  }

  return (
    'token' in value &&
    typeof value.token === 'string' &&
    value.token.length > 0 &&
    'tokenType' in value &&
    typeof value.tokenType === 'string' &&
    value.tokenType.length > 0
  )
}

export function readStoredAuthToken(): StoredAuthToken | null {
  const storedValue = sessionStorage.getItem(AUTH_TOKEN_STORAGE_KEY)

  if (!storedValue) {
    return null
  }

  try {
    const parsed: unknown = JSON.parse(storedValue)
    if (isStoredAuthToken(parsed)) {
      return parsed
    }
  } catch (error) {
    if (!(error instanceof SyntaxError)) {
      throw error
    }
  }

  sessionStorage.removeItem(AUTH_TOKEN_STORAGE_KEY)
  return null
}

export function saveAuthToken(authToken: StoredAuthToken): void {
  sessionStorage.setItem(AUTH_TOKEN_STORAGE_KEY, JSON.stringify(authToken))
}

export function clearAuthToken(): void {
  sessionStorage.removeItem(AUTH_TOKEN_STORAGE_KEY)
}
