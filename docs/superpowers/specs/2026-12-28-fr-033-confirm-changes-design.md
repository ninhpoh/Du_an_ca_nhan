# FR-033: Confirm / Cancel Changes (UI-009) Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`com.backend.ai.service`, `com.backend.ai.controller`) & Frontend (`frontend/src/features/ai-assistant/`, `frontend/src/services/ai-chat-api.ts`)  
**References:**
- `AGENTS.md` (§5 BR-008, BR-009, BR-010; §15 `@Transactional`; §16 `409 Conflict`)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-033, UI-009, ERR-002, ERR-003)
- `backend/src/main/resources/db/migration/V1__init_schema.sql` (`itinerary`, `itinerary_day`, `activity`, `itinerary_version`, `ai_message`)

---

## 1. Intent & Why

Hoàn tất vòng lặp an toàn của `BR-010` và `BR-009`: khi người dùng bấm **"Xác nhận áp dụng"** (`FR-033`), hệ thống mới thực sự ghi thay đổi vào `activity` / `trip` / `itinerary`, tăng `itinerary.current_version` và lưu bản chụp vào `itinerary_version` (liên kết `ai_message_id`) trong **một `@Transactional` duy nhất**. Khi người dùng bấm **"Hủy"**, `ai_message.change_status` chuyển thành `CANCELLED` và không có bất kỳ thay đổi nào xuống dữ liệu chuyến đi.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Single Transaction (AGENTS.md §15)** | **`@Transactional` around apply + version + status** | Nếu lưu `ItineraryVersion` hoặc cập nhật `Activity` lỗi → rollback toàn bộ, `ai_message` vẫn ở `PENDING`. |
| **Idempotency / Double-Submit Guard** | **Require `changeStatus == PENDING` → else `409 Conflict`** | Chống double-click hoặc xác nhận lại đề xuất đã `CONFIRMED`/`CANCELLED` (`ERR-009` / `409`). |
| **Version Snapshot (`BR-009`)** | **Store full `ItinerarySnapshot` JSON + `ai_message_id`** | Lưu `itinerary_version(itinerary_id, version_number, snapshot, change_summary, created_by, ai_message_id, created_at)` và tăng `itinerary.current_version`. |
| **Re-validate at Confirm Time** | **Re-check time/budget/ownership before commit** | Phòng trường hợp người dùng sửa tay lịch trình trong lúc đề xuất AI đang chờ xác nhận. |

---

## 3. Non-Goals (Out of Scope)

- Khôi phục (rollback) về một `itinerary_version` cũ từ giao diện lịch sử (tính năng riêng).
- Tự động áp dụng thay đổi không cần người dùng bấm nút (`BR-010` cấm).

---

## 4. Architecture & Detailed Design

### 4.1. Backend Endpoints & Service

1. **`POST /api/trips/{tripId}/ai-chat/messages/{messageId}/confirm`**:
   - Kiểm tra quyền sở hữu `Trip` (`BR-008` → `403 ERR-003`).
   - Nạp `AiMessageEntity`, kiểm tra thuộc `ai_conversation` của `tripId` (`404 ERR-002`).
   - Kiểm tra `changeStatus == ChangeStatus.PENDING` (nếu `CONFIRMED` hoặc `CANCELLED` → `409 Conflict`).
   - Trong `@Transactional` (`AiChangeApplicationService.confirm(tripId, messageId, userId)`):
     1. Re-validate `ProposedChangesDto` với trạng thái DB hiện tại.
     2. Áp dụng lần lượt:
        - `REMOVE_ACTIVITY`: xóa `ActivityEntity` thuộc `itinerary`.
        - `ADD_ACTIVITY`: tạo `ActivityEntity` mới trong `ItineraryDayEntity` tương ứng (`status = "PLANNED"`).
        - `ADJUST_BUDGET`: cập nhật `trip.budget = newBudget`.
     3. Tính lại `itinerary.totalEstimatedCost` từ tổng `estimatedCost` của tất cả `Activity` còn lại.
     4. Tăng `itinerary.currentVersion` (+1) và tạo `ItineraryVersionEntity` với `snapshot` JSON, `changeSummary`, `createdBy = userId`, `aiMessageId = messageId`.
     5. Cập nhật `ai_message.change_status = ChangeStatus.CONFIRMED`.
   - Trả về `AiMessageResponse` (`200 OK`) kèm `newItineraryVersion`.
2. **`POST /api/trips/{tripId}/ai-chat/messages/{messageId}/cancel`**:
   - Kiểm tra quyền sở hữu `Trip`, thuộc `tripId`, `changeStatus == PENDING` (else `409`).
   - Cập nhật `ai_message.change_status = ChangeStatus.CANCELLED`. Không chạm `itinerary`, `activity`, `trip`, `itinerary_version`.

### 4.2. Frontend (`UI-009`)

- `ai-chat-api.ts`: thêm `confirmAiChanges(tripId, messageId)` và `cancelAiChanges(tripId, messageId)`.
- `AiAssistantPanel.tsx` / `AiChangePreviewCard.tsx`:
  - Khóa cả hai nút khi đang gửi request (`isSubmitting`), hiển thị trạng thái loading.
  - Khi confirm thành công: cập nhật `changeStatus` của tin nhắn thành `CONFIRMED`, hiển thị thông báo thành công, và gọi `onItineraryUpdated()` để refresh `ItineraryPlanner` / biểu đồ ngân sách.
  - Khi cancel thành công: cập nhật `changeStatus` thành `CANCELLED`.
