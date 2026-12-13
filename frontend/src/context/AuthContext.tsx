import { useState, type ReactNode } from 'react'
import type { AuthResponse, LoginRequest } from '../types/auth'
import * as authApi from '../services/authApi'
import { AuthContext, type User } from './useAuth'

const key = 'smartFurniture.auth'

function restoreUser(): User | null {
  try {
    const session = JSON.parse(localStorage.getItem(key) ?? 'null')
    return session?.accessToken && session.user?.email ? session.user : null
  } catch {
    return null
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState(restoreUser)

  async function login(credentials: LoginRequest) {
    saveSession(await authApi.login(credentials))
  }

  function saveSession({ accessToken, userId, fullName, email, role }: AuthResponse) {
    const profile = { userId, fullName, email, role }
    try {
      localStorage.setItem(key, JSON.stringify({ accessToken, user: profile }))
    } catch {
      throw new Error('Không thể lưu phiên đăng nhập trên trình duyệt này.')
    }
    setUser(profile)
  }

  function updateName(fullName: string) {
    const session = JSON.parse(localStorage.getItem(key) ?? 'null')
    if (!user || session?.user?.userId !== user.userId) return
    const profile = { ...user, fullName }
    localStorage.setItem(key, JSON.stringify({ ...session, user: profile }))
    setUser(profile)
  }

  function logout() {
    localStorage.removeItem(key)
    setUser(null)
  }

  return <AuthContext.Provider value={{ user, login, logout, updateName }}>{children}</AuthContext.Provider>
}
