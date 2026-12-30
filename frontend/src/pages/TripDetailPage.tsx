import { useEffect, useState } from "react"
import {
  AlertTriangle,
  ArrowLeft,
  ArrowRight,
  Bot,
  CalendarDays,
  CalendarRange,
  CheckCircle2,
  Clock,
  MapPin,
  Pencil,
  RotateCw,
  SearchX,
  ShieldAlert,
  Sparkles,
  Users,
  Wallet,
} from "lucide-react"
import { Link } from "wouter"

import { TripStatusBadge } from "@/components/TripStatusBadge"
import { EditTripDialog } from "@/components/trips/EditTripDialog"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { useI18n } from "@/i18n/useI18n"
import { formatCurrencyVND, formatDate } from "@/lib/formatters"
import { ApiError } from "@/services/api-client"
import { tripApi, type TripDetailResponse, type TripUpdateResponse } from "@/services/trip-api"

type ErrorKind = "forbidden" | "notFound" | "generic"

interface LoadError {
  kind: ErrorKind
  message: string
  code: string
}

const MODULES = [
  {
    key: "itinerary",
    href: "itinerary",
    icon: CalendarRange,
  },
  {
    key: "budget",
    href: "budget",
    icon: Wallet,
  },
  {
    key: "ai",
    href: "ai",
    icon: Bot,
  },
] as const

function classifyError(error: ApiError): ErrorKind {
  if (error.status === 403 || error.code === "ERR-003") {
    return "forbidden"
  }
  if (error.status === 404 || error.code === "ERR-002") {
    return "notFound"
  }
  return "generic"
}

export default function TripDetailPage({ id }: { id: string }) {
  const { locale, t } = useI18n()
  const numericId = /^\d+$/.test(id) ? Number(id) : null
  const [trip, setTrip] = useState<TripDetailResponse | null>(null)
  const [isLoading, setIsLoading] = useState(numericId !== null)
  const [loadError, setLoadError] = useState<LoadError | null>(
    numericId === null
      ? { kind: "notFound", message: t("tripDetail.notFoundDescription"), code: "ERR-002" }
      : null
  )
  const [reloadKey, setReloadKey] = useState(0)
  const [isEditOpen, setIsEditOpen] = useState(false)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const [activitiesOutsideCount, setActivitiesOutsideCount] = useState(0)

  useEffect(() => {
    if (numericId === null) {
      return
    }
    let cancelled = false

    tripApi
      .getTripDetail(numericId)
      .then((response) => {
        if (cancelled) {
          return
        }
        setTrip(response)
        setLoadError(null)
        setIsLoading(false)
      })
      .catch((error: unknown) => {
        if (cancelled) {
          return
        }
        if (error instanceof ApiError) {
          setLoadError({
            kind: classifyError(error),
            message: error.message,
            code: error.code,
          })
        } else {
          setLoadError({
            kind: "generic",
            message: t("common.error"),
            code: "ERR-UNKNOWN",
          })
        }
        setIsLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [numericId, reloadKey, t])

  const handleOpenEdit = () => {
    setSuccessMessage(null)
    setIsEditOpen(true)
  }

  const handleUpdated = (updated: TripUpdateResponse) => {
    setTrip((prev) => {
      if (!prev) {
        return prev
      }
      const durationDays =
        Math.round(
          (Date.parse(updated.endDate) - Date.parse(updated.startDate)) / 86_400_000
        ) + 1
      return {
        id: updated.id,
        userId: updated.userId,
        destinationId: updated.destinationId,
        destinationName: updated.destinationName,
        name: updated.name,
        origin: updated.origin,
        startDate: updated.startDate,
        endDate: updated.endDate,
        budget: updated.budget,
        currency: updated.currency,
        numberOfPeople: updated.numberOfPeople,
        travelStyle: updated.travelStyle,
        timezone: updated.timezone,
        status: updated.status,
        createdAt: updated.createdAt,
        updatedAt: updated.updatedAt,
        durationDays,
        destination: prev.destinationId === updated.destinationId ? prev.destination : null,
      }
    })
    setActivitiesOutsideCount(updated.activitiesOutsideTripCount)
    setSuccessMessage(t("tripEdit.success"))
    setIsEditOpen(false)
  }

  const handleRetry = () => {
    if (numericId === null) {
      return
    }
    setIsLoading(true)
    setLoadError(null)
    setReloadKey((prev) => prev + 1)
  }

  return (
    <div className="flex flex-col gap-6">
      <Link
        href="/dashboard"
        className="inline-flex min-h-[44px] w-fit items-center gap-2 rounded-xl px-1 text-sm font-medium text-muted-foreground transition-colors motion-reduce:transition-none hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
      >
        <ArrowLeft aria-hidden="true" className="size-4 shrink-0" />
        {t("tripDetail.backToDashboard")}
      </Link>

      {isLoading && (
        <div role="status" aria-live="polite" className="flex flex-col gap-4">
          <span className="sr-only">{t("tripDetail.loading")}</span>
          <div
            aria-hidden="true"
            className="h-9 w-2/3 max-w-md rounded-lg bg-muted motion-safe:animate-pulse motion-reduce:animate-none"
          />
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {Array.from({ length: 6 }).map((_, index) => (
              <div
                key={index}
                aria-hidden="true"
                className="flex flex-col gap-3 rounded-3xl border border-border bg-card p-6 motion-safe:animate-pulse motion-reduce:animate-none"
              >
                <div className="h-4 w-1/3 rounded-md bg-muted" />
                <div className="h-6 w-2/3 rounded-md bg-muted" />
              </div>
            ))}
          </div>
        </div>
      )}

      {!isLoading && loadError && loadError.kind === "forbidden" && (
        <div
          role="alert"
          className="flex flex-col items-start gap-3 rounded-3xl border border-destructive/40 bg-destructive/10 p-6 text-destructive"
        >
          <div className="flex items-center gap-2">
            <ShieldAlert aria-hidden="true" className="size-5 shrink-0" />
            <h1 className="font-heading text-xl font-semibold">
              {t("tripDetail.forbiddenTitle")}
            </h1>
          </div>
          <p className="text-sm text-foreground">{t("tripDetail.forbiddenDescription")}</p>
          <p className="text-xs tabular-nums">{t("tripDetail.errorCode", { code: loadError.code })}</p>
          <Button asChild className="min-h-[44px]">
            <Link href="/dashboard">{t("tripDetail.backToDashboard")}</Link>
          </Button>
        </div>
      )}

      {!isLoading && loadError && loadError.kind === "notFound" && (
        <div
          role="alert"
          className="flex flex-col items-center gap-3 rounded-3xl border border-dashed border-border bg-card px-6 py-12 text-center"
        >
          <SearchX aria-hidden="true" className="size-10 text-primary" />
          <h1 className="font-heading text-xl font-semibold">{t("tripDetail.notFoundTitle")}</h1>
          <p className="max-w-md text-sm text-muted-foreground">
            {t("tripDetail.notFoundDescription")}
          </p>
          <p className="text-xs text-muted-foreground tabular-nums">
            {t("tripDetail.errorCode", { code: loadError.code })}
          </p>
          <Button asChild className="mt-2 min-h-[44px]">
            <Link href="/dashboard">{t("tripDetail.backToDashboard")}</Link>
          </Button>
        </div>
      )}

      {!isLoading && loadError && loadError.kind === "generic" && (
        <div
          role="alert"
          className="flex flex-col items-start gap-3 rounded-3xl border border-destructive/40 bg-destructive/10 p-6 text-destructive"
        >
          <div className="flex items-center gap-2">
            <AlertTriangle aria-hidden="true" className="size-5 shrink-0" />
            <h1 className="font-heading text-lg font-semibold">{t("tripDetail.errorTitle")}</h1>
          </div>
          <p className="text-sm">{loadError.message}</p>
          <p className="text-xs tabular-nums">{t("tripDetail.errorCode", { code: loadError.code })}</p>
          <Button type="button" variant="outline" className="min-h-[44px]" onClick={handleRetry}>
            <RotateCw aria-hidden="true" />
            {t("common.retry")}
          </Button>
        </div>
      )}

      {!isLoading && !loadError && trip && (
        <>
          {successMessage && (
            <div
              role="status"
              className="flex items-center gap-2 rounded-2xl border border-primary/30 bg-secondary px-4 py-3 text-sm font-medium text-secondary-foreground"
            >
              <CheckCircle2 aria-hidden="true" className="size-4 shrink-0" />
              <span>{successMessage}</span>
            </div>
          )}

          {activitiesOutsideCount > 0 && (
            <div
              role="alert"
              className="flex items-start gap-2.5 rounded-2xl border border-accent/60 bg-accent/15 px-4 py-3 text-sm text-foreground"
            >
              <AlertTriangle aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-accent" />
              <span>
                {t("tripEdit.activitiesOutsideWarning", { count: activitiesOutsideCount })}
              </span>
            </div>
          )}

          <header className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
            <div className="min-w-0">
              <p className="text-sm text-muted-foreground">{t("pages.tripDetailTitle")}</p>
              <h1 className="mt-1 font-heading text-3xl leading-tight font-semibold break-words">
                {trip.name}
              </h1>
              {trip.destinationName && (
                <p className="mt-1 flex items-center gap-1.5 text-sm text-muted-foreground">
                  <MapPin aria-hidden="true" className="size-4 shrink-0 text-primary" />
                  <span>{trip.destinationName}</span>
                </p>
              )}
            </div>
            <div className="flex flex-wrap items-center gap-2 self-start">
              <TripStatusBadge status={trip.status} />
              <Button
                type="button"
                variant="outline"
                onClick={handleOpenEdit}
                className="min-h-[44px]"
              >
                <Pencil aria-hidden="true" className="size-4" />
                <span>{t("tripEdit.editButton")}</span>
              </Button>
            </div>
          </header>

          {isEditOpen && (
            <EditTripDialog
              trip={trip}
              open
              onClose={() => setIsEditOpen(false)}
              onUpdated={handleUpdated}
            />
          )}

          <section aria-labelledby="trip-overview-heading" className="flex flex-col gap-3">
            <h2 id="trip-overview-heading" className="font-heading text-xl font-semibold">
              {t("tripDetail.sections.overview")}
            </h2>
            <Card className="rounded-3xl border-border bg-card">
              <CardContent>
                <dl className="grid grid-cols-1 gap-x-6 gap-y-5 sm:grid-cols-2 lg:grid-cols-3">
                  <div className="flex flex-col gap-1">
                    <dt className="flex items-center gap-2 text-sm text-muted-foreground">
                      <MapPin aria-hidden="true" className="size-4 shrink-0 text-primary" />
                      {t("tripDetail.fields.route")}
                    </dt>
                    <dd className="text-base font-medium break-words text-foreground">
                      {trip.origin || trip.destinationName ? (
                        <>
                          <span className={trip.origin ? undefined : "text-muted-foreground"}>
                            {trip.origin ?? t("tripDetail.fields.originFallback")}
                          </span>
                          <span aria-hidden="true" className="mx-2 text-muted-foreground">
                            →
                          </span>
                          <span className={trip.destinationName ? undefined : "text-muted-foreground"}>
                            {trip.destinationName ?? t("tripDetail.fields.destinationFallback")}
                          </span>
                        </>
                      ) : (
                        <span className="text-muted-foreground">
                          {t("tripDetail.fields.notProvided")}
                        </span>
                      )}
                    </dd>
                  </div>

                  <div className="flex flex-col gap-1">
                    <dt className="flex items-center gap-2 text-sm text-muted-foreground">
                      <CalendarDays aria-hidden="true" className="size-4 shrink-0 text-primary" />
                      {t("tripDetail.fields.dateRange")}
                    </dt>
                    <dd className="text-base font-medium text-foreground">
                      <span className="tabular-nums">
                        {formatDate(trip.startDate, locale)} – {formatDate(trip.endDate, locale)}
                      </span>
                      <span className="mt-1 flex items-center gap-1.5 text-sm text-muted-foreground">
                        <Clock aria-hidden="true" className="size-3.5 shrink-0" />
                        <span className="tabular-nums">
                          {t("tripDetail.fields.duration", { count: trip.durationDays })}
                        </span>
                      </span>
                    </dd>
                  </div>

                  <div className="flex flex-col gap-1">
                    <dt className="flex items-center gap-2 text-sm text-muted-foreground">
                      <Users aria-hidden="true" className="size-4 shrink-0 text-primary" />
                      {t("tripDetail.fields.people")}
                    </dt>
                    <dd className="text-base font-medium tabular-nums text-foreground">
                      {t("tripDetail.fields.peopleValue", { count: trip.numberOfPeople })}
                    </dd>
                  </div>

                  <div className="flex flex-col gap-1">
                    <dt className="flex items-center gap-2 text-sm text-muted-foreground">
                      <Wallet aria-hidden="true" className="size-4 shrink-0 text-primary" />
                      {t("tripDetail.fields.budget")}
                    </dt>
                    <dd className="text-base font-medium tabular-nums break-words text-foreground">
                      {formatCurrencyVND(trip.budget, locale)}
                    </dd>
                  </div>

                  <div className="flex flex-col gap-1">
                    <dt className="flex items-center gap-2 text-sm text-muted-foreground">
                      <Sparkles aria-hidden="true" className="size-4 shrink-0 text-primary" />
                      {t("tripDetail.fields.travelStyle")}
                    </dt>
                    <dd className="text-base font-medium break-words text-foreground">
                      {trip.travelStyle ?? (
                        <span className="text-muted-foreground">
                          {t("tripDetail.fields.notProvided")}
                        </span>
                      )}
                    </dd>
                  </div>

                  <div className="flex flex-col gap-1">
                    <dt className="flex items-center gap-2 text-sm text-muted-foreground">
                      <Clock aria-hidden="true" className="size-4 shrink-0 text-primary" />
                      {t("tripDetail.fields.timezone")}
                    </dt>
                    <dd className="text-base font-medium break-words text-foreground">
                      {trip.timezone}
                    </dd>
                  </div>
                </dl>
              </CardContent>
            </Card>
          </section>

          <section aria-labelledby="trip-modules-heading" className="flex flex-col gap-3">
            <h2 id="trip-modules-heading" className="font-heading text-xl font-semibold">
              {t("tripDetail.sections.modules")}
            </h2>
            <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
              {MODULES.map(({ key, href, icon: Icon }) => (
                <Link
                  key={key}
                  href={`/trips/${trip.id}/${href}`}
                  className="group block h-full rounded-3xl focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
                >
                  <Card className="h-full rounded-3xl border-border bg-card shadow-sm transition-colors motion-reduce:transition-none group-hover:border-primary/50">
                    <CardHeader className="gap-2">
                      <span className="flex size-11 items-center justify-center rounded-2xl bg-secondary text-secondary-foreground">
                        <Icon aria-hidden="true" className="size-5" />
                      </span>
                      <CardTitle className="font-heading text-lg">
                        {t(`tripDetail.modules.${key}.title`)}
                      </CardTitle>
                      <CardDescription>{t(`tripDetail.modules.${key}.description`)}</CardDescription>
                    </CardHeader>
                    <CardContent>
                      <span className="inline-flex min-h-[44px] items-center gap-1.5 text-sm font-medium text-primary group-hover:underline">
                        {t(`tripDetail.modules.${key}.action`)}
                        <ArrowRight
                          aria-hidden="true"
                          className="size-4 transition-transform motion-reduce:transition-none group-hover:translate-x-0.5"
                        />
                      </span>
                    </CardContent>
                  </Card>
                </Link>
              ))}
            </div>
          </section>
        </>
      )}
    </div>
  )
}
