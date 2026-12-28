# FR-043: Manual Edit Activity Design

**Date:** 2026-12-28
**Status:** Draft (Pending User Approval)
**Scope:** Backend (`com.backend.itinerary`) & Frontend (`ItineraryPlanner.tsx`, `itinerary-api.ts`)
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-043, BR-004..009, BR-013, BR-015, ERR-009)
- `AGENTS.md` (§5, §8 kéo thả phải có thay thế cho bàn phím/cảm ứng, §15 `@Transactional`)

---

## 1. Intent & Why

Cho phép người dùng thêm, sửa, xóa, hoặc đổi thứ tự hoạt động thủ công trong lịch trình mà không cần qua AI, đồng thời luôn kiểm tra quy tắc thời gian (**BR-004..006**, **ERR-009** `409 Conflict`), cập nhật tổng chi phí dự kiến (**BR-007**), cảnh báo vượt ngân sách (**BR-015**), và lưu phiên bản lịch trình (**BR-009**) trong cùng một giao dịch.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **REST Endpoints** | `POST .../days/{dayId}/activities`, `PUT .../activities/{activityId}`, `DELETE .../activities/{activityId}`, `PATCH .../days/{dayId}/activities/reorder` | Tiền tố `/api/trips/{tripId}/itinerary/...`, kiểm tra quyền sở hữu `Trip` (`BR-008`). |
| **Time Conflict (ERR-009)** | Trả HTTP `409 Conflict` với `code = "ERR-009"` | Khi hoạt động mới/sửa bị trùng giờ với hoạt động khác trong cùng `itinerary_day` (`BR-006`). |
| **Atomic Versioning (BR-009)** | Cập nhật `activity` + tính lại `itinerary.total_estimated_cost` + lưu `itinerary_version` trong cùng `@Transactional` | Không để lịch trình thay đổi mà thiếu bản ghi lịch sử. |
| **Accessible Reordering** | Giữ nút `MoveUp`/`MoveDown` (bàn phím/cảm ứng) song song với `dnd-kit` | Tuân thủ `AGENTS.md` §8 (kéo thả không phải cách duy nhất). |

---

## 3. Architecture & Detailed Design

### 3.1. Backend (`com.backend.itinerary`)

1. **`ManualActivityService` (`@Transactional`):**
   - Kiểm tra `trip` thuộc `principal.userId()` (`403 ERR-003`) và `activity`/`day` thuộc đúng `trip` (`404 ERR-002`).
   - **Add / Update Activity:**
     - Validate `startTime < endTime` (`BR-005`), thuộc ngày `day.date` theo múi giờ chuyến đi (`BR-004`, `BR-013`), `estimatedCost >= 0`.
     - Kiểm tra trùng giờ với các hoạt động khác trong cùng `day` (loại trừ chính `activityId` đang sửa) → nếu trùng ném `ScheduleConflictException` (`409 ERR-009`).
     - Nếu có `placeId` hoặc thông tin địa điểm mới, liên kết `PlaceEntity` (tái sử dụng `PlacePersistenceService` / `PlaceVerificationService` nếu cần).
   - **Delete Activity:** xóa hoạt động, tính lại `itinerary.total_estimated_cost`.
   - **Reorder Activities:** nhận danh sách `orderedActivityIds` (hoặc cập nhật `startTime`/`endTime` tương ứng), đảm bảo toàn bộ id thuộc `dayId` và không trùng giờ.
   - Sau mỗi thao tác ghi: tính lại `itinerary.total_estimated_cost` (`BR-007`), tăng `itinerary.current_version`, và gọi `ItineraryVersionService.createSnapshot(...)` (`BR-009`) với `createdBy = userId`.

### 3.2. Frontend (`ItineraryPlanner.tsx` & `itinerary-api.ts`)

- Modal/Form thêm & sửa hoạt động (`title`, `startTime`, `endTime`, `placeName`/`address`, `estimatedCost`, `notes`) có label gắn trường và validation tức thì (`BR-005`).
- Nút Sửa / Xóa (có xác nhận xóa) / Lên / Xuống trên từng thẻ hoạt động (hỗ trợ bàn phím & `dnd-kit`).
- Hiển thị lỗi `409 ERR-009` rõ ràng khi trùng giờ, và cập nhật tổng chi phí + cảnh báo `BR-015` ngay sau khi API trả về.

---

## 4. Non-Goals

- Chỉnh sửa bằng câu lệnh ngôn ngữ tự nhiên (thuộc FR-026..FR-033).
