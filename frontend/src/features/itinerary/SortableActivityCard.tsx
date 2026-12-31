import { useSortable } from "@dnd-kit/sortable"
import {
  BadgeCheck,
  BadgeX,
  Clock,
  GripVertical,
  MapPin,
  MapPinOff,
  MoveDown,
  MoveUp,
  Pencil,
  Trash2,
} from "lucide-react"

import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import type { Locale, TranslationKey, TranslationParams } from "@/i18n/types"
import { cn } from "@/lib/utils"

export interface SortableActivityCardData {
  id: string
  backendActivityId?: number
  time: string
  duration: string
  title: string
  location: string
  estimatedCostVnd: number
  note?: string
  isVerified?: boolean
  isEstimated?: boolean
}

export interface SortableActivityCardProps {
  activity: SortableActivityCardData
  index: number
  total: number
  periodLabel: string
  formattedCost: string
  isSelected: boolean
  markerOrder?: number
  disableDrag: boolean
  canMutate: boolean
  reducedMotion: boolean
  locale: Locale
  t: (key: TranslationKey, params?: TranslationParams) => string
  registerCardRef: (el: HTMLLIElement | null) => void
  onSelect: () => void
  onMoveUp: () => void
  onMoveDown: () => void
  onEdit: () => void
  onDelete: () => void
}

export default function SortableActivityCard({
  activity,
  index,
  total,
  periodLabel,
  formattedCost,
  isSelected,
  markerOrder,
  disableDrag,
  canMutate,
  reducedMotion,
  t,
  registerCardRef,
  onSelect,
  onMoveUp,
  onMoveDown,
  onEdit,
  onDelete,
}: SortableActivityCardProps) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({
    id: activity.id,
    disabled: disableDrag,
  })

  const hasCoord = markerOrder !== undefined
  const style = {
    transform: transform
      ? `translate3d(${Math.round(transform.x)}px, ${Math.round(transform.y)}px, 0)`
      : undefined,
    transition: reducedMotion ? undefined : transition,
  }

  return (
    <li
      ref={(el) => {
        setNodeRef(el)
        registerCardRef(el)
      }}
      style={style}
      className={cn(
        "rounded-2xl border bg-card p-3 sm:p-4 transition-colors",
        isSelected
          ? "border-accent ring-2 ring-accent/40"
          : "border-border hover:border-primary/40",
        isDragging ? "z-10 opacity-85 shadow-lg" : ""
      )}
    >
      <div className="flex items-start gap-2 sm:gap-3">
        <button
          type="button"
          disabled={disableDrag}
          aria-label={t("itineraryPlanner.dragHandleAria", { title: activity.title })}
          className={cn(
            "flex min-h-[44px] min-w-[32px] shrink-0 cursor-grab touch-none items-center justify-center rounded-xl text-muted-foreground hover:bg-secondary hover:text-secondary-foreground focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none disabled:cursor-not-allowed disabled:opacity-40"
          )}
          {...attributes}
          {...listeners}
        >
          <GripVertical aria-hidden="true" className="size-4" />
        </button>

        <button
          type="button"
          onClick={onSelect}
          aria-pressed={isSelected}
          className="flex min-w-0 flex-1 items-start gap-3 rounded-xl text-left focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
        >
          <span
            className={cn(
              "mt-0.5 flex size-7 shrink-0 items-center justify-center rounded-full text-xs font-bold",
              hasCoord
                ? isSelected
                  ? "bg-accent text-accent-foreground"
                  : "bg-primary text-primary-foreground"
                : "bg-muted text-muted-foreground"
            )}
            aria-label={
              hasCoord
                ? t("itineraryPlanner.markerOrderAria", { order: markerOrder })
                : t("itineraryPlanner.markerNoCoordsAria")
            }
          >
            {hasCoord ? markerOrder : <MapPinOff aria-hidden="true" className="size-3.5" />}
          </span>

          <div className="min-w-0 flex-1">
            <div className="flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
              <span className="font-medium text-foreground">{periodLabel}</span>
              <span>·</span>
              <span className="inline-flex items-center gap-1 tabular-nums">
                <Clock aria-hidden="true" className="size-3" />
                {activity.time} ({activity.duration})
              </span>
            </div>

            <h3 className="mt-1 font-heading text-base font-semibold text-foreground break-words">
              {activity.title}
            </h3>

            <p className="mt-1 flex items-center gap-1.5 text-sm text-muted-foreground">
              <MapPin aria-hidden="true" className="size-3.5 shrink-0 text-primary" />
              <span className="truncate">
                {activity.location || t("itineraryPlanner.locationFallback")}
              </span>
            </p>

            <div className="mt-2 flex flex-wrap items-center gap-2">
              <span className="text-xs font-medium text-foreground tabular-nums">
                {formattedCost}
              </span>
              {activity.isEstimated ? (
                <Badge variant="secondary" className="text-[11px]">
                  {t("common.estimatedBadge")}
                </Badge>
              ) : null}
              {!hasCoord ? (
                <Badge variant="outline" className="text-[11px]">
                  {t("itineraryPlanner.missingCoordsBadge")}
                </Badge>
              ) : null}
              {activity.isVerified !== undefined ? (
                <Badge
                  variant={activity.isVerified ? "secondary" : "outline"}
                  className="gap-1 text-[11px]"
                >
                  {activity.isVerified ? (
                    <BadgeCheck aria-hidden="true" className="size-3.5" />
                  ) : (
                    <BadgeX aria-hidden="true" className="size-3.5" />
                  )}
                  {activity.isVerified
                    ? t("itineraryPlanner.verifiedPlaceBadge")
                    : t("itineraryPlanner.unverifiedPlaceBadge")}
                </Badge>
              ) : null}
            </div>

            {activity.note ? (
              <p className="mt-1.5 text-xs text-muted-foreground">{activity.note}</p>
            ) : null}
          </div>
        </button>

        {/* Nút thao tác & đổi thứ tự thay thế kéo thả (touch & keyboard accessibility) */}
        <div className="flex shrink-0 flex-col gap-1">
          <div className="flex gap-1">
            <Button
              type="button"
              variant="ghost"
              size="icon-sm"
              className="min-h-[44px] min-w-[36px]"
              disabled={index === 0 || disableDrag}
              onClick={onMoveUp}
              aria-label={t("itineraryPlanner.moveUpAria", { title: activity.title })}
            >
              <MoveUp aria-hidden="true" className="size-4" />
            </Button>
            <Button
              type="button"
              variant="ghost"
              size="icon-sm"
              className="min-h-[44px] min-w-[36px]"
              disabled={index === total - 1 || disableDrag}
              onClick={onMoveDown}
              aria-label={t("itineraryPlanner.moveDownAria", { title: activity.title })}
            >
              <MoveDown aria-hidden="true" className="size-4" />
            </Button>
          </div>
          {canMutate ? (
            <div className="flex gap-1">
              <Button
                type="button"
                variant="ghost"
                size="icon-sm"
                className="min-h-[44px] min-w-[36px]"
                onClick={onEdit}
                aria-label={t("itineraryPlanner.manual.editButtonAria", { title: activity.title })}
              >
                <Pencil aria-hidden="true" className="size-4" />
              </Button>
              <Button
                type="button"
                variant="ghost"
                size="icon-sm"
                className="min-h-[44px] min-w-[36px] text-destructive hover:bg-destructive/10 hover:text-destructive"
                onClick={onDelete}
                aria-label={t("itineraryPlanner.manual.deleteButtonAria", { title: activity.title })}
              >
                <Trash2 aria-hidden="true" className="size-4" />
              </Button>
            </div>
          ) : null}
        </div>
      </div>
    </li>
  )
}
