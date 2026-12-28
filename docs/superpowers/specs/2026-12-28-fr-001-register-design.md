# FR-001: Register Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `AGENTS.md` (§6 Bảo mật & AI, §7 Quy ước API, §14–16, §20)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (`FR-001`, `UI-002`, `NFR-003`, `ERR-001`, `ERR-010`, `AC-001`)
- `backend/src/main/resources/db/migration/V1__init_schema.sql` (`app_user`, `user_preference`)
- `docs/superpowers/specs/2026-12-28-core-02-security-jwt-design.md`

---

## 1. Intent & Why

Cho phép người dùng mới tạo tài khoản trên AI Travel Planner (`UI-002`, `FR-001`) và nhận ngay cặp JWT (`accessToken`, `refreshToken`) để vào thẳng ứng dụng (`AC-001`) hoặc chuyển hướng về trang đã yêu cầu.

Hiện tại, `SecurityConfig` đã mở `/api/auth/**` và cung cấp `PasswordEncoder` (`BCryptPasswordEncoder`) + `JwtService`, nhưng chưa có `AppUser` entity, repository, `AuthService`, `AuthController`, và màn hình `/register` trên Frontend mới là placeholder.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Auto-login after Register** | **Yes** | `POST /api/auth/register` trả về `AuthResponse(accessToken, refreshToken, user)` (`201 Created`) để FE gọi `setSession(...)` ngay. |
| **Email Normalization** | **Trim + lowercase** | Chuẩn hóa `email.trim().toLowerCase(Locale.ROOT)` trước khi kiểm tra trùng và lưu DB. |
| **Duplicate Email Error** | **`409 Conflict` (`ERR-001` hoặc field issue `email`)** | Trả `ApiErrorResponse` với HTTP `409`, `code: "ERR-001"`, `details: [{ field: "email", issue: "Email đã được sử dụng" }]`. |
| **Default User Status & Prefs** | **`ACTIVE` + `user_preference` mặc định** | Tạo đồng thời bản ghi `app_user` (`status = "ACTIVE"`) và `user_preference` (`default_currency = "VND"`) trong cùng `@Transactional`. |
| **Password Policy** | **Tối thiểu 8 ký tự** | Validate `@Size(min = 8, max = 100)` ở BE (`@Valid`) và FE để phản hồi nhanh; băm bằng `BCryptPasswordEncoder`. |

---

## 3. Non-Goals (Out of Scope)

- Xác thực email qua OTP/link kích hoạt (chưa yêu cầu trong MVP).
- Đăng nhập OAuth2 (Google/Facebook) hoặc CAPTCHA.
- Quên mật khẩu (`FR-006`).

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.auth` & `com.backend.user`)

1. **Entities & Repositories:**
   - `AppUser` (`app_user`): `id`, `fullName`, `email` (unique), `passwordHash`, `status`, `createdAt`, `updatedAt`.
   - `UserPreference` (`user_preference`): `id`, `user` (`@OneToOne`, `user_id`), `travelStyle`, `interests`, `preferredTransport`, `defaultCurrency` (`"VND"`).
   - `AppUserRepository extends JpaRepository<AppUser, Long>`: `boolean existsByEmail(String email)`, `Optional<AppUser> findByEmail(String email)`.
   - `UserPreferenceRepository extends JpaRepository<UserPreference, Long>`.
2. **DTOs (`com.backend.auth.dto`):**
   - `RegisterRequest(String fullName, String email, String password)`:
     - `fullName`: `@NotBlank`, `@Size(min = 2, max = 150)`
     - `email`: `@NotBlank`, `@Email`, `@Size(max = 255)`
     - `password`: `@NotBlank`, `@Size(min = 8, max = 100)`
   - `UserSummaryDto(Long id, String fullName, String email, String status)`
   - `AuthResponse(String accessToken, String refreshToken, UserSummaryDto user)`
3. **Service & Controller:**
   - `AuthService.register(RegisterRequest)`:
     - Chuẩn hóa email; nếu `existsByEmail(normalizedEmail)` → ném `DuplicateResourceException` (map `409 Conflict`, `ERR-001`, `details: [FieldIssue("email", ...)]`).
     - Băm mật khẩu bằng `PasswordEncoder.encode(password)`.
     - Lưu `AppUser` (`status = "ACTIVE"`) và `UserPreference` (`defaultCurrency = "VND"`).
     - Sinh `accessToken` và `refreshToken` qua `JwtService`.
   - `AuthController` (`@RequestMapping("/api/auth")`):
     - `POST /api/auth/register` (`@Valid @RequestBody RegisterRequest`) → `201 Created` + `AuthResponse`.
4. **Exception Handling:**
   - Bổ sung `DuplicateResourceException` (field + message) vào `GlobalExceptionHandler` trả HTTP `409` với `ApiErrorResponse`.

### 4.2. Frontend (`frontend/src/`)

1. **API Service (`frontend/src/services/auth-api.ts`):**
   - `register(payload: RegisterPayload): Promise<AuthResponse>` gọi `apiClient.post("/api/auth/register", payload, { skipAuth: true })`.
2. **Page (`frontend/src/pages/RegisterPage.tsx`):**
   - Thay thế placeholder trong `App.tsx` (`/register`).
   - Form có label đầy đủ (`htmlFor`), trường: `fullName`, `email`, `password`, `confirmPassword` (nút hiện/ẩn mật khẩu có `aria-label`).
   - Validation client-side: kiểm tra rỗng, định dạng email, độ dài mật khẩu ≥ 8, khớp `confirmPassword`.
   - Hiển thị lỗi inline gắn với từng trường (`aria-invalid`, `aria-describedby`) từ client hoặc `ApiError.details` (`409` email trùng, `400 ERR-001`).
   - Trạng thái loading trên nút submit (`disabled` + spinner), link chuyển sang `/login`.
   - Thành công → gọi `setSession(res.accessToken, res.refreshToken)` và điều hướng tới `/dashboard` (hoặc `?redirect=...`).
   - Toàn bộ chuỗi dùng `useI18n()` (`vi.ts` / `en.ts`).

---

## 5. Verification Plan

- **Backend (`.\gradlew.bat test`):**
  - `AuthServiceRegisterTest`: đăng ký thành công lưu `AppUser` + `UserPreference`, password được băm BCrypt; email trùng ném `DuplicateResourceException`; email được normalize lowercase.
  - `AuthControllerRegisterTest` (`@WebMvcTest`): `201 Created` trả `AuthResponse` hợp lệ; thiếu trường/password < 8 ký tự trả `400 ERR-001`; email trùng trả `409 ERR-001`.
- **Frontend:** `npm run typecheck`, `npm run lint`, `npm run build` đều pass; kiểm tra form `/register` bằng bàn phím và thông báo lỗi VI/EN.
