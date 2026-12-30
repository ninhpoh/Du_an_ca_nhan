import type { ReactNode } from "react"
import { Route, Switch } from "wouter"

import { AppShell } from "@/components/layout/AppShell"
import { PrivateRoute } from "@/components/routing/PrivateRoute"
import { AuthProvider } from "@/contexts/AuthContext"
import { I18nProvider } from "@/i18n/I18nContext"
import { useI18n } from "@/i18n/useI18n"
import ItineraryPlanner from "@/features/itinerary/ItineraryPlanner"
import DashboardPage from "@/pages/DashboardPage"
import DestinationDetailPage from "@/pages/DestinationDetailPage"
import DemoPage from "@/pages/DemoPage"
import ExplorePage from "@/pages/ExplorePage"
import LoginPage from "@/pages/LoginPage"
import RegisterPage from "@/pages/RegisterPage"
import TripBuilderPage from "@/pages/TripBuilderPage"
import TripDetailPage from "@/pages/TripDetailPage"
import {
  LandingPage,
  NotFoundPage,
  ProfilePage,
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
          <ExplorePage />
        </ProtectedRoute>
      </Route>
      <Route path="/destinations/:id">
        {(params) => (
          <ProtectedRoute>
            <DestinationDetailPage id={params.id} />
          </ProtectedRoute>
        )}
      </Route>
      <Route path="/trips/new">
        <ProtectedRoute>
          <TripBuilderPage />
        </ProtectedRoute>
      </Route>
      <Route path="/trips/:id">
        {(params) => (
          <ProtectedRoute>
            <TripDetailPage id={params.id} />
          </ProtectedRoute>
        )}
      </Route>
      <Route path="/trips/:id/itinerary">
        {(params) => {
          const tripId = /^\d+$/.test(params.id) ? Number(params.id) : NaN
          if (!Number.isSafeInteger(tripId) || tripId <= 0) {
            return (
              <ProtectedRoute>
                <NotFoundPage />
              </ProtectedRoute>
            )
          }

          return (
            <ProtectedRoute>
              <div className="flex flex-col gap-5">
                <div>
                  <h1 className="font-heading text-2xl font-semibold">
                    {t("pages.itineraryTitle")}
                  </h1>
                  <p className="mt-1 text-sm text-muted-foreground">
                    {t("pages.itinerarySubtitle", { id: params.id })}
                  </p>
                </div>
                <ItineraryPlanner key={tripId} tripId={tripId} />
              </div>
            </ProtectedRoute>
          )
        }}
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
