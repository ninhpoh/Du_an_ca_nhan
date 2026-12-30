import {
  CalendarClock,
  CheckCircle2,
  CircleDot,
  Pencil,
  XCircle,
  type LucideIcon,
} from "lucide-react"

import { Badge } from "@/components/ui/badge"
import { useI18n } from "@/i18n/useI18n"
import type { TranslationKey } from "@/i18n/types"
import { cn } from "@/lib/utils"

interface StatusMeta {
  labelKey: TranslationKey
  icon: LucideIcon
  className: string
}

const STATUS_META: Record<string, StatusMeta> = {
  DRAFT: {
    labelKey: "dashboard.statuses.DRAFT",
    icon: Pencil,
    className: "border-border bg-muted text-foreground",
  },
  PLANNED: {
    labelKey: "dashboard.statuses.PLANNED",
    icon: CalendarClock,
    className: "border-primary/30 bg-secondary text-secondary-foreground",
  },
  COMPLETED: {
    labelKey: "dashboard.statuses.COMPLETED",
    icon: CheckCircle2,
    className: "border-primary/30 bg-primary text-primary-foreground",
  },
  CANCELLED: {
    labelKey: "dashboard.statuses.CANCELLED",
    icon: XCircle,
    className: "border-destructive/40 bg-destructive/10 text-destructive",
  },
}

const UNKNOWN_STATUS_META: StatusMeta = {
  labelKey: "dashboard.statuses.UNKNOWN",
  icon: CircleDot,
  className: "border-border bg-muted text-muted-foreground",
}

export function TripStatusBadge({
  status,
  className,
}: {
  status: string
  className?: string
}) {
  const { t } = useI18n()
  const meta = STATUS_META[status] ?? UNKNOWN_STATUS_META
  const StatusIcon = meta.icon

  return (
    <Badge variant="outline" className={cn("shrink-0 gap-1", meta.className, className)}>
      <StatusIcon aria-hidden="true" />
      <span>{t(meta.labelKey)}</span>
    </Badge>
  )
}
