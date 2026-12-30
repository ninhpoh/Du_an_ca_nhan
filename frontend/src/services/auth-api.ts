import { apiClient } from "./api-client"

export interface RegisterPayload {
  fullName: string
  email: string
  password: string
}

export interface LoginPayload {
  email: string
  password: string
}

export interface UserSummary {
  id: number
  fullName: string
  email: string
  status: string
}

export interface AuthResponse {
  accessToken: string
  refreshToken: string
  user: UserSummary
}

export const authApi = {
  register(payload: RegisterPayload): Promise<AuthResponse> {
    return apiClient.post<AuthResponse>("/api/auth/register", payload, {
      skipAuth: true,
    })
  },
  login(payload: LoginPayload): Promise<AuthResponse> {
    return apiClient.post<AuthResponse>("/api/auth/login", payload, {
      skipAuth: true,
    })
  },
  logout(): Promise<void> {
    return apiClient.post<void>("/api/auth/logout")
  },
}
