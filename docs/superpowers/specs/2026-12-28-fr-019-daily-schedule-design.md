# FR-019: Daily Schedule (Split Itinerary by Day) Design

**Date:** 2026-12-28
**Status:** Draft (Pending User Approval)
**Scope:** Backend (`com.backend.itinerary`) & Frontend (`ItineraryPlanner.tsx`)
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-019, BR-004..006, BR-013)
- `backend/src/main/resources/db/migration/V1__init_schema.sql` (`itinerary_day`, `activity`)

---

## 1. Intent & Why

Đảm bảo lịch trình của chuyến đi luôn được phân chia rõ ràng theo từng ngày (`itinerary_day`) khớp chính xác với khoảng thời gian `[trip.start_date, trip.end_date]`, hỗ trợ các chuyến đi 1 ngày hoặc nhiều ngày, và phân bổ hoạt động hợp lý theo khung giờ (Sáng / Trưa / Chiều / Tối) không trùng lặp.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Day Count Source of Truth** | Tính từ `ChronoUnit.DAYS.between(startDate, endDate) + 1` | Khớp `itinerary_day(day_number, date)` theo `V1__init_schema.sql` (`uq_itinerary_day_number`). |
| **Timezone Handling (BR-013)** | Mọi `start_time` / `end_time` của `activity` chuẩn hóa theo múi giờ chuyến đi | `activity.start_time` và `end_time` phải nằm trong ngày `itinerary_day.date`. |
| **Single-Day Trip Support** | Hỗ trợ `start_date == end_date` (`1` ngày) | Không giả định chuyến đi luôn ≥ 2 ngày. |

---

## 3. Architecture & Detailed Design

### 3.1. Backend (`com.backend.itinerary`)

1. **`DailyScheduleBuilder` / `DailyScheduleService`:**
   - Nhận `Trip` (`startDate`, `endDate`, `timezone`) và danh sách `AiDayPayload` hoặc yêu cầu khởi tạo lịch trình trống.
   - Tạo đủ `N = daysBetween(startDate, endDate) + 1` bản ghi `ItineraryDay` với `dayNumber = 1..N`, `date = startDate.plusDays(dayNumber - 1)`, `summary`.
   - Kiểm tra mỗi `Activity` thuộc `ItineraryDay`:
     - `startTime` và `endTime` thuộc đúng `day.date` (BR-004).
     - `endTime.isAfter(startTime)` (BR-005).
     - Không có hai hoạt động nào trong cùng `itinerary_day` giao nhau: `(a.start < b.end) && (b.start < a.start)` (BR-006). Nếu vi phạm khi AI sinh → ném `AiSchemaValidationException` (`ERR-006`); nếu vi phạm khi chỉnh sửa thủ công → ném `ScheduleConflictException` (`409 ERR-009`).
   - Sắp xếp hoạt động trong mỗi ngày tăng dần theo `startTime`.
2. **Database Mapping (`V1__init_schema.sql`):**
   - `itinerary_day(id, itinerary_id, day_number, date, summary)` với `UNIQUE(itinerary_id, day_number)`.
   - `activity(id, itinerary_day_id, place_id, title, description, start_time, end_time, estimated_cost, notes, status)`.

### 3.2. Frontend (`ItineraryPlanner.tsx`)

- Nhóm hoạt động theo từng `ItineraryDay` (`dayNumber`, `formatDate(day.date)`, `summary`).
- Gắn nhãn khung giờ (`Sáng` < 12:00, `Trưa` 12:00–13:59, `Chiều` 14:00–17:59, `Tối` ≥ 18:00) theo `useI18n()`.
- Hỗ trợ chuyển nhanh giữa các ngày (tab/anchor) và hiển thị trạng thái ngày trống (empty state) khi một ngày chưa có hoạt động.

---

## 4. Non-Goals

- Tối ưu lộ trình di chuyển giữa các điểm (thuộc FR-023).
- Kéo thả đổi ngày/giờ thủ công (thuộc FR-043).
