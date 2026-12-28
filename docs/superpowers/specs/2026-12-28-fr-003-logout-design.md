# FR-003: Logout Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `AGENTS.md` (§6 Bảo mật & AI, §7 Quy ước API)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (`FR-003`, `AC-001`)
- `docs/superpowers/specs/2026-12-28-core-02-security-jwt-design.md`
- `docs/superpowers/specs/2026-12-28-core-03-frontend-shell-i18n-design.md`

---

## 1. Intent & Why

Cho phép người dùng đăng xuất an toàn khỏi ứng dụng (`FR-003`): xóa phiên đăng nhập trên trình duyệt (`tokenStorage.clearTokens()`), cập nhật trạng thái `AuthContext`, gọi endpoint `POST /api/auth/logout` để ghi nhận sự kiện đăng xuất (audit log không chứa token/PII nhạy cảm), và điều hướng về `/login`.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Token Revocation Strategy** | **Stateless Client Clear + Best-Effort Server Audit** | Tuân thủ CORE-02 (không thêm bảng DB/blacklist trong giai đoạn này). Client luôn xóa token ngay cả khi API logout lỗi mạng. |
| **Endpoint Auth Rule** | **Require valid Access Token (or idempotent `204`)** | `POST /api/auth/logout` nằm dưới `/api/auth/**`; controller đọc `@AuthenticationPrincipal JwtPrincipal` (nếu có) để ghi log `userId` và trả `204 No Content`. |
| **UI Integration** | **`AppShell` & `ProfilePage`** | Đảm bảo nút Đăng xuất ở sidebar/mobile header (`AppShell`) gọi `logout` async + redirect `/login`, không để kẹt trạng thái. |

---

## 3. Non-Goals (Out of Scope)

- Server-side JWT blacklist/Redis revocation (sẽ cân nhắc khi chuyển sang stateful refresh tokens ở giai đoạn sau).
- "Đăng xuất khỏi tất cả thiết bị".

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.auth`)

- **`AuthController.logout(@AuthenticationPrincipal JwtPrincipal principal)`:**
  - `POST /api/auth/logout`
  - Nếu `principal != null`, ghi log `INFO` `"User logged out: userId={}"` (không log email/token).
  - Trả về `ResponseEntity.noContent().build()` (`204 No Content`).

### 4.2. Frontend (`frontend/src/`)

1. **`auth-api.ts`:**
   - `logout(): Promise<void>` gọi `apiClient.post("/api/auth/logout", undefined)` (dùng `try/finally` ở caller để không chặn đăng xuất nếu mạng lỗi).
2. **`AuthContext.tsx`:**
   - Cập nhật `logout`: gọi `authApi.logout().catch(() => undefined)` (best-effort khi còn access token), sau đó `tokenStorage.clearTokens()` và `setIsAuthenticated(false)` (hoặc clear token ngay lập tức sau khi fire request).
3. **`AppShell.tsx` & `ProfilePage`:**
   - Nút Đăng xuất gọi `logout()` và điều hướng `setLocation("/login")`.

---

## 5. Verification Plan

- **Backend (`.\gradlew.bat test`):**
  - `AuthControllerLogoutTest`: `POST /api/auth/logout` trả `204 No Content` cả khi có và không có `JwtPrincipal`.
- **Frontend:** `npm run typecheck`, `npm run lint`, `npm run build` pass; bấm Đăng xuất trên `AppShell` xóa `travel_access_token` & `travel_refresh_token` khỏi `localStorage` và chuyển về `/login`.
