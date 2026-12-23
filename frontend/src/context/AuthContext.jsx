import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { authApi, userApi } from '../api/auth'
import { refreshSession, setSessionExpiredHandler } from '../api/client'
import { tokenStore } from '../api/tokenStore'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [initializing, setInitializing] = useState(true)

  const applySession = useCallback((data) => {
    tokenStore.setAccess(data.accessToken)
    tokenStore.setRefresh(data.refreshToken)
    setUser(data.user)
  }, [])

  // Restore the session from the stored refresh token on first load.
  useEffect(() => {
    setSessionExpiredHandler(() => setUser(null))
    if (!tokenStore.getRefresh()) {
      setInitializing(false)
      return
    }
    refreshSession()
      .then((data) => setUser(data.user))
      .catch(() => tokenStore.clear())
      .finally(() => setInitializing(false))
  }, [])

  const login = useCallback(async (creds) => applySession(await authApi.login(creds)), [applySession])
  const register = useCallback(async (body) => applySession(await authApi.register(body)), [applySession])

  const logout = useCallback(async () => {
    const refresh = tokenStore.getRefresh()
    tokenStore.clear()
    setUser(null)
    if (refresh) await authApi.logout(refresh).catch(() => {})
  }, [])

  const reloadUser = useCallback(async () => setUser(await userApi.me()), [])

  const value = useMemo(
    () => ({ user, initializing, login, register, logout, reloadUser, setUser, isAdmin: user?.role === 'ADMIN' }),
    [user, initializing, login, register, logout, reloadUser],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider')
  return ctx
}
