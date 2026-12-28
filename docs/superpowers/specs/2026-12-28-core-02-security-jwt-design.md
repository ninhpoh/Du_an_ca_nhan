# CORE-02: Security JWT & Standardized ApiErrorResponse Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/src/services/api-client.ts`)  
**References:**
- `AGENTS.md` (§6 Bảo mật & AI, §7 Quy ước API, §15 Quy ước code chung, §16 Quy ước API chi tiết)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (§8.3, §9 Mã lỗi `ERR-001`…`ERR-010`)
- `docs/superpowers/specs/2026-12-24-core-01-db-migration-design.md`

---

## 1. Intent & Why

Thiết lập hạ tầng xác thực stateless bằng JWT, phân quyền mặc định trên toàn bộ `/api/**`, chuẩn hóa phản hồi lỗi `ApiErrorResponse`, và lớp `api-client.ts` ở Frontend trước khi triển khai các tính năng nghiệp vụ (`FR-001`…`FR-003` và quản lý chuyến đi).

Hiện tại:
- `SecurityConfig.java` mới bật `STATELESS` và tự ghép chuỗi JSON `ERR-004` thủ công, chưa có JWT filter, chưa mở `/api/auth/**`, chưa có `accessDeniedHandler` (`403 ERR-003`) và chưa cấu hình CORS.
- `GlobalExceptionHandler.java` mới xử lý `GeocodingException` và 3 ngoại lệ validation (đang hard-code field `"q"`), chưa xử lý `@Valid` request body, `404 ERR-002`, `403 ERR-003`, `401 ERR-004`, hay lỗi DB `ERR-010`.
- `frontend/src/services/` chưa tồn tại; chưa có client tập trung để gắn token, refresh token khi `401`, và parse `ApiErrorResponse`.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Refresh Token Strategy** | **Stateless Signed JWT** *(User selected)* | Dùng JWT ký bằng `JWT_SECRET` với claim `type="refresh"`, không thêm bảng DB hay Flyway `V2` trong CORE-02. |
| **JWT Library** | **`io.jsonwebtoken:jjwt` (`0.12.6`)** *(Proposed call)* | Nhẹ, hỗ trợ `HS256` chuẩn và tích hợp trực tiếp vào `OncePerRequestFilter` mà không kéo theo Spring OAuth2 Resource Server. |
| **Frontend HTTP Client** | **Native `fetch` wrapper** *(Proposed call)* | Không cài thêm `axios`; `package.json` hiện không có `axios`. |
| **Token Storage (FE)** | **`localStorage` + `Authorization: Bearer`** *(Proposed call)* | Phù hợp với mô hình `api-client.ts` tự gắn header và gọi `POST /api/auth/refresh` với body JSON. |

---

## 3. Approaches Considered

1. **Refresh Token: Stateless JWT vs. Stateful DB Table**
   - *Stateful DB:* Cho phép revoke từng token khi logout/đổi mật khẩu, nhưng đòi hỏi thêm migration `V2__refresh_tokens.sql` ngoài schema CORE-01.
   - **Stateless JWT (Selected):** Giữ CORE-02 thuần túy ở tầng bảo mật/API, không đụng DB schema. Đánh đổi: không revoke được refresh token trước hạn ở server (client xóa token khi logout).
2. **JWT Implementation: `jjwt` vs. `spring-boot-starter-oauth2-resource-server`**
   - *OAuth2 Resource Server:* Tốt cho OIDC/JWKS ngoài, nhưng cồng kềnh khi tự phát hành & verify HMAC JWT nội bộ kèm custom `ApiErrorResponse`.
   - **`jjwt` (Selected):** Gọn, rõ ràng, dễ unit test `JwtService` độc lập.

---

## 4. Non-Goals (Out of Scope)

- Triển khai các endpoint `/api/auth/register`, `/api/auth/login`, `/api/auth/refresh`, `/api/auth/me` và JPA entity `AppUser` (thuộc `FR-001`…`FR-003`).
- Thu hồi refresh token phía server (blacklist/DB rotation).
- Giao diện Login/Register và Router guard trên Frontend (thuộc `CORE-03` và `FR-001`/`FR-002`).

---

## 5. Architecture & Detailed Design

### 5.1. Dependencies & Configuration (`backend/`)

**`backend/build.gradle`:**
Thêm thư viện `jjwt`:
- `implementation 'io.jsonwebtoken:jjwt-api:0.12.6'`
- `runtimeOnly 'io.jsonwebtoken:jjwt-impl:0.12.6'`
- `runtimeOnly 'io.jsonwebtoken:jjwt-jackson:0.12.6'`

**Cấu hình môi trường (`application*.yaml`):**
Binding qua `@ConfigurationProperties(prefix = "app.jwt")`:
- `app.jwt.secret`: `${JWT_SECRET}` (ở `prod` bắt buộc có biến môi trường, không đặt giá trị mặc định; ở `dev` và `test` có fallback dev-only đủ ≥ 32 ký tự để chạy local/CI không cần setup thủ công).
- `app.jwt.access-expiration-ms`: `${JWT_ACCESS_EXPIRATION_MS:900000}` (**15 phút**).
- `app.jwt.refresh-expiration-ms`: `${JWT_REFRESH_EXPIRATION_MS:604800000}` (**7 ngày**).
- `app.cors.allowed-origins`: `${CORS_ALLOWED_ORIGINS:http://localhost:5173}`.

> **Bảo mật (`AGENTS.md` §6):** Không commit `JWT_SECRET` thật vào repo; `.env.example` chỉ ghi placeholder. Không log giá trị secret hay raw token.

---

### 5.2. JWT Service & Authentication Filter (`com.backend.security`)

1. **`JwtProperties`** (`@ConfigurationProperties(prefix = "app.jwt")`):
   - `secret` (String, validate độ dài tối thiểu 32 bytes khi khởi tạo `SecretKey`), `accessExpirationMs` (long), `refreshExpirationMs` (long).
2. **`JwtService`**:
   - Thuật toán ký: **`HS256`** (`Jwts.SIG.HS256`) dùng `Keys.hmacShaKeyFor(...)` từ `JWT_SECRET`.
   - Claims chuẩn trong token:
     - `sub`: `userId` (String)
     - `email`: email người dùng
     - `type`: `"access"` hoặc `"refresh"`
     - `jti`: UUID ngẫu nhiên
     - `iat`, `exp`: thời điểm phát hành & hết hạn (UTC)
   - Phương thức:
     - `String generateAccessToken(Long userId, String email)`
     - `String generateRefreshToken(Long userId, String email)`
     - `JwtClaims parseAndValidate(String token, TokenType expectedType)` — kiểm tra chữ ký, hạn dùng, và **bắt buộc `type` khớp `expectedType`** (từ chối dùng refresh token làm access token).
3. **`JwtPrincipal`** (record `Long userId, String email`):
   - Làm `principal` trong `UsernamePasswordAuthenticationToken` để các controller/service sau này lấy `userId` trực tiếp mà không phải query lại DB mỗi request.
4. **`JwtAuthenticationFilter`** (extends `OncePerRequestFilter`):
   - Đọc header `Authorization`. Nếu bắt đầu bằng `"Bearer "` → trích token → gọi `jwtService.parseAndValidate(token, TokenType.ACCESS)`.
   - Hợp lệ → set `SecurityContextHolder.getContext().setAuthentication(...)` với `JwtPrincipal`.
   - Token sai/hết hạn/sai loại → xóa `SecurityContextHolder.clearContext()` và để request đi tiếp vào `AuthenticationEntryPoint` trả `401 ERR-004` (không tự nuốt lỗi hay trả 500).

---

### 5.3. Quy tắc phân quyền mặc định (`SecurityConfig.java`)

Cập nhật `com.backend.config.SecurityConfig`:
- `csrf(AbstractHttpConfigurer::disable)` + `cors(Customizer.withDefaults())` (kèm `CorsConfigurationSource` bean đọc từ `app.cors.allowed-origins`, cho phép `GET, POST, PUT, PATCH, DELETE, OPTIONS` và headers `Authorization, Content-Type`).
- `sessionManagement(STATELESS)`.
- `authorizeHttpRequests`:
  - `.requestMatchers("/api/auth/**").permitAll()`
  - `.requestMatchers("/error").permitAll()`
  - `.requestMatchers("/api/**").authenticated()`
  - `.anyRequest().authenticated()`
- `addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)`
- `exceptionHandling`:
  - `authenticationEntryPoint`: trả HTTP `401`, `Content-Type: application/json;charset=UTF-8`, body serialize từ `ApiErrorResponse("ERR-004", "Chưa xác thực người dùng", List.of(), traceId)` bằng `ObjectMapper`.
  - `accessDeniedHandler`: trả HTTP `403`, `Content-Type: application/json;charset=UTF-8`, body serialize từ `ApiErrorResponse("ERR-003", "Bạn không có quyền truy cập tài nguyên này", List.of(), traceId)` bằng `ObjectMapper`.
- Khai báo bean `PasswordEncoder` trả về `new BCryptPasswordEncoder()` (chuẩn bị cho `FR-001`/`FR-002` theo `AGENTS.md` §6).

> **Lưu ý ảnh hưởng test hiện tại:** `PlaceControllerTest` dùng `@WebMvcTest` + `@Import(SecurityConfig.class)`. Khi `SecurityConfig` inject `JwtAuthenticationFilter` (hoặc `JwtService`), cần cập nhật `@MockitoBean` hoặc `@Import` tương ứng trong `PlaceControllerTest` để các test hiện tại vẫn xanh.

---

### 5.4. Chuẩn hóa `ApiErrorResponse` & `GlobalExceptionHandler`

Giữ nguyên contract record `ApiErrorResponse(String code, String message, List<FieldIssue> details, String traceId)` (`AGENTS.md` §16).

**Domain Exceptions mới (`com.backend.common.exception`):**
- `ResourceNotFoundException(String message)` → `ERR-002` (`404`)
- `ForbiddenException(String message)` → `ERR-003` (`403`)
- `UnauthorizedException(String message)` → `ERR-004` (`401`)

**Bảng ánh xạ trong `GlobalExceptionHandler`:**

| Mã lỗi | HTTP Status | Ngoại lệ xử lý | `details` | Ghi chú |
|---|---|---|---|---|
| `ERR-001` | `400 Bad Request` | `MethodArgumentNotValidException`, `ConstraintViolationException`, `HandlerMethodValidationException`, `MissingServletRequestParameterException`, `HttpMessageNotReadableException` | Danh sách `FieldIssue(field, defaultMessage)` trích xuất động (không hard-code `"q"`) | JSON sai cú pháp trả `details: []` |
| `ERR-002` | `404 Not Found` | `ResourceNotFoundException` | `[]` | Dùng cho Trip/Day/Activity không tồn tại |
| `ERR-003` | `403 Forbidden` | `ForbiddenException`, `AccessDeniedException` | `[]` | Truy cập tài nguyên của người khác |
| `ERR-004` | `401 Unauthorized` | `UnauthorizedException`, `AuthenticationException` | `[]` | Token thiếu, hết hạn, không hợp lệ |
| `ERR-010` | `500 Internal Server Error` | `DataAccessException` (và fallback `Exception` không xác định) | `[]` | Ghi log `ERROR` kèm `traceId`, **không** lộ SQL/stack trace ra response |
| `ERR-007` | Theo `GeocodingException` | `GeocodingException` | `[]` | Giữ nguyên hành vi hiện tại |

---

### 5.5. Frontend `frontend/src/services/api-client.ts`

Tạo lớp client dùng `fetch` native (base URL từ `import.meta.env.VITE_API_BASE_URL ?? ""` để hoạt động mượt với Vite proxy `/api` lẫn deploy tách domain):

1. **Types & Error Class:**
   - `ApiFieldIssue`: `{ field: string; issue: string }`
   - `ApiErrorPayload`: `{ code: string; message: string; details: ApiFieldIssue[]; traceId: string }`
   - `ApiError extends Error`: chứa `status: number`, `code: string`, `details: ApiFieldIssue[]`, `traceId?: string`.
2. **Token Management:**
   - Helper `tokenStorage`: `getAccessToken()`, `getRefreshToken()`, `setTokens(access, refresh)`, `clearTokens()` dùng `localStorage` (`travel_access_token`, `travel_refresh_token`).
   - Callback/event đăng xuất: `registerUnauthorizedHandler(handler)` (hoặc dispatch `window.dispatchEvent(new CustomEvent("auth:unauthorized"))`) để `AuthContext`/Router ở `CORE-03` tự động chuyển về `/login`.
3. **Request Flow & Single-Flight Refresh:**
   - Tự động gắn `Authorization: Bearer <accessToken>` nếu có token và request không truyền `skipAuth: true`.
   - Tự động gắn `Content-Type: application/json` khi body là JSON (bỏ qua nếu body là `FormData`).
   - Khi response trả `401`:
     - Nếu `skipAuth` hoặc request đã retry (`_retried === true`) hoặc không có `refreshToken` → `clearTokens()`, kích hoạt unauthorized handler, throw `ApiError`.
     - Nếu có `refreshToken`: dùng biến module `refreshPromise: Promise<string> | null` (**single-flight lock**) để nhiều request `401` đồng thời chỉ gọi `POST /api/auth/refresh` (body `{ refreshToken }`) **1 lần duy nhất**.
     - Refresh thành công → lưu token mới, retry request ban đầu với token mới.
     - Refresh thất bại → `clearTokens()`, kích hoạt unauthorized handler, throw `ApiError`.
4. **Standard Error Parsing:**
   - Nếu `!response.ok`: cố gắng parse JSON theo `ApiErrorPayload`. Nếu parse thành công → throw `new ApiError(response.status, payload)`. Nếu response không phải JSON (ví dụ `502`/`504` gateway hoặc mất mạng) → throw `ApiError` với `code: "ERR-NETWORK"` hoặc `"ERR-UNKNOWN"` và message thân thiện.

---

## 6. Verification Plan (for Implementation Phase)

- **Backend Unit & WebMvc Tests (`.\gradlew.bat test`):**
  - `JwtServiceTest`: tạo/verify access & refresh token, từ chối token hết hạn, sai chữ ký, hoặc dùng refresh token thay access token.
  - `SecurityConfig` + `JwtAuthenticationFilter` test: `/api/auth/**` cho phép truy cập không cần token; `/api/places/search` (hoặc endpoint private) không token trả `401 ERR-004`; token hợp lệ set `JwtPrincipal`; `AccessDeniedException` trả `403 ERR-003`.
  - `GlobalExceptionHandlerTest`: kiểm tra đủ `ERR-001` (với `@Valid` field errors), `ERR-002` (`404`), `ERR-003` (`403`), `ERR-004` (`401`), `ERR-010` (`500` không lộ chi tiết DB).
- **Frontend Typecheck & Build (`npm run typecheck`, `npm run build`):**
  - Kiểm tra không lỗi TypeScript và build production thành công.
