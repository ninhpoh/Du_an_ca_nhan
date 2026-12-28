# FR-008: Destination Detail Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `AGENTS.md` (§7, §8, §14–16, §20)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (`FR-008`, `OPEN-006`, `ERR-002`, `ERR-010`)
- `backend/src/main/resources/db/migration/V1__init_schema.sql` (`destination`, `place`)
- `frontend/src/components/map/MapView.tsx`

---

## 1. Intent & Why

Cho phép người dùng xem thông tin chi tiết của một điểm đến (`FR-008`): mô tả, khu vực, quốc gia, vị trí trên bản đồ (tái sử dụng `MapView`), danh sách các địa điểm nổi bật (`place`) thuộc điểm đến đó, và nút CTA tạo chuyến đi với điểm đến đã chọn sẵn.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Place Data Source** | **DB `place` table linked by `destination_id`** | Truy vấn `place` theo `destination_id` (ưu tiên `is_verified` lên trước). Seed một số địa điểm mẫu cho các điểm đến Việt Nam trong `V2` hoặc `V3` migration. |
| **Not Found Handling** | **`404 ERR-002`** | Khi `destinationId` không tồn tại, `DestinationService` ném `ResourceNotFoundException`. |
| **Map Integration** | **Reuse `MapView` (React Leaflet)** | Chỉ render bản đồ khi `latitude` và `longitude` hợp lệ; nếu thiếu tọa độ thì hiển thị placeholder gọn thay vì crash. |

---

## 3. Non-Goals (Out of Scope)

- Đánh giá/bình luận của cộng đồng (ngoài phạm vi MVP).
- Lưu điểm đến yêu thích (`FR-011`).

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.destination` & `com.backend.place`)

1. **Entity & Repository:**
   - `Place` (`place`): `id`, `destinationId`, `name`, `category`, `description`, `address`, `latitude`, `longitude`, `openingHours`, `estimatedCost`, `isVerified`, `externalRef`.
   - `PlaceRepository extends JpaRepository<Place, Long>`: `List<Place> findByDestinationIdOrderByIsVerifiedDescNameAsc(Long destinationId)`.
2. **DTOs (`com.backend.destination.dto`):**
   - `PlaceSummaryDto(Long id, String name, String category, String description, String address, BigDecimal latitude, BigDecimal longitude, String openingHours, BigDecimal estimatedCost, boolean isVerified)`
   - `DestinationDetailDto(Long id, String name, String country, String region, String description, String imageUrl, BigDecimal latitude, BigDecimal longitude, List<PlaceSummaryDto> places)`
3. **Service & Controller:**
   - `DestinationService.getDetail(Long id)`: tìm `Destination` theo `id`, không thấy → `ResourceNotFoundException("Không tìm thấy điểm đến")`; lấy `places` từ `PlaceRepository` và trả `DestinationDetailDto`.
   - `DestinationController`: `GET /api/destinations/{id}` → `200 OK` + `DestinationDetailDto`, `404 ERR-002`.

### 4.2. Frontend (`frontend/src/`)

1. **API Service (`frontend/src/services/destination-api.ts`):**
   - `getDestinationDetail(id: number): Promise<DestinationDetailDto>`
2. **Page (`frontend/src/pages/DestinationDetailPage.tsx`) & Route:**
   - Thêm route protected `/destinations/:id` trong `App.tsx`.
   - Hiển thị hero điểm đến (ảnh + tên + quốc gia/khu vực + mô tả), nút CTA "Tạo chuyến đi đến đây" (`/trips/new?destinationId=:id`), bản đồ `MapView` (marker điểm đến + các `place` có tọa độ), danh sách địa điểm nổi bật (hiển thị badge "Đã xác minh" / "Chưa xác minh" theo `isVerified`, giá ước tính dùng `formatCurrencyVND`).
   - Có đủ trạng thái loading / `404` not found / error + nút quay lại `/explore`.

---

## 5. Verification Plan

- **Backend (`.\gradlew.bat test`):**
  - `DestinationServiceDetailTest`: trả `DestinationDetailDto` kèm danh sách `places`; `id` không tồn tại ném `ResourceNotFoundException`.
  - `DestinationControllerDetailTest`: `200 OK`, `404 ERR-002`, `401 ERR-004`.
- **Frontend:** `npm run typecheck`, `npm run lint`, `npm run build` pass; kiểm tra `/destinations/:id` hiển thị bản đồ và chuyển tiếp đúng sang `/trips/new?destinationId=:id`.
