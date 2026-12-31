import { apiClient } from "./api-client"

export interface ItineraryPayloadActivity {
  title: string
  description?: string | null
  location?: string | null
  latitude?: number | null
  longitude?: number | null
  startTime: string
  endTime: string
  estimatedCost: number
  notes?: string | null
}

export interface ItineraryPayloadDay {
  dayNumber: number
  date: string
  summary?: string | null
  activities: ItineraryPayloadActivity[]
}

export interface ItineraryPayload {
  days: ItineraryPayloadDay[]
}

export interface GenerateItineraryPayload {
  regenerate?: boolean
  hardBudget?: boolean
  additionalNotes?: string | null
}

export interface ItineraryPreviewActivity extends ItineraryPayloadActivity {
  verified: boolean
}

export interface ItineraryPreviewDay {
  dayNumber: number
  date: string
  summary: string | null
  activities: ItineraryPreviewActivity[]
}

export interface ItineraryPreview {
  tripId: number
  totalEstimatedCost: number
  currency: string
  isEstimated: boolean
  budgetExceeded: boolean
  hardBudget: boolean
  days: ItineraryPreviewDay[]
}

export interface ConfirmedItineraryActivity {
  id: number
  title: string
  description: string | null
  location?: string | null
  latitude?: number | null
  longitude?: number | null
  startTime: string
  endTime: string
  estimatedCost: number | null
  isEstimated?: boolean
  notes: string | null
  status: string
  placeId?: number | null
  isVerified?: boolean
}

export interface ConfirmedItineraryDay {
  id: number
  dayNumber: number
  date: string
  summary: string | null
  activities: ConfirmedItineraryActivity[]
}

export interface ConfirmedItinerary {
  itineraryId: number | null
  tripId: number
  hasItinerary?: boolean
  currentVersion?: number | null
  versionNumber: number | null
  status: string | null
  totalEstimatedCost: number
  budget?: number | null
  currency: string
  budgetExceeded?: boolean
  isEstimated?: boolean
  timezone?: string
  days: ConfirmedItineraryDay[]
}

export interface ItineraryResponse {
  itineraryId: number | null
  tripId: number
  hasItinerary: boolean
  currentVersion: number | null
  versionNumber: number | null
  status: string | null
  totalEstimatedCost: number
  budget: number | null
  currency: string
  budgetExceeded: boolean
  isEstimated: boolean
  timezone: string
  days: ConfirmedItineraryDay[]
}

export type SuggestionPeriod = "MORNING" | "NOON" | "AFTERNOON" | "EVENING"

export interface SuggestActivitiesPayload {
  period?: SuggestionPeriod | null
  notes?: string | null
}

export interface ActivitySuggestion {
  title: string
  description: string | null
  location: string | null
  latitude: number | null
  longitude: number | null
  startTime: string
  endTime: string
  estimatedCost: number
  isEstimated: boolean
  verified: boolean
  timeConflict: boolean
  exceedsRemainingBudget: boolean
  notes: string | null
}

export interface ActivityUpsertPayload {
  title: string
  description?: string | null
  location?: string | null
  placeId?: number | null
  startTime: string
  endTime: string
  estimatedCost: number
  notes?: string | null
}

const AI_REQUEST_TIMEOUT_MS = 60_000

export const itineraryApi = {
  getItinerary(tripId: number): Promise<ItineraryResponse> {
    return apiClient.get<ItineraryResponse>(`/api/trips/${tripId}/itinerary`)
  },
  generateItinerary(
    tripId: number,
    payload: GenerateItineraryPayload
  ): Promise<ItineraryPreview> {
    return apiClient.post<ItineraryPreview>(
      `/api/trips/${tripId}/itinerary/generate`,
      payload,
      { timeoutMs: AI_REQUEST_TIMEOUT_MS }
    )
  },
  confirmGeneratedItinerary(
    tripId: number,
    itinerary: ItineraryPayload
  ): Promise<ConfirmedItinerary> {
    return apiClient.post<ConfirmedItinerary>(
      `/api/trips/${tripId}/itinerary/confirm`,
      { itinerary },
      { timeoutMs: AI_REQUEST_TIMEOUT_MS }
    )
  },
  suggestActivities(
    tripId: number,
    dayId: number,
    payload: SuggestActivitiesPayload = {}
  ): Promise<ActivitySuggestion[]> {
    return apiClient.post<ActivitySuggestion[]>(
      `/api/trips/${tripId}/itinerary/days/${dayId}/suggest-activities`,
      payload,
      { timeoutMs: AI_REQUEST_TIMEOUT_MS }
    )
  },
  addActivity(
    tripId: number,
    dayId: number,
    payload: ActivityUpsertPayload
  ): Promise<ItineraryResponse> {
    return apiClient.post<ItineraryResponse>(
      `/api/trips/${tripId}/itinerary/days/${dayId}/activities`,
      payload
    )
  },
  updateActivity(
    tripId: number,
    activityId: number,
    payload: ActivityUpsertPayload
  ): Promise<ItineraryResponse> {
    return apiClient.put<ItineraryResponse>(
      `/api/trips/${tripId}/itinerary/activities/${activityId}`,
      payload
    )
  },
  deleteActivity(tripId: number, activityId: number): Promise<ItineraryResponse> {
    return apiClient.delete<ItineraryResponse>(
      `/api/trips/${tripId}/itinerary/activities/${activityId}`
    )
  },
  reorderActivities(
    tripId: number,
    dayId: number,
    orderedActivityIds: number[]
  ): Promise<ItineraryResponse> {
    return apiClient.patch<ItineraryResponse>(
      `/api/trips/${tripId}/itinerary/days/${dayId}/activities/reorder`,
      { orderedActivityIds }
    )
  },
}
