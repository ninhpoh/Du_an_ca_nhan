# FR-016: Trip Detail Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `AGENTS.md` (§5, §7, §8, §15–16, §20)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (`FR-016`, `UI-007`, `BR-008`, `AC-012`, `AC-013`, `ERR-002`, `ERR-003`)
- `docs/superpowers/specs/2026-12-28-fr-012-create-trip-design.md`
- `docs/superpowers/specs/2026-12-28-fr-013-edit-trip-design.md`

---

## 1. Intent & Why

Cho phép người dùng xem chi tiết một chuyến đi đã lưu (`FR-016`, `UI-007`, `AC-012`), kiểm tra thông tin tổng quan (điểm đến, thời gian, ngân sách, số người, phong cách, trạng thái), mở thao tác chỉnh sửa (`FR-013`), và điều hướng sang các phân hệ con của chuyến đi (Lịch trình `/trips/:id/itinerary`, Ngân sách `/trips/:id/budget`, Trợ lý AI `/trips/:id/ai`).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Ownership Check (`BR-008`, `AC-013`)** | **`403 ERR-003` when `trip.userId != principal.userId()`** | Tìm `Trip` theo `id` (`404 ERR-002` nếu không có), sau đó kiểm tra quyền sở hữu (`403 ERR-003` nếu thuộc user khác). |
| **Destination Enrichment** | **Optional `DestinationSummaryDto` in `TripDetailResponse`** | Nếu `trip.destinationId != null`, đính kèm thông tin tóm tắt điểm đến (tên, vùng, quốc gia, tọa độ, ảnh) để `UI-007` hiển thị ngay không cần gọi thêm API. |
| **Sub-module Navigation** | **Action Cards / Tabs on `TripDetailPage`** | Liên kết rõ ràng tới `/trips/:id/itinerary`, `/trips/:id/budget`, `/trips/:id/ai` (kèm trạng thái chuẩn bị cho Stage 3–5). |

---

## 3. Non-Goals (Out of Scope)

- Hiển thị danh sách hoạt động lịch trình chi tiết hoặc chi tiêu thực tế trong endpoint `GET /api/trips/{id}` (thuộc Stage 3–5).
- Xóa chuyến đi (`FR-014`).

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.trip`)

1. **DTO (`TripDetailResponse`):**
   - Bao gồm toàn bộ trường của `TripResponse` + `long durationDays` (tính `ChronoUnit.DAYS.between(startDate, endDate) + 1`) + `DestinationSummaryDto destination` (nullable).
2. **Service & Controller:**
   - `TripService.getTripDetail(Long userId, Long tripId)`:
     - Tìm `Trip` (`404 ERR-002`).
     - Kiểm tra `trip.getUserId().equals(userId)` → sai ném `ForbiddenException` (`403 ERR-003`).
     - Nếu `trip.getDestinationId() != null`, tải `Destination` (nếu có) và map `TripDetailResponse`.
   - `TripController`: `GET /api/trips/{id}` → `200 OK` + `TripDetailResponse`.

### 4.2. Frontend (`frontend/src/`)

1. **`trip-api.ts`:**
   - `getTripDetail(id: number): Promise<TripDetailResponse>`
2. **Page (`frontend/src/pages/TripDetailPage.tsx`):**
   - Thay thế placeholder `/trips/:id` trong `App.tsx`.
   - Hiển thị:
     - Breadcrumb quay lại `/dashboard`.
     - Header chuyến đi: tên, badge trạng thái (icon + nhãn), nút "Chỉnh sửa" (mở `EditTripDialog` từ FR-013).
     - Lưới thông tin cốt lõi: Điểm xuất phát → Điểm đến, Thời gian (`formatDate(startDate)` – `formatDate(endDate)` + số ngày), Số người, Ngân sách (`formatCurrencyVND(budget)`), Phong cách du lịch.
     - Khối điều hướng 3 phân hệ: Lịch trình (`/trips/:id/itinerary`), Ngân sách (`/trips/:id/budget`), Trợ lý AI (`/trips/:id/ai`).
   - Xử lý riêng biệt các trạng thái: Loading skeleton, `403 ERR-003` (Không có quyền truy cập), `404 ERR-002` (Không tìm thấy chuyến đi), và lỗi chung + nút Thử lại.

---

## 5. Verification Plan

- **Backend (`.\gradlew.bat test`):**
  - `TripServiceDetailTest`: trả `TripDetailResponse` với `durationDays` chính xác; `tripId` không tồn tại ném `ResourceNotFoundException`; truy cập chuyến đi của người khác ném `ForbiddenException` (`AC-013`).
  - `TripControllerDetailTest` (`@WebMvcTest`): `200 OK`, `401 ERR-004`, `403 ERR-003`, `404 ERR-002`.
- **Frontend:** `npm run typecheck`, `npm run lint`, `npm run build` pass; kiểm tra `/trips/:id` trên mobile/desktop, xử lý `403`/`404` và mở `EditTripDialog`.
