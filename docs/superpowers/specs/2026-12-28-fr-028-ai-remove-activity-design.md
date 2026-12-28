# FR-028: Remove Activity by AI Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`com.backend.ai.operation`)  
**References:**
- `AGENTS.md` (§5 BR-008, BR-010, BR-011)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-028, ERR-002, ERR-006)

---

## 1. Intent & Why

Cho phép AI đề xuất xóa một hoặc nhiều hoạt động khỏi lịch trình khi người dùng yêu cầu (ví dụ: *"Bỏ hoạt động tham quan buổi chiều ngày 1"*), bảo đảm chỉ nhắm đúng `activityId` thuộc chuyến đi hiện tại, tính toán phần chi phí ước tính giảm đi, và chỉ đánh dấu xóa ở trạng thái `PENDING` (`BR-010`) để người dùng xem trước (`FR-032`) và xác nhận (`FR-033`).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Target Resolution** | **Strict `activityId` owned by Trip's `Itinerary`** | LLM nhận danh sách `(activityId, dayNumber, title, startTime, endTime, estimatedCost)` trong `tripContext`; chỉ chấp nhận `activityId` thuộc đúng `itinerary` của `tripId`. |
| **Missing / Cross-Trip ID** | **Reject (`422 ERR-006` or `404 ERR-002`)** | Ngăn AI hallucinate ID hoặc xóa nhầm hoạt động của chuyến đi khác. |
| **Cost Recalculation** | **Subtract `activity.estimatedCost` in preview** | Gắn `removedTitle`, `removedDayNumber`, `removedEstimatedCost` vào `AiChangeOperation` để `FR-032` hiển thị gạch ngang và mức giảm chi phí. |

---

## 3. Non-Goals (Out of Scope)

- Xóa bản ghi `activity` trong DB trước khi người dùng xác nhận (`FR-033`).
- Xóa thủ công bằng nút bấm trên UI (thuộc CRUD lịch trình).

---

## 4. Architecture & Detailed Design

1. **`RemoveActivityProposalHandler`**:
   - Đầu vào: `AiChangeOperation(type = REMOVE_ACTIVITY, activityId)` + `TripContextSnapshot`.
   - Kiểm tra `activityId != null` và tồn tại trong `TripContextSnapshot.activitiesById()`. Nếu không thuộc chuyến đi → ném `InvalidAiResponseException` (`422 ERR-006`).
   - Kiểm tra trùng lặp `activityId` trong cùng batch đề xuất.
   - Bổ sung metadata snapshot vào operation (`title`, `dayNumber`, `startTime`, `endTime`, `estimatedCost`) để UI preview (`FR-032`) hiển thị chính xác ngay cả khi lịch trình thay đổi trước lúc xác nhận.
2. **Persistence**:
   - Chỉ lưu trong `ai_message.proposed_changes` (`change_status = PENDING`).
   - Khi xác nhận (`FR-033`), `AiChangeApplier` xóa `ActivityEntity` tương ứng và tính lại `itinerary.totalEstimatedCost`.
