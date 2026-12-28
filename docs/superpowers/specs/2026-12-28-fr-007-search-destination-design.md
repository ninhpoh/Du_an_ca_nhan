# FR-007: Search Destination Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `AGENTS.md` (§5, §7, §8, §14–16, §20)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (`FR-007`, `UI-005`, `OPEN-002`, `OPEN-006`, `ERR-001`, `ERR-007`)
- `backend/src/main/resources/db/migration/V1__init_schema.sql` (`destination`, `place`)
- `backend/src/main/java/com/backend/place/` (`PlaceController`, `StadiaGeocodingClient`, `PlaceVerificationService`)

---

## 1. Intent & Why

Cho phép người dùng tìm kiếm điểm đến du lịch (`FR-007`, `UI-005`) để khám phá hoặc chọn làm điểm đến khi tạo chuyến đi (`FR-012`).

Hiện tại `PlaceController` mới có `GET /api/places/search?q=...` gọi trực tiếp `StadiaGeocodingClient`, chưa kết hợp bảng `destination` trong MySQL và chưa có trang `/explore` trên Frontend (mới là placeholder).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **OPEN-002 (Scope)** | **Việt Nam trước, sẵn sàng mở rộng Quốc tế** | Dữ liệu seed/curated ưu tiên các điểm đến nổi bật tại Việt Nam (Đà Lạt, Đà Nẵng, Phú Quốc, Hà Nội, TP.HCM, Hội An, Sa Pa, Nha Trang...), nhưng schema và tìm kiếm không khóa cứng quốc gia (`country` optional filter). |
| **OPEN-006 (Data Source)** | **Hybrid DB `destination` + Stadia Maps API** | `GET /api/destinations/search` tìm trong bảng `destination` trước (curated/đã lưu), đồng thời bổ sung kết quả từ `StadiaGeocodingClient` (best-effort; nếu Stadia lỗi vẫn trả kết quả DB kèm flag `externalFallback: true` thay vì làm hỏng toàn bộ tìm kiếm). |
| **Pagination & Empty Query** | **Hỗ trợ `q` tùy chọn + `page`, `size`** | Khi `q` rỗng trên `/explore`, trả danh sách điểm đến nổi bật từ DB (phân trang) để `UI-005` hiển thị ngay không bị trống. |
| **Existing `/api/places/search`** | **Giữ nguyên** | Giữ `PlaceController` cho tìm kiếm địa điểm chi tiết/xác minh địa điểm. |

---

## 3. Non-Goals (Out of Scope)

- Bộ lọc nâng cao theo loại hình/đặc điểm (`FR-009`), danh sách yêu thích (`FR-011`) — chỉ giữ cấu trúc mở rộng sau.
- Lưu tự động mọi kết quả Stadia vào bảng `destination` khi user mới chỉ gõ tìm kiếm (chỉ lưu khi user chọn dùng cho Trip hoặc xem chi tiết nếu cần).

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.destination`)

1. **Entity & Repository:**
   - `Destination` (`destination`): `id`, `name`, `country`, `region`, `description`, `imageUrl`, `latitude`, `longitude`, `createdAt`, `updatedAt`.
   - `DestinationRepository extends JpaRepository<Destination, Long>`:
     - `Page<Destination> searchByKeyword(String q, String country, Pageable pageable)` (tìm `LOWER(name)`, `LOWER(region)`, `LOWER(country)` với `LIKE`).
   - Seed dữ liệu điểm đến Việt Nam qua `V2__seed_vietnam_destinations.sql` (Flyway, idempotent/chỉ insert khi bảng rỗng hoặc theo tên chuẩn).
2. **DTOs (`com.backend.destination.dto`):**
   - `DestinationSummaryDto(Long id, String name, String country, String region, String description, String imageUrl, BigDecimal latitude, BigDecimal longitude, String source)` (`source`: `"CURATED"` | `"STADIA"`).
   - `DestinationSearchResponse(List<DestinationSummaryDto> items, int page, int size, long totalElements, boolean externalDegraded)` (`externalDegraded = true` khi Stadia lỗi/timeout `ERR-007` nhưng DB vẫn có dữ liệu).
3. **Service (`DestinationService`):**
   - `search(String q, String country, int page, int size)`:
     - Truy vấn DB `destination` theo `q`, `country`, phân trang.
     - Nếu `q` có độ dài ≥ 2 và kết quả DB ít hơn `size`, gọi `StadiaGeocodingClient.search(q)` trong `try/catch(GeocodingException)` để bổ sung kết quả không trùng tên (gắn `id = null, source = "STADIA"`). Nếu `StadiaGeocodingClient` ném `GeocodingException`, ghi log `WARN` và đặt `externalDegraded = true` (`ERR-007` graceful degradation).
4. **Controller (`DestinationController` - `@RequestMapping("/api/destinations")`):**
   - `GET /api/destinations?q=&country=&page=0&size=12` → `200 OK` + `DestinationSearchResponse`.

### 4.2. Frontend (`frontend/src/`)

1. **API Service (`frontend/src/services/destination-api.ts`):**
   - `searchDestinations(params: { q?: string; country?: string; page?: number; size?: number }): Promise<DestinationSearchResponse>`
2. **Page (`frontend/src/pages/ExplorePage.tsx`):**
   - Thay thế placeholder `/explore` trong `App.tsx`.
   - Thanh tìm kiếm debounce (300ms) + nút tìm kiếm + bộ lọc nhanh khu vực/quốc gia (Mặc định Tất cả / Việt Nam).
   - Lưới thẻ điểm đến (`Card` bo góc theo Design System, ảnh có `alt` + fallback khi lỗi tải ảnh, badge `Việt Nam`/khu vực).
   - Đủ 4 trạng thái: Loading (skeleton), Empty (gợi ý xóa bộ lọc), Error (`ApiError` + nút Thử lại), Degraded notice (khi `externalDegraded` = true).
   - Bấm vào thẻ: nếu có `id` → `/destinations/:id` (`FR-008`); có nút CTA nhanh "Lập kế hoạch" → `/trips/new?destinationId=...` hoặc `?destinationName=...`.

---

## 5. Verification Plan

- **Backend (`.\gradlew.bat test`):**
  - `DestinationServiceTest`: tìm thấy từ DB; kết hợp kết quả Stadia không trùng; khi Stadia ném `GeocodingException` vẫn trả kết quả DB với `externalDegraded = true`.
  - `DestinationControllerTest` (`@WebMvcTest`): yêu cầu JWT (`401 ERR-004` nếu thiếu token); trả `200 OK` với phân trang hợp lệ; `size > 50` hoặc `page < 0` trả `400 ERR-001`.
- **Frontend:** `npm run typecheck`, `npm run lint`, `npm run build` pass; kiểm tra `/explore` responsive 390px/768px/1280px và keyboard navigation.
