import { apiClient } from "./api-client"

export interface DestinationSummary {
  id: number | null
  name: string
  country: string | null
  region: string | null
  description: string | null
  imageUrl: string | null
  latitude: number | null
  longitude: number | null
  source: "CURATED" | "STADIA"
}

export interface DestinationSearchResponse {
  items: DestinationSummary[]
  page: number
  size: number
  totalElements: number
  externalDegraded: boolean
}

export interface SearchDestinationsParams {
  q?: string
  country?: string
  page?: number
  size?: number
}

export interface PlaceSummary {
  id: number
  name: string
  category: string | null
  description: string | null
  address: string | null
  latitude: number | null
  longitude: number | null
  openingHours: string | null
  estimatedCost: number | null
  isVerified: boolean
}

export interface DestinationDetail {
  id: number
  name: string
  country: string | null
  region: string | null
  description: string | null
  imageUrl: string | null
  latitude: number | null
  longitude: number | null
  places: PlaceSummary[]
}

export const destinationApi = {
  searchDestinations(
    params: SearchDestinationsParams = {}
  ): Promise<DestinationSearchResponse> {
    const query = new URLSearchParams()
    if (params.q) {
      query.set("q", params.q)
    }
    if (params.country) {
      query.set("country", params.country)
    }
    if (params.page !== undefined) {
      query.set("page", String(params.page))
    }
    if (params.size !== undefined) {
      query.set("size", String(params.size))
    }
    const queryString = query.toString()
    return apiClient.get<DestinationSearchResponse>(
      queryString ? `/api/destinations?${queryString}` : "/api/destinations"
    )
  },
  getDestinationDetail(id: number): Promise<DestinationDetail> {
    return apiClient.get<DestinationDetail>(`/api/destinations/${id}`)
  },
}
