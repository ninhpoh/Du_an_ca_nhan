export interface MapPoint {
  id: string
  lat?: number | null
  lng?: number | null
  label: string
  order: number
  subtitle?: string
  isVerified?: boolean
}

export interface ValidMapPoint extends MapPoint {
  lat: number
  lng: number
}

export interface MapActivitySource {
  id: string
  time: string
  title: string
  location: string
  lat: number | null
  lng: number | null
  isVerified?: boolean
}

export function isValidCoordinatePair(
  lat: number | null | undefined,
  lng: number | null | undefined
): boolean {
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

export function hasValidCoordinates(point: MapPoint): point is ValidMapPoint {
  return isValidCoordinatePair(point.lat, point.lng)
}

export function filterValidMapPoints(points: readonly MapPoint[]): ValidMapPoint[] {
  return points.filter(hasValidCoordinates)
}

export function buildDayMapPoints(
  activities: readonly MapActivitySource[]
): ValidMapPoint[] {
  let markerOrder = 0
  const points: ValidMapPoint[] = []

  for (const activity of activities) {
    if (!isValidCoordinatePair(activity.lat, activity.lng)) continue
    markerOrder += 1
    points.push({
      id: activity.id,
      lat: activity.lat as number,
      lng: activity.lng as number,
      label: activity.location.trim() || activity.title,
      subtitle: `${activity.time} · ${activity.title}`,
      order: markerOrder,
      isVerified: activity.isVerified,
    })
  }

  return points
}

export const TILE_ERROR_THRESHOLD = 3

export interface TileErrorState {
  consecutiveErrors: number
  hasError: boolean
}

export const INITIAL_TILE_ERROR_STATE: TileErrorState = {
  consecutiveErrors: 0,
  hasError: false,
}

export type TileErrorAction = "tileerror" | "tileload" | "reset"

export function tileErrorReducer(
  state: TileErrorState,
  action: TileErrorAction
): TileErrorState {
  if (action === "tileload" || action === "reset") {
    if (state.consecutiveErrors === 0 && !state.hasError) {
      return state
    }
    return INITIAL_TILE_ERROR_STATE
  }

  const consecutiveErrors = state.consecutiveErrors + 1
  return {
    consecutiveErrors,
    hasError: consecutiveErrors >= TILE_ERROR_THRESHOLD,
  }
}
