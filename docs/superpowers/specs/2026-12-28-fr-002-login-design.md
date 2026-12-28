# FR-002: Login Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `AGENTS.md` (§6 Bảo mật & AI, §7 Quy ước API, §16, §20)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (`FR-002`, `UI-003`, `ERR-001`, `ERR-004`, `AC-001`)
- `docs/superpowers/specs/2026-12-28-core-02-security-jwt-design.md`

---

## 1. Intent & Why

Cho phép người dùng đã có tài khoản đăng nhập bằng email/mật khẩu (`FR-002`, `UI-003`), nhận `accessToken` + `refreshToken`, và tự động gia hạn phiên khi `accessToken` hết hạn qua `/api/auth/refresh` (đã được `api-client.ts` gọi khi gặp `401`).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Invalid Credentials Response** | **Generic `401 ERR-004`** | Không tiết lộ email tồn tại hay sai mật khẩu (`"Email hoặc mật khẩu không chính xác"`). |
| **Account Status Check** | **Require `status == "ACTIVE"`** | Tài khoản bị khóa/vô hiệu (`!= "ACTIVE"`) bị từ chối với `403 ERR-003` (hoặc `401 ERR-004`). |
| **Refresh Endpoint** | **`POST /api/auth/refresh`** | Validate refresh token qua `JwtService.parseAndValidate(token, TokenType.REFRESH)`, kiểm tra user còn `ACTIVE`, cấp cặp token mới. |
| **Post-Login Redirect (FE)** | **Respect `?redirect=` (internal only)** | Chỉ chuyển hướng đến path nội bộ bắt đầu bằng `/` (tránh open redirect); mặc định `/dashboard`. |

---

## 3. Non-Goals (Out of Scope)

- Đăng nhập bằng mạng xã hội (OAuth2), "Remember me" kéo dài TTL riêng, hay rate limiting nâng cao (có thể bổ sung sau).
- Đặt lại mật khẩu (`FR-006`) — chỉ hiển thị link hoặc thông báo tính năng đang phát triển nếu có trên UI.

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.auth`)

1. **DTOs:**
   - `LoginRequest(@NotBlank @Email String email, @NotBlank String password)`
   - `RefreshTokenRequest(@NotBlank String refreshToken)`
   - Tái sử dụng `AuthResponse(String accessToken, String refreshToken, UserSummaryDto user)` từ FR-001.
2. **Service (`AuthService`):**
   - `login(LoginRequest)`:
     - Chuẩn hóa `email.trim().toLowerCase(Locale.ROOT)`.
     - Tìm `AppUser` theo email; nếu không thấy hoặc `!passwordEncoder.matches(password, user.getPasswordHash())` → ném `UnauthorizedException("Email hoặc mật khẩu không chính xác")`.
     - Nếu `!"ACTIVE".equals(user.getStatus())` → ném `ForbiddenException("Tài khoản đã bị vô hiệu hóa")`.
     - Trả `AuthResponse` với cặp JWT mới từ `JwtService`.
   - `refresh(RefreshTokenRequest)`:
     - Gọi `jwtService.parseAndValidate(request.refreshToken(), TokenType.REFRESH)` → lấy `userId`.
     - Tìm `AppUser` theo `userId`; nếu không thấy hoặc không `ACTIVE` → ném `UnauthorizedException`.
     - Trả `AuthResponse` với `accessToken` và `refreshToken` mới.
3. **Controller (`AuthController`):**
   - `POST /api/auth/login` (`@Valid @RequestBody LoginRequest`) → `200 OK` + `AuthResponse`.
   - `POST /api/auth/refresh` (`@Valid @RequestBody RefreshTokenRequest`) → `200 OK` + `AuthResponse`.

### 4.2. Frontend (`frontend/src/`)

1. **API Service (`frontend/src/services/auth-api.ts`):**
   - `login(payload: LoginPayload): Promise<AuthResponse>` gọi `apiClient.post("/api/auth/login", payload, { skipAuth: true })`.
2. **Page (`frontend/src/pages/LoginPage.tsx`):**
   - Thay thế placeholder trong `App.tsx` (`/login`).
   - Form: `email`, `password` (toggle ẩn/hiện), validation rỗng/email hợp lệ.
   - Hiển thị banner lỗi thân thiện khi `401 ERR-004` hoặc `403 ERR-003`; lỗi từng trường khi `400 ERR-001`.
   - Thành công → gọi `setSession(res.accessToken, res.refreshToken)`, đọc `?redirect=` (chỉ chấp nhận path bắt đầu bằng `/` và không bắt đầu bằng `//`), điều hướng bằng `useLocation()`.
   - Link chuyển sang `/register`. Toàn bộ chuỗi dùng `useI18n()`.

---

## 5. Verification Plan

- **Backend (`.\gradlew.bat test`):**
  - `AuthServiceLoginTest`: login đúng trả token; sai email hoặc sai mật khẩu đều ném `UnauthorizedException`; user không `ACTIVE` ném `ForbiddenException`; refresh token hợp lệ cấp token mới; dùng access token để refresh bị từ chối.
  - `AuthControllerLoginTest` (`@WebMvcTest`): `200 OK`, `400 ERR-001`, `401 ERR-004`, `403 ERR-003`.
- **Frontend:** `npm run typecheck`, `npm run lint`, `npm run build` pass; kiểm tra luồng đăng nhập và redirect `/login?redirect=/trips/new` -> `/trips/new`.
