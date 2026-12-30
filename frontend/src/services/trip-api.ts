import { apiClient } from "./api-client"

export interface CreateTripPayload {
  name: string
  destinationId?: number | null
  origin?: string | null
  startDate: string
  endDate: string
  budget: number
  currency: string
  numberOfPeople: number
  travelStyle?: string | null
  timezone?: string | null
}

export interface TripResponse {
  id: number
  userId: number
  destinationId: number | null
  destinationName: string | null
  name: string
  origin: string | null
  startDate: string
  endDate: string
  budget: number
  currency: string
  numberOfPeople: number
  travelStyle: string | null
  timezone: string
  status: string
  createdAt: string
  updatedAt: string
}

export interface DestinationSummary {
  id: number
  name: string
}

export interface TripDetailResponse extends TripResponse {
  durationDays: number
  destination: DestinationSummary | null
}

export type TripStatus = "DRAFT" | "PLANNED" | "COMPLETED" | "CANCELLED"

export interface TripPageResponse {
  items: TripResponse[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface ListTripsParams {
  status?: TripStatus
  page?: number
  size?: number
}

export interface UpdateTripPayload {
  name?: string
  destinationId?: number | null
  origin?: string
  startDate?: string
  endDate?: string
  budget?: number
  currency?: string
  numberOfPeople?: number
  travelStyle?: string
  status?: TripStatus
  timezone?: string
}

export interface TripUpdateResponse extends TripResponse {
  activitiesOutsideTripCount: number
}

export const tripApi = {
  createTrip(payload: CreateTripPayload): Promise<TripResponse> {
    return apiClient.post<TripResponse>("/api/trips", payload)
  },
  getTripDetail(id: number): Promise<TripDetailResponse> {
    return apiClient.get<TripDetailResponse>(`/api/trips/${id}`)
  },
  updateTrip(id: number, payload: UpdateTripPayload): Promise<TripUpdateResponse> {
    return apiClient.patch<TripUpdateResponse>(`/api/trips/${id}`, payload)
  },
  listTrips(params: ListTripsParams = {}): Promise<TripPageResponse> {
    const query = new URLSearchParams()
    if (params.status) {
      query.set("status", params.status)
    }
    if (params.page !== undefined) {
      query.set("page", String(params.page))
    }
    if (params.size !== undefined) {
      query.set("size", String(params.size))
    }
    const queryString = query.toString()
    return apiClient.get<TripPageResponse>(
      queryString ? `/api/trips?${queryString}` : "/api/trips"
    )
  },
}
