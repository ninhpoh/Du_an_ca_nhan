# FR-026: Modify Itinerary Parser & Validator Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`com.backend.ai.parser`, `com.backend.ai.dto`)  
**References:**
- `AGENTS.md` (§5 BR-004…006, BR-010…012, BR-015; §18 Quy ước tích hợp AI)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-026, ERR-006)

---

## 1. Intent & Why

Chuẩn hóa hợp đồng JSON giữa LLM và Backend khi người dùng yêu cầu chỉnh sửa lịch trình bằng câu lệnh tự nhiên (`FR-026`). Mọi đầu ra của AI phải đi qua bước **parse → validate schema → validate nghiệp vụ** trước khi lưu vào `ai_message.proposed_changes` ở trạng thái `PENDING` (ERR-006, BR-010).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Schema Versioning** | **`schemaVersion: "1.0"` inside `ProposedChangesDto`** | Bắt buộc có `schemaVersion` để tương thích ngược khi nâng cấp prompt. |
| **Operation Union** | **Typed `AiChangeOperation` (`ADD_ACTIVITY`, `REMOVE_ACTIVITY`, `ADJUST_BUDGET`)** | Dùng `@JsonTypeInfo` / `OperationType` enum; từ chối operation lạ (`ERR-006`). |
| **Strict Failure Mode (ERR-006)** | **Reject & Log, Never Persist Invalid Changes** | Nếu AI trả thiếu trường/sai kiểu/vi phạm cấu trúc → ném `InvalidAiResponseException` (`422 ERR-006`), không lưu `proposed_changes`. |

---

## 3. Non-Goals (Out of Scope)

- Thực thi ghi vào bảng `activity`/`itinerary`/`trip` (thuộc `FR-033`).
- Giao diện hiển thị diff trước/sau (`FR-032`).

---

## 4. Architecture & Detailed Design

### 4.1. Structured JSON Schema (`ProposedChangesDto`)

```json
{
  "schemaVersion": "1.0",
  "assistantReply": "Tôi đề xuất thêm hoạt động...",
  "changeSummary": "Thêm tham quan Bảo tàng ngày 2",
  "operations": [
    {
      "type": "ADD_ACTIVITY | REMOVE_ACTIVITY | ADJUST_BUDGET",
      "dayNumber": 2,
      "activityId": null,
      "title": "...",
      "placeName": "...",
      "startTime": "2026-06-02T09:00:00+07:00",
      "endTime": "2026-06-02T11:00:00+07:00",
      "estimatedCost": 150000,
      "newBudget": null,
      "notes": "..."
    }
  ]
}
```

### 4.2. Parser & Validator Pipeline

1. **`AiResponseParser`**:
   - Trích xuất JSON (xử lý trường hợp model bọc trong markdown fence ` ```json ... ``` ` nếu có, hoặc raw JSON).
   - Deserialize bằng Jackson `ObjectMapper` sang `AiStructuredResponse`.
   - Kiểm tra `schemaVersion == "1.0"`, `assistantReply` không rỗng. Nếu `operations` rỗng → coi là hội thoại thuần túy (`changeStatus = NONE`, `proposedChanges = null`).
   - Lỗi parse hoặc thiếu trường bắt buộc → ghi log (chỉ log `traceId` + mã lỗi, không log secret) và ném `InvalidAiResponseException` (`422 ERR-006`).
2. **`ItineraryChangeValidator`**:
   - Kiểm tra từng `AiChangeOperation` theo quy tắc nghiệp vụ:
     - `dayNumber` nằm trong `[1, tripDays]` (BR-004).
     - `startTime < endTime` và thuộc ngày `dayNumber` theo múi giờ chuyến đi (BR-005, BR-013).
     - Không trùng giờ với hoạt động hiện có trừ khi operation thay thế/xóa chính hoạt động đó (BR-006).
     - `estimatedCost >= 0` (nếu có); gắn cờ `costIsEstimated = true` (BR-011).
   - Tích hợp vào `AiChatService` ngay sau khi nhận phản hồi từ `AiLlmClient`.
