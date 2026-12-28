import { AlertTriangle, CalendarDays, Compass, Plane, Wallet } from "lucide-react"
import { Link, useLocation, useSearch } from "wouter"

import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { useAuth } from "@/contexts/auth-context"
import { useI18n } from "@/i18n/useI18n"
import { formatCurrencyVND, formatDate } from "@/lib/formatters"

export function LandingPage() {
  const { locale, setLocale, t } = useI18n()
  const { isAuthenticated } = useAuth()

  return (
    <div className="min-h-screen bg-background text-foreground">
      <header className="mx-auto flex max-w-5xl items-center justify-between gap-4 px-4 py-6 sm:px-6">
        <span className="flex items-center gap-2 font-heading text-lg font-semibold">
          <Plane aria-hidden="true" className="size-5 text-accent" />
          {t("common.appName")}
        </span>
        <div className="flex items-center gap-2">
          <Button
            type="button"
            variant="outline"
            size="sm"
            className="min-h-[44px] min-w-[44px]"
            aria-label={t("common.switchLanguageLabel", {
              lang: locale === "vi" ? "EN" : "VI",
            })}
            onClick={() => setLocale(locale === "vi" ? "en" : "vi")}
          >
            {locale === "vi" ? t("common.switchToEn") : t("common.switchToVi")}
          </Button>
          <Button asChild size="sm" className="min-h-[44px]">
            <Link href={isAuthenticated ? "/dashboard" : "/login"}>
              {isAuthenticated ? t("pages.goToDashboard") : t("pages.goToLogin")}
            </Link>
          </Button>
        </div>
      </header>

      <main className="mx-auto flex max-w-5xl flex-col gap-8 px-4 py-12 sm:px-6">
        <p className="text-sm font-medium tracking-wide text-muted-foreground uppercase">
          {t("pages.landingEyebrow")}
        </p>
        <h1 className="max-w-3xl font-heading text-4xl leading-tight font-semibold md:text-5xl">
          {t("pages.landingTitle")}
        </h1>
        <p className="max-w-2xl text-base text-muted-foreground">
          {t("pages.landingSubtitle")}
        </p>
        <div className="flex flex-wrap items-center gap-3">
          <Button asChild className="min-h-[44px]">
            <Link href="/dashboard">{t("pages.goToDashboard")}</Link>
          </Button>
          <Button asChild variant="outline" className="min-h-[44px]">
            <Link href="/demo">{t("pages.goToDemo")}</Link>
          </Button>
        </div>
      </main>
    </div>
  )
}

export function LoginPage() {
  const { t } = useI18n()
  const { setSession } = useAuth()
  const [, setLocation] = useLocation()
  const searchString = useSearch()

  const handleDemoSignIn = () => {
    setSession("demo-access-token", "demo-refresh-token")
    const params = new URLSearchParams(searchString)
    const redirect = params.get("redirect")
    const safeTarget =
      redirect && redirect.startsWith("/") && !redirect.startsWith("//")
        ? redirect
        : "/dashboard"
    setLocation(safeTarget)
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-background px-4 text-foreground">
      <Card className="w-full max-w-md">
        <CardHeader>
          <CardTitle className="font-heading text-2xl">{t("auth.loginTitle")}</CardTitle>
          <CardDescription>{t("auth.loginSubtitle")}</CardDescription>
        </CardHeader>
        <CardContent className="flex flex-col gap-4">
          <Button type="button" className="min-h-[44px] w-full" onClick={handleDemoSignIn}>
            {t("auth.demoLoginButton")}
          </Button>
          <div className="flex items-center justify-between text-sm">
            <Link
              href="/register"
              className="text-primary underline-offset-4 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
            >
              {t("auth.goToRegister")}
            </Link>
            <Link
              href="/"
              className="text-muted-foreground underline-offset-4 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
            >
              {t("common.backHome")}
            </Link>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}

export function RegisterPage() {
  const { t } = useI18n()

  return (
    <div className="flex min-h-screen items-center justify-center bg-background px-4 text-foreground">
      <Card className="w-full max-w-md">
        <CardHeader>
          <CardTitle className="font-heading text-2xl">{t("auth.registerTitle")}</CardTitle>
          <CardDescription>{t("auth.registerSubtitle")}</CardDescription>
        </CardHeader>
        <CardContent className="flex items-center justify-between text-sm">
          <Link
            href="/login"
            className="text-primary underline-offset-4 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          >
            {t("auth.goToLogin")}
          </Link>
          <Link
            href="/"
            className="text-muted-foreground underline-offset-4 hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          >
            {t("common.backHome")}
          </Link>
        </CardContent>
      </Card>
    </div>
  )
}

export function DashboardPage() {
  const { locale, t } = useI18n()
  const sampleDate = formatDate("2026-12-30T00:00:00", locale)
  const sampleBudget = formatCurrencyVND(15_000_000, locale)

  return (
    <div className="flex flex-col gap-6">
      <div>
        <h1 className="font-heading text-3xl font-semibold">{t("pages.dashboardTitle")}</h1>
        <p className="mt-1 text-sm text-muted-foreground">{t("pages.dashboardSubtitle")}</p>
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <Card>
          <CardHeader className="flex flex-row items-center justify-between gap-2 pb-2">
            <CardTitle className="text-base">{t("sample.sampleDateLabel")}</CardTitle>
            <CalendarDays aria-hidden="true" className="size-4 text-primary" />
          </CardHeader>
          <CardContent>
            <p className="font-heading text-2xl font-semibold tabular-nums">{sampleDate}</p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between gap-2 pb-2">
            <CardTitle className="text-base">{t("sample.sampleBudgetLabel")}</CardTitle>
            <Wallet aria-hidden="true" className="size-4 text-primary" />
          </CardHeader>
          <CardContent className="flex flex-wrap items-center gap-3">
            <p className="font-heading text-2xl font-semibold tabular-nums">{sampleBudget}</p>
            <Badge variant="secondary">{t("common.estimatedBadge")}</Badge>
          </CardContent>
        </Card>
      </div>

      <div className="flex items-center gap-2 rounded-xl border border-border bg-secondary/40 px-4 py-3 text-sm text-foreground">
        <AlertTriangle aria-hidden="true" className="size-4 shrink-0 text-accent" />
        <span>{t("sample.budgetOverWarning", { percent: 8 })}</span>
      </div>
    </div>
  )
}

export function SimpleSectionPage({
  title,
  description,
}: {
  title: string
  description: string
}) {
  return (
    <Card>
      <CardHeader>
        <div className="flex items-center gap-2">
          <Compass aria-hidden="true" className="size-5 text-primary" />
          <CardTitle className="font-heading text-2xl">{title}</CardTitle>
        </div>
        <CardDescription>{description}</CardDescription>
      </CardHeader>
    </Card>
  )
}

export function ProfilePage() {
  const { locale, setLocale, t } = useI18n()
  const { logout } = useAuth()

  return (
    <Card>
      <CardHeader>
        <CardTitle className="font-heading text-2xl">{t("pages.profileTitle")}</CardTitle>
        <CardDescription>{t("pages.profileSubtitle")}</CardDescription>
      </CardHeader>
      <CardContent className="flex flex-wrap items-center gap-3">
        <Button
          type="button"
          variant="outline"
          className="min-h-[44px]"
          onClick={() => setLocale(locale === "vi" ? "en" : "vi")}
        >
          {t("common.language")}: {locale.toUpperCase()}
        </Button>
        <Button
          type="button"
          variant="destructive"
          className="min-h-[44px]"
          onClick={logout}
        >
          {t("common.logout")}
        </Button>
      </CardContent>
    </Card>
  )
}

export function NotFoundPage() {
  const { t } = useI18n()

  return (
    <div className="flex min-h-screen items-center justify-center bg-background px-4 text-foreground">
      <Card className="w-full max-w-md">
        <CardHeader>
          <CardTitle className="font-heading text-2xl">{t("pages.notFoundTitle")}</CardTitle>
          <CardDescription>{t("pages.notFoundDescription")}</CardDescription>
        </CardHeader>
        <CardContent>
          <Button asChild className="min-h-[44px]">
            <Link href="/">{t("common.backHome")}</Link>
          </Button>
        </CardContent>
      </Card>
    </div>
  )
}
