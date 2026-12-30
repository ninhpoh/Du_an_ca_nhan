import { CalendarDays, Users, Wallet } from "lucide-react"
import { Link } from "wouter"

import { TripStatusBadge } from "@/components/TripStatusBadge"
import { Card, CardContent, CardHeader } from "@/components/ui/card"
import { useI18n } from "@/i18n/useI18n"
import { formatCurrencyVND, formatDate } from "@/lib/formatters"
import type { TripResponse } from "@/services/trip-api"

export function TripCard({ trip }: { trip: TripResponse }) {
  const { locale, t } = useI18n()
  const destination = trip.destinationName ?? trip.origin

  return (
    <Link
      href={`/trips/${trip.id}`}
      aria-label={t("dashboard.card.openLabel", { name: trip.name })}
      className="group block h-full rounded-3xl focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
    >
      <Card className="h-full rounded-3xl border-border bg-card shadow-sm transition-colors motion-reduce:transition-none group-hover:border-primary/50">
        <CardHeader className="flex flex-row items-start justify-between gap-3">
          <div className="min-w-0">
            <p className="font-heading text-lg leading-tight font-semibold break-words text-foreground">
              {trip.name}
            </p>
            {destination && (
              <p className="mt-1 truncate text-sm text-muted-foreground">{destination}</p>
            )}
          </div>
          <TripStatusBadge status={trip.status} />
        </CardHeader>

        <CardContent className="flex flex-col gap-3 text-sm">
          <div className="flex items-start gap-2 text-foreground">
            <CalendarDays aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-primary" />
            <span className="tabular-nums">
              {t("dashboard.card.dateRange", {
                start: formatDate(trip.startDate, locale),
                end: formatDate(trip.endDate, locale),
              })}
            </span>
          </div>

          <div className="flex items-center gap-2 text-foreground">
            <Users aria-hidden="true" className="size-4 shrink-0 text-primary" />
            <span className="tabular-nums">
              {t("dashboard.card.people", { count: trip.numberOfPeople })}
            </span>
          </div>

          <div className="flex flex-wrap items-center gap-2 text-foreground">
            <Wallet aria-hidden="true" className="size-4 shrink-0 text-primary" />
            <span className="text-muted-foreground">{t("dashboard.card.budgetLabel")}:</span>
            <span className="font-medium tabular-nums">
              {formatCurrencyVND(trip.budget, locale)}
            </span>
          </div>
        </CardContent>
      </Card>
    </Link>
  )
}
