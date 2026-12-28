import type { ReactNode } from "react"
import { Route, Switch } from "wouter"

import { AppShell } from "@/components/layout/AppShell"
import { PrivateRoute } from "@/components/routing/PrivateRoute"
import { AuthProvider } from "@/contexts/AuthContext"
import { I18nProvider } from "@/i18n/I18nContext"
import { useI18n } from "@/i18n/useI18n"
import DemoPage from "@/pages/DemoPage"
import {
  DashboardPage,
  LandingPage,
  LoginPage,
  NotFoundPage,
  ProfilePage,
  RegisterPage,
  SimpleSectionPage,
} from "@/pages/PlaceholderPages"

function ProtectedRoute({ children }: { children: ReactNode }) {
  return (
    <PrivateRoute>
      <AppShell>{children}</AppShell>
    </PrivateRoute>
  )
}

function AppRoutes() {
  const { t } = useI18n()

  return (
    <Switch>
      <Route path="/" component={LandingPage} />
      <Route path="/login" component={LoginPage} />
      <Route path="/register" component={RegisterPage} />
      <Route path="/demo" component={DemoPage} />

      <Route path="/dashboard">
        <ProtectedRoute>
          <DashboardPage />
        </ProtectedRoute>
      </Route>
      <Route path="/explore">
        <ProtectedRoute>
          <SimpleSectionPage
            title={t("pages.exploreTitle")}
            description={t("pages.exploreSubtitle")}
          />
        </ProtectedRoute>
      </Route>
      <Route path="/trips/new">
        <ProtectedRoute>
          <SimpleSectionPage
            title={t("pages.newTripTitle")}
            description={t("pages.newTripSubtitle")}
          />
        </ProtectedRoute>
      </Route>
      <Route path="/trips/:id">
        {(params) => (
          <ProtectedRoute>
            <SimpleSectionPage
              title={t("pages.tripDetailTitle")}
              description={t("pages.tripDetailSubtitle", { id: params.id })}
            />
          </ProtectedRoute>
        )}
      </Route>
      <Route path="/trips/:id/itinerary">
        {(params) => (
          <ProtectedRoute>
            <SimpleSectionPage
              title={t("pages.itineraryTitle")}
              description={t("pages.itinerarySubtitle", { id: params.id })}
            />
          </ProtectedRoute>
        )}
      </Route>
      <Route path="/trips/:id/budget">
        {(params) => (
          <ProtectedRoute>
            <SimpleSectionPage
              title={t("pages.budgetTitle")}
              description={t("pages.budgetSubtitle", { id: params.id })}
            />
          </ProtectedRoute>
        )}
      </Route>
      <Route path="/trips/:id/ai">
        {(params) => (
          <ProtectedRoute>
            <SimpleSectionPage
              title={t("pages.aiTitle")}
              description={t("pages.aiSubtitle", { id: params.id })}
            />
          </ProtectedRoute>
        )}
      </Route>
      <Route path="/profile">
        <ProtectedRoute>
          <ProfilePage />
        </ProtectedRoute>
      </Route>

      <Route component={NotFoundPage} />
    </Switch>
  )
}

export default function App() {
  return (
    <I18nProvider>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </I18nProvider>
  )
}
