# FR-041: View Daily Itinerary Design

**Date:** 2026-12-28
**Status:** Draft (Pending User Approval)
**Scope:** Backend (`com.backend.itinerary`) & Frontend (`ItineraryPlanner.tsx`, `itinerary-api.ts`)
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-041, BR-007, BR-008, BR-011, BR-013)
- `backend/src/main/resources/db/migration/V1__init_schema.sql` (`itinerary`, `itinerary_day`, `activity`, `place`)

---

## 1. Intent & Why

Cho phép người dùng xem lịch trình chi tiết theo từng ngày của chuyến đi (`GET /api/trips/{tripId}/itinerary`), thay thế dữ liệu mẫu `INITIAL_DAYS` hiện có trong `ItineraryPlanner.tsx` bằng dữ liệu thật từ Backend, kèm đầy đủ trạng thái loading / empty / error, định dạng ngày/tiền theo i18n, và cảnh báo ngân sách (BR-015).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Endpoint** | `GET /api/trips/{tripId}/itinerary` | Trả về `ItineraryResponseDto` gồm `itineraryId`, `tripId`, `currentVersion`, `totalEstimatedCost`, `budget`, `currency`, `budgetExceeded`, `days[]`. |
| **Empty Itinerary Handling** | Trả `404 ERR-002` nếu `trip` không tồn tại; trả `ItineraryResponseDto` với `days: []` (hoặc `hasItinerary: false`) nếu trip chưa tạo lịch trình | Frontend hiển thị Empty State + nút "Tạo lịch trình bằng AI" (FR-018). |
| **Timezone & Formatting** | Backend trả ISO-8601 theo múi giờ chuyến đi (BR-013); Frontend dùng `formatDate` & `formatCurrencyVND` | Không hard-code chuỗi tiếng Việt. |

---

## 3. Architecture & Detailed Design

### 3.1. Backend (`com.backend.itinerary`)

1. **Entities & Repositories:**
   - `ItineraryEntity`, `ItineraryDayEntity`, `ActivityEntity` ánh xạ đúng `V1__init_schema.sql`.
   - Truy vấn fetch join / `@EntityGraph` để tránh N+1 query (`AGENTS.md` §15) khi load `itinerary_day` + `activity` + `place`.
2. **`ItineraryQueryService`:**
   - Kiểm tra `trip` tồn tại (`404 ERR-002`) và `trip.user_id == principal.userId()` (BR-008, `403 ERR-003`).
   - Tính `totalEstimatedCost` từ tổng `estimated_cost` các `activity` (BR-007) và cờ `budgetExceeded = totalEstimatedCost > trip.budget` (BR-015).
   - Sắp xếp `days` theo `dayNumber` tăng dần và `activities` trong mỗi ngày theo `startTime` tăng dần.

### 3.2. Frontend (`ItineraryPlanner.tsx` & `itinerary-api.ts`)

- Gọi `GET /api/trips/${tripId}/itinerary` qua `api-client.ts`.
- Xóa `INITIAL_DAYS` mock khi kết nối API thật (hoặc giữ fallback chỉ cho `DemoPage.tsx`).
- Hỗ trợ 4 trạng thái: Loading (skeleton), Empty (chưa có lịch trình + CTA FR-018), Error (`ApiError` + nút Retry), Success (danh sách ngày + hoạt động + tổng chi phí ước tính BR-011 + banner cảnh báo vượt ngân sách BR-015 không chỉ dùng màu sắc).

---

## 4. Non-Goals

- Sửa hoạt động (FR-043) hay đồng bộ bản đồ (FR-042) — chỉ cung cấp dữ liệu và callback chọn hoạt động.
