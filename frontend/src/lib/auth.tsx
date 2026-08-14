import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api, getToken, onUnauthorized, setToken } from './api'

interface AuthState {
  token: string | null
  username: string | null
  role: 'ADMIN' | 'OPERATOR' | null
}

interface AuthContextValue extends AuthState {
  isAuthenticated: boolean
  login: (username: string, password: string) => Promise<void>
  logout: () => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

const IDENTITY_STORAGE_KEY = 'agreement-core.identity'

function loadIdentity(): Pick<AuthState, 'username' | 'role'> {
  const raw = localStorage.getItem(IDENTITY_STORAGE_KEY)
  if (!raw) return { username: null, role: null }
  try {
    return JSON.parse(raw)
  } catch {
    return { username: null, role: null }
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setTokenState] = useState<string | null>(getToken())
  const [identity, setIdentity] = useState(loadIdentity)

  useEffect(() => {
    onUnauthorized(() => {
      setTokenState(null)
      setIdentity({ username: null, role: null })
      localStorage.removeItem(IDENTITY_STORAGE_KEY)
    })
  }, [])

  const value = useMemo<AuthContextValue>(
    () => ({
      token,
      username: identity.username,
      role: identity.role,
      isAuthenticated: Boolean(token),
      login: async (username: string, password: string) => {
        const response = await api.login(username, password)
        setToken(response.token)
        setTokenState(response.token)
        const nextIdentity = { username: response.username, role: response.role }
        setIdentity(nextIdentity)
        localStorage.setItem(IDENTITY_STORAGE_KEY, JSON.stringify(nextIdentity))
      },
      logout: () => {
        setToken(null)
        setTokenState(null)
        setIdentity({ username: null, role: null })
        localStorage.removeItem(IDENTITY_STORAGE_KEY)
      },
    }),
    [token, identity],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used within AuthProvider')
  return context
}
