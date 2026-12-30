import {
  useCallback,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react"

import {
  registerUnauthorizedHandler,
  tokenStorage,
} from "@/services/api-client"
import { authApi } from "@/services/auth-api"
import { AuthContext } from "./auth-context"

export function AuthProvider({ children }: { children: ReactNode }) {
  const [isAuthenticated, setIsAuthenticated] = useState<boolean>(() =>
    Boolean(tokenStorage.getAccessToken())
  )

  useEffect(() => {
    return registerUnauthorizedHandler(() => {
      setIsAuthenticated(false)
    })
  }, [])

  const setSession = useCallback((accessToken: string, refreshToken: string) => {
    tokenStorage.setTokens(accessToken, refreshToken)
    setIsAuthenticated(true)
  }, [])

  const logout = useCallback(() => {
    if (tokenStorage.getAccessToken()) {
      void authApi.logout().catch(() => undefined)
    }
    tokenStorage.clearTokens()
    setIsAuthenticated(false)
  }, [])

  const value = useMemo(
    () => ({ isAuthenticated, setSession, logout }),
    [isAuthenticated, setSession, logout]
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
