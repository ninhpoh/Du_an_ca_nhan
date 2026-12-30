import type { ReactNode } from "react"
import {
  Compass,
  Globe,
  LayoutDashboard,
  LogOut,
  Plane,
  PlusCircle,
  Sparkles,
  User,
  type LucideIcon,
} from "lucide-react"
import { Link, useLocation } from "wouter"

import { useAuth } from "@/contexts/auth-context"
import { useI18n } from "@/i18n/useI18n"
import type { TranslationKey } from "@/i18n/types"
import { cn } from "@/lib/utils"

interface NavItem {
  href: string
  labelKey: TranslationKey
  icon: LucideIcon
}

const PRIMARY_NAV_ITEMS: readonly NavItem[] = [
  { href: "/dashboard", labelKey: "nav.dashboard", icon: LayoutDashboard },
  { href: "/explore", labelKey: "nav.explore", icon: Compass },
  { href: "/trips/new", labelKey: "nav.newTrip", icon: PlusCircle },
  { href: "/profile", labelKey: "nav.profile", icon: User },
]

export function AppShell({ children }: { children: ReactNode }) {
  const [location, setLocation] = useLocation()
  const { locale, setLocale, t } = useI18n()
  const { logout } = useAuth()

  const handleLogout = () => {
    logout()
    setLocation("/login")
  }

  const nextLocale = locale === "vi" ? "en" : "vi"
  const nextLocaleLabel =
    locale === "vi" ? t("common.switchToEn") : t("common.switchToVi")

  const isNavActive = (href: string) =>
    location === href || location.startsWith(`${href}/`)

  return (
    <div className="flex min-h-screen flex-col bg-background text-foreground md:flex-row">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:top-3 focus:left-3 focus:z-50 focus:rounded-lg focus:bg-primary focus:px-4 focus:py-2 focus:text-primary-foreground focus:outline-none focus:ring-2 focus:ring-ring"
      >
        {t("common.skipToContent")}
      </a>

      {/* Desktop (w-64) & Tablet (w-20) left sidebar */}
      <aside className="hidden shrink-0 border-r border-border bg-card md:sticky md:top-0 md:flex md:h-screen md:w-20 md:flex-col lg:w-64">
        <div className="flex h-16 items-center justify-center border-b border-border px-3 lg:justify-start lg:px-5">
          <Link
            href="/dashboard"
            aria-label={t("common.appName")}
            className="flex min-h-[44px] min-w-[44px] items-center gap-2.5 rounded-xl px-2 font-heading text-base font-semibold text-foreground transition-colors motion-reduce:transition-none focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
          >
            <Plane aria-hidden="true" className="size-5 shrink-0 text-accent" />
            <span className="truncate md:hidden lg:inline">
              {t("common.appName")}
            </span>
          </Link>
        </div>

        <nav
          aria-label={t("nav.mainLabel")}
          className="flex flex-1 flex-col gap-1.5 p-3"
        >
          {PRIMARY_NAV_ITEMS.map(({ href, labelKey, icon: Icon }) => {
            const active = isNavActive(href)
            const label = t(labelKey)

            return (
              <Link
                key={href}
                href={href}
                title={label}
                aria-label={label}
                aria-current={active ? "page" : undefined}
                className={cn(
                  "flex min-h-[44px] min-w-[44px] items-center justify-center gap-3 rounded-xl px-3 py-2 text-sm transition-colors motion-reduce:transition-none focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 lg:justify-start",
                  active
                    ? "bg-primary font-semibold text-primary-foreground"
                    : "font-medium text-foreground hover:bg-secondary/70 hover:text-secondary-foreground"
                )}
              >
                <Icon aria-hidden="true" className="size-5 shrink-0" />
                <span className="truncate md:hidden lg:inline">{label}</span>
              </Link>
            )
          })}

          <div className="my-2 border-t border-border" />

          <Link
            href="/demo"
            title={t("nav.demo")}
            aria-label={t("nav.demo")}
            aria-current={isNavActive("/demo") ? "page" : undefined}
            className="flex min-h-[44px] min-w-[44px] items-center justify-center gap-3 rounded-xl px-3 py-2 text-sm font-medium text-muted-foreground transition-colors motion-reduce:transition-none hover:bg-secondary/70 hover:text-secondary-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 lg:justify-start"
          >
            <Sparkles aria-hidden="true" className="size-5 shrink-0" />
            <span className="truncate md:hidden lg:inline">{t("nav.demo")}</span>
          </Link>
        </nav>

        <div className="flex flex-col gap-1.5 border-t border-border p-3">
          <button
            type="button"
            title={t("common.switchLanguageLabel", { lang: nextLocaleLabel })}
            aria-label={t("common.switchLanguageLabel", {
              lang: nextLocaleLabel,
            })}
            onClick={() => setLocale(nextLocale)}
            className="flex min-h-[44px] min-w-[44px] items-center justify-center gap-3 rounded-xl px-3 py-2 text-sm font-medium text-foreground transition-colors motion-reduce:transition-none hover:bg-secondary/70 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 lg:justify-start"
          >
            <Globe aria-hidden="true" className="size-5 shrink-0" />
            <span className="md:hidden lg:inline">
              {t("common.language")}: {locale.toUpperCase()}
            </span>
          </button>

          <button
            type="button"
            title={t("common.logout")}
            aria-label={t("common.logout")}
            onClick={handleLogout}
            className="flex min-h-[44px] min-w-[44px] items-center justify-center gap-3 rounded-xl px-3 py-2 text-sm font-medium text-destructive transition-colors motion-reduce:transition-none hover:bg-destructive/10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 lg:justify-start"
          >
            <LogOut aria-hidden="true" className="size-5 shrink-0" />
            <span className="md:hidden lg:inline">{t("common.logout")}</span>
          </button>
        </div>
      </aside>

      {/* Mobile top bar (< 768px) */}
      <header className="sticky top-0 z-30 flex h-14 items-center justify-between border-b border-border bg-card/95 px-4 backdrop-blur md:hidden">
        <Link
          href="/dashboard"
          className="flex min-h-[44px] items-center gap-2 rounded-lg px-1 font-heading text-base font-semibold text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
        >
          <Plane aria-hidden="true" className="size-5 text-accent" />
          <span className="truncate">{t("common.appName")}</span>
        </Link>

        <div className="flex items-center gap-1">
          <button
            type="button"
            aria-label={t("common.switchLanguageLabel", {
              lang: nextLocaleLabel,
            })}
            onClick={() => setLocale(nextLocale)}
            className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl px-2.5 text-xs font-semibold text-foreground transition-colors motion-reduce:transition-none hover:bg-secondary/70 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          >
            {locale.toUpperCase()}
          </button>

          <button
            type="button"
            aria-label={t("common.logout")}
            onClick={handleLogout}
            className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-destructive transition-colors motion-reduce:transition-none hover:bg-destructive/10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          >
            <LogOut aria-hidden="true" className="size-5" />
          </button>
        </div>
      </header>

      {/* Main content */}
      <main
        id="main-content"
        className="flex-1 min-w-0 bg-background pb-24 md:pb-8"
      >
        <div className="mx-auto max-w-[1200px] px-4 py-6 sm:px-6">
          {children}
        </div>
      </main>

      {/* Mobile bottom navigation (< 768px) */}
      <nav
        aria-label={t("nav.mobileLabel")}
        className="fixed inset-x-0 bottom-0 z-40 border-t border-border bg-card/95 backdrop-blur md:hidden"
      >
        <ul className="grid grid-cols-4 gap-1 px-2 py-1.5">
          {PRIMARY_NAV_ITEMS.map(({ href, labelKey, icon: Icon }) => {
            const active = isNavActive(href)
            const label = t(labelKey)

            return (
              <li key={href}>
                <Link
                  href={href}
                  aria-current={active ? "page" : undefined}
                  className={cn(
                    "flex min-h-[44px] flex-col items-center justify-center gap-0.5 rounded-xl px-1 py-1 text-[11px] transition-colors motion-reduce:transition-none focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring",
                    active
                      ? "bg-primary font-semibold text-primary-foreground"
                      : "font-medium text-muted-foreground hover:bg-secondary/60 hover:text-foreground"
                  )}
                >
                  <Icon aria-hidden="true" className="size-4 shrink-0" />
                  <span className="max-w-full truncate">{label}</span>
                </Link>
              </li>
            )
          })}
        </ul>
      </nav>
    </div>
  )
}
