import { useEffect, useMemo, useState } from "react"
import {
  AlertTriangle,
  ArrowLeft,
  BadgeCheck,
  Clock,
  ImageOff,
  MapPin,
  MapPinOff,
  RotateCw,
  SearchX,
  Sparkles,
  Wallet,
} from "lucide-react"
import { Link } from "wouter"

import MapView, { type MapPoint } from "@/components/map/MapView"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { useI18n } from "@/i18n/useI18n"
import { formatCurrencyVND } from "@/lib/formatters"
import { ApiError } from "@/services/api-client"
import {
  destinationApi,
  type DestinationDetail,
  type PlaceSummary,
} from "@/services/destination-api"

const SKELETON_BLOCKS = 3

interface LoadError {
  message: string
  code: string
}

interface DetailResult {
  id: number
  detail: DestinationDetail | null
  notFound: boolean
  error: LoadError | null
}

function isValidCoordinate(lat: number | null, lng: number | null): boolean {
  return (
    typeof lat === "number" &&
    typeof lng === "number" &&
    Number.isFinite(lat) &&
    Number.isFinite(lng) &&
    lat >= -90 &&
    lat <= 90 &&
    lng >= -180 &&
    lng <= 180
  )
}

function parseDestinationId(rawId: string): number | null {
  if (!/^\d+$/.test(rawId)) {
    return null
  }
  const parsed = Number(rawId)
  return Number.isSafeInteger(parsed) && parsed > 0 ? parsed : null
}

function HeroImage({ name, imageUrl }: { name: string; imageUrl: string | null }) {
  const { t } = useI18n()
  const [imageFailed, setImageFailed] = useState(false)
  const showImage = Boolean(imageUrl) && !imageFailed

  return (
    <div className="relative aspect-[16/9] w-full overflow-hidden bg-secondary sm:aspect-[21/9]">
      {showImage ? (
        <img
          src={imageUrl ?? undefined}
          alt={t("destinationDetail.hero.imageAlt", { name })}
          loading="lazy"
          className="h-full w-full object-cover"
          onError={() => setImageFailed(true)}
        />
      ) : (
        <div
          role="img"
          aria-label={t("destinationDetail.hero.noImage")}
          className="flex h-full w-full items-center justify-center text-muted-foreground"
        >
          <ImageOff aria-hidden="true" className="size-10" />
        </div>
      )}
    </div>
  )
}

function PlaceCard({ place }: { place: PlaceSummary }) {
  const { locale, t } = useI18n()
  const hasCost = place.estimatedCost !== null

  return (
    <Card className="rounded-2xl border-border bg-card shadow-sm">
      <CardHeader className="flex flex-col gap-2">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <CardTitle className="font-heading text-lg leading-tight break-words">
            {place.name}
          </CardTitle>
          <Badge
            variant={place.isVerified ? "secondary" : "outline"}
            className="gap-1.5"
          >
            {place.isVerified ? (
              <BadgeCheck aria-hidden="true" className="size-3.5" />
            ) : (
              <AlertTriangle aria-hidden="true" className="size-3.5" />
            )}
            {place.isVerified
              ? t("destinationDetail.place.verified")
              : t("destinationDetail.place.unverified")}
          </Badge>
        </div>
        {place.category && (
          <p className="text-xs font-medium tracking-wide text-muted-foreground uppercase">
            {place.category}
          </p>
        )}
      </CardHeader>
      <CardContent className="flex flex-col gap-3 text-sm">
        {place.description && (
          <p className="text-muted-foreground">{place.description}</p>
        )}
        <dl className="flex flex-col gap-2">
          {place.address && (
            <div className="flex items-start gap-2">
              <dt className="sr-only">
                {t("destinationDetail.place.addressLabel")}
              </dt>
              <MapPin
                aria-hidden="true"
                className="mt-0.5 size-4 shrink-0 text-primary"
              />
              <dd className="text-foreground">{place.address}</dd>
            </div>
          )}
          {place.openingHours && (
            <div className="flex items-start gap-2">
              <dt className="sr-only">
                {t("destinationDetail.place.openingHoursLabel")}
              </dt>
              <Clock
                aria-hidden="true"
                className="mt-0.5 size-4 shrink-0 text-primary"
              />
              <dd className="text-foreground tabular-nums">
                {place.openingHours}
              </dd>
            </div>
          )}
          {hasCost && place.estimatedCost !== null && (
            <div className="flex items-start gap-2">
              <dt className="sr-only">
                {t("destinationDetail.place.estimatedCostLabel")}
              </dt>
              <Wallet
                aria-hidden="true"
                className="mt-0.5 size-4 shrink-0 text-primary"
              />
              <dd className="text-foreground tabular-nums">
                {formatCurrencyVND(place.estimatedCost, locale)}
              </dd>
            </div>
          )}
        </dl>
      </CardContent>
    </Card>
  )
}

export default function DestinationDetailPage({ id }: { id: string }) {
  const { t } = useI18n()
  const destinationId = useMemo(() => parseDestinationId(id), [id])
  const [result, setResult] = useState<DetailResult | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  const hasInvalidId = destinationId === null

  useEffect(() => {
    if (destinationId === null) {
      return
    }

    let cancelled = false

    destinationApi
      .getDestinationDetail(destinationId)
      .then((response) => {
        if (cancelled) {
          return
        }
        setResult({
          id: destinationId,
          detail: response,
          notFound: false,
          error: null,
        })
      })
      .catch((error: unknown) => {
        if (cancelled) {
          return
        }
        if (error instanceof ApiError) {
          setResult({
            id: destinationId,
            detail: null,
            notFound: error.status === 404,
            error:
              error.status === 404
                ? null
                : { message: error.message, code: error.code },
          })
        } else {
          setResult({
            id: destinationId,
            detail: null,
            notFound: false,
            error: { message: t("common.error"), code: "ERR-UNKNOWN" },
          })
        }
      })

    return () => {
      cancelled = true
    }
  }, [destinationId, reloadKey, t])

  const isLoading =
    !hasInvalidId && (result === null || result.id !== destinationId)
  const detail = result?.detail ?? null
  const notFound = result?.notFound ?? false
  const loadError = result?.error ?? null

  const handleRetry = () => {
    setResult(null)
    setReloadKey((prev) => prev + 1)
  }

  const backLink = (
    <Button asChild variant="outline" className="min-h-[44px] self-start">
      <Link href="/explore">
        <ArrowLeft aria-hidden="true" />
        {t("destinationDetail.backToExplore")}
      </Link>
    </Button>
  )

  if (hasInvalidId) {
    return (
      <div className="flex flex-col gap-4">
        {backLink}
        <div className="flex flex-col items-center gap-3 rounded-3xl border border-dashed border-border bg-card px-6 py-12 text-center">
          <SearchX aria-hidden="true" className="size-10 text-primary" />
          <h1 className="font-heading text-2xl font-semibold">
            {t("destinationDetail.notFoundTitle")}
          </h1>
          <p className="max-w-md text-sm text-muted-foreground">
            {t("destinationDetail.notFoundDescription")}
          </p>
        </div>
      </div>
    )
  }

  if (isLoading) {
    return (
      <div role="status" aria-live="polite" className="flex flex-col gap-4">
        <span className="sr-only">{t("destinationDetail.loading")}</span>
        <div
          aria-hidden="true"
          className="h-11 w-44 rounded-xl bg-muted motion-safe:animate-pulse motion-reduce:animate-none"
        />
        {Array.from({ length: SKELETON_BLOCKS }).map((_, index) => (
          <div
            key={index}
            aria-hidden="true"
            className="flex flex-col gap-3 overflow-hidden rounded-3xl border border-border bg-card motion-safe:animate-pulse motion-reduce:animate-none"
          >
            <div className="h-48 w-full bg-muted sm:h-64" />
            <div className="flex flex-col gap-2 p-5">
              <div className="h-7 w-1/2 rounded-md bg-muted" />
              <div className="h-4 w-full rounded-md bg-muted" />
              <div className="h-4 w-2/3 rounded-md bg-muted" />
            </div>
          </div>
        ))}
      </div>
    )
  }

  if (notFound) {
    return (
      <div className="flex flex-col gap-4">
        {backLink}
        <div className="flex flex-col items-center gap-3 rounded-3xl border border-dashed border-border bg-card px-6 py-12 text-center">
          <SearchX aria-hidden="true" className="size-10 text-primary" />
          <h1 className="font-heading text-2xl font-semibold">
            {t("destinationDetail.notFoundTitle")}
          </h1>
          <p className="max-w-md text-sm text-muted-foreground">
            {t("destinationDetail.notFoundDescription")}
          </p>
        </div>
      </div>
    )
  }

  if (loadError || !detail) {
    return (
      <div className="flex flex-col gap-4">
        {backLink}
        <div
          role="alert"
          className="flex flex-col items-start gap-3 rounded-3xl border border-destructive/40 bg-destructive/10 p-6 text-destructive"
        >
          <div className="flex items-center gap-2">
            <AlertTriangle aria-hidden="true" className="size-5 shrink-0" />
            <p className="font-heading text-lg font-semibold">
              {t("destinationDetail.errorTitle")}
            </p>
          </div>
          <p className="text-sm">{loadError?.message ?? t("common.error")}</p>
          <p className="text-xs tabular-nums">
            {t("destinationDetail.errorCode", {
              code: loadError?.code ?? "ERR-UNKNOWN",
            })}
          </p>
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
      </div>
    )
  }

  const hasDestinationCoordinates = isValidCoordinate(
    detail.latitude,
    detail.longitude
  )
  const points: MapPoint[] = []
  if (hasDestinationCoordinates) {
    points.push({
      id: `destination-${detail.id}`,
      lat: detail.latitude,
      lng: detail.longitude,
      label: detail.name,
      order: 1,
      subtitle: detail.region ?? detail.country ?? undefined,
    })
  }
  const placesWithCoordinates = detail.places.filter((place) =>
    isValidCoordinate(place.latitude, place.longitude)
  )
  if (hasDestinationCoordinates) {
    placesWithCoordinates.forEach((place, index) => {
      points.push({
        id: `place-${place.id}`,
        lat: place.latitude,
        lng: place.longitude,
        label: place.name,
        order: index + 2,
        subtitle: place.address ?? undefined,
      })
    })
  }

  return (
    <div className="flex flex-col gap-6">
      {backLink}

      <Card className="gap-0 overflow-hidden rounded-3xl border-border bg-card py-0 shadow-sm">
        <HeroImage name={detail.name} imageUrl={detail.imageUrl} />
        <div className="flex flex-col gap-4 p-5 sm:p-6">
          <div className="flex flex-col gap-2">
            <h1 className="font-heading text-3xl leading-tight font-semibold break-words">
              {detail.name}
            </h1>
            <div className="flex flex-wrap items-center gap-2">
              {detail.country && (
                <Badge variant="secondary">{detail.country}</Badge>
              )}
              {detail.region && <Badge variant="outline">{detail.region}</Badge>}
            </div>
          </div>
          {detail.description && (
            <p className="max-w-3xl text-sm leading-relaxed text-muted-foreground">
              {detail.description}
            </p>
          )}
          <Button asChild className="min-h-[44px] self-start">
            <Link href={`/trips/new?destinationId=${detail.id}`}>
              <Sparkles aria-hidden="true" />
              {t("destinationDetail.cta")}
            </Link>
          </Button>
        </div>
      </Card>

      <section
        aria-labelledby="destination-map-heading"
        className="flex flex-col gap-3"
      >
        <h2
          id="destination-map-heading"
          className="font-heading text-xl font-semibold"
        >
          {t("destinationDetail.sections.map")}
        </h2>
        {hasDestinationCoordinates ? (
          <div className="h-80 sm:h-96">
            <MapView
              points={points}
              emptyMessage={t("destinationDetail.mapEmpty")}
            />
          </div>
        ) : (
          <div className="flex flex-col items-center gap-2 rounded-3xl border border-dashed border-border bg-card px-6 py-10 text-center text-muted-foreground">
            <MapPinOff aria-hidden="true" className="size-8" />
            <p className="text-sm">{t("destinationDetail.mapPlaceholder")}</p>
          </div>
        )}
      </section>

      <section
        aria-labelledby="destination-places-heading"
        className="flex flex-col gap-3"
      >
        <h2
          id="destination-places-heading"
          className="font-heading text-xl font-semibold"
        >
          {t("destinationDetail.sections.places")}
        </h2>
        {detail.places.length === 0 ? (
          <div className="flex flex-col items-center gap-2 rounded-3xl border border-dashed border-border bg-card px-6 py-10 text-center">
            <MapPin aria-hidden="true" className="size-8 text-primary" />
            <p className="text-sm text-muted-foreground">
              {t("destinationDetail.placesEmpty")}
            </p>
          </div>
        ) : (
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            {detail.places.map((place) => (
              <PlaceCard key={place.id} place={place} />
            ))}
          </div>
        )}
      </section>
    </div>
  )
}
