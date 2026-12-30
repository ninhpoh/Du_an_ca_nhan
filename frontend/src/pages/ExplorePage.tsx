import { useEffect, useState, type FormEvent } from "react"
import {
  AlertTriangle,
  ChevronLeft,
  ChevronRight,
  ImageOff,
  MapPin,
  RotateCw,
  Search,
  SearchX,
  Sparkles,
} from "lucide-react"
import { Link } from "wouter"

import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { useI18n } from "@/i18n/useI18n"
import type { TranslationKey } from "@/i18n/types"
import { cn } from "@/lib/utils"
import { ApiError } from "@/services/api-client"
import {
  destinationApi,
  type DestinationSearchResponse,
  type DestinationSummary,
} from "@/services/destination-api"

const PAGE_SIZE = 12
const SKELETON_COUNT = 6
const DEBOUNCE_MS = 300
const VIETNAM_FILTER_VALUE = "Việt Nam"

const COUNTRY_FILTERS: readonly { value: string; labelKey: TranslationKey }[] = [
  { value: "", labelKey: "explore.filters.all" },
  { value: VIETNAM_FILTER_VALUE, labelKey: "explore.filters.vietnam" },
]

interface LoadError {
  message: string
  code: string
}

function DestinationCard({ destination }: { destination: DestinationSummary }) {
  const { t } = useI18n()
  const [imageFailed, setImageFailed] = useState(false)
  const showImage = Boolean(destination.imageUrl) && !imageFailed
  const regionLabel = destination.region ?? destination.country
  const planHref =
    destination.id !== null
      ? `/trips/new?destinationId=${destination.id}`
      : `/trips/new?destinationName=${encodeURIComponent(destination.name)}`

  return (
    <Card className="group h-full gap-0 overflow-hidden rounded-3xl border-border bg-card py-0 shadow-sm transition-colors motion-reduce:transition-none hover:border-primary/50">
      <div className="relative aspect-[16/9] w-full overflow-hidden bg-secondary">
        {showImage ? (
          <img
            src={destination.imageUrl ?? undefined}
            alt={t("explore.card.imageAlt", { name: destination.name })}
            loading="lazy"
            className="h-full w-full object-cover transition-transform motion-reduce:transition-none group-hover:scale-105"
            onError={() => setImageFailed(true)}
          />
        ) : (
          <div
            role="img"
            aria-label={t("explore.card.noImage")}
            className="flex h-full w-full items-center justify-center text-muted-foreground"
          >
            <ImageOff aria-hidden="true" className="size-8" />
          </div>
        )}
        <div className="absolute top-3 left-3 flex flex-wrap gap-1.5">
          {(destination.country ?? destination.region) && (
            <Badge variant="secondary">
              {destination.country ?? destination.region}
            </Badge>
          )}
          {destination.source === "STADIA" && (
            <Badge variant="outline" className="bg-card/90">
              {t("explore.card.externalSource")}
            </Badge>
          )}
        </div>
      </div>

      <CardHeader className="gap-1.5 px-5 pt-4 pb-0">
        <CardTitle className="font-heading text-lg leading-tight break-words">
          {destination.id !== null ? (
            <Link
              href={`/destinations/${destination.id}`}
              className="rounded-sm hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
            >
              {destination.name}
            </Link>
          ) : (
            destination.name
          )}
        </CardTitle>
        {regionLabel && (
          <p className="flex items-center gap-1.5 text-sm text-muted-foreground">
            <MapPin aria-hidden="true" className="size-4 shrink-0 text-primary" />
            <span>{regionLabel}</span>
          </p>
        )}
      </CardHeader>

      <CardContent className="flex flex-1 flex-col gap-4 px-5 pt-3 pb-5">
        {destination.description && (
          <p className="line-clamp-2 text-sm text-muted-foreground">
            {destination.description}
          </p>
        )}
        <div className="mt-auto flex flex-wrap items-center gap-2">
          <Button asChild className="min-h-[44px]">
            <Link href={planHref}>
              <Sparkles aria-hidden="true" />
              {t("explore.card.planCta")}
            </Link>
          </Button>
          {destination.id !== null && (
            <Button asChild variant="outline" className="min-h-[44px]">
              <Link
                href={`/destinations/${destination.id}`}
                aria-label={t("explore.card.openLabel", { name: destination.name })}
              >
                {t("explore.card.viewDetails")}
              </Link>
            </Button>
          )}
        </div>
      </CardContent>
    </Card>
  )
}

export default function ExplorePage() {
  const { t } = useI18n()
  const [inputValue, setInputValue] = useState("")
  const [debouncedQuery, setDebouncedQuery] = useState("")
  const [country, setCountry] = useState("")
  const [page, setPage] = useState(0)
  const [data, setData] = useState<DestinationSearchResponse | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [loadError, setLoadError] = useState<LoadError | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    const timer = window.setTimeout(() => {
      const trimmed = inputValue.trim()
      if (trimmed === debouncedQuery) {
        return
      }
      setIsLoading(true)
      setLoadError(null)
      setDebouncedQuery(trimmed)
      setPage(0)
    }, DEBOUNCE_MS)

    return () => window.clearTimeout(timer)
  }, [inputValue, debouncedQuery])

  useEffect(() => {
    let cancelled = false

    destinationApi
      .searchDestinations({
        ...(debouncedQuery ? { q: debouncedQuery } : {}),
        ...(country ? { country } : {}),
        page,
        size: PAGE_SIZE,
      })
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
        setData(null)
        setIsLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [debouncedQuery, country, page, reloadKey, t])

  const startLoading = () => {
    setIsLoading(true)
    setLoadError(null)
  }

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const trimmed = inputValue.trim()
    if (trimmed === debouncedQuery) {
      startLoading()
      if (page === 0) {
        setReloadKey((prev) => prev + 1)
      } else {
        setPage(0)
      }
      return
    }
    startLoading()
    setDebouncedQuery(trimmed)
    setPage(0)
  }

  const handleCountryChange = (next: string) => {
    if (next === country) {
      return
    }
    startLoading()
    setCountry(next)
    setPage(0)
  }

  const handleClearFilters = () => {
    startLoading()
    setInputValue("")
    setDebouncedQuery("")
    setCountry("")
    setPage(0)
    setReloadKey((prev) => prev + 1)
  }

  const handleRetry = () => {
    startLoading()
    setReloadKey((prev) => prev + 1)
  }

  const totalPages = data ? Math.ceil(data.totalElements / data.size) : 0

  const handlePrevPage = () => {
    if (page <= 0) {
      return
    }
    startLoading()
    setPage((prev) => prev - 1)
  }

  const handleNextPage = () => {
    if (page >= totalPages - 1) {
      return
    }
    startLoading()
    setPage((prev) => prev + 1)
  }

  const items = data?.items ?? []

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-col gap-1">
        <h1 className="font-heading text-3xl font-semibold">{t("explore.title")}</h1>
        <p className="max-w-2xl text-sm text-muted-foreground">{t("explore.subtitle")}</p>
      </div>

      <section aria-label={t("explore.searchLabel")} className="flex flex-col gap-4">
        <form onSubmit={handleSubmit} noValidate className="flex flex-col gap-2 sm:flex-row">
          <div className="flex min-w-0 flex-1 flex-col gap-1.5">
            <label
              htmlFor="explore-search"
              className="text-sm font-medium text-foreground"
            >
              {t("explore.searchLabel")}
            </label>
            <div className="relative">
              <Search
                aria-hidden="true"
                className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
              />
              <Input
                id="explore-search"
                name="q"
                type="search"
                value={inputValue}
                placeholder={t("explore.searchPlaceholder")}
                onChange={(event) => setInputValue(event.target.value)}
                className="h-11 pl-9"
              />
            </div>
          </div>
          <Button type="submit" className="min-h-[44px] sm:mt-6">
            <Search aria-hidden="true" />
            {t("explore.searchButton")}
          </Button>
        </form>

        <div
          role="group"
          aria-label={t("explore.filterLabel")}
          className="flex flex-wrap items-center gap-2"
        >
          {COUNTRY_FILTERS.map((filter) => {
            const active = filter.value === country
            return (
              <button
                key={filter.labelKey}
                type="button"
                aria-pressed={active}
                onClick={() => handleCountryChange(filter.value)}
                className={cn(
                  "inline-flex min-h-[44px] items-center justify-center rounded-xl border px-3.5 py-2 text-sm font-medium transition-colors motion-reduce:transition-none focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
                  active
                    ? "border-primary bg-primary text-primary-foreground"
                    : "border-border bg-card text-foreground hover:bg-secondary/60"
                )}
              >
                {t(filter.labelKey)}
              </button>
            )
          })}
        </div>
      </section>

      {isLoading && (
        <div role="status" aria-live="polite" className="flex flex-col gap-4">
          <span className="sr-only">{t("explore.loading")}</span>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">
            {Array.from({ length: SKELETON_COUNT }).map((_, index) => (
              <div
                key={index}
                aria-hidden="true"
                className="flex flex-col gap-3 overflow-hidden rounded-3xl border border-border bg-card motion-safe:animate-pulse motion-reduce:animate-none"
              >
                <div className="aspect-[16/9] w-full bg-muted" />
                <div className="flex flex-col gap-2 px-5 pb-5">
                  <div className="h-5 w-2/3 rounded-md bg-muted" />
                  <div className="h-4 w-1/2 rounded-md bg-muted" />
                  <div className="h-4 w-full rounded-md bg-muted" />
                  <div className="mt-2 h-11 w-32 rounded-md bg-muted" />
                </div>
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
            <p className="font-heading text-lg font-semibold">{t("explore.errorTitle")}</p>
          </div>
          <p className="text-sm">{loadError.message}</p>
          <p className="text-xs tabular-nums">
            {t("explore.errorCode", { code: loadError.code })}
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
      )}

      {!isLoading && !loadError && data?.externalDegraded && (
        <div
          role="status"
          className="flex items-start gap-2.5 rounded-2xl border border-accent/60 bg-accent/15 px-4 py-3 text-sm text-foreground"
        >
          <AlertTriangle aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-accent" />
          <span>{t("explore.degradedNotice")}</span>
        </div>
      )}

      {!isLoading && !loadError && items.length === 0 && (
        <div className="flex flex-col items-center gap-3 rounded-3xl border border-dashed border-border bg-card px-6 py-12 text-center">
          <SearchX aria-hidden="true" className="size-10 text-primary" />
          <h2 className="font-heading text-xl font-semibold">{t("explore.emptyTitle")}</h2>
          <p className="max-w-md text-sm text-muted-foreground">
            {t("explore.emptyDescription")}
          </p>
          <Button
            type="button"
            variant="outline"
            className="mt-2 min-h-[44px]"
            onClick={handleClearFilters}
          >
            {t("explore.clearFilters")}
          </Button>
        </div>
      )}

      {!isLoading && !loadError && items.length > 0 && (
        <>
          <p className="text-sm text-muted-foreground tabular-nums" aria-live="polite">
            {t("explore.resultsCount", { count: data?.totalElements ?? items.length })}
          </p>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">
            {items.map((destination) => (
              <DestinationCard
                key={destination.id ?? `stadia-${destination.name}`}
                destination={destination}
              />
            ))}
          </div>

          {totalPages > 1 && (
            <nav
              aria-label={t("explore.pagination.label")}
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
                {t("explore.pagination.prev")}
              </Button>
              <p className="text-sm text-muted-foreground tabular-nums" aria-live="polite">
                {t("explore.pagination.pageInfo", {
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
                {t("explore.pagination.next")}
                <ChevronRight aria-hidden="true" />
              </Button>
            </nav>
          )}
        </>
      )}
    </div>
  )
}
