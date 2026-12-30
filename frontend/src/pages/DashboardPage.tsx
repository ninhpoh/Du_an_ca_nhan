import { useEffect, useState } from "react"
import {
  AlertTriangle,
  ChevronLeft,
  ChevronRight,
  Compass,
  Plus,
  RotateCw,
  Wallet,
} from "lucide-react"
import { Link } from "wouter"

import { TripCard } from "@/components/TripCard"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardHeader } from "@/components/ui/card"
import { useI18n } from "@/i18n/useI18n"
import type { TranslationKey } from "@/i18n/types"
import { formatCurrencyVND } from "@/lib/formatters"
import { cn } from "@/lib/utils"
import { ApiError } from "@/services/api-client"
import {
  tripApi,
  type TripPageResponse,
  type TripStatus,
} from "@/services/trip-api"

type StatusFilter = "ALL" | TripStatus

const STATUS_FILTERS: readonly StatusFilter[] = [
  "ALL",
  "DRAFT",
  "PLANNED",
  "COMPLETED",
  "CANCELLED",
]

const FILTER_LABEL_KEYS: Record<StatusFilter, TranslationKey> = {
  ALL: "dashboard.filters.all",
  DRAFT: "dashboard.filters.DRAFT",
  PLANNED: "dashboard.filters.PLANNED",
  COMPLETED: "dashboard.filters.COMPLETED",
  CANCELLED: "dashboard.filters.CANCELLED",
}

const PAGE_SIZE = 12
const SKELETON_COUNT = 6

interface LoadError {
  message: string
  code: string
}

export default function DashboardPage() {
  const { locale, t } = useI18n()
  const [statusFilter, setStatusFilter] = useState<StatusFilter>("ALL")
  const [page, setPage] = useState(0)
  const [data, setData] = useState<TripPageResponse | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [loadError, setLoadError] = useState<LoadError | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let cancelled = false

    const params = {
      page,
      size: PAGE_SIZE,
      ...(statusFilter === "ALL" ? {} : { status: statusFilter }),
    }

    tripApi
      .listTrips(params)
      .then((response) => {
        if (cancelled) {
          return
        }
        setData(response)
        setLoadError(null)
        setIsLoading(false)
      })
      .catch((error: unknown) => {
        if (cancelled) {
          return
        }
        if (error instanceof ApiError) {
          setLoadError({ message: error.message, code: error.code })
        } else {
          setLoadError({ message: t("common.error"), code: "ERR-UNKNOWN" })
        }
        setIsLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [page, statusFilter, reloadKey, t])

  const startLoading = () => {
    setIsLoading(true)
    setLoadError(null)
  }

  const handleFilterChange = (next: StatusFilter) => {
    if (next === statusFilter) {
      return
    }
    startLoading()
    setStatusFilter(next)
    setPage(0)
  }

  const handleRetry = () => {
    startLoading()
    setReloadKey((prev) => prev + 1)
  }

  const handlePrevPage = () => {
    if (page <= 0) {
      return
    }
    startLoading()
    setPage((prev) => prev - 1)
  }

  const handleNextPage = () => {
    if (!data || page >= data.totalPages - 1) {
      return
    }
    startLoading()
    setPage((prev) => prev + 1)
  }

  const items = data?.items ?? []
  const totalPages = data?.totalPages ?? 0
  const planningCount = items.filter(
    (trip) => trip.status === "DRAFT" || trip.status === "PLANNED"
  ).length
  const pageBudgetTotal = items.reduce((sum, trip) => sum + trip.budget, 0)

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p className="text-sm text-muted-foreground">{t("dashboard.welcome")}</p>
          <h1 className="mt-1 font-heading text-3xl font-semibold">
            {t("pages.dashboardTitle")}
          </h1>
          <p className="mt-1 text-sm text-muted-foreground">
            {t("pages.dashboardSubtitle")}
          </p>
        </div>
        <Button asChild className="min-h-[44px] self-start sm:self-auto">
          <Link href="/trips/new">
            <Plus aria-hidden="true" />
            {t("dashboard.newTripCta")}
          </Link>
        </Button>
      </div>

      <section aria-label={t("pages.dashboardTitle")} className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <Card className="rounded-3xl border-border bg-card">
          <CardHeader className="pb-2">
            <p className="text-sm text-muted-foreground">{t("dashboard.stats.totalTrips")}</p>
          </CardHeader>
          <CardContent>
            <p className="font-heading text-2xl font-semibold tabular-nums">
              {isLoading || loadError ? "—" : (data?.totalElements ?? 0)}
            </p>
          </CardContent>
        </Card>

        <Card className="rounded-3xl border-border bg-card">
          <CardHeader className="pb-2">
            <p className="text-sm text-muted-foreground">{t("dashboard.stats.planningTrips")}</p>
          </CardHeader>
          <CardContent>
            <p className="font-heading text-2xl font-semibold tabular-nums">
              {isLoading || loadError ? "—" : planningCount}
            </p>
          </CardContent>
        </Card>

        <Card className="rounded-3xl border-border bg-card">
          <CardHeader className="flex flex-row items-center justify-between gap-2 pb-2">
            <p className="text-sm text-muted-foreground">{t("dashboard.stats.pageBudget")}</p>
            <Wallet aria-hidden="true" className="size-4 shrink-0 text-primary" />
          </CardHeader>
          <CardContent>
            <p className="font-heading text-xl font-semibold tabular-nums break-words">
              {isLoading || loadError ? "—" : formatCurrencyVND(pageBudgetTotal, locale)}
            </p>
          </CardContent>
        </Card>
      </section>

      <div
        role="group"
        aria-label={t("dashboard.filterLabel")}
        className="flex flex-wrap items-center gap-2"
      >
        {STATUS_FILTERS.map((filter) => {
          const active = filter === statusFilter
          return (
            <button
              key={filter}
              type="button"
              aria-pressed={active}
              onClick={() => handleFilterChange(filter)}
              className={cn(
                "inline-flex min-h-[44px] items-center justify-center rounded-xl border px-3.5 py-2 text-sm font-medium transition-colors motion-reduce:transition-none focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
                active
                  ? "border-primary bg-primary text-primary-foreground"
                  : "border-border bg-card text-foreground hover:bg-secondary/60"
              )}
            >
              {t(FILTER_LABEL_KEYS[filter])}
            </button>
          )
        })}
      </div>

      {isLoading && (
        <div role="status" aria-live="polite" className="flex flex-col gap-4">
          <span className="sr-only">{t("dashboard.loading")}</span>
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
            {Array.from({ length: SKELETON_COUNT }).map((_, index) => (
              <div
                key={index}
                aria-hidden="true"
                className="flex flex-col gap-3 rounded-3xl border border-border bg-card p-6 motion-safe:animate-pulse motion-reduce:animate-none"
              >
                <div className="h-5 w-2/3 rounded-md bg-muted" />
                <div className="h-4 w-1/3 rounded-md bg-muted" />
                <div className="mt-2 h-4 w-1/2 rounded-md bg-muted" />
                <div className="h-4 w-1/4 rounded-md bg-muted" />
                <div className="h-4 w-2/5 rounded-md bg-muted" />
              </div>
            ))}
          </div>
        </div>
      )}

      {!isLoading && loadError && (
        <div
          role="alert"
          className="flex flex-col items-start gap-3 rounded-3xl border border-destructive/40 bg-destructive/10 p-6 text-destructive"
        >
          <div className="flex items-center gap-2">
            <AlertTriangle aria-hidden="true" className="size-5 shrink-0" />
            <p className="font-heading text-lg font-semibold">{t("dashboard.errorTitle")}</p>
          </div>
          <p className="text-sm">{loadError.message}</p>
          <p className="text-xs tabular-nums">{t("dashboard.errorCode", { code: loadError.code })}</p>
          <Button
            type="button"
            variant="outline"
            className="min-h-[44px]"
            onClick={handleRetry}
          >
            <RotateCw aria-hidden="true" />
            {t("common.retry")}
          </Button>
        </div>
      )}

      {!isLoading && !loadError && items.length === 0 && (
        <div className="flex flex-col items-center gap-3 rounded-3xl border border-dashed border-border bg-card px-6 py-12 text-center">
          <Compass aria-hidden="true" className="size-10 text-primary" />
          <h2 className="font-heading text-xl font-semibold">
            {statusFilter === "ALL"
              ? t("dashboard.emptyTitle")
              : t("dashboard.emptyFilteredTitle")}
          </h2>
          <p className="max-w-md text-sm text-muted-foreground">
            {statusFilter === "ALL"
              ? t("dashboard.emptyDescription")
              : t("dashboard.emptyFilteredDescription")}
          </p>
          {statusFilter === "ALL" ? (
            <Button asChild className="mt-2 min-h-[44px]">
              <Link href="/trips/new">
                <Plus aria-hidden="true" />
                {t("dashboard.newTripCta")}
              </Link>
            </Button>
          ) : (
            <Button
              type="button"
              variant="outline"
              className="mt-2 min-h-[44px]"
              onClick={() => handleFilterChange("ALL")}
            >
              {t("dashboard.clearFilter")}
            </Button>
          )}
        </div>
      )}

      {!isLoading && !loadError && items.length > 0 && (
        <>
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
            {items.map((trip) => (
              <TripCard key={trip.id} trip={trip} />
            ))}
          </div>

          {totalPages > 1 && (
            <nav
              aria-label={t("dashboard.pagination.label")}
              className="flex items-center justify-between gap-3"
            >
              <Button
                type="button"
                variant="outline"
                className="min-h-[44px]"
                disabled={page <= 0}
                onClick={handlePrevPage}
              >
                <ChevronLeft aria-hidden="true" />
                {t("dashboard.pagination.prev")}
              </Button>
              <p className="text-sm text-muted-foreground tabular-nums" aria-live="polite">
                {t("dashboard.pagination.pageInfo", {
                  page: page + 1,
                  total: totalPages,
                })}
              </p>
              <Button
                type="button"
                variant="outline"
                className="min-h-[44px]"
                disabled={page >= totalPages - 1}
                onClick={handleNextPage}
              >
                {t("dashboard.pagination.next")}
                <ChevronRight aria-hidden="true" />
              </Button>
            </nav>
          )}
        </>
      )}
    </div>
  )
}
