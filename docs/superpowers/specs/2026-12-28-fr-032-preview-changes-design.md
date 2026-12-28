# FR-032: Preview Changes (UI-009) Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`com.backend.ai.service`, `com.backend.ai.controller`) & Frontend (`frontend/src/features/ai-assistant/AiChangePreviewCard.tsx`)  
**References:**
- `AGENTS.md` (§5 BR-010…012, §8 UI/UX & Design System, §20 i18n)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-032, UI-009)

---

## 1. Intent & Why

Hiển thị bản xem trước rõ ràng (trước/sau) cho mọi thay đổi lịch trình hoặc ngân sách do AI đề xuất (`FR-032`) trước khi người dùng quyết định xác nhận hoặc hủy (`FR-033`). Người dùng phải nhìn thấy ngay: hoạt động nào được thêm mới, hoạt động nào bị xóa, chênh lệch chi phí ước tính, và cảnh báo vượt ngân sách (nếu có).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Preview Delivery** | **Embedded `ChangePreviewDto` in `AiMessageResponse` + `GET .../preview` endpoint** | Trả sẵn `preview` trong phản hồi `POST /ai-chat` và `GET /ai-chat` để render ngay, đồng thời có `GET /api/trips/{tripId}/ai-chat/messages/{messageId}/preview` để tải lại khi cần. |
| **Visual Diff Semantics (UI-009)** | **Badge `"Mới"` + Strikethrough + Icon/Text** | Không dùng màu sắc làm dấu hiệu duy nhất (`AGENTS.md` §8): thêm badge `"Mới"` cho mục thêm; gạch ngang (`line-through`) + nhãn `"Xóa"` cho mục xóa; hiển thị chênh lệch tiền bằng `formatCurrencyVND()`. |
| **Status Awareness** | **Render state for `PENDING`, `CONFIRMED`, `CANCELLED`** | Khi `PENDING`: hiện nút `"Xác nhận áp dụng"` & `"Hủy"`. Khi `CONFIRMED`/`CANCELLED`: ẩn nút hành động và hiện badge trạng thái tương ứng. |

---

## 3. Non-Goals (Out of Scope)

- Thực thi áp dụng hoặc hủy thay đổi (thuộc `FR-033`).
- So sánh diff giữa 2 `ItineraryVersion` lịch sử cũ (thuộc phần version history).

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`ChangePreviewDto` & `AiPreviewService`)

- **`ChangePreviewDto`**:
  - `changeSummary` (String)
  - `beforeTotalCost` (BigDecimal), `afterTotalCost` (BigDecimal), `costDiff` (BigDecimal)
  - `beforeBudget` (BigDecimal), `afterBudget` (BigDecimal)
  - `overBudgetWarning` (boolean)
  - `addedItems` (`List<PreviewActivityItem>`: `dayNumber`, `title`, `startTime`, `endTime`, `estimatedCost`, `placeVerified`, `costIsEstimated = true`)
  - `removedItems` (`List<PreviewActivityItem>`: `activityId`, `dayNumber`, `title`, `startTime`, `endTime`, `estimatedCost`)
- **`AiPreviewService`**:
  - Chuyển đổi `ProposedChangesDto` + `TripContextSnapshot` thành `ChangePreviewDto`.
  - Endpoint `GET /api/trips/{tripId}/ai-chat/messages/{messageId}/preview` kiểm tra quyền sở hữu `Trip` (`BR-008`) và trả `ChangePreviewDto`.

### 4.2. Frontend (`AiChangePreviewCard.tsx`)

- Nhận `messageId`, `changeStatus`, `preview: ChangePreviewDto`, `onConfirm`, `onCancel`.
- Hiển thị:
  - Card so sánh trước/sau dùng token `bg-card`, `border-border`, bo góc `rounded-2xl`.
  - Mục thêm mới: `<Badge>` `"Mới"` (i18n key), tên hoạt động, ngày/giờ, chi phí ước tính (`formatCurrencyVND`), cảnh báo nhỏ nếu `placeVerified === false`.
  - Mục bị xóa: class `line-through text-muted-foreground` + `<Badge>` `"Xóa"`, chi phí giảm.
  - Tổng chi phí trước → sau + `costDiff` (ví dụ `+150.000 ₫` hoặc `-200.000 ₫`), kèm nhãn `"Ước tính bởi AI"`.
  - Banner cảnh báo khi `overBudgetWarning === true` (icon + text, không chỉ màu).
  - Nút `"Xác nhận áp dụng"` & `"Hủy"` (chỉ hiện khi `changeStatus === "PENDING"`).
