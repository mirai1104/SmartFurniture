import { createContext, useContext } from 'react'
import type { AuthResponse, LoginRequest } from '../types/auth'

export type User = Omit<AuthResponse, 'accessToken' | 'tokenType'>

export const AuthContext = createContext<{
  user: User | null
  updateName: (fullName: string) => void
  login: (credentials: LoginRequest) => Promise<void>
  logout: () => void
} | null>(null)

export function useAuth() {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error('useAuth requires AuthProvider')
  return auth
}
