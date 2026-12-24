import { useEffect, useMemo, useRef, useState } from "react"
import {
  CalendarDays,
  Clock,
  List,
  Map as MapIcon,
  MapPin,
  MapPinOff,
  MoveDown,
  MoveUp,
} from "lucide-react"

import MapView, { type MapPoint } from "@/components/map/MapView"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { cn } from "@/lib/utils"

type DayPeriod = "Sáng" | "Trưa" | "Chiều" | "Tối"

interface ActivityItem {
  id: string
  period: DayPeriod
  time: string
  duration: string
  title: string
  location: string
  lat: number | null
  lng: number | null
  estimatedCostVnd: number
  note?: string
}

interface ItineraryDay {
  id: string
  dayNumber: number
  dateLabel: string
  summary: string
  activities: ActivityItem[]
}

const INITIAL_DAYS: ItineraryDay[] = [
  {
    id: "day-1",
    dayNumber: 1,
    dateLabel: "20/12/2026",
    summary: "Trung tâm Đà Nẵng & Biển Mỹ Khê",
    activities: [
      {
        id: "d1-a1",
        period: "Sáng",
        time: "08:00",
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
        period: "Sáng",
        time: "09:30",
        duration: "90 phút",
        title: "Tham quan Bảo tàng Điêu khắc Chăm",
        location: "Số 02 Đường 2/9, Hải Châu",
        lat: 16.0606,
        lng: 108.2235,
        estimatedCostVnd: 120000,
      },
      {
        id: "d1-a3",
        period: "Trưa",
        time: "12:00",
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
        period: "Chiều",
        time: "16:00",
        duration: "120 phút",
        title: "Dạo biển Mỹ Khê",
        location: "Bãi biển Mỹ Khê, Sơn Trà",
        lat: 16.0596,
        lng: 108.2468,
        estimatedCostVnd: 150000,
      },
      {
        id: "d1-a5",
        period: "Tối",
        time: "19:30",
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
    dateLabel: "21/12/2026",
    summary: "Bán đảo Sơn Trà & Ngũ Hành Sơn",
    activities: [
      {
        id: "d2-a1",
        period: "Sáng",
        time: "08:00",
        duration: "150 phút",
        title: "Viếng Chùa Linh Ứng Bãi Bụt",
        location: "Bán đảo Sơn Trà, Đà Nẵng",
        lat: 16.1002,
        lng: 108.2776,
        estimatedCostVnd: 100000,
      },
      {
        id: "d2-a2",
        period: "Chiều",
        time: "14:30",
        duration: "150 phút",
        title: "Khám phá danh thắng Ngũ Hành Sơn",
        location: "81 Huyền Trân Công Chúa, Ngũ Hành Sơn",
        lat: 16.0033,
        lng: 108.2631,
        estimatedCostVnd: 220000,
      },
      {
        id: "d2-a3",
        period: "Tối",
        time: "19:00",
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
    dateLabel: "22/12/2026",
    summary: "Mua sắm đặc sản & ra sân bay",
    activities: [
      {
        id: "d3-a1",
        period: "Sáng",
        time: "09:00",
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

const currencyFormatter = new Intl.NumberFormat("vi-VN")

function formatVnd(amount: number): string {
  return `${currencyFormatter.format(amount)} VND`
}

function hasCoordinates(activity: ActivityItem): boolean {
  return (
    typeof activity.lat === "number" &&
    typeof activity.lng === "number" &&
    Number.isFinite(activity.lat) &&
    Number.isFinite(activity.lng)
  )
}

export default function ItineraryPlanner() {
  const [days, setDays] = useState<ItineraryDay[]>(INITIAL_DAYS)
  const [selectedDayId, setSelectedDayId] = useState<string>(INITIAL_DAYS[0].id)
  const [activeActivityId, setActiveActivityId] = useState<string | null>(
    INITIAL_DAYS[0].activities[0]?.id ?? null
  )
  const [mobileView, setMobileView] = useState<"list" | "map">("list")
  const cardRefs = useRef<Record<string, HTMLLIElement | null>>({})

  const currentDay = useMemo(
    () => days.find((day) => day.id === selectedDayId) ?? days[0],
    [days, selectedDayId]
  )

  const mapPoints: MapPoint[] = useMemo(() => {
    if (!currentDay) return []
    let markerOrder = 0
    return currentDay.activities.reduce<MapPoint[]>((acc, activity) => {
      if (!hasCoordinates(activity)) return acc
      markerOrder += 1
      acc.push({
        id: activity.id,
        lat: activity.lat,
        lng: activity.lng,
        label: activity.location,
        subtitle: `${activity.time} · ${activity.title}`,
        order: markerOrder,
      })
      return acc
    }, [])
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

  const handleSelectFromMap = (id: string) => {
    setActiveActivityId(id)
    const cardEl = cardRefs.current[id]
    if (cardEl) {
      cardEl.scrollIntoView({ behavior: "smooth", block: "nearest" })
    }
  }

  const handleMoveActivity = (index: number, targetIndex: number) => {
    if (!currentDay || targetIndex < 0 || targetIndex >= currentDay.activities.length) return

    setDays((prevDays) =>
      prevDays.map((day) => {
        if (day.id !== currentDay.id) return day
        const nextActivities = [...day.activities]
        const [moved] = nextActivities.splice(index, 1)
        nextActivities.splice(targetIndex, 0, moved)
        return { ...day, activities: nextActivities }
      })
    )
  }

  useEffect(() => {
    if (!currentDay) return
    if (
      activeActivityId &&
      currentDay.activities.some((activity) => activity.id === activeActivityId)
    ) {
      return
    }
    setActiveActivityId(currentDay.activities[0]?.id ?? null)
  }, [activeActivityId, currentDay])

  return (
    <div className="flex flex-col gap-5">
      {/* Thanh chọn ngày */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div
          role="tablist"
          aria-label="Chọn ngày trong lịch trình"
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
                <span>Ngày {day.dayNumber}</span>
                <span className="text-xs opacity-80">({day.dateLabel})</span>
              </button>
            )
          })}
        </div>

        {/* Chuyển tab Lịch trình / Bản đồ trên Mobile & Tablet */}
        <div
          role="tablist"
          aria-label="Chế độ xem trên màn hình nhỏ"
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
            Lịch trình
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
            Bản đồ ({mapPoints.length})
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
          <div className="flex items-center justify-between gap-2 rounded-xl border border-border bg-secondary/40 px-4 py-2.5">
            <div>
              <p className="font-heading text-sm font-semibold text-foreground">
                Ngày {currentDay.dayNumber} · {currentDay.summary}
              </p>
              <p className="text-xs text-muted-foreground">
                {currentDay.activities.length} hoạt động · {mapPoints.length} điểm trên bản đồ
              </p>
            </div>
            <Badge variant="secondary">Ước tính</Badge>
          </div>

          <ul className="flex flex-col gap-3" aria-label={`Hoạt động ngày ${currentDay.dayNumber}`}>
            {currentDay.activities.map((activity, index) => {
              const isSelected = activity.id === activeActivityId
              const markerOrder = markerOrderByActivityId.get(activity.id)
              const hasCoord = markerOrder !== undefined

              return (
                <li
                  key={activity.id}
                  ref={(el) => {
                    cardRefs.current[activity.id] = el
                  }}
                  className={cn(
                    "rounded-2xl border bg-card p-4 transition-colors",
                    isSelected
                      ? "border-accent ring-2 ring-accent/40"
                      : "border-border hover:border-primary/40"
                  )}
                >
                  <div className="flex items-start gap-3">
                    <button
                      type="button"
                      onClick={() => setActiveActivityId(activity.id)}
                      aria-pressed={isSelected}
                      className="flex flex-1 items-start gap-3 text-left focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none rounded-xl"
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
                            ? `Điểm dừng số ${markerOrder}`
                            : "Hoạt động chưa có tọa độ"
                        }
                      >
                        {hasCoord ? markerOrder : <MapPinOff aria-hidden="true" className="size-3.5" />}
                      </span>

                      <div className="min-w-0 flex-1">
                        <div className="flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
                          <span className="font-medium text-foreground">{activity.period}</span>
                          <span>·</span>
                          <span className="inline-flex items-center gap-1 tabular-nums">
                            <Clock aria-hidden="true" className="size-3" />
                            {activity.time} ({activity.duration})
                          </span>
                        </div>

                        <h3 className="mt-1 font-heading text-base font-semibold text-foreground">
                          {activity.title}
                        </h3>

                        <p className="mt-1 flex items-center gap-1.5 text-sm text-muted-foreground">
                          <MapPin aria-hidden="true" className="size-3.5 shrink-0 text-primary" />
                          <span className="truncate">{activity.location}</span>
                        </p>

                        <div className="mt-2 flex flex-wrap items-center gap-2">
                          <span className="text-xs font-medium text-foreground tabular-nums">
                            {activity.estimatedCostVnd > 0
                              ? formatVnd(activity.estimatedCostVnd)
                              : "Miễn phí / 0 VND"}
                          </span>
                          {!hasCoord ? (
                            <Badge variant="outline" className="text-[11px]">
                              Thiếu tọa độ
                            </Badge>
                          ) : null}
                        </div>

                        {activity.note ? (
                          <p className="mt-1.5 text-xs text-muted-foreground">{activity.note}</p>
                        ) : null}
                      </div>
                    </button>

                    {/* Nút đổi thứ tự thay thế kéo thả (accessibility) */}
                    <div className="flex shrink-0 flex-col gap-1">
                      <Button
                        type="button"
                        variant="ghost"
                        size="icon-sm"
                        disabled={index === 0}
                        onClick={() => handleMoveActivity(index, index - 1)}
                        aria-label={`Đưa "${activity.title}" lên`}
                      >
                        <MoveUp aria-hidden="true" className="size-4" />
                      </Button>
                      <Button
                        type="button"
                        variant="ghost"
                        size="icon-sm"
                        disabled={index === currentDay.activities.length - 1}
                        onClick={() => handleMoveActivity(index, index + 1)}
                        aria-label={`Đưa "${activity.title}" xuống`}
                      >
                        <MoveDown aria-hidden="true" className="size-4" />
                      </Button>
                    </div>
                  </div>
                </li>
              )
            })}
          </ul>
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
              activeId={activeActivityId}
              onSelect={handleSelectFromMap}
              className="h-[420px] lg:h-[540px]"
            />
          </div>
        </div>
      </div>
    </div>
  )
}
