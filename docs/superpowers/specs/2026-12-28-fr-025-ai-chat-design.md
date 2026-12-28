# FR-025: AI Chat (UI-009) Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`com.backend.ai`) & Frontend (`frontend/src/features/ai-assistant/`, `frontend/src/services/ai-chat-api.ts`)  
**References:**
- `AGENTS.md` (§5 BR-008, §6 Bảo mật & AI, §18 Quy ước tích hợp AI)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-025, UI-009, ERR-005, ERR-006)
- `backend/src/main/resources/db/migration/V1__init_schema.sql` (`ai_conversation`, `ai_message`)

---

## 1. Intent & Why

Cung cấp kênh trò chuyện hai chiều giữa người dùng và Trợ lý AI trong ngữ cảnh một chuyến đi cụ thể (`UI-009`), lưu trữ lịch sử hội thoại theo `ai_conversation` / `ai_message` và gọi nhà cung cấp LLM (OPEN-008: Google Gemini API) qua lớp trừu tượng để đảm bảo test tự động dùng mock/fixture.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Conversation Model (OPEN-003)** | **1 Conversation per (Trip, User)** | Tự động tạo `ai_conversation` khi gửi tin nhắn đầu tiên cho `tripId`; `GET` trả về rỗng nếu chưa có. |
| **LLM Provider (OPEN-008)** | **Google Gemini API via `AiLlmClient` interface** | Tách interface `AiLlmClient` và `GeminiAiLlmClient` dùng `RestClient`; test tự động mock `AiLlmClient`. |
| **Direct DB Mutation (BR-010)** | **Forbidden** | `FR-025` chỉ lưu `ai_conversation` và `ai_message`; không bao giờ ghi trực tiếp vào `itinerary`/`activity`/`trip`. |
| **Prompt Security** | **System/Context/User separation** | Tách `systemInstruction`, `tripContext` (server-side), và `userMessage` (untrusted) để chống prompt injection. |

---

## 3. Non-Goals (Out of Scope)

- Parse và validate thao tác chỉnh sửa lịch trình chi tiết (`FR-026`, `FR-027`, `FR-028`, `FR-030`).
- Giao diện preview trước/sau và xác nhận/hủy thay đổi (`FR-032`, `FR-033`).
- Streaming SSE (MVP dùng request/response JSON với trạng thái loading và timeout).

---

## 4. Architecture & Detailed Design

### 4.1. Database Mapping (`V1__init_schema.sql`)

Không thêm migration mới. Ánh xạ JPA vào:
- `ai_conversation(id, trip_id, user_id, created_at, updated_at)` → `AiConversationEntity`
- `ai_message(id, conversation_id, role, content, proposed_changes, change_status, created_at)` → `AiMessageEntity`
  - `role`: `AiMessageRole` (`USER`, `ASSISTANT`, `SYSTEM`)
  - `change_status`: `ChangeStatus` (`NONE`, `PENDING`, `CONFIRMED`, `CANCELLED`)

### 4.2. Backend Components (`com.backend.ai`)

1. **`AiGeminiProperties`** (`@ConfigurationProperties(prefix = "app.ai.gemini")`):
   - `apiKey` (`${GEMINI_API_KEY:}`), `baseUrl`, `model`, `timeoutMs` (mặc định `25000`), `maxRetries` (`1`).
   - Không log `apiKey`; không lộ ra Frontend.
2. **`AiLlmClient`** (interface):
   - `AiLlmResult generate(AiLlmRequest request)` với `systemInstruction`, `tripContextJson`, `history`, `userPrompt`.
   - **`GeminiAiLlmClient`**: gọi Gemini `generateContent` endpoint qua `RestClient`, áp dụng timeout + retry 1 lần khi lỗi tạm thời; ném `AiServiceUnavailableException` (`503 ERR-005`) khi timeout/lỗi mạng/key thiếu.
3. **`AiChatService`**:
   - Kiểm tra quyền sở hữu `Trip` theo `JwtPrincipal.userId()` (BR-008 → `403 ERR-003` hoặc `404 ERR-002`).
   - `getHistory(Long tripId, Long userId, Pageable pageable)`: trả danh sách `AiMessageResponse` theo thứ tự thời gian.
   - `sendMessage(Long tripId, Long userId, AiChatSendRequest request)`:
     1. Validate `message` không rỗng, độ dài ≤ `2000` ký tự (`ERR-001`).
     2. Tìm hoặc tạo `AiConversationEntity`.
     3. Lưu `AiMessageEntity(role = USER, content = request.message(), changeStatus = NONE)`.
     4. Gọi `AiLlmClient` với ngữ cảnh chuyến đi (không gửi PII người dùng).
     5. Chuyển `proposedChanges` qua parser/validator (`FR-026`) nếu có; lưu `AiMessageEntity(role = ASSISTANT, ...)` và trả về `AiMessageResponse`.
4. **`AiChatController`** (`/api/trips/{tripId}/ai-chat`):
   - `GET /api/trips/{tripId}/ai-chat` → `200 OK` (`AiChatHistoryResponse`)
   - `POST /api/trips/{tripId}/ai-chat` → `201 Created` (`AiMessageResponse`)

### 4.3. Frontend (`UI-009`)

- `frontend/src/services/ai-chat-api.ts`: dùng `apiClient` từ `src/services/api-client.ts` (`getAiChatHistory(tripId)`, `sendAiChatMessage(tripId, message)`).
- `frontend/src/features/ai-assistant/AiAssistantPanel.tsx`:
  - Lịch sử tin nhắn (phân biệt `USER` và `ASSISTANT` bằng alignment + icon + label, không chỉ màu sắc).
  - Ô nhập câu lệnh + nút gửi (disabled khi đang gửi, hỗ trợ Enter gửi, `aria-label` qua `useI18n()`).
  - Gợi ý prompt nhanh (ví dụ: thêm hoạt động, giảm ngân sách, tối ưu lịch trình).
  - Đầy đủ trạng thái loading, empty, error (`ERR-005` hiển thị thông báo thân thiện + nút thử lại).
