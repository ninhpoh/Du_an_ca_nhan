# FR-018: Generate Itinerary (AI) Design

**Date:** 2026-12-28
**Status:** Draft (Pending User Approval)
**Scope:** Backend (`com.backend.ai`, `com.backend.itinerary`) & Frontend (`ItineraryPlanner.tsx`, `api-client.ts`)
**References:**
- `AGENTS.md` (§5, §6, §18 Quy ước tích hợp AI)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-018, BR-004..006, BR-008..015, ERR-005, ERR-006)
- `backend/src/main/resources/db/migration/V1__init_schema.sql`

---

## 1. Intent & Why

Cho phép người dùng tạo lịch trình tự động bằng AI cho một `Trip` đã tạo (`POST /api/trips/{tripId}/itinerary/generate`). Theo quyết định **OPEN-003** và **OPEN-008**, AI trả về bản đề xuất có cấu trúc JSON qua interface trừu tượng (triển khai mặc định bằng Google Gemini API), được validate schema, kiểm tra nghiệp vụ và xác minh địa điểm trước khi hiển thị bản xem trước (Preview) cho người dùng xác nhận (BR-010) hoặc lưu nháp.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **LLM Abstraction (OPEN-008)** | `AiItineraryClient` interface + `GeminiItineraryClient` | Dễ thay đổi model (`gemini-2.5-flash`, v.v.); test tự động dùng mock/fixture LLM. |
| **Preview & Confirm (OPEN-003, BR-010)** | Trả `ItineraryGeneratePreviewDto` hoặc lưu `DRAFT` + xác nhận | Không ghi đè lịch trình `ACTIVE` hiện có nếu người dùng chưa xác nhận. |
| **Schema Validation (ERR-006)** | Jackson strict deserialization + Bean Validation | Thiếu trường, sai kiểu hoặc sai cấu trúc JSON → ném `AiSchemaValidationException` (`502/422 ERR-006`), không lưu DB. |
| **Timeout & Retry (ERR-005)** | `RestClient` timeout + tối đa 2 lần retry có backoff | Timeout hoặc AI không khả dụng → `503/504 ERR-005`. |

---

## 3. Architecture & Detailed Design

### 3.1. Backend (`com.backend.ai` & `com.backend.itinerary`)

1. **Endpoint:** `POST /api/trips/{tripId}/itinerary/generate`
   - Auth: `JwtPrincipal` bắt buộc; kiểm tra quyền sở hữu `trip.user_id == principal.userId()` (BR-008, `403 ERR-003` nếu không phải chủ sở hữu, `404 ERR-002` nếu không thấy trip).
   - Request body (`GenerateItineraryRequest`): tùy chọn `regenerate` (`boolean`), `hardBudget` (`boolean`, mặc định `true` theo BR-015), `additionalNotes` (`String`, giới hạn độ dài + sanitize chống prompt injection).
2. **LLM Interface & Gemini Client (`com.backend.ai`):**
   - `AiItineraryClient`: `AiItineraryPayload generateItinerary(AiTripContext context)`
   - `GeminiProperties` (`@ConfigurationProperties(prefix = "app.ai.gemini")`): `apiKey` (`${GEMINI_API_KEY}`), `model`, `baseUrl`, `timeoutMs`, `maxRetries`. Không commit key thật; không log key hay prompt chứa PII.
   - `PromptTemplateLoader`: tách *system instruction* (yêu cầu JSON schema cố định, múi giờ chuyến đi BR-013, ràng buộc ngân sách BR-015), *ngữ cảnh chuyến đi* (destination, start_date, end_date, budget, currency, number_of_people, travel_style, interests), và *yêu cầu người dùng* (xem như untrusted input).
3. **Validation & Business Rules Pipeline:**
   - Parse JSON → `AiItineraryPayload` (gồm `days[]`, mỗi ngày có `dayNumber`, `date`, `summary`, `activities[]`).
   - Validate schema (`ERR-006`): `days` không rỗng, khớp số ngày `start_date..end_date`, mỗi activity có `title`, `startTime`, `endTime`, `estimatedCost >= 0`.
   - Validate BR-004..006: `startTime < endTime`, nằm trong ngày chuyến đi theo múi giờ chuyến đi (BR-013), không trùng giờ trong cùng ngày.
   - Validate BR-014: gọi `PlaceVerificationService` (từ FR-020) cho địa điểm được đề xuất; gắn cờ `is_verified` (không chặn toàn bộ lịch trình nếu Stadia lỗi — fallback `ERR-007`).
   - Validate BR-011 & BR-015: tính `totalEstimatedCost` từ tổng `estimatedCost` của activities; đánh dấu `isEstimated = true`. Nếu `hardBudget == true` và `totalEstimatedCost > trip.budget`, trả cảnh báo `budgetExceeded = true` trong preview hoặc yêu cầu retry/thu hẹp phạm vi theo cấu hình.
4. **Persistence & Versioning (BR-009):**
   - Khi người dùng xác nhận áp dụng preview (hoặc tạo mới lần đầu qua endpoint xác nhận), lưu `itinerary`, `itinerary_day`, `activity` và tạo bản ghi `itinerary_version` (`version_number = 1` hoặc `current_version + 1`, `change_summary = "AI generated itinerary"`, `created_by = userId`) trong một `@Transactional`.

### 3.2. Frontend (`ItineraryPlanner.tsx` & `api-client.ts`)

- Gọi `POST /api/trips/{tripId}/itinerary/generate` qua `api-client.ts` với timeout mở rộng (`timeoutMs: 60000`).
- Hiển thị trạng thái loading (skeleton + thông báo đang tạo lịch trình), error (`ERR-005`, `ERR-006`, nút thử lại), và modal/banner **Preview & Xác nhận** (BR-010) hiển thị tổng chi phí ước tính (BR-011), cảnh báo vượt ngân sách (BR-015) nếu có, dùng `useI18n()`, `formatDate`, `formatCurrencyVND`.

---

## 4. Non-Goals

- Chỉnh sửa lịch trình bằng chat hội thoại nhiều lượt (thuộc FR-025..FR-033).
- Đặt vé/khách sạn hoặc thanh toán.
