# FR-015: List Trips / Dashboard Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `AGENTS.md` (§5, §7, §8, §15–16, §20)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (`FR-015`, `UI-004`, `BR-008`, `AC-012`, `AC-013`)
- `docs/superpowers/specs/2026-12-28-core-03-frontend-shell-i18n-design.md`

---

## 1. Intent & Why

Cung cấp màn hình Dashboard (`UI-004`, `/dashboard`) và API danh sách chuyến đi (`FR-015`) để người dùng xem lại các chuyến đi đã tạo (`AC-012`), lọc theo trạng thái, xem thống kê nhanh (tổng chuyến đi, sắp tới, tổng ngân sách dự kiến), và bắt đầu tạo chuyến đi mới.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Data Scoping (`BR-008`)** | **Strict `userId` filter from `JwtPrincipal`** | `GET /api/trips` chỉ trả chuyến đi của `principal.userId()`. Không bao giờ dùng `findAll()` không giới hạn (`AGENTS.md` §15). |
| **Pagination & Filtering** | **`page`, `size`, `status` (optional), `sort`** | Mặc định sắp xếp `updatedAt DESC`; trả `TripPageResponse(items, page, size, totalElements, totalPages)`. |
| **Dashboard Layout (`UI-004`)** | **Bento Summary + Filterable Trip Grid + Suggested Destinations** | Tái sử dụng `destinationApi.searchDestinations({ size: 4 })` cho khối gợi ý điểm đến Việt Nam trên Dashboard. |

---

## 3. Non-Goals (Out of Scope)

- Thống kê chi tiêu thực tế đa chuyến đi (thuộc Budget Dashboard Stage 5).
- Chia sẻ chuyến đi công khai.

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.trip`)

1. **Repository (`TripRepository`):**
   - `Page<Trip> findByUserIdOrderByUpdatedAtDesc(Long userId, Pageable pageable)`
   - `Page<Trip> findByUserIdAndStatusOrderByUpdatedAtDesc(Long userId, String status, Pageable pageable)`
2. **DTO (`TripPageResponse`):**
   - `TripPageResponse(List<TripResponse> items, int page, int size, long totalElements, int totalPages)`
3. **Service & Controller:**
   - `TripService.listTrips(Long userId, String status, int page, int size)` → validate `status` nếu có (`DRAFT|PLANNED|COMPLETED|CANCELLED`), truy vấn theo `userId` + `PageRequest.of(page, size)`, map sang `TripPageResponse`.
   - `TripController`: `GET /api/trips?status=&page=0&size=12` → `200 OK` + `TripPageResponse`.

### 4.2. Frontend (`frontend/src/`)

1. **`trip-api.ts`:**
   - `listTrips(params?: { status?: string; page?: number; size?: number }): Promise<TripPageResponse>`
2. **Page (`frontend/src/pages/DashboardPage.tsx`):**
   - Thay thế placeholder `DashboardPage` trong `App.tsx` (`/dashboard`).
   - Header chào mừng + CTA "Tạo chuyến đi mới" (`/trips/new`).
   - Hàng thẻ thống kê nhanh (Tổng chuyến đi, Đang lên kế hoạch/Sắp tới, Tổng ngân sách VND dùng `formatCurrencyVND`).
   - Bộ lọc trạng thái (`ALL`, `DRAFT`, `PLANNED`, `COMPLETED`, `CANCELLED`) + lưới thẻ `TripCard`:
     - Tên chuyến đi, điểm đến, khoảng ngày (`formatDate`), số người, ngân sách (`formatCurrencyVND`), badge trạng thái (kèm icon + chữ, không chỉ dùng màu).
     - Bấm vào thẻ → `/trips/:id`.
   - Đủ 4 trạng thái: Loading skeleton, Empty state (chưa có chuyến đi nào → CTA tạo chuyến đi đầu tiên), Error (`ApiError` + nút Thử lại), Phân trang (Trang trước / Trang sau).

---

## 5. Verification Plan

- **Backend (`.\gradlew.bat test`):**
  - `TripServiceListTest`: chỉ trả chuyến đi của `userId` hiện tại; lọc đúng theo `status`; phân trang đúng.
  - `TripControllerListTest` (`@WebMvcTest`): `200 OK` với JWT; `401 ERR-004` khi thiếu JWT; `400 ERR-001` khi `size > 50` hoặc `status` không hợp lệ.
- **Frontend:** `npm run typecheck`, `npm run lint`, `npm run build` pass; kiểm tra `/dashboard` responsive 390px/768px/1280px và empty/loading/error states.
