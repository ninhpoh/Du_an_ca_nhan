# FR-013: Edit Trip Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `AGENTS.md` (§5, §7, §15–16, §20)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (`FR-013`, `BR-001`..`BR-003`, `BR-008`, `AC-013`, `ERR-001`..`ERR-003`)
- `docs/superpowers/specs/2026-12-28-fr-012-create-trip-design.md`

---

## 1. Intent & Why

Cho phép chủ sở hữu chuyến đi chỉnh sửa thông tin chuyến đi (`FR-013`): tên chuyến đi, điểm đến, điểm xuất phát, ngày đi/về, ngân sách, số người, phong cách du lịch và trạng thái. Đảm bảo kiểm tra quyền sở hữu (`BR-008`, `AC-013`) và toàn vẹn dữ liệu (`BR-001`..`BR-003`).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **HTTP Method & Contract** | **`PATCH /api/trips/{id}` (partial/full update DTO)** | Cho phép cập nhật các trường gửi lên trong `UpdateTripRequest`; giữ nguyên giá trị cũ nếu trường `null` (trừ khi gửi rõ). |
| **Ownership Enforcement (`BR-008`)** | **`403 ERR-003` if `trip.userId != principal.userId()`** | Tìm `Trip` theo `id` trước (`404 ERR-002` nếu không tồn tại), sau đó kiểm tra `trip.getUserId().equals(userId)` (`403 ERR-003` nếu khác). |
| **Status Transitions** | **Allowed: `DRAFT`, `PLANNED`, `COMPLETED`, `CANCELLED`** | Validate giá trị `status` hợp lệ (`ERR-001` nếu sai). |
| **Edit UI Location** | **Inline Edit Drawer/Modal on `TripDetailPage` (`/trips/:id`)** | Không cần route riêng; mở form chỉnh sửa ngay từ `UI-007` và cập nhật state `TripDetailPage` sau khi lưu thành công. |

---

## 3. Non-Goals (Out of Scope)

- Xóa chuyến đi (`FR-014`) và lịch sử thay đổi chuyến đi (`FR-017`).
- Chỉnh sửa lịch trình/hoạt động chi tiết (thuộc Stage 3/4).

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.trip`)

1. **DTO (`UpdateTripRequest`):**
   - `name`: `@Size(min = 1, max = 200)`
   - `destinationId`: `Long` (optional)
   - `origin`: `@Size(max = 255)`
   - `startDate`: `LocalDate`
   - `endDate`: `LocalDate`
   - `budget`: `@DecimalMin("0.01")` (`BR-002`)
   - `currency`: `@Size(max = 10)`
   - `numberOfPeople`: `@Min(1)` (`BR-003`)
   - `travelStyle`: `@Size(max = 100)`
   - `status`: `@Pattern(regexp = "DRAFT|PLANNED|COMPLETED|CANCELLED")`
2. **Service (`TripService.updateTrip(Long userId, Long tripId, UpdateTripRequest)`):**
   - Tìm `Trip` (`404 ERR-002`).
   - Kiểm tra `trip.getUserId().equals(userId)` → sai ném `ForbiddenException` (`403 ERR-003`, `BR-008`).
   - Áp dụng các trường khác `null` từ request; kiểm tra `effectiveEndDate.isBefore(effectiveStartDate)` → `BusinessValidationException` (`400 ERR-001`, `BR-001`).
   - Nếu `destinationId` thay đổi và khác `null`, kiểm tra tồn tại trong `DestinationRepository` (`404 ERR-002`).
   - Lưu `Trip` và trả `TripResponse`.
3. **Controller (`TripController`):**
   - `PATCH /api/trips/{id}` (`@AuthenticationPrincipal JwtPrincipal`, `@PathVariable Long id`, `@Valid @RequestBody UpdateTripRequest`) → `200 OK` + `TripResponse`.

### 4.2. Frontend (`frontend/src/`)

1. **`trip-api.ts`:**
   - `updateTrip(id: number, payload: UpdateTripPayload): Promise<TripResponse>` gọi `apiClient.patch(`/api/trips/${id}`, payload)`.
2. **`EditTripDialog.tsx` (hoặc `EditTripModal.tsx`) dùng trong `TripDetailPage.tsx`:**
   - Prefill giá trị hiện tại của chuyến đi.
   - Validation client-side (`endDate >= startDate`, `budget > 0`, `numberOfPeople >= 1`).
   - Keyboard-accessible (`Esc` đóng, focus trap/return focus), loading button, hiển thị `ApiError` inline.
   - Thành công → cập nhật state `trip` trên `TripDetailPage` và hiển thị thông báo thành công.

---

## 5. Verification Plan

- **Backend (`.\gradlew.bat test`):**
  - `TripServiceUpdateTest`: cập nhật thành công; sửa trip của user khác ném `ForbiddenException`; `tripId` không tồn tại ném `ResourceNotFoundException`; `endDate < startDate` ném `BusinessValidationException`.
  - `TripControllerUpdateTest` (`@WebMvcTest`): `200 OK`, `400 ERR-001`, `401 ERR-004`, `403 ERR-003`, `404 ERR-002`.
- **Frontend:** `npm run typecheck`, `npm run lint`, `npm run build` pass; kiểm tra mở/đóng và lưu form chỉnh sửa trên `/trips/:id`.
