# FR-027: Add Activity by AI Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`com.backend.ai.operation`, `com.backend.place`)  
**References:**
- `AGENTS.md` (§5 BR-004…006, BR-010…012, BR-014, BR-015)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-027, ERR-006)
- `backend/src/main/java/com/backend/place/service/PlaceVerificationService.java`

---

## 1. Intent & Why

Cho phép AI đề xuất thêm hoạt động mới vào một ngày cụ thể trong lịch trình (`FR-027`) khi người dùng ra lệnh (ví dụ: *"Thêm quán cà phê gần hồ vào chiều ngày 2"*), đồng thời xác minh địa điểm (`BR-014`), kiểm tra khung giờ (`BR-004`…`006`), tính chênh lệch chi phí ước tính (`BR-011`, `BR-012`) và chỉ lưu bản nháp `PENDING` (`BR-010`).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Place Verification (BR-014)** | **Reuse `PlaceVerificationService`** | Gọi `PlaceVerificationService` (hoặc tra `place` DB); nếu không tìm thấy/chưa xác minh → gắn `placeVerified = false`, `placeId = null` và hiển thị cảnh báo cho người dùng, không tự bịa tọa độ. |
| **Cost Labeling (BR-011)** | **Always `costIsEstimated = true`** | Chi phí do AI đề xuất chỉ là ước tính; không ghi đè chi phí thực tế (`expense`). |
| **Time Conflict (BR-006)** | **Reject overlap in `PENDING` proposal** | Nếu khung giờ đề xuất trùng với hoạt động đang có trong ngày → trả `422 ERR-006` (hoặc yêu cầu AI chọn khung giờ trống). |

---

## 3. Non-Goals (Out of Scope)

- Ghi trực tiếp vào bảng `activity` trước khi người dùng xác nhận (`FR-033`).
- Kéo thả sắp xếp lại thứ tự hoạt động (`FR-029`).

---

## 4. Architecture & Detailed Design

1. **`AddActivityProposalHandler`**:
   - Đầu vào: `AiChangeOperation(type = ADD_ACTIVITY)` + `TripContextSnapshot`.
   - Kiểm tra `dayNumber` hợp lệ (`1..totalDays`), `title` không rỗng (≤ 200 ký tự theo `activity.title`), `startTime < endTime` trong ngày `dayNumber`.
   - Kiểm tra không trùng giờ với các `activity` hiện có của ngày đó (và các `ADD_ACTIVITY` khác trong cùng batch, trừ các `activityId` đang bị `REMOVE_ACTIVITY` trong cùng batch).
   - Xác minh địa điểm qua `PlaceVerificationService`:
     - Nếu khớp địa điểm xác thực → điền `placeId`, `placeVerified = true`, `latitude`, `longitude`.
     - Nếu không xác minh được → `placeId = null`, `placeVerified = false` (BR-014).
   - Tính `projectedTotalCost = currentTotalEstimatedCost + estimatedCost` và gắn `overBudgetWarning` nếu vượt `trip.budget` (BR-012).
2. **Persistence**:
   - Kết quả được chuẩn hóa lưu vào `ai_message.proposed_changes` với `change_status = PENDING`.
   - Khi người dùng xác nhận (`FR-033`), `AiChangeApplier` tạo `ActivityEntity` mới trong `itinerary_day` tương ứng với `status = "PLANNED"`.
