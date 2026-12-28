# FR-020: Place Recommendation & Verification Design

**Date:** 2026-12-28
**Status:** Draft (Pending User Approval)
**Scope:** Backend (`com.backend.place`, `com.backend.itinerary`) & Frontend (`ItineraryPlanner.tsx`)
**References:**
- `AGENTS.md` (§5 BR-014, §6, §18)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-020, BR-014, ERR-007)
- Existing: `PlaceVerificationService`, `StadiaGeocodingClient`, `VerifiablePlace`, `V1__init_schema.sql` (`place`)

---

## 1. Intent & Why

Khi AI đề xuất địa điểm trong lịch trình hoặc người dùng tìm địa điểm bổ sung, hệ thống phải xác minh địa điểm tồn tại thực tế trước khi đánh dấu đã xác thực (**BR-014**), lưu vào bảng `place` (`is_verified`, `external_ref`, `latitude`, `longitude`), và xử lý an toàn khi dịch vụ Stadia Geocoding không khả dụng (**ERR-007**).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Verification Engine** | Tái sử dụng `PlaceVerificationService` + `StadiaGeocodingClient` | Đã có sẵn ở `com.backend.place.service` với Haversine threshold & cache. |
| **Graceful Fallback (ERR-007)** | Không làm hỏng luồng tạo lịch trình khi Stadia lỗi | Gắn `is_verified = false`, giữ tọa độ/tên AI gợi ý (hoặc `null` nếu không tin cậy) và hiển thị nhãn "Chưa xác minh" trên UI. |
| **Deduplication in `place`** | Tìm theo `(destination_id, normalized name)` hoặc `external_ref` trước khi insert | Tránh tạo trùng lặp bản ghi `place` cho cùng địa điểm. |

---

## 3. Architecture & Detailed Design

### 3.1. Backend (`com.backend.place` & `com.backend.itinerary`)

1. **`PlaceEntity` & `PlaceRepository` (`com.backend.place`):**
   - Ánh xạ bảng `place(id, destination_id, name, category, description, address, latitude, longitude, opening_hours, estimated_cost, is_verified, external_ref, created_at, updated_at)`.
2. **`PlaceRecommendationService`:**
   - Nhận danh sách địa điểm AI đề xuất (`AiPlaceCandidate`: `name`, `category`, `address`, `latitude`, `longitude`, `estimatedCost`).
   - Chuyển sang `VerifiablePlace` và gọi `PlaceVerificationService.verifyPlace(verifiablePlace, destinationName)`.
   - Nếu `verified == true` và có kết quả từ `StadiaGeocodingClient.search(...)`: cập nhật `external_ref` (id/gid từ Stadia nếu có), chuẩn hóa tọa độ, đặt `is_verified = true`.
   - Nếu `verified == false` hoặc `GeocodingException` (`ERR-007`): log cảnh báo, đặt `is_verified = false` (BR-014), vẫn cho phép lưu `place` để không chặn trải nghiệm người dùng, nhưng UI phải gắn badge cảnh báo "Chưa xác minh".
3. **Endpoint gợi ý / tìm kiếm địa điểm:**
   - Đã có `GET /api/places/search?q=...` (trong `PlaceController.java`). Bổ sung `GET /api/destinations/{destinationId}/places` trả danh sách địa điểm đã lưu (ưu tiên `is_verified = true`).

### 3.2. Frontend (`ItineraryPlanner.tsx`)

- Hiển thị badge trạng thái xác minh trên từng thẻ hoạt động có `place`:
  - `isVerified === true`: icon/nhãn xác minh (không chỉ dùng màu sắc — kèm text/icon theo accessibility `AGENTS.md` §8).
  - `isVerified === false`: badge "Địa điểm chưa xác minh" (`BR-014`).

---

## 4. Non-Goals

- Thay đổi logic Haversine cốt lõi trong `PlaceVerificationService`.
- Tích hợp Google Places / TripAdvisor API ngoài Stadia Geocoding.
