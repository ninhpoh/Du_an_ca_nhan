import { useEffect, useMemo, useRef, useState } from "react"
import L from "leaflet"
import "leaflet/dist/leaflet.css"
import { MapContainer, Marker, Popup, TileLayer, useMap } from "react-leaflet"
import { AlertTriangle, Loader2, MapPinOff } from "lucide-react"

import {
  DEFAULT_CENTER,
  DEFAULT_ZOOM,
  MAX_ZOOM,
  TILE_ATTRIBUTION,
  TILE_URL,
} from "@/lib/map-config"
import { cn } from "@/lib/utils"

export interface MapPoint {
  id: string
  lat?: number | null
  lng?: number | null
  label: string
  order: number
  subtitle?: string
}

export interface MapViewProps {
  points: MapPoint[]
  activeId?: string | null
  onSelect?: (id: string) => void
  isLoading?: boolean
  emptyMessage?: string
  className?: string
}

interface ValidMapPoint extends MapPoint {
  lat: number
  lng: number
}

function hasValidCoordinates(point: MapPoint): point is ValidMapPoint {
  return (
    typeof point.lat === "number" &&
    typeof point.lng === "number" &&
    Number.isFinite(point.lat) &&
    Number.isFinite(point.lng) &&
    point.lat >= -90 &&
    point.lat <= 90 &&
    point.lng >= -180 &&
    point.lng <= 180
  )
}

function escapeHtml(text: string): string {
  return text
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;")
}

function createNumberedIcon(order: number, isActive: boolean, label: string): L.DivIcon {
  const size = isActive ? 36 : 30
  const half = size / 2

  return L.divIcon({
    className: "itinerary-map-marker-wrapper",
    html: `<span class="itinerary-map-marker${
      isActive ? " itinerary-map-marker--active" : ""
    }" aria-label="${escapeHtml(label)}">${order}</span>`,
    iconSize: [size, size],
    iconAnchor: [half, half],
    popupAnchor: [0, -half],
  })
}

function usePrefersReducedMotion(): boolean {
  if (typeof window === "undefined" || !window.matchMedia) return false
  return window.matchMedia("(prefers-reduced-motion: reduce)").matches
}

interface MapViewportControllerProps {
  points: ValidMapPoint[]
  activeId?: string | null
  markerRefs: React.MutableRefObject<Record<string, L.Marker | null>>
}

function MapViewportController({ points, activeId, markerRefs }: MapViewportControllerProps) {
  const map = useMap()
  const reducedMotion = usePrefersReducedMotion()

  const pointsKey = useMemo(
    () => points.map((p) => `${p.id}:${p.lat}:${p.lng}`).join("|"),
    [points]
  )

  useEffect(() => {
    const container = map.getContainer()
    if (!container || typeof ResizeObserver === "undefined") return

    const observer = new ResizeObserver(() => {
      map.invalidateSize({ animate: false })
    })
    observer.observe(container)

    return () => observer.disconnect()
  }, [map])

  useEffect(() => {
    if (points.length === 0) {
      map.setView(DEFAULT_CENTER, DEFAULT_ZOOM, { animate: !reducedMotion })
      return
    }

    if (points.length === 1) {
      const only = points[0]
      map.setView([only.lat, only.lng], 15, { animate: !reducedMotion })
      return
    }

    const bounds = L.latLngBounds(points.map((p) => [p.lat, p.lng] as [number, number]))
    map.fitBounds(bounds, {
      padding: [40, 40],
      maxZoom: 16,
      animate: !reducedMotion,
    })
  }, [map, points, pointsKey, reducedMotion])

  useEffect(() => {
    if (!activeId) return
    const marker = markerRefs.current[activeId]
    if (!marker) return

    const latLng = marker.getLatLng()
    if (!map.getBounds().contains(latLng)) {
      map.panTo(latLng, { animate: !reducedMotion })
    }
    marker.openPopup()
  }, [activeId, map, markerRefs, reducedMotion])

  return null
}

export default function MapView({
  points,
  activeId = null,
  onSelect,
  isLoading = false,
  emptyMessage = "Chưa có địa điểm nào có tọa độ để hiển thị trên bản đồ.",
  className,
}: MapViewProps) {
  const [tileError, setTileError] = useState(false)
  const markerRefs = useRef<Record<string, L.Marker | null>>({})

  const validPoints = useMemo(() => points.filter(hasValidCoordinates), [points])

  if (isLoading) {
    return (
      <div
        role="status"
        aria-live="polite"
        className={cn(
          "flex h-full min-h-80 w-full flex-col items-center justify-center gap-3 rounded-2xl border border-border bg-muted/60 p-6 text-center",
          className
        )}
      >
        <Loader2 aria-hidden="true" className="size-6 animate-spin text-primary" />
        <p className="text-sm font-medium text-muted-foreground">Đang tải bản đồ…</p>
      </div>
    )
  }

  return (
    <div
      className={cn(
        "relative h-full min-h-80 w-full overflow-hidden rounded-2xl border border-border bg-card",
        className
      )}
    >
      <MapContainer
        center={DEFAULT_CENTER}
        zoom={DEFAULT_ZOOM}
        maxZoom={MAX_ZOOM}
        scrollWheelZoom={false}
        className="h-full w-full"
      >
        <TileLayer
          url={TILE_URL}
          attribution={TILE_ATTRIBUTION}
          maxZoom={MAX_ZOOM}
          eventHandlers={{
            tileerror: () => setTileError(true),
            tileload: () => setTileError(false),
          }}
        />

        <MapViewportController
          points={validPoints}
          activeId={activeId}
          markerRefs={markerRefs}
        />

        {validPoints.map((point) => {
          const isActive = point.id === activeId
          return (
            <Marker
              key={point.id}
              position={[point.lat, point.lng]}
              icon={createNumberedIcon(point.order, isActive, point.label)}
              zIndexOffset={isActive ? 1000 : 0}
              ref={(instance) => {
                markerRefs.current[point.id] = instance
              }}
              eventHandlers={{
                click: () => onSelect?.(point.id),
              }}
            >
              <Popup>
                <div className="min-w-36 font-sans">
                  <p className="text-xs font-medium text-muted-foreground">
                    Điểm dừng #{point.order}
                  </p>
                  <p className="text-sm font-semibold text-foreground">{point.label}</p>
                  {point.subtitle ? (
                    <p className="mt-0.5 text-xs text-muted-foreground">{point.subtitle}</p>
                  ) : null}
                </div>
              </Popup>
            </Marker>
          )
        })}
      </MapContainer>

      {validPoints.length === 0 ? (
        <div
          role="status"
          className="pointer-events-none absolute inset-x-4 bottom-4 z-[400] flex items-center gap-2.5 rounded-xl border border-border bg-card/95 px-3.5 py-2.5 text-sm text-foreground shadow-sm backdrop-blur-xs"
        >
          <MapPinOff aria-hidden="true" className="size-4 shrink-0 text-muted-foreground" />
          <span>{emptyMessage}</span>
        </div>
      ) : null}

      {tileError ? (
        <div
          role="alert"
          className="absolute inset-x-4 top-4 z-[400] flex items-start gap-2.5 rounded-xl border border-border bg-card/95 px-3.5 py-2.5 text-xs text-foreground shadow-sm backdrop-blur-xs"
        >
          <AlertTriangle aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-accent" />
          <span>
            Không thể tải lớp bản đồ nền. Các điểm dừng vẫn được giữ nguyên trên khung bản đồ.
          </span>
        </div>
      ) : null}
    </div>
  )
}
