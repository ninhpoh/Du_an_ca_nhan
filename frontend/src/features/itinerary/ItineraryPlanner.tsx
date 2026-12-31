import { useEffect, useMemo, useRef, useState } from "react"
import {
  DndContext,
  type DragEndEvent,
  KeyboardSensor,
  PointerSensor,
  closestCenter,
  useSensor,
  useSensors,
} from "@dnd-kit/core"
import {
  SortableContext,
  arrayMove,
  sortableKeyboardCoordinates,
  verticalListSortingStrategy,
} from "@dnd-kit/sortable"
import {
  AlertTriangle,
  BadgeCheck,
  BadgeX,
  CalendarDays,
  CheckCircle2,
  List,
  Map as MapIcon,
  MapPin,
  Plus,
  RotateCw,
  SearchX,
  ShieldAlert,
  Sparkles,
  X,
} from "lucide-react"
import { Link } from "wouter"

import MapView, { type MapPoint } from "@/components/map/MapView"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import ActivityFormDialog from "@/features/itinerary/ActivityFormDialog"
import SortableActivityCard from "@/features/itinerary/SortableActivityCard"
import type { Locale, TranslationKey, TranslationParams } from "@/i18n/types"
import { useI18n } from "@/i18n/useI18n"
import { extractUserNotes, type ActivityFormValues } from "@/lib/activity-form-utils"
import { formatCurrencyVND, formatDate } from "@/lib/formatters"
import { buildDayMapPoints, isValidCoordinatePair } from "@/lib/map-utils"
import { cn } from "@/lib/utils"
import { ApiError } from "@/services/api-client"
import {
  itineraryApi,
  type ActivitySuggestion,
  type ActivityUpsertPayload,
  type ConfirmedItinerary,
  type ConfirmedItineraryDay,
  type ItineraryPayload,
  type ItineraryPreview,
  type ItineraryPreviewDay,
  type SuggestionPeriod,
} from "@/services/itinerary-api"

type DayPeriod = "morning" | "noon" | "afternoon" | "evening"

interface ActivityItem {
  id: string
  backendActivityId?: number
  placeId?: number | null
  period: DayPeriod
  time: string
  endTime: string
  duration: string
  title: string
  location: string
  lat: number | null
  lng: number | null
  estimatedCostVnd: number
  note?: string
  rawNotes?: string
  isVerified?: boolean
  isEstimated?: boolean
}

interface ItineraryDay {
  id: string
  backendDayId?: number
  dayNumber: number
  date: string
  summary: string
  activities: ActivityItem[]
}

const INITIAL_DAYS: ItineraryDay[] = [
  {
    id: "day-1",
    dayNumber: 1,
    date: "2026-12-20",
    summary: "Trung tâm Đà Nẵng & Biển Mỹ Khê",
    activities: [
      {
        id: "d1-a1",
        period: "morning",
        time: "08:00",
        endTime: "09:00",
        duration: "60 phút",
        title: "Ăn sáng mì Quảng & cà phê",
        location: "Quán Mì Quảng Bà Mua, Hải Châu",
        lat: 16.0678,
        lng: 108.2208,
        estimatedCostVnd: 120000,
        note: "Ước tính cho 2 người",
      },
      {
        id: "d1-a2",
        period: "morning",
        time: "09:30",
        endTime: "11:00",
        duration: "90 phút",
        title: "Tham quan Bảo tàng Điêu khắc Chăm",
        location: "Số 02 Đường 2/9, Hải Châu",
        lat: 16.0606,
        lng: 108.2235,
        estimatedCostVnd: 120000,
      },
      {
        id: "d1-a3",
        period: "noon",
        time: "12:00",
        endTime: "13:30",
        duration: "90 phút",
        title: "Nhận phòng & nghỉ ngơi tự do",
        location: "Khách sạn khu vực trung tâm (chưa chốt địa chỉ)",
        lat: null,
        lng: null,
        estimatedCostVnd: 0,
        note: "Hoạt động chưa có tọa độ sẽ tự động bỏ qua trên bản đồ",
      },
      {
        id: "d1-a4",
        period: "afternoon",
        time: "16:00",
        endTime: "18:00",
        duration: "120 phút",
        title: "Dạo biển Mỹ Khê",
        location: "Bãi biển Mỹ Khê, Sơn Trà",
        lat: 16.0596,
        lng: 108.2468,
        estimatedCostVnd: 150000,
      },
      {
        id: "d1-a5",
        period: "evening",
        time: "19:30",
        endTime: "21:00",
        duration: "90 phút",
        title: "Ngắm Cầu Rồng & ăn tối ven sông Hàn",
        location: "Cầu Rồng, Trần Hưng Đạo",
        lat: 16.0611,
        lng: 108.2275,
        estimatedCostVnd: 450000,
      },
    ],
  },
  {
    id: "day-2",
    dayNumber: 2,
    date: "2026-12-21",
    summary: "Bán đảo Sơn Trà & Ngũ Hành Sơn",
    activities: [
      {
        id: "d2-a1",
        period: "morning",
        time: "08:00",
        endTime: "10:30",
        duration: "150 phút",
        title: "Viếng Chùa Linh Ứng Bãi Bụt",
        location: "Bán đảo Sơn Trà, Đà Nẵng",
        lat: 16.1002,
        lng: 108.2776,
        estimatedCostVnd: 100000,
      },
      {
        id: "d2-a2",
        period: "afternoon",
        time: "14:30",
        endTime: "17:00",
        duration: "150 phút",
        title: "Khám phá danh thắng Ngũ Hành Sơn",
        location: "81 Huyền Trân Công Chúa, Ngũ Hành Sơn",
        lat: 16.0033,
        lng: 108.2631,
        estimatedCostVnd: 220000,
      },
      {
        id: "d2-a3",
        period: "evening",
        time: "19:00",
        endTime: "20:30",
        duration: "90 phút",
        title: "Chợ đêm Helio",
        location: "Đường 2/9, Hải Châu",
        lat: 16.0384,
        lng: 108.2239,
        estimatedCostVnd: 350000,
      },
    ],
  },
  {
    id: "day-3",
    dayNumber: 3,
    date: "2026-12-22",
    summary: "Mua sắm đặc sản & ra sân bay",
    activities: [
      {
        id: "d3-a1",
        period: "morning",
        time: "09:00",
        endTime: "11:00",
        duration: "120 phút",
        title: "Mua quà lưu niệm & đóng gói hành lý",
        location: "Chưa xác định địa điểm cụ thể",
        lat: null,
        lng: null,
        estimatedCostVnd: 500000,
        note: "Ngày chưa có điểm tọa độ để minh họa trạng thái trống của bản đồ",
      },
    ],
  },
]

function formatCurrency(amount: number, currency: string, locale: Locale): string {
  if (!Number.isFinite(amount)) {
    return "—"
  }
  const normalizedCurrency = currency.trim().toUpperCase()
  if (!normalizedCurrency || normalizedCurrency === "VND") {
    return formatCurrencyVND(amount, locale)
  }
  try {
    return new Intl.NumberFormat(locale === "vi" ? "vi-VN" : "en-US", {
      style: "currency",
      currency: normalizedCurrency,
    }).format(amount)
  } catch {
    return `${new Intl.NumberFormat(locale === "vi" ? "vi-VN" : "en-US").format(amount)} ${normalizedCurrency}`
  }
}

function formatFreeCost(
  currency: string,
  locale: Locale,
  t: (key: TranslationKey, params?: TranslationParams) => string
): string {
  const normalizedCurrency = currency.trim().toUpperCase()
  if (!normalizedCurrency || normalizedCurrency === "VND") {
    return t("itineraryPlanner.activityFree")
  }
  return t("itineraryPlanner.activityFreeWithAmount", {
    amount: formatCurrency(0, normalizedCurrency, locale),
  })
}

function toFiniteCoord(value: number | null | undefined): number | null {
  return typeof value === "number" && Number.isFinite(value) ? value : null
}

function hasCoordinates(activity: ActivityItem): boolean {
  return isValidCoordinatePair(activity.lat, activity.lng)
}

type AiErrorKind = "unavailable" | "invalidSchema" | "generic"

interface AiErrorState {
  kind: AiErrorKind
  code: string
}

function resolveAiError(error: unknown): AiErrorState {
  if (error instanceof ApiError) {
    if (
      error.code === "ERR-005" ||
      error.code === "ERR-TIMEOUT" ||
      error.code === "ERR-NETWORK"
    ) {
      return { kind: "unavailable", code: error.code }
    }
    if (error.code === "ERR-006") {
      return { kind: "invalidSchema", code: error.code }
    }
    return { kind: "generic", code: error.code }
  }
  return { kind: "generic", code: "ERR-UNKNOWN" }
}

function parseTimeToMinutes(time: string): number {
  const [hours = "0", minutes = "0"] = time.split(":")
  return Number(hours) * 60 + Number(minutes)
}

function formatTimeLabel(time: string): string {
  return time.slice(0, 5)
}

const FOCUSABLE_SELECTOR =
  'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])'

function resolveFocusTarget(
  preferred: HTMLElement | null,
  fallback: HTMLButtonElement | null
): HTMLElement | null {
  const isFocusable = (el: HTMLElement | null): el is HTMLElement =>
    el !== null &&
    el.isConnected &&
    el !== document.body &&
    !("disabled" in el && (el as HTMLButtonElement).disabled)

  if (isFocusable(preferred)) return preferred
  if (isFocusable(fallback)) return fallback
  return null
}

function periodFromTime(time: string): DayPeriod {
  const hourPart = Number.parseInt(time.split(":")[0] ?? "", 10)
  const hour = Number.isFinite(hourPart) ? hourPart : 0
  if (hour < 12) return "morning"
  if (hour < 14) return "noon"
  if (hour < 18) return "afternoon"
  return "evening"
}

type LoadErrorKind = "forbidden" | "notFound" | "generic"

interface LoadErrorState {
  kind: LoadErrorKind
  message: string
  code: string
}

interface ItineraryMeta {
  currentVersion: number | null
  totalEstimatedCost: number
  budget: number | null
  budgetExceeded: boolean
  isEstimated: boolean
}

const LOCATION_PREFIX = "Địa điểm:"

function classifyLoadError(error: ApiError): LoadErrorKind {
  if (error.status === 403 || error.code === "ERR-003") {
    return "forbidden"
  }
  if (error.status === 404 || error.code === "ERR-002") {
    return "notFound"
  }
  return "generic"
}

function extractLocationFromNotes(notes: string | null | undefined): string {
  if (!notes) return ""
  const trimmed = notes.trim()
  if (!trimmed.startsWith(LOCATION_PREFIX)) return ""
  const afterPrefix = trimmed.slice(LOCATION_PREFIX.length)
  const pipeIndex = afterPrefix.indexOf("|")
  const locationPart = pipeIndex >= 0 ? afterPrefix.slice(0, pipeIndex) : afterPrefix
  return locationPart.trim()
}

function mapApiDaysToViewDays(
  apiDays: ConfirmedItineraryDay[],
  t: (key: TranslationKey, params?: TranslationParams) => string,
  previewDays?: ItineraryPreviewDay[]
): ItineraryDay[] {
  const previewDaysByNumber = new Map(
    (previewDays ?? []).map((day) => [day.dayNumber, day])
  )
  return [...apiDays]
    .sort((a, b) => a.dayNumber - b.dayNumber)
    .map((day) => {
      const previewDay = previewDaysByNumber.get(day.dayNumber)
      const sortedActivities = [...day.activities].sort(
        (a, b) => parseTimeToMinutes(a.startTime) - parseTimeToMinutes(b.startTime)
      )
      const previewByKey = new Map(
        (previewDay?.activities ?? []).map((item) => [
          `${formatTimeLabel(item.startTime)}|${item.title.trim()}`,
          item,
        ])
      )
      return {
        id: `day-${day.dayNumber}`,
        backendDayId: day.id,
        dayNumber: day.dayNumber,
        date: day.date,
        summary: day.summary ?? "",
        activities: sortedActivities.map((activity, index) => {
          const previewActivity =
            previewByKey.get(`${formatTimeLabel(activity.startTime)}|${activity.title.trim()}`) ??
            previewDay?.activities[index]
          const rawLat = toFiniteCoord(activity.latitude ?? previewActivity?.latitude)
          const rawLng = toFiniteCoord(activity.longitude ?? previewActivity?.longitude)
          const hasValidCoords = rawLat !== null && rawLng !== null
          const location =
            activity.location?.trim() ||
            previewActivity?.location?.trim() ||
            extractLocationFromNotes(activity.notes)

          return {
            id: `activity-${activity.id}`,
            backendActivityId: activity.id,
            placeId: activity.placeId ?? null,
            period: periodFromTime(activity.startTime),
            time: formatTimeLabel(activity.startTime),
            endTime: formatTimeLabel(activity.endTime),
            duration: t("itineraryPlanner.activityDuration", {
              minutes: Math.max(
                0,
                parseTimeToMinutes(activity.endTime) - parseTimeToMinutes(activity.startTime)
              ),
            }),
            title: activity.title,
            location,
            lat: hasValidCoords ? rawLat : null,
            lng: hasValidCoords ? rawLng : null,
            estimatedCostVnd: Number(activity.estimatedCost ?? 0),
            note: activity.description ?? undefined,
            rawNotes: activity.notes ?? undefined,
            isVerified: activity.isVerified ?? previewActivity?.verified,
            isEstimated: activity.isEstimated ?? true,
          }
        }),
      }
    })
}

export default function ItineraryPlanner({ tripId }: { tripId?: number } = {}) {
  const { locale, t } = useI18n()
  const isDemoMode = tripId === undefined
  const [loadStatus, setLoadStatus] = useState<"loading" | "error" | "success">(() =>
    isDemoMode ? "success" : "loading"
  )
  const [loadError, setLoadError] = useState<LoadErrorState | null>(null)
  const [reloadKey, setReloadKey] = useState(0)
  const [itineraryMeta, setItineraryMeta] = useState<ItineraryMeta | null>(null)
  const [days, setDays] = useState<ItineraryDay[]>(() => (isDemoMode ? INITIAL_DAYS : []))
  const [itineraryCurrency, setItineraryCurrency] = useState<string>("VND")
  const [selectedDayId, setSelectedDayId] = useState<string>(() =>
    isDemoMode ? INITIAL_DAYS[0].id : ""
  )
  const [activeActivityId, setActiveActivityId] = useState<string | null>(() =>
    isDemoMode ? (INITIAL_DAYS[0].activities[0]?.id ?? null) : null
  )
  const [mobileView, setMobileView] = useState<"list" | "map">("list")
  const cardRefs = useRef<Record<string, HTMLLIElement | null>>({})
  const previewDialogRef = useRef<HTMLDivElement>(null)
  const generateButtonRef = useRef<HTMLButtonElement | null>(null)
  const savedOpenerRef = useRef<HTMLElement | null>(null)
  const restoreFocusAfterRegenerateRef = useRef(false)
  const [notes, setNotes] = useState("")
  const [hardBudget, setHardBudget] = useState(true)
  const [aiStatus, setAiStatus] = useState<"idle" | "loading" | "error">("idle")
  const [aiError, setAiError] = useState<AiErrorState | null>(null)
  const [preview, setPreview] = useState<ItineraryPreview | null>(null)
  const [hardBudgetOverrideAccepted, setHardBudgetOverrideAccepted] = useState(false)
  const [isConfirming, setIsConfirming] = useState(false)
  const isGeneratingRef = useRef(false)
  const isConfirmingRef = useRef(false)
  const [confirmError, setConfirmError] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const [isSuggestOpen, setIsSuggestOpen] = useState(false)
  const [suggestPeriod, setSuggestPeriod] = useState<SuggestionPeriod | "">("")
  const [suggestNotes, setSuggestNotes] = useState("")
  const [suggestStatus, setSuggestStatus] = useState<"idle" | "loading" | "loaded" | "error">("idle")
  const [suggestError, setSuggestError] = useState<AiErrorState | null>(null)
  const [suggestions, setSuggestions] = useState<ActivitySuggestion[]>([])
  const [addedSuggestionKeys, setAddedSuggestionKeys] = useState<string[]>([])
  const suggestDialogRef = useRef<HTMLDivElement>(null)
  const suggestButtonRef = useRef<HTMLButtonElement | null>(null)
  const isSuggestingRef = useRef(false)
  const nextSuggestedIdRef = useRef(1)
  const [activityFormState, setActivityFormState] = useState<
    { mode: "create" } | { mode: "edit"; activity: ActivityItem } | null
  >(null)
  const [deletingActivity, setDeletingActivity] = useState<ActivityItem | null>(null)
  const [isDeleting, setIsDeleting] = useState(false)
  const isDeletingRef = useRef(false)
  const deleteDialogRef = useRef<HTMLDivElement>(null)
  const deleteOpenerRef = useRef<HTMLElement | null>(null)
  const [isReordering, setIsReordering] = useState(false)
  const isReorderingRef = useRef(false)
  const [actionError, setActionError] = useState<{ message: string; code: string } | null>(null)
  const [reducedMotion, setReducedMotion] = useState(() => {
    if (typeof window === "undefined" || !window.matchMedia) return false
    return window.matchMedia("(prefers-reduced-motion: reduce)").matches
  })

  const dndSensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 6 } }),
    useSensor(KeyboardSensor, { coordinateGetter: sortableKeyboardCoordinates })
  )

  useEffect(() => {
    if (typeof window === "undefined" || !window.matchMedia) return
    const mediaQuery = window.matchMedia("(prefers-reduced-motion: reduce)")
    const handleChange = (event: MediaQueryListEvent) => setReducedMotion(event.matches)
    mediaQuery.addEventListener("change", handleChange)
    return () => mediaQuery.removeEventListener("change", handleChange)
  }, [])

  useEffect(() => {
    isDeletingRef.current = isDeleting
  }, [isDeleting])

  useEffect(() => {
    if (!deletingActivity) return
    deleteOpenerRef.current =
      document.activeElement instanceof HTMLElement ? document.activeElement : null
    deleteDialogRef.current?.focus()

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape" && !isDeletingRef.current) {
        setDeletingActivity(null)
        return
      }
      if (event.key === "Tab") {
        const dialog = deleteDialogRef.current
        if (!dialog) return
        const focusable = Array.from(dialog.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR))
        if (focusable.length === 0) {
          event.preventDefault()
          dialog.focus()
          return
        }
        const first = focusable[0]
        const last = focusable[focusable.length - 1]
        const active = document.activeElement
        if (event.shiftKey) {
          if (active === first || active === dialog || !dialog.contains(active)) {
            event.preventDefault()
            last.focus()
          }
        } else if (active === last || !dialog.contains(active)) {
          event.preventDefault()
          first.focus()
        }
      }
    }

    window.addEventListener("keydown", handleKeyDown)
    return () => {
      window.removeEventListener("keydown", handleKeyDown)
      deleteOpenerRef.current?.focus()
    }
  }, [deletingActivity])

  const applyItineraryResponse = (
    response: ConfirmedItinerary,
    options?: {
      previewDays?: ItineraryPreviewDay[]
      keepDayNumber?: number
      focusActivityId?: string | null
    }
  ) => {
    const mappedDays = mapApiDaysToViewDays(response.days, t, options?.previewDays)
    setDays(mappedDays)
    setItineraryCurrency((response.currency || "VND").trim().toUpperCase())
    setItineraryMeta({
      currentVersion: response.currentVersion ?? response.versionNumber ?? null,
      totalEstimatedCost: Number(response.totalEstimatedCost ?? 0),
      budget:
        response.budget === null || response.budget === undefined
          ? null
          : Number(response.budget),
      budgetExceeded: Boolean(response.budgetExceeded),
      isEstimated: response.isEstimated ?? true,
    })
    const targetDay =
      (options?.keepDayNumber !== undefined
        ? mappedDays.find((day) => day.dayNumber === options.keepDayNumber)
        : undefined) ?? mappedDays[0]
    setSelectedDayId(targetDay?.id ?? "")
    if (options?.focusActivityId && targetDay?.activities.some((a) => a.id === options.focusActivityId)) {
      setActiveActivityId(options.focusActivityId)
    } else {
      const firstWithCoords = targetDay?.activities.find(hasCoordinates)
      setActiveActivityId(firstWithCoords?.id ?? targetDay?.activities[0]?.id ?? null)
    }
  }

  const hasItinerary = tripId !== undefined && days.length > 0
  const isPreviewOpen = preview !== null

  useEffect(() => {
    if (tripId === undefined) return
    let cancelled = false

    itineraryApi
      .getItinerary(tripId)
      .then((response) => {
        if (cancelled) return
        setItineraryCurrency((response.currency || "VND").trim().toUpperCase())
        if (response.hasItinerary && response.days.length > 0) {
          const mappedDays = mapApiDaysToViewDays(response.days, t)
          const firstDay = mappedDays[0]
          const firstWithCoords = firstDay?.activities.find(hasCoordinates)
          setDays(mappedDays)
          setSelectedDayId(firstDay?.id ?? "")
          setActiveActivityId(firstWithCoords?.id ?? firstDay?.activities[0]?.id ?? null)
          setItineraryMeta({
            currentVersion: response.currentVersion ?? response.versionNumber ?? null,
            totalEstimatedCost: Number(response.totalEstimatedCost ?? 0),
            budget: response.budget === null || response.budget === undefined ? null : Number(response.budget),
            budgetExceeded: Boolean(response.budgetExceeded),
            isEstimated: response.isEstimated ?? true,
          })
        } else {
          setDays([])
          setSelectedDayId("")
          setActiveActivityId(null)
          setItineraryMeta(null)
        }
        setLoadError(null)
        setLoadStatus("success")
      })
      .catch((error: unknown) => {
        if (cancelled) return
        if (error instanceof ApiError) {
          setLoadError({
            kind: classifyLoadError(error),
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
        setLoadStatus("error")
      })

    return () => {
      cancelled = true
    }
  }, [tripId, reloadKey, t])

  const handleRetryLoad = () => {
    if (tripId === undefined) return
    setLoadStatus("loading")
    setLoadError(null)
    setReloadKey((prev) => prev + 1)
  }

  useEffect(() => {
    isConfirmingRef.current = isConfirming
  }, [isConfirming])

  useEffect(() => {
    if (!isPreviewOpen) return
    const fallbackOpener = generateButtonRef.current
    if (
      (!savedOpenerRef.current || savedOpenerRef.current === document.body) &&
      document.activeElement instanceof HTMLElement &&
      document.activeElement !== document.body
    ) {
      savedOpenerRef.current = document.activeElement
    }
    if (!savedOpenerRef.current || savedOpenerRef.current === document.body) {
      savedOpenerRef.current = fallbackOpener
    }
    restoreFocusAfterRegenerateRef.current = false
    previewDialogRef.current?.focus()

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape" && !isConfirmingRef.current) {
        setPreview(null)
        setConfirmError(null)
        setHardBudgetOverrideAccepted(false)
        return
      }

      if (event.key === "Tab") {
        const dialog = previewDialogRef.current
        if (!dialog) return
        const focusable = Array.from(dialog.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR))
        if (focusable.length === 0) {
          event.preventDefault()
          dialog.focus()
          return
        }
        const first = focusable[0]
        const last = focusable[focusable.length - 1]
        const active = document.activeElement
        if (event.shiftKey) {
          if (active === first || active === dialog || !dialog.contains(active)) {
            event.preventDefault()
            last.focus()
          }
        } else if (active === last || !dialog.contains(active)) {
          event.preventDefault()
          first.focus()
        }
      }
    }

    window.addEventListener("keydown", handleKeyDown)
    return () => {
      window.removeEventListener("keydown", handleKeyDown)
      if (restoreFocusAfterRegenerateRef.current) {
        return
      }
      const target = resolveFocusTarget(savedOpenerRef.current, fallbackOpener)
      savedOpenerRef.current = null
      target?.focus()
    }
  }, [isPreviewOpen])

  useEffect(() => {
    if (aiStatus === "error" && !isPreviewOpen && restoreFocusAfterRegenerateRef.current) {
      restoreFocusAfterRegenerateRef.current = false
      const target = resolveFocusTarget(savedOpenerRef.current, generateButtonRef.current)
      savedOpenerRef.current = null
      target?.focus()
    }
  }, [aiStatus, isPreviewOpen])

  useEffect(() => {
    if (!isSuggestOpen) return
    const opener = suggestButtonRef.current
    suggestDialogRef.current?.focus()

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape" && !isSuggestingRef.current) {
        setIsSuggestOpen(false)
        return
      }
      if (event.key === "Tab") {
        const dialog = suggestDialogRef.current
        if (!dialog) return
        const focusable = Array.from(dialog.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR))
        if (focusable.length === 0) {
          event.preventDefault()
          dialog.focus()
          return
        }
        const first = focusable[0]
        const last = focusable[focusable.length - 1]
        const active = document.activeElement
        if (event.shiftKey) {
          if (active === first || active === dialog || !dialog.contains(active)) {
            event.preventDefault()
            last.focus()
          }
        } else if (active === last || !dialog.contains(active)) {
          event.preventDefault()
          first.focus()
        }
      }
    }

    window.addEventListener("keydown", handleKeyDown)
    return () => {
      window.removeEventListener("keydown", handleKeyDown)
      opener?.focus()
    }
  }, [isSuggestOpen])

  const closePreview = () => {
    if (isConfirming) return
    setPreview(null)
    setConfirmError(null)
    setHardBudgetOverrideAccepted(false)
  }

  const handleGenerate = async (isRegenerate?: boolean) => {
    if (tripId === undefined || isGeneratingRef.current) return
    isGeneratingRef.current = true
    const regeneratingFromModal = preview !== null
    if (regeneratingFromModal) {
      restoreFocusAfterRegenerateRef.current = true
      if (!savedOpenerRef.current || savedOpenerRef.current === document.body) {
        savedOpenerRef.current = generateButtonRef.current
      }
    } else {
      const activeEl =
        document.activeElement instanceof HTMLElement && document.activeElement !== document.body
          ? document.activeElement
          : null
      savedOpenerRef.current = activeEl ?? generateButtonRef.current
      restoreFocusAfterRegenerateRef.current = false
    }
    setAiStatus("loading")
    setAiError(null)
    setPreview(null)
    setHardBudgetOverrideAccepted(false)
    setConfirmError(null)
    setSuccessMessage(null)
    try {
      const result = await itineraryApi.generateItinerary(tripId, {
        regenerate: isRegenerate ?? hasItinerary,
        hardBudget,
        additionalNotes: notes.trim() ? notes.trim() : null,
      })
      setHardBudgetOverrideAccepted(false)
      setPreview(result)
      setAiStatus("idle")
    } catch (error: unknown) {
      setAiError(resolveAiError(error))
      setAiStatus("error")
    } finally {
      isGeneratingRef.current = false
    }
  }

  const handleConfirm = async () => {
    if (tripId === undefined || !preview || isConfirmingRef.current) return
    if (preview.budgetExceeded && preview.hardBudget && !hardBudgetOverrideAccepted) return
    isConfirmingRef.current = true
    setIsConfirming(true)
    setConfirmError(null)
    try {
      const payload: ItineraryPayload = {
        days: preview.days.map((day) => ({
          dayNumber: day.dayNumber,
          date: day.date,
          summary: day.summary,
          activities: day.activities.map((activity) => ({
            title: activity.title,
            description: activity.description ?? null,
            location: activity.location ?? null,
            latitude: activity.latitude ?? null,
            longitude: activity.longitude ?? null,
            startTime: activity.startTime,
            endTime: activity.endTime,
            estimatedCost: Number(activity.estimatedCost ?? 0),
            notes: activity.notes ?? null,
          })),
        })),
      }
      const confirmed = await itineraryApi.confirmGeneratedItinerary(tripId, payload)
      const mappedDays = mapApiDaysToViewDays(confirmed.days, t, preview.days)
      setDays(mappedDays)
      setItineraryCurrency((confirmed.currency || preview.currency || "VND").trim().toUpperCase())
      setItineraryMeta({
        currentVersion: confirmed.currentVersion ?? confirmed.versionNumber ?? null,
        totalEstimatedCost: Number(confirmed.totalEstimatedCost ?? 0),
        budget: confirmed.budget === null || confirmed.budget === undefined ? null : Number(confirmed.budget),
        budgetExceeded: Boolean(confirmed.budgetExceeded),
        isEstimated: confirmed.isEstimated ?? true,
      })
      const firstDay = mappedDays[0]
      setSelectedDayId(firstDay?.id ?? "")
      setActiveActivityId(firstDay?.activities[0]?.id ?? null)
      setPreview(null)
      setHardBudgetOverrideAccepted(false)
      setAiStatus("idle")
      setAiError(null)
      setSuccessMessage(t("itineraryPlanner.confirmSuccess"))
    } catch {
      setConfirmError(t("itineraryPlanner.errors.confirmFailed"))
    } finally {
      isConfirmingRef.current = false
      setIsConfirming(false)
    }
  }

  const currentDay = useMemo(
    () => days.find((day) => day.id === selectedDayId) ?? days[0],
    [days, selectedDayId]
  )

  const mapPoints: MapPoint[] = useMemo(() => {
    if (!currentDay) return []
    return buildDayMapPoints(currentDay.activities)
  }, [currentDay])

  const markerOrderByActivityId = useMemo(() => {
    const map = new Map<string, number>()
    for (const point of mapPoints) {
      map.set(point.id, point.order)
    }
    return map
  }, [mapPoints])

  const handleSelectDay = (dayId: string) => {
    setSelectedDayId(dayId)
    const targetDay = days.find((d) => d.id === dayId)
    const firstWithCoords = targetDay?.activities.find(hasCoordinates)
    setActiveActivityId(firstWithCoords?.id ?? targetDay?.activities[0]?.id ?? null)
  }

  const openSuggestDrawer = () => {
    setSuggestStatus("idle")
    setSuggestError(null)
    setSuggestions([])
    setAddedSuggestionKeys([])
    setIsSuggestOpen(true)
  }

  const closeSuggestDrawer = () => {
    if (isSuggestingRef.current) return
    setIsSuggestOpen(false)
  }

  const handleFetchSuggestions = async () => {
    if (tripId === undefined || !currentDay?.backendDayId || isSuggestingRef.current) return
    isSuggestingRef.current = true
    setSuggestStatus("loading")
    setSuggestError(null)
    try {
      const results = await itineraryApi.suggestActivities(tripId, currentDay.backendDayId, {
        period: suggestPeriod || null,
        notes: suggestNotes.trim() ? suggestNotes.trim() : null,
      })
      setSuggestions(results)
      setAddedSuggestionKeys([])
      setSuggestStatus("loaded")
    } catch (error: unknown) {
      setSuggestError(resolveAiError(error))
      setSuggestStatus("error")
    } finally {
      isSuggestingRef.current = false
    }
  }

  const suggestionKey = (suggestion: ActivitySuggestion, index: number) =>
    `${index}|${suggestion.startTime}|${suggestion.title}`

  const handleAddSuggestion = (suggestion: ActivitySuggestion, index: number) => {
    if (!currentDay) return
    const key = suggestionKey(suggestion, index)
    if (addedSuggestionKeys.includes(key)) return

    const rawLat = toFiniteCoord(suggestion.latitude)
    const rawLng = toFiniteCoord(suggestion.longitude)
    const hasValidCoords = rawLat !== null && rawLng !== null
    const seq = nextSuggestedIdRef.current
    nextSuggestedIdRef.current += 1
    const newItem: ActivityItem = {
      id: `suggested-${seq}-${index}`,
      period: periodFromTime(suggestion.startTime),
      time: formatTimeLabel(suggestion.startTime),
      endTime: formatTimeLabel(suggestion.endTime),
      duration: t("itineraryPlanner.activityDuration", {
        minutes: Math.max(
          0,
          parseTimeToMinutes(suggestion.endTime) - parseTimeToMinutes(suggestion.startTime)
        ),
      }),
      title: suggestion.title,
      location: suggestion.location?.trim() || suggestion.title,
      lat: hasValidCoords ? rawLat : null,
      lng: hasValidCoords ? rawLng : null,
      estimatedCostVnd: Number(suggestion.estimatedCost ?? 0),
      note: suggestion.description ?? suggestion.notes ?? undefined,
      isVerified: suggestion.verified,
      isEstimated: suggestion.isEstimated,
    }

    setDays((prevDays) =>
      prevDays.map((day) => {
        if (day.id !== currentDay.id) return day
        const nextActivities = [...day.activities, newItem].sort(
          (a, b) => parseTimeToMinutes(a.time) - parseTimeToMinutes(b.time)
        )
        return { ...day, activities: nextActivities }
      })
    )
    setItineraryMeta((prev) => {
      if (!prev) return prev
      const nextTotal = prev.totalEstimatedCost + newItem.estimatedCostVnd
      return {
        ...prev,
        totalEstimatedCost: nextTotal,
        budgetExceeded: prev.budget !== null && nextTotal > prev.budget,
      }
    })
    setActiveActivityId(newItem.id)
    setAddedSuggestionKeys((prev) => [...prev, key])
    setSuccessMessage(
      t("itineraryPlanner.suggestions.addedNotice", {
        title: suggestion.title,
        number: currentDay.dayNumber,
      })
    )
  }

  const handleSelectFromMap = (id: string) => {
    setActiveActivityId(id)
    const cardEl = cardRefs.current[id]
    if (cardEl) {
      const reducedMotion =
        typeof window !== "undefined" &&
        window.matchMedia?.("(prefers-reduced-motion: reduce)").matches
      cardEl.scrollIntoView({
        behavior: reducedMotion ? "auto" : "smooth",
        block: "nearest",
      })
    }
  }

  const handleReorder = async (fromIndex: number, toIndex: number) => {
    if (
      !currentDay ||
      isReorderingRef.current ||
      fromIndex === toIndex ||
      fromIndex < 0 ||
      toIndex < 0 ||
      fromIndex >= currentDay.activities.length ||
      toIndex >= currentDay.activities.length
    ) {
      return
    }

    const previousDays = days
    const reorderedActivities = arrayMove(currentDay.activities, fromIndex, toIndex)
    const canPersist =
      tripId !== undefined &&
      currentDay.backendDayId !== undefined &&
      reorderedActivities.every((activity) => activity.backendActivityId !== undefined)

    setActionError(null)
    setDays((prevDays) =>
      prevDays.map((day) =>
        day.id === currentDay.id ? { ...day, activities: reorderedActivities } : day
      )
    )

    if (!canPersist || tripId === undefined || currentDay.backendDayId === undefined) {
      return
    }

    const orderedIds = reorderedActivities.map((activity) => activity.backendActivityId as number)
    isReorderingRef.current = true
    setIsReordering(true)
    try {
      const updated = await itineraryApi.reorderActivities(
        tripId,
        currentDay.backendDayId,
        orderedIds
      )
      applyItineraryResponse(updated, {
        keepDayNumber: currentDay.dayNumber,
        focusActivityId: activeActivityId,
      })
      setSuccessMessage(t("itineraryPlanner.manual.reorderSuccess"))
    } catch (error: unknown) {
      setDays(previousDays)
      if (error instanceof ApiError) {
        setActionError({
          message: t("itineraryPlanner.manual.errors.reorderFailed"),
          code: error.code,
        })
      } else {
        setActionError({
          message: t("itineraryPlanner.manual.errors.reorderFailed"),
          code: "ERR-UNKNOWN",
        })
      }
    } finally {
      isReorderingRef.current = false
      setIsReordering(false)
    }
  }

  const handleDragEnd = (event: DragEndEvent) => {
    if (!currentDay || !event.over || event.active.id === event.over.id) return
    const fromIndex = currentDay.activities.findIndex((item) => item.id === event.active.id)
    const toIndex = currentDay.activities.findIndex((item) => item.id === event.over?.id)
    void handleReorder(fromIndex, toIndex)
  }

  const handleSaveActivityForm = async (payload: ActivityUpsertPayload) => {
    if (tripId === undefined || !currentDay || !activityFormState) return
    setActionError(null)
    if (activityFormState.mode === "create") {
      if (currentDay.backendDayId === undefined) return
      const updated = await itineraryApi.addActivity(tripId, currentDay.backendDayId, payload)
      applyItineraryResponse(updated, { keepDayNumber: currentDay.dayNumber })
      setSuccessMessage(t("itineraryPlanner.manual.addSuccess"))
    } else {
      const activityId = activityFormState.activity.backendActivityId
      if (activityId === undefined) return
      const updated = await itineraryApi.updateActivity(tripId, activityId, {
        ...payload,
        placeId: null,
      })
      applyItineraryResponse(updated, {
        keepDayNumber: currentDay.dayNumber,
        focusActivityId: activityFormState.activity.id,
      })
      setSuccessMessage(t("itineraryPlanner.manual.updateSuccess"))
    }
    setActivityFormState(null)
  }

  const handleConfirmDelete = async () => {
    if (
      tripId === undefined ||
      !currentDay ||
      !deletingActivity ||
      deletingActivity.backendActivityId === undefined ||
      isDeletingRef.current
    ) {
      return
    }
    isDeletingRef.current = true
    setIsDeleting(true)
    setActionError(null)
    try {
      const updated = await itineraryApi.deleteActivity(
        tripId,
        deletingActivity.backendActivityId
      )
      applyItineraryResponse(updated, { keepDayNumber: currentDay.dayNumber })
      setDeletingActivity(null)
      setSuccessMessage(t("itineraryPlanner.manual.deleteSuccess"))
    } catch (error: unknown) {
      setDeletingActivity(null)
      if (error instanceof ApiError) {
        setActionError({
          message: t("itineraryPlanner.manual.errors.deleteFailed"),
          code: error.code,
        })
      } else {
        setActionError({
          message: t("itineraryPlanner.manual.errors.deleteFailed"),
          code: "ERR-UNKNOWN",
        })
      }
    } finally {
      isDeletingRef.current = false
      setIsDeleting(false)
    }
  }

  const activityFormInitialValues: ActivityFormValues = useMemo(() => {
    if (activityFormState?.mode === "edit") {
      const item = activityFormState.activity
      return {
        title: item.title,
        startTime: item.time,
        endTime: item.endTime,
        location: item.location,
        estimatedCost: String(item.estimatedCostVnd ?? 0),
        description: item.note ?? "",
        notes: extractUserNotes(item.rawNotes),
      }
    }
    return {
      title: "",
      startTime: "09:00",
      endTime: "10:00",
      location: "",
      estimatedCost: "0",
      description: "",
      notes: "",
    }
  }, [activityFormState])

  const resolvedActiveActivityId =
    currentDay &&
    activeActivityId &&
    currentDay.activities.some((activity) => activity.id === activeActivityId)
      ? activeActivityId
      : (currentDay?.activities[0]?.id ?? null)

  const aiErrorTitle =
    aiError?.kind === "unavailable"
      ? t("itineraryPlanner.errors.unavailableTitle")
      : aiError?.kind === "invalidSchema"
        ? t("itineraryPlanner.errors.invalidSchemaTitle")
        : t("itineraryPlanner.errors.genericTitle")
  const aiErrorDescription =
    aiError?.kind === "unavailable"
      ? t("itineraryPlanner.errors.unavailableDescription")
      : aiError?.kind === "invalidSchema"
        ? t("itineraryPlanner.errors.invalidSchemaDescription")
        : t("itineraryPlanner.errors.genericDescription")

  return (
    <div className="flex flex-col gap-5">
      {!isDemoMode && loadStatus === "loading" && (
        <div role="status" aria-live="polite" className="flex flex-col gap-4">
          <span className="sr-only">{t("itineraryPlanner.loadingItinerary")}</span>
          <div
            aria-hidden="true"
            className="h-24 w-full rounded-3xl border border-border bg-card p-5 motion-safe:animate-pulse motion-reduce:animate-none"
          >
            <div className="h-5 w-1/3 rounded-md bg-muted" />
            <div className="mt-3 h-4 w-2/3 rounded-md bg-muted" />
          </div>
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
            <div className="flex flex-col gap-3 lg:col-span-6">
              {Array.from({ length: 3 }).map((_, index) => (
                <div
                  key={index}
                  aria-hidden="true"
                  className="flex flex-col gap-2 rounded-2xl border border-border bg-card p-4 motion-safe:animate-pulse motion-reduce:animate-none"
                >
                  <div className="h-4 w-1/3 rounded-md bg-muted" />
                  <div className="h-5 w-2/3 rounded-md bg-muted" />
                  <div className="h-4 w-1/2 rounded-md bg-muted" />
                </div>
              ))}
            </div>
            <div
              aria-hidden="true"
              className="hidden h-[420px] rounded-3xl border border-border bg-muted lg:col-span-6 lg:block lg:h-[540px] motion-safe:animate-pulse motion-reduce:animate-none"
            />
          </div>
        </div>
      )}

      {!isDemoMode && loadStatus === "error" && loadError?.kind === "forbidden" && (
        <div
          role="alert"
          className="flex flex-col items-start gap-3 rounded-3xl border border-destructive/40 bg-destructive/10 p-6 text-destructive"
        >
          <div className="flex items-center gap-2">
            <ShieldAlert aria-hidden="true" className="size-5 shrink-0" />
            <h2 className="font-heading text-xl font-semibold">
              {t("itineraryPlanner.loadForbiddenTitle")}
            </h2>
          </div>
          <p className="text-sm text-foreground">
            {t("itineraryPlanner.loadForbiddenDescription")}
          </p>
          <p className="text-xs tabular-nums">
            {t("itineraryPlanner.errors.errorCode", { code: loadError.code })}
          </p>
          <Button asChild className="min-h-[44px]">
            <Link href="/dashboard">{t("itineraryPlanner.backToDashboard")}</Link>
          </Button>
        </div>
      )}

      {!isDemoMode && loadStatus === "error" && loadError?.kind === "notFound" && (
        <div
          role="alert"
          className="flex flex-col items-center gap-3 rounded-3xl border border-dashed border-border bg-card px-6 py-12 text-center"
        >
          <SearchX aria-hidden="true" className="size-10 text-primary" />
          <h2 className="font-heading text-xl font-semibold">
            {t("itineraryPlanner.loadNotFoundTitle")}
          </h2>
          <p className="max-w-md text-sm text-muted-foreground">
            {t("itineraryPlanner.loadNotFoundDescription")}
          </p>
          <p className="text-xs text-muted-foreground tabular-nums">
            {t("itineraryPlanner.errors.errorCode", { code: loadError.code })}
          </p>
          <Button asChild className="mt-2 min-h-[44px]">
            <Link href="/dashboard">{t("itineraryPlanner.backToDashboard")}</Link>
          </Button>
        </div>
      )}

      {!isDemoMode && loadStatus === "error" && loadError?.kind === "generic" && (
        <div
          role="alert"
          className="flex flex-col items-start gap-3 rounded-3xl border border-destructive/40 bg-destructive/10 p-6 text-destructive"
        >
          <div className="flex items-center gap-2">
            <AlertTriangle aria-hidden="true" className="size-5 shrink-0" />
            <h2 className="font-heading text-lg font-semibold">
              {t("itineraryPlanner.loadErrorTitle")}
            </h2>
          </div>
          <p className="text-sm text-foreground">{loadError.message}</p>
          <p className="text-xs tabular-nums">
            {t("itineraryPlanner.errors.errorCode", { code: loadError.code })}
          </p>
          <Button
            type="button"
            variant="outline"
            className="min-h-[44px]"
            onClick={handleRetryLoad}
          >
            <RotateCw aria-hidden="true" />
            {t("common.retry")}
          </Button>
        </div>
      )}

      {loadStatus === "success" && (
        <>
          {tripId !== undefined && (
        <section
          aria-labelledby="ai-generate-heading"
          className="flex flex-col gap-4 rounded-3xl border border-border bg-card p-4 sm:p-5"
        >
          <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
            <div>
              <h2 id="ai-generate-heading" className="font-heading text-base font-semibold">
                {t("itineraryPlanner.aiTitle")}
              </h2>
              <p className="mt-1 text-sm text-muted-foreground">
                {t("itineraryPlanner.aiDescription")}
              </p>
            </div>
            <Button
              ref={generateButtonRef}
              type="button"
              onClick={() => handleGenerate()}
              disabled={aiStatus === "loading"}
              className="min-h-[44px] shrink-0"
            >
              {aiStatus === "loading" ? (
                <RotateCw
                  aria-hidden="true"
                  className="motion-safe:animate-spin motion-reduce:animate-none"
                />
              ) : (
                <Sparkles aria-hidden="true" />
              )}
              {aiStatus === "loading"
                ? t("itineraryPlanner.regeneratingButton")
                : t("itineraryPlanner.generateButton")}
            </Button>
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div className="flex flex-col gap-1.5">
              <label htmlFor="ai-additional-notes" className="text-sm font-medium">
                {t("itineraryPlanner.notesLabel")}
              </label>
              <Input
                id="ai-additional-notes"
                value={notes}
                onChange={(event) => setNotes(event.target.value)}
                placeholder={t("itineraryPlanner.notesPlaceholder")}
                maxLength={1000}
                disabled={aiStatus === "loading"}
                className="min-h-[44px]"
              />
            </div>
            <label className="flex min-h-[44px] items-center gap-2 self-end text-sm">
              <input
                type="checkbox"
                checked={hardBudget}
                onChange={(event) => setHardBudget(event.target.checked)}
                disabled={aiStatus === "loading"}
                className="size-4 accent-primary focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
              />
              <span>{t("itineraryPlanner.hardBudgetLabel")}</span>
            </label>
          </div>

          {aiStatus === "loading" && (
            <div role="status" aria-live="polite" className="flex flex-col gap-3">
              <span className="sr-only">{t("itineraryPlanner.loadingTitle")}</span>
              <p className="text-sm text-muted-foreground">
                {t("itineraryPlanner.loadingDescription")}
              </p>
              {Array.from({ length: 2 }).map((_, index) => (
                <div
                  key={index}
                  aria-hidden="true"
                  className="flex flex-col gap-2 rounded-2xl border border-border p-4 motion-safe:animate-pulse motion-reduce:animate-none"
                >
                  <div className="h-4 w-1/3 rounded-md bg-muted" />
                  <div className="h-6 w-2/3 rounded-md bg-muted" />
                  <div className="h-4 w-1/2 rounded-md bg-muted" />
                </div>
              ))}
            </div>
          )}

          {aiStatus === "error" && aiError && (
            <div
              role="alert"
              className="flex flex-col items-start gap-2 rounded-2xl border border-destructive/40 bg-destructive/10 p-4 text-destructive"
            >
              <div className="flex items-center gap-2">
                <AlertTriangle aria-hidden="true" className="size-4 shrink-0" />
                <p className="font-medium">{aiErrorTitle}</p>
              </div>
              <p className="text-sm text-foreground">{aiErrorDescription}</p>
              <p className="text-xs tabular-nums">
                {t("itineraryPlanner.errors.errorCode", { code: aiError.code })}
              </p>
              <Button
                type="button"
                variant="outline"
                className="min-h-[44px]"
                onClick={() => handleGenerate()}
              >
                <RotateCw aria-hidden="true" />
                {t("common.retry")}
              </Button>
            </div>
          )}

          {successMessage && (
            <div
              role="status"
              className="flex items-center gap-2 rounded-2xl border border-primary/30 bg-secondary px-4 py-3 text-sm font-medium text-secondary-foreground"
            >
              <CheckCircle2 aria-hidden="true" className="size-4 shrink-0" />
              <span>{successMessage}</span>
            </div>
          )}
        </section>
      )}

      {!currentDay && tripId !== undefined && aiStatus !== "loading" && (
        <section
          aria-labelledby="itinerary-empty-heading"
          className="flex flex-col items-center justify-center gap-3 rounded-3xl border border-dashed border-border bg-card px-6 py-12 text-center"
        >
          <span className="flex size-12 items-center justify-center rounded-2xl bg-secondary text-primary">
            <CalendarDays aria-hidden="true" className="size-6" />
          </span>
          <h2 id="itinerary-empty-heading" className="font-heading text-lg font-semibold">
            {t("itineraryPlanner.emptyTitle")}
          </h2>
          <p className="max-w-md text-sm text-muted-foreground">
            {t("itineraryPlanner.emptyDescription")}
          </p>
          <Button
            type="button"
            className="mt-1 min-h-[44px]"
            onClick={() => handleGenerate()}
          >
            <Sparkles aria-hidden="true" />
            {t("itineraryPlanner.generateButton")}
          </Button>
        </section>
      )}

      {currentDay && (
        <>
          {!isDemoMode && itineraryMeta && (
            <section
              aria-label={t("itineraryPlanner.summary.totalEstimatedCost")}
              className="flex flex-col gap-3 rounded-3xl border border-border bg-card p-4 sm:p-5"
            >
              <div className="flex flex-wrap items-center justify-between gap-4">
                <div className="flex flex-col gap-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-xs text-muted-foreground">
                      {t("itineraryPlanner.summary.totalEstimatedCost")}
                    </span>
                    <Badge variant="secondary">{t("common.estimatedBadge")}</Badge>
                    {itineraryMeta.currentVersion !== null && (
                      <Badge variant="outline" className="tabular-nums">
                        {t("itineraryPlanner.summary.versionLabel", {
                          version: itineraryMeta.currentVersion,
                        })}
                      </Badge>
                    )}
                  </div>
                  <p className="font-heading text-xl font-semibold tabular-nums text-foreground">
                    {formatCurrency(itineraryMeta.totalEstimatedCost, itineraryCurrency, locale)}
                  </p>
                </div>
                {itineraryMeta.budget !== null && (
                  <div className="flex flex-col gap-1 sm:items-end">
                    <span className="text-xs text-muted-foreground">
                      {t("itineraryPlanner.summary.tripBudget")}
                    </span>
                    <p className="font-heading text-lg font-semibold tabular-nums text-foreground">
                      {formatCurrency(itineraryMeta.budget, itineraryCurrency, locale)}
                    </p>
                  </div>
                )}
              </div>
              {itineraryMeta.budgetExceeded && itineraryMeta.budget !== null && (
                <div
                  role="alert"
                  className="flex items-start gap-2.5 rounded-2xl border border-accent/60 bg-accent/15 px-4 py-3 text-sm text-foreground"
                >
                  <AlertTriangle
                    aria-hidden="true"
                    className="mt-0.5 size-4 shrink-0 text-accent"
                  />
                  <span>
                    {t("itineraryPlanner.summary.budgetExceededBanner", {
                      total: formatCurrency(
                        itineraryMeta.totalEstimatedCost,
                        itineraryCurrency,
                        locale
                      ),
                      budget: formatCurrency(itineraryMeta.budget, itineraryCurrency, locale),
                    })}
                  </span>
                </div>
              )}
            </section>
          )}

          {/* Thanh chọn ngày */}
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div
              role="tablist"
              aria-label={t("itineraryPlanner.daySelectorAria")}
              className="flex flex-wrap gap-2"
            >
              {days.map((day) => {
                const isSelected = day.id === currentDay.id
                return (
                  <button
                    key={day.id}
                    type="button"
                    role="tab"
                    aria-selected={isSelected}
                    onClick={() => handleSelectDay(day.id)}
                    className={cn(
                      "inline-flex min-h-11 items-center gap-2 rounded-xl border px-3.5 py-2 text-sm font-medium transition-colors focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none",
                      isSelected
                        ? "border-primary bg-primary text-primary-foreground"
                        : "border-border bg-card text-foreground hover:bg-secondary hover:text-secondary-foreground"
                    )}
                  >
                    <CalendarDays aria-hidden="true" className="size-4" />
                    <span>{t("itineraryPlanner.dayTabLabel", { number: day.dayNumber })}</span>
                    <span className="text-xs opacity-80">({formatDate(day.date, locale)})</span>
                  </button>
                )
              })}
            </div>

            {/* Chuyển tab Lịch trình / Bản đồ trên Mobile & Tablet */}
            <div
              role="tablist"
              aria-label={t("itineraryPlanner.mobileViewAria")}
              className="grid grid-cols-2 gap-1 rounded-xl border border-border bg-muted p-1 lg:hidden"
            >
              <button
                type="button"
                role="tab"
                aria-selected={mobileView === "list"}
                onClick={() => setMobileView("list")}
                className={cn(
                  "inline-flex min-h-10 items-center justify-center gap-2 rounded-lg px-3 py-1.5 text-sm font-medium transition-colors focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none",
                  mobileView === "list"
                    ? "bg-card text-foreground shadow-xs"
                    : "text-muted-foreground hover:text-foreground"
                )}
              >
                <List aria-hidden="true" className="size-4" />
                {t("itineraryPlanner.mobileListTab")}
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={mobileView === "map"}
                onClick={() => setMobileView("map")}
                className={cn(
                  "inline-flex min-h-10 items-center justify-center gap-2 rounded-lg px-3 py-1.5 text-sm font-medium transition-colors focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none",
                  mobileView === "map"
                    ? "bg-card text-foreground shadow-xs"
                    : "text-muted-foreground hover:text-foreground"
                )}
              >
                <MapIcon aria-hidden="true" className="size-4" />
                {t("itineraryPlanner.mobileMapTab", { count: mapPoints.length })}
              </button>
            </div>
          </div>

          {/* Bố cục chia đôi trên desktop (lg:grid-cols-12) */}
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
            {/* Danh sách hoạt động */}
            <div
              className={cn(
                "flex flex-col gap-3 lg:col-span-6",
                mobileView === "map" ? "hidden lg:flex" : "flex"
              )}
            >
              <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-border bg-secondary/40 px-4 py-2.5">
                <div>
                  <p className="font-heading text-sm font-semibold text-foreground">
                    {t("itineraryPlanner.daySummaryHeading", { number: currentDay.dayNumber })}
                    {currentDay.summary ? ` · ${currentDay.summary}` : ""}
                  </p>
                  <p className="text-xs text-muted-foreground">
                    {t("itineraryPlanner.dayActivityStats", {
                      count: currentDay.activities.length,
                      mapCount: mapPoints.length,
                    })}
                  </p>
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  <Badge variant="secondary">{t("common.estimatedBadge")}</Badge>
                  {tripId !== undefined && currentDay.backendDayId !== undefined && (
                    <>
                      <Button
                        type="button"
                        size="sm"
                        onClick={() => {
                          setActionError(null)
                          setActivityFormState({ mode: "create" })
                        }}
                        className="min-h-[44px]"
                      >
                        <Plus aria-hidden="true" className="size-4" />
                        {t("itineraryPlanner.manual.addButton")}
                      </Button>
                      <Button
                        ref={suggestButtonRef}
                        type="button"
                        variant="outline"
                        size="sm"
                        onClick={openSuggestDrawer}
                        className="min-h-[44px]"
                      >
                        <Sparkles aria-hidden="true" className="size-4" />
                        {t("itineraryPlanner.suggestions.buttonLabel")}
                      </Button>
                    </>
                  )}
                </div>
              </div>

              {actionError && (
                <div
                  role="alert"
                  className="flex items-start gap-2.5 rounded-2xl border border-destructive/40 bg-destructive/10 px-4 py-3 text-sm text-foreground"
                >
                  <AlertTriangle
                    aria-hidden="true"
                    className="mt-0.5 size-4 shrink-0 text-destructive"
                  />
                  <div className="flex flex-1 flex-col gap-0.5">
                    <p className="font-medium text-destructive">{actionError.message}</p>
                    <p className="text-xs text-muted-foreground tabular-nums">
                      {t("itineraryPlanner.errors.errorCode", { code: actionError.code })}
                    </p>
                  </div>
                </div>
              )}

              {currentDay.activities.length === 0 ? (
                <div
                  role="status"
                  className="flex flex-col items-center justify-center gap-2 rounded-2xl border border-dashed border-border bg-card px-6 py-10 text-center"
                >
                  <span className="flex size-10 items-center justify-center rounded-xl bg-secondary text-primary">
                    <CalendarDays aria-hidden="true" className="size-5" />
                  </span>
                  <p className="font-heading text-base font-semibold text-foreground">
                    {t("itineraryPlanner.dayEmptyTitle", { number: currentDay.dayNumber })}
                  </p>
                  <p className="max-w-sm text-sm text-muted-foreground">
                    {t("itineraryPlanner.dayEmptyDescription")}
                  </p>
                  {tripId !== undefined && currentDay.backendDayId !== undefined && (
                    <Button
                      type="button"
                      className="mt-2 min-h-[44px]"
                      onClick={() => {
                        setActionError(null)
                        setActivityFormState({ mode: "create" })
                      }}
                    >
                      <Plus aria-hidden="true" className="size-4" />
                      {t("itineraryPlanner.manual.addButton")}
                    </Button>
                  )}
                </div>
              ) : (
                <>
                  <DndContext
                    sensors={dndSensors}
                    collisionDetection={closestCenter}
                    onDragEnd={handleDragEnd}
                  >
                    <SortableContext
                      items={currentDay.activities.map((activity) => activity.id)}
                      strategy={verticalListSortingStrategy}
                    >
                      <ul
                        className="flex flex-col gap-3"
                        aria-label={t("itineraryPlanner.dayActivitiesAria", {
                          number: currentDay.dayNumber,
                        })}
                      >
                        {currentDay.activities.map((activity, index) => {
                          const periodKey = periodFromTime(activity.time)
                          const formattedCost =
                            activity.estimatedCostVnd > 0
                              ? formatCurrency(
                                  activity.estimatedCostVnd,
                                  itineraryCurrency,
                                  locale
                                )
                              : formatFreeCost(itineraryCurrency, locale, t)

                          return (
                            <SortableActivityCard
                              key={activity.id}
                              activity={activity}
                              index={index}
                              total={currentDay.activities.length}
                              periodLabel={t(`itineraryPlanner.periods.${periodKey}`)}
                              formattedCost={formattedCost}
                              isSelected={activity.id === resolvedActiveActivityId}
                              markerOrder={markerOrderByActivityId.get(activity.id)}
                              disableDrag={isReordering}
                              canMutate={
                                tripId !== undefined && activity.backendActivityId !== undefined
                              }
                              reducedMotion={reducedMotion}
                              locale={locale}
                              t={t}
                              registerCardRef={(el) => {
                                cardRefs.current[activity.id] = el
                              }}
                              onSelect={() => setActiveActivityId(activity.id)}
                              onMoveUp={() => void handleReorder(index, index - 1)}
                              onMoveDown={() => void handleReorder(index, index + 1)}
                              onEdit={() => {
                                setActionError(null)
                                setActivityFormState({ mode: "edit", activity })
                              }}
                              onDelete={() => {
                                setActionError(null)
                                setDeletingActivity(activity)
                              }}
                            />
                          )
                        })}
                      </ul>
                    </SortableContext>
                  </DndContext>
                  <p className="text-xs text-muted-foreground">
                    {t("itineraryPlanner.reorderHint")}
                  </p>
                </>
              )}
            </div>

            {/* Bản đồ tương tác */}
            <div
              className={cn(
                "lg:col-span-6",
                mobileView === "list" ? "hidden lg:block" : "block"
              )}
            >
              <div className="lg:sticky lg:top-6">
                <MapView
                  points={mapPoints}
                  activeId={resolvedActiveActivityId}
                  onSelect={handleSelectFromMap}
                  resizeSignal={mobileView}
                  className="h-[420px] lg:h-[540px]"
                />
              </div>
            </div>
          </div>
        </>
      )}

      {preview && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-foreground/40 p-4 backdrop-blur-sm">
          <div
            ref={previewDialogRef}
            tabIndex={-1}
            role="dialog"
            aria-modal="true"
            aria-labelledby="ai-preview-title"
            className="flex max-h-[90vh] w-full max-w-2xl flex-col overflow-hidden rounded-3xl border border-border bg-card shadow-xl focus:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          >
            <div className="flex items-start justify-between gap-3 border-b border-border p-5">
              <div>
                <h2 id="ai-preview-title" className="font-heading text-xl font-semibold">
                  {t("itineraryPlanner.preview.title")}
                </h2>
                <p className="mt-1 text-sm text-muted-foreground">
                  {t("itineraryPlanner.preview.description")}
                </p>
              </div>
              <Button
                type="button"
                variant="ghost"
                size="icon-sm"
                className="min-h-[44px] min-w-[44px]"
                aria-label={t("itineraryPlanner.preview.closeLabel")}
                onClick={closePreview}
                disabled={isConfirming}
              >
                <X aria-hidden="true" className="size-4" />
              </Button>
            </div>

            <div className="flex flex-col gap-4 overflow-y-auto p-5">
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div className="rounded-2xl border border-border bg-secondary/40 p-4">
                  <p className="text-xs text-muted-foreground">
                    {t("itineraryPlanner.preview.totalEstimatedCost")}
                  </p>
                  <p className="mt-1 font-heading text-lg font-semibold tabular-nums">
                    {formatCurrency(Number(preview.totalEstimatedCost), preview.currency, locale)}
                  </p>
                  <Badge variant="secondary" className="mt-2">
                    {t("common.estimatedBadge")}
                  </Badge>
                </div>
                <div className="rounded-2xl border border-border bg-secondary/40 p-4">
                  <p className="text-xs text-muted-foreground">
                    {t("itineraryPlanner.preview.daysLabel")}
                  </p>
                  <p className="mt-1 font-heading text-lg font-semibold tabular-nums">
                    {t("itineraryPlanner.preview.daysCount", { count: preview.days.length })}
                  </p>
                </div>
              </div>

              {preview.budgetExceeded && preview.hardBudget && (
                <div
                  role="alert"
                  className="flex flex-col gap-3 rounded-2xl border border-destructive/60 bg-destructive/10 p-4 text-sm text-foreground"
                >
                  <div className="flex items-start gap-2.5">
                    <AlertTriangle
                      aria-hidden="true"
                      className="mt-0.5 size-4 shrink-0 text-destructive"
                    />
                    <div className="flex flex-col gap-1">
                      <p className="font-semibold text-destructive">
                        {t("itineraryPlanner.preview.hardBudgetExceededTitle")}
                      </p>
                      <p>{t("itineraryPlanner.preview.hardBudgetExceededWarning")}</p>
                    </div>
                  </div>

                  <div>
                    <Button
                      type="button"
                      variant="outline"
                      className="min-h-[44px]"
                      onClick={() => handleGenerate(true)}
                      disabled={isConfirming}
                    >
                      <RotateCw aria-hidden="true" />
                      {t("itineraryPlanner.preview.regenerateBudgetButton")}
                    </Button>
                  </div>

                  <label
                    htmlFor="hard-budget-override"
                    className="flex min-h-[44px] cursor-pointer items-center gap-2.5 rounded-xl border border-destructive/30 bg-background/80 px-3 py-2 text-sm font-medium"
                  >
                    <input
                      id="hard-budget-override"
                      type="checkbox"
                      checked={hardBudgetOverrideAccepted}
                      onChange={(event) => setHardBudgetOverrideAccepted(event.target.checked)}
                      disabled={isConfirming}
                      className="size-4 shrink-0 accent-primary focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
                    />
                    <span>{t("itineraryPlanner.preview.hardBudgetOverrideLabel")}</span>
                  </label>
                </div>
              )}

              {preview.budgetExceeded && !preview.hardBudget && (
                <div
                  role="alert"
                  className="flex items-start gap-2.5 rounded-2xl border border-accent/60 bg-accent/15 px-4 py-3 text-sm text-foreground"
                >
                  <AlertTriangle aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-accent" />
                  <span>{t("itineraryPlanner.preview.budgetExceededWarning")}</span>
                </div>
              )}

              <ul className="flex flex-col gap-4">
                {preview.days.map((day) => (
                  <li key={day.dayNumber} className="rounded-2xl border border-border p-4">
                    <h3 className="font-heading text-base font-semibold">
                      {t("itineraryPlanner.preview.dayLabel", { number: day.dayNumber })} ·{" "}
                      {formatDate(day.date, locale)}
                    </h3>
                    {day.summary && (
                      <p className="mt-1 text-sm text-muted-foreground">{day.summary}</p>
                    )}
                    {day.activities.length === 0 ? (
                      <p className="mt-3 rounded-xl border border-dashed border-border px-3 py-4 text-center text-sm text-muted-foreground">
                        {t("itineraryPlanner.dayEmptyTitle", { number: day.dayNumber })}
                      </p>
                    ) : (
                      <ul className="mt-3 flex flex-col gap-2.5">
                        {day.activities.map((activity, index) => (
                          <li
                            key={`${day.dayNumber}-${index}`}
                            className="rounded-xl border border-border/70 bg-background/60 p-3"
                          >
                            <div className="flex flex-wrap items-center justify-between gap-2">
                              <p className="font-medium">{activity.title}</p>
                              <span className="text-xs text-muted-foreground tabular-nums">
                                {t(`itineraryPlanner.periods.${periodFromTime(activity.startTime)}`)} ·{" "}
                                {formatTimeLabel(activity.startTime)}–
                                {formatTimeLabel(activity.endTime)}
                              </span>
                            </div>
                            {activity.location && (
                              <p className="mt-1 flex items-center gap-1.5 text-sm text-muted-foreground">
                                <MapPin
                                  aria-hidden="true"
                                  className="size-3.5 shrink-0 text-primary"
                                />
                                <span className="truncate">{activity.location}</span>
                              </p>
                            )}
                            <div className="mt-2 flex flex-wrap items-center gap-2 text-xs">
                              <span className="font-medium tabular-nums">
                                {Number(activity.estimatedCost) > 0
                                  ? formatCurrency(
                                      Number(activity.estimatedCost),
                                      preview.currency,
                                      locale
                                    )
                                  : formatFreeCost(preview.currency, locale, t)}
                              </span>
                              <Badge variant="secondary">{t("common.estimatedBadge")}</Badge>
                              <Badge
                                variant={activity.verified ? "secondary" : "outline"}
                                className="gap-1"
                              >
                                {activity.verified ? (
                                  <BadgeCheck aria-hidden="true" className="size-3.5" />
                                ) : (
                                  <BadgeX aria-hidden="true" className="size-3.5" />
                                )}
                                {activity.verified
                                  ? t("itineraryPlanner.preview.placeVerified")
                                  : t("itineraryPlanner.preview.placeUnverified")}
                              </Badge>
                            </div>
                          </li>
                        ))}
                      </ul>
                    )}
                  </li>
                ))}
              </ul>

              {confirmError && (
                <p role="alert" className="text-sm text-destructive">
                  {confirmError}
                </p>
              )}
            </div>

            <div className="flex flex-col-reverse gap-2 border-t border-border p-4 sm:flex-row sm:justify-end">
              <Button
                type="button"
                variant="outline"
                className="min-h-[44px]"
                onClick={closePreview}
                disabled={isConfirming}
              >
                {t("itineraryPlanner.preview.cancelButton")}
              </Button>
              <Button
                type="button"
                className="min-h-[44px]"
                onClick={handleConfirm}
                disabled={
                  isConfirming ||
                  (preview.budgetExceeded && preview.hardBudget && !hardBudgetOverrideAccepted)
                }
              >
                {isConfirming
                  ? t("itineraryPlanner.preview.confirmingButton")
                  : t("itineraryPlanner.preview.confirmButton")}
              </Button>
            </div>
          </div>
        </div>
      )}

      {isSuggestOpen && currentDay && (
        <div className="fixed inset-0 z-50 flex items-center justify-end bg-foreground/40 backdrop-blur-sm">
          <div
            ref={suggestDialogRef}
            tabIndex={-1}
            role="dialog"
            aria-modal="true"
            aria-labelledby="suggest-activities-title"
            className="flex h-full w-full max-w-lg flex-col overflow-hidden border-l border-border bg-card shadow-xl focus:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          >
            <div className="flex items-start justify-between gap-3 border-b border-border p-5">
              <div>
                <h2 id="suggest-activities-title" className="font-heading text-xl font-semibold">
                  {t("itineraryPlanner.suggestions.drawerTitle", { number: currentDay.dayNumber })}
                </h2>
                <p className="mt-1 text-sm text-muted-foreground">
                  {t("itineraryPlanner.suggestions.drawerDescription")}
                </p>
              </div>
              <Button
                type="button"
                variant="ghost"
                size="icon-sm"
                className="min-h-[44px] min-w-[44px]"
                aria-label={t("itineraryPlanner.suggestions.closeLabel")}
                onClick={closeSuggestDrawer}
                disabled={suggestStatus === "loading"}
              >
                <X aria-hidden="true" className="size-4" />
              </Button>
            </div>

            <div className="flex flex-1 flex-col gap-4 overflow-y-auto p-5">
              <div className="flex flex-col gap-3 rounded-2xl border border-border bg-secondary/25 p-4">
                <div className="flex flex-col gap-1.5">
                  <label htmlFor="suggest-period-select" className="text-sm font-medium">
                    {t("itineraryPlanner.suggestions.periodLabel")}
                  </label>
                  <select
                    id="suggest-period-select"
                    value={suggestPeriod}
                    onChange={(event) =>
                      setSuggestPeriod(event.target.value as SuggestionPeriod | "")
                    }
                    disabled={suggestStatus === "loading"}
                    className="min-h-[44px] rounded-xl border border-input bg-background px-3 text-sm focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none"
                  >
                    <option value="">{t("itineraryPlanner.suggestions.periods.all")}</option>
                    <option value="MORNING">
                      {t("itineraryPlanner.suggestions.periods.MORNING")}
                    </option>
                    <option value="NOON">{t("itineraryPlanner.suggestions.periods.NOON")}</option>
                    <option value="AFTERNOON">
                      {t("itineraryPlanner.suggestions.periods.AFTERNOON")}
                    </option>
                    <option value="EVENING">
                      {t("itineraryPlanner.suggestions.periods.EVENING")}
                    </option>
                  </select>
                </div>

                <div className="flex flex-col gap-1.5">
                  <label htmlFor="suggest-notes-input" className="text-sm font-medium">
                    {t("itineraryPlanner.suggestions.notesLabel")}
                  </label>
                  <Input
                    id="suggest-notes-input"
                    value={suggestNotes}
                    onChange={(event) => setSuggestNotes(event.target.value)}
                    placeholder={t("itineraryPlanner.suggestions.notesPlaceholder")}
                    maxLength={1000}
                    disabled={suggestStatus === "loading"}
                    className="min-h-[44px]"
                  />
                </div>

                <Button
                  type="button"
                  onClick={handleFetchSuggestions}
                  disabled={suggestStatus === "loading"}
                  className="min-h-[44px]"
                >
                  {suggestStatus === "loading" ? (
                    <RotateCw
                      aria-hidden="true"
                      className="motion-safe:animate-spin motion-reduce:animate-none"
                    />
                  ) : (
                    <Sparkles aria-hidden="true" />
                  )}
                  {suggestStatus === "loading"
                    ? t("itineraryPlanner.suggestions.loadingButton")
                    : t("itineraryPlanner.suggestions.submitButton")}
                </Button>
              </div>

              {suggestStatus === "loading" && (
                <div role="status" aria-live="polite" className="flex flex-col gap-3">
                  <p className="text-sm text-muted-foreground">
                    {t("itineraryPlanner.suggestions.loadingDescription")}
                  </p>
                  {Array.from({ length: 3 }).map((_, index) => (
                    <div
                      key={index}
                      aria-hidden="true"
                      className="flex flex-col gap-2 rounded-2xl border border-border p-4 motion-safe:animate-pulse motion-reduce:animate-none"
                    >
                      <div className="h-4 w-1/3 rounded-md bg-muted" />
                      <div className="h-5 w-2/3 rounded-md bg-muted" />
                      <div className="h-4 w-1/2 rounded-md bg-muted" />
                    </div>
                  ))}
                </div>
              )}

              {suggestStatus === "error" && suggestError && (
                <div
                  role="alert"
                  className="flex flex-col items-start gap-2 rounded-2xl border border-destructive/40 bg-destructive/10 p-4 text-destructive"
                >
                  <div className="flex items-center gap-2">
                    <AlertTriangle aria-hidden="true" className="size-4 shrink-0" />
                    <p className="font-medium">
                      {suggestError.kind === "unavailable"
                        ? t("itineraryPlanner.suggestions.errors.unavailableTitle")
                        : suggestError.kind === "invalidSchema"
                          ? t("itineraryPlanner.suggestions.errors.invalidSchemaTitle")
                          : t("itineraryPlanner.suggestions.errors.genericTitle")}
                    </p>
                  </div>
                  <p className="text-sm text-foreground">
                    {suggestError.kind === "unavailable"
                      ? t("itineraryPlanner.suggestions.errors.unavailableDescription")
                      : suggestError.kind === "invalidSchema"
                        ? t("itineraryPlanner.suggestions.errors.invalidSchemaDescription")
                        : t("itineraryPlanner.suggestions.errors.genericDescription")}
                  </p>
                  <p className="text-xs tabular-nums">
                    {t("itineraryPlanner.errors.errorCode", { code: suggestError.code })}
                  </p>
                  <Button
                    type="button"
                    variant="outline"
                    className="min-h-[44px]"
                    onClick={handleFetchSuggestions}
                  >
                    <RotateCw aria-hidden="true" />
                    {t("common.retry")}
                  </Button>
                </div>
              )}

              {suggestStatus === "loaded" && suggestions.length === 0 && (
                <div className="flex flex-col items-center gap-2 rounded-2xl border border-dashed border-border p-6 text-center">
                  <Sparkles aria-hidden="true" className="size-6 text-primary" />
                  <p className="font-medium">{t("itineraryPlanner.suggestions.emptyTitle")}</p>
                  <p className="text-sm text-muted-foreground">
                    {t("itineraryPlanner.suggestions.emptyDescription")}
                  </p>
                </div>
              )}

              {suggestStatus === "loaded" && suggestions.length > 0 && (
                <ul className="flex flex-col gap-3">
                  {suggestions.map((suggestion, index) => {
                    const key = suggestionKey(suggestion, index)
                    const isAdded = addedSuggestionKeys.includes(key)
                    return (
                      <li
                        key={key}
                        className="flex flex-col gap-2.5 rounded-2xl border border-border bg-background/70 p-4"
                      >
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <h3 className="font-heading text-base font-semibold">
                            {suggestion.title}
                          </h3>
                          <span className="text-xs text-muted-foreground tabular-nums">
                            {t(`itineraryPlanner.periods.${periodFromTime(suggestion.startTime)}`)} ·{" "}
                            {formatTimeLabel(suggestion.startTime)}–
                            {formatTimeLabel(suggestion.endTime)}
                          </span>
                        </div>

                        {suggestion.description && (
                          <p className="text-sm text-muted-foreground">{suggestion.description}</p>
                        )}

                        {suggestion.location && (
                          <p className="flex items-center gap-1.5 text-sm text-muted-foreground">
                            <MapPin aria-hidden="true" className="size-3.5 shrink-0 text-primary" />
                            <span className="truncate">{suggestion.location}</span>
                          </p>
                        )}

                        <div className="flex flex-wrap items-center gap-2 text-xs">
                          <span className="font-medium tabular-nums">
                            {Number(suggestion.estimatedCost) > 0
                              ? formatCurrency(
                                  Number(suggestion.estimatedCost),
                                  itineraryCurrency,
                                  locale
                                )
                              : formatFreeCost(itineraryCurrency, locale, t)}
                          </span>
                          {suggestion.isEstimated && (
                            <Badge variant="secondary">{t("common.estimatedBadge")}</Badge>
                          )}
                          <Badge
                            variant={suggestion.verified ? "secondary" : "outline"}
                            className="gap-1"
                          >
                            {suggestion.verified ? (
                              <BadgeCheck aria-hidden="true" className="size-3.5" />
                            ) : (
                              <BadgeX aria-hidden="true" className="size-3.5" />
                            )}
                            {suggestion.verified
                              ? t("itineraryPlanner.preview.placeVerified")
                              : t("itineraryPlanner.preview.placeUnverified")}
                          </Badge>
                          {suggestion.timeConflict && (
                            <Badge variant="outline" className="gap-1 text-destructive">
                              <AlertTriangle aria-hidden="true" className="size-3.5" />
                              {t("itineraryPlanner.suggestions.timeConflictBadge")}
                            </Badge>
                          )}
                          {suggestion.exceedsRemainingBudget && (
                            <Badge variant="outline" className="gap-1">
                              <AlertTriangle aria-hidden="true" className="size-3.5" />
                              {t("itineraryPlanner.suggestions.exceedsBudgetBadge")}
                            </Badge>
                          )}
                        </div>

                        <div className="pt-1">
                          <Button
                            type="button"
                            variant={isAdded ? "secondary" : "default"}
                            size="sm"
                            disabled={isAdded}
                            onClick={() => handleAddSuggestion(suggestion, index)}
                            className="min-h-[44px]"
                          >
                            {isAdded ? (
                              <CheckCircle2 aria-hidden="true" className="size-4" />
                            ) : (
                              <Plus aria-hidden="true" className="size-4" />
                            )}
                            {isAdded
                              ? t("itineraryPlanner.suggestions.addedButton")
                              : t("itineraryPlanner.suggestions.addButton")}
                          </Button>
                        </div>
                      </li>
                    )
                  })}
                </ul>
              )}
            </div>
          </div>
        </div>
      )}

      {activityFormState && currentDay && (
        <ActivityFormDialog
          mode={activityFormState.mode}
          initialValues={activityFormInitialValues}
          onSubmit={handleSaveActivityForm}
          onClose={() => setActivityFormState(null)}
        />
      )}

      {deletingActivity && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-foreground/40 p-4 backdrop-blur-sm">
          <div
            ref={deleteDialogRef}
            tabIndex={-1}
            role="dialog"
            aria-modal="true"
            aria-labelledby="delete-activity-title"
            className="flex w-full max-w-md flex-col gap-4 rounded-3xl border border-border bg-card p-6 shadow-xl focus:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          >
            <div className="flex items-start gap-3">
              <AlertTriangle
                aria-hidden="true"
                className="mt-0.5 size-5 shrink-0 text-destructive"
              />
              <div>
                <h2 id="delete-activity-title" className="font-heading text-lg font-semibold">
                  {t("itineraryPlanner.manual.deleteConfirmTitle")}
                </h2>
                <p className="mt-1 text-sm text-muted-foreground">
                  {t("itineraryPlanner.manual.deleteConfirmDescription", {
                    title: deletingActivity.title,
                  })}
                </p>
              </div>
            </div>
            <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
              <Button
                type="button"
                variant="outline"
                className="min-h-[44px]"
                disabled={isDeleting}
                onClick={() => setDeletingActivity(null)}
              >
                {t("itineraryPlanner.manual.cancel")}
              </Button>
              <Button
                type="button"
                variant="destructive"
                className="min-h-[44px]"
                disabled={isDeleting}
                onClick={() => void handleConfirmDelete()}
              >
                {isDeleting && (
                  <RotateCw
                    aria-hidden="true"
                    className="motion-safe:animate-spin motion-reduce:animate-none"
                  />
                )}
                {isDeleting
                  ? t("itineraryPlanner.manual.deletingButton")
                  : t("itineraryPlanner.manual.deleteConfirmButton")}
              </Button>
            </div>
          </div>
        </div>
      )}
        </>
      )}
    </div>
  )
}
