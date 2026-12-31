import { useCallback, useEffect, useMemo, useReducer, useRef, useState } from "react"
import L from "leaflet"
import "leaflet/dist/leaflet.css"
import { MapContainer, Marker, Popup, TileLayer, useMap } from "react-leaflet"
import { AlertTriangle, BadgeCheck, BadgeX, Loader2, MapPinOff, RotateCw } from "lucide-react"

import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { useI18n } from "@/i18n/useI18n"
import {
  DEFAULT_CENTER,
  DEFAULT_ZOOM,
  MAX_ZOOM,
  TILE_ATTRIBUTION,
  TILE_URL,
} from "@/lib/map-config"
import {
  filterValidMapPoints,
  INITIAL_TILE_ERROR_STATE,
  tileErrorReducer,
  type MapPoint,
  type ValidMapPoint,
} from "@/lib/map-utils"
import { cn } from "@/lib/utils"

export type { MapPoint }

export interface MapViewProps {
  points: MapPoint[]
  activeId?: string | null
  onSelect?: (id: string) => void
  isLoading?: boolean
  emptyMessage?: string
  resizeSignal?: string | number
  className?: string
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
  const [reduced, setReduced] = useState(() => {
    if (typeof window === "undefined" || !window.matchMedia) return false
    return window.matchMedia("(prefers-reduced-motion: reduce)").matches
  })

  useEffect(() => {
    if (typeof window === "undefined" || !window.matchMedia) return
    const mediaQuery = window.matchMedia("(prefers-reduced-motion: reduce)")
    const handleChange = (event: MediaQueryListEvent) => setReduced(event.matches)
    mediaQuery.addEventListener("change", handleChange)
    return () => mediaQuery.removeEventListener("change", handleChange)
  }, [])

  return reduced
}

interface MapViewportControllerProps {
  points: ValidMapPoint[]
  activeId?: string | null
  resizeSignal?: string | number
  markerRefs: React.RefObject<Record<string, L.Marker | null>>
}

function MapViewportController({
  points,
  activeId,
  resizeSignal,
  markerRefs,
}: MapViewportControllerProps) {
  const map = useMap()
  const reducedMotion = usePrefersReducedMotion()
  const prevSizeRef = useRef<{ width: number; height: number }>({ width: 0, height: 0 })

  const pointsKey = useMemo(
    () => points.map((p) => `${p.id}:${p.lat}:${p.lng}`).join("|"),
    [points]
  )

  const fitViewport = useCallback(
    (animate: boolean) => {
      if (points.length === 0) {
        map.setView(DEFAULT_CENTER, DEFAULT_ZOOM, { animate })
        return
      }

      if (points.length === 1) {
        const only = points[0]
        map.setView([only.lat, only.lng], 15, { animate })
        return
      }

      const bounds = L.latLngBounds(points.map((p) => [p.lat, p.lng] as [number, number]))
      map.fitBounds(bounds, {
        padding: [40, 40],
        maxZoom: 16,
        animate,
      })
    },
    [map, points]
  )

  const focusActiveMarker = useCallback(
    (animate: boolean) => {
      if (!activeId) return
      const marker = markerRefs.current[activeId]
      if (!marker) return

      const latLng = marker.getLatLng()
      if (!map.getBounds().contains(latLng)) {
        map.panTo(latLng, { animate })
      }
      marker.openPopup()
    },
    [activeId, map, markerRefs]
  )

  useEffect(() => {
    const container = map.getContainer()
    if (!container || typeof ResizeObserver === "undefined") return

    const observer = new ResizeObserver((entries) => {
      const entry = entries[0]
      const width = entry?.contentRect.width ?? container.clientWidth
      const height = entry?.contentRect.height ?? container.clientHeight
      const prev = prevSizeRef.current
      prevSizeRef.current = { width, height }

      if (width > 0 && height > 0) {
        map.invalidateSize({ animate: false })
        if (prev.width === 0 || prev.height === 0) {
          fitViewport(false)
          focusActiveMarker(false)
        }
      }
    })
    observer.observe(container)

    return () => observer.disconnect()
  }, [map, fitViewport, focusActiveMarker])

  useEffect(() => {
    fitViewport(!reducedMotion)
  }, [fitViewport, pointsKey, reducedMotion])

  useEffect(() => {
    focusActiveMarker(!reducedMotion)
  }, [focusActiveMarker, reducedMotion])

  useEffect(() => {
    if (resizeSignal === undefined) return
    const container = map.getContainer()
    if (container && container.clientWidth > 0 && container.clientHeight > 0) {
      map.invalidateSize({ animate: false })
      fitViewport(false)
      focusActiveMarker(false)
    }
  }, [resizeSignal, map, fitViewport, focusActiveMarker])

  return null
}

export default function MapView({
  points,
  activeId = null,
  onSelect,
  isLoading = false,
  emptyMessage,
  resizeSignal,
  className,
}: MapViewProps) {
  const { t } = useI18n()
  const [tileErrorState, dispatchTileError] = useReducer(
    tileErrorReducer,
    INITIAL_TILE_ERROR_STATE
  )
  const [tileLayerKey, setTileLayerKey] = useState(0)
  const markerRefs = useRef<Record<string, L.Marker | null>>({})

  const validPoints = useMemo(() => filterValidMapPoints(points), [points])
  const resolvedEmptyMessage = emptyMessage ?? t("map.emptyDefault")

  const handleRetryTiles = () => {
    dispatchTileError("reset")
    setTileLayerKey((prev) => prev + 1)
  }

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
        <Loader2
          aria-hidden="true"
          className="size-6 text-primary motion-safe:animate-spin motion-reduce:animate-none"
        />
        <p className="text-sm font-medium text-muted-foreground">{t("map.loading")}</p>
      </div>
    )
  }

  return (
    <div
      role="region"
      aria-label={t("map.mapRegionLabel")}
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
          key={tileLayerKey}
          url={TILE_URL}
          attribution={TILE_ATTRIBUTION}
          maxZoom={MAX_ZOOM}
          eventHandlers={{
            tileerror: () => dispatchTileError("tileerror"),
            tileload: () => dispatchTileError("tileload"),
          }}
        />

        <MapViewportController
          points={validPoints}
          activeId={activeId}
          resizeSignal={resizeSignal}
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
                    {t("map.stopLabel", { order: point.order })}
                  </p>
                  <p className="text-sm font-semibold text-foreground">{point.label}</p>
                  {point.subtitle ? (
                    <p className="mt-0.5 text-xs text-muted-foreground">{point.subtitle}</p>
                  ) : null}
                  {point.isVerified !== undefined ? (
                    <Badge
                      variant={point.isVerified ? "secondary" : "outline"}
                      className="mt-1.5 gap-1 text-[11px]"
                    >
                      {point.isVerified ? (
                        <BadgeCheck aria-hidden="true" className="size-3.5" />
                      ) : (
                        <BadgeX aria-hidden="true" className="size-3.5" />
                      )}
                      {point.isVerified ? t("map.verifiedPlace") : t("map.unverifiedPlace")}
                    </Badge>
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
          <span>{resolvedEmptyMessage}</span>
        </div>
      ) : null}

      {tileErrorState.hasError ? (
        <div
          role="alert"
          className="absolute inset-x-4 top-4 z-[400] flex flex-col gap-3 rounded-2xl border border-border bg-card/95 p-4 text-sm text-foreground shadow-sm backdrop-blur-xs"
        >
          <div className="flex items-start gap-2.5">
            <AlertTriangle aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-accent" />
            <div className="flex flex-1 flex-col gap-1">
              <p className="font-heading text-sm font-semibold text-foreground">
                {t("map.tileErrorTitle")}
              </p>
              <p className="text-xs text-muted-foreground">{t("map.tileErrorDescription")}</p>
              <p className="text-xs font-medium text-muted-foreground tabular-nums">
                {t("map.errorCode", { code: "ERR-007" })}
              </p>
            </div>
          </div>

          <div>
            <Button
              type="button"
              variant="outline"
              size="sm"
              className="min-h-[44px]"
              onClick={handleRetryTiles}
            >
              <RotateCw aria-hidden="true" />
              {t("map.retryButton")}
            </Button>
          </div>

          {validPoints.length > 0 ? (
            <ul
              aria-label={t("map.fallbackListLabel")}
              className="flex max-h-48 flex-col gap-1.5 overflow-y-auto border-t border-border pt-2"
            >
              {validPoints.map((point) => {
                const isActive = point.id === activeId
                return (
                  <li key={point.id}>
                    <button
                      type="button"
                      onClick={() => onSelect?.(point.id)}
                      aria-pressed={isActive}
                      className={cn(
                        "flex min-h-[44px] w-full items-start gap-2.5 rounded-xl border px-3 py-2 text-left text-xs transition-colors focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none",
                        isActive
                          ? "border-accent bg-secondary/50 text-foreground"
                          : "border-transparent hover:bg-muted/70"
                      )}
                    >
                      <span
                        className={cn(
                          "mt-0.5 flex size-6 shrink-0 items-center justify-center rounded-full text-[11px] font-bold",
                          isActive
                            ? "bg-accent text-accent-foreground"
                            : "bg-primary text-primary-foreground"
                        )}
                      >
                        {point.order}
                      </span>
                      <div className="min-w-0 flex-1">
                        <p className="truncate font-medium text-foreground">{point.label}</p>
                        {point.subtitle ? (
                          <p className="truncate text-muted-foreground">{point.subtitle}</p>
                        ) : null}
                        {point.isVerified === false ? (
                          <Badge variant="outline" className="mt-1 gap-1 text-[10px]">
                            <BadgeX aria-hidden="true" className="size-3" />
                            {t("map.unverifiedPlace")}
                          </Badge>
                        ) : null}
                      </div>
                    </button>
                  </li>
                )
              })}
            </ul>
          ) : null}
        </div>
      ) : null}
    </div>
  )
}
