import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

export type AuthUser = {
  id: number
  username: string
  email: string
  role: string
  createdAt: string | null
}

type AuthResponse = {
  accessToken: string
  tokenType: string
  expiresIn: number
  user: AuthUser
}

type StoredSession = Pick<AuthResponse, 'accessToken' | 'user'>

const sessionStorageKey = 'spotibyle.auth.session'
const localStorageKey = 'spotibyle.auth.persistent'
export const API_BASE_URL = (
  import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api'
).replace(/\/$/, '')

export class AuthApiError extends Error {
  constructor(
    readonly code: string,
    readonly status?: number,
  ) {
    super(code)
    this.name = 'AuthApiError'
  }
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}

function isAuthUser(value: unknown): value is AuthUser {
  return (
    isRecord(value) &&
    typeof value.id === 'number' &&
    typeof value.username === 'string' &&
    typeof value.email === 'string' &&
    typeof value.role === 'string' &&
    (value.createdAt === undefined ||
      typeof value.createdAt === 'string' ||
      value.createdAt === null)
  )
}

function isStoredSession(value: unknown): value is StoredSession {
  return (
    isRecord(value) &&
    typeof value.accessToken === 'string' &&
    value.accessToken.length > 0 &&
    isAuthUser(value.user)
  )
}

function loadStoredSession(): StoredSession | null {
  for (const [storage, key] of [
    [window.sessionStorage, sessionStorageKey],
    [window.localStorage, localStorageKey],
  ] as const) {
    const value = storage.getItem(key)
    if (!value) continue

    try {
      const session: unknown = JSON.parse(value)
      if (isStoredSession(session)) return session
    } catch {
      storage.removeItem(key)
    }

    storage.removeItem(key)
  }

  return null
}

async function postAuthRequest(
  path: string,
  payload: Record<string, string>,
): Promise<AuthResponse> {
  const response = await fetch(`${API_BASE_URL}/auth/${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })

  if (!response.ok) {
    let code = `http_${response.status}`
    try {
      const body: unknown = await response.json()
      if (isRecord(body) && typeof body.error === 'string') code = body.error
    } catch {
      code = `http_${response.status}`
    }
    throw new AuthApiError(code, response.status)
  }

  const body: unknown = await response.json()
  if (
    !isRecord(body) ||
    typeof body.accessToken !== 'string' ||
    typeof body.tokenType !== 'string' ||
    typeof body.expiresIn !== 'number' ||
    !isAuthUser(body.user)
  ) {
    throw new AuthApiError('invalid_response', response.status)
  }

  return {
    accessToken: body.accessToken,
    tokenType: body.tokenType,
    expiresIn: body.expiresIn,
    user: body.user,
  }
}

export function getAuthErrorMessage(error: unknown) {
  if (error instanceof AuthApiError) {
    const messages: Record<string, string> = {
      invalid_credentials: 'Email/username o password non corretti.',
      email_already_exists: 'Esiste già un account con questa email.',
      username_already_exists: 'Questo nome utente è già in uso.',
      invalid_username: 'Il nome utente deve contenere da 3 a 50 caratteri.',
      invalid_email: 'Inserisci un indirizzo email valido.',
      invalid_password: 'La password deve avere almeno 8 caratteri.',
      invalid_response: 'Il server ha restituito una risposta non valida. Riprova.',
    }

    return (
      messages[error.code] ??
      (error.status && error.status >= 500
        ? 'Si è verificato un errore sul server. Riprova più tardi.'
        : 'Non è stato possibile completare la richiesta. Controlla i dati e riprova.')
    )
  }

  if (error instanceof TypeError) {
    return 'Impossibile raggiungere il server. Controlla la connessione e riprova.'
  }

  return 'Si è verificato un errore imprevisto. Riprova.'
}

export const useAuthStore = defineStore('auth', () => {
  const initialSession = loadStoredSession()
  const accessToken = ref(initialSession?.accessToken ?? '')
  const user = ref<AuthUser | null>(initialSession?.user ?? null)
  const isAuthenticated = computed(() => accessToken.value.length > 0)

  function saveSession(response: AuthResponse, remember: boolean) {
    const storage = remember ? window.localStorage : window.sessionStorage
    const key = remember ? localStorageKey : sessionStorageKey
    window.localStorage.removeItem(localStorageKey)
    window.sessionStorage.removeItem(sessionStorageKey)
    storage.setItem(
      key,
      JSON.stringify({
        accessToken: response.accessToken,
        user: response.user,
      }),
    )
    accessToken.value = response.accessToken
    user.value = response.user
  }

  async function login(identifier: string, password: string, remember: boolean) {
    const response = await postAuthRequest('login', { identifier, password })
    saveSession(response, remember)
  }

  async function register(username: string, email: string, password: string) {
    const response = await postAuthRequest('register', { username, email, password })
    saveSession(response, false)
  }

  function logout() {
    window.localStorage.removeItem(localStorageKey)
    window.sessionStorage.removeItem(sessionStorageKey)
    accessToken.value = ''
    user.value = null
  }

  return { accessToken, user, isAuthenticated, login, register, logout }
})
