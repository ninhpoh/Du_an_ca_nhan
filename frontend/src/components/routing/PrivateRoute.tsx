import type { ReactNode } from "react"
import { Redirect, useLocation } from "wouter"

import { useAuth } from "@/contexts/auth-context"

export function PrivateRoute({ children }: { children: ReactNode }) {
  const { isAuthenticated } = useAuth()
  const [location] = useLocation()

  if (!isAuthenticated) {
    const target =
      location && location !== "/login"
        ? `/login?redirect=${encodeURIComponent(location)}`
        : "/login"
    return <Redirect to={target} />
  }

  return <>{children}</>
}
