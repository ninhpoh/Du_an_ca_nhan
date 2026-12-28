# FR-018: Generate Itinerary (AI) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement AI itinerary generation (`POST /api/trips/{tripId}/itinerary/generate`) via an abstract `AiItineraryClient` (Google Gemini implementation), strict JSON schema & business-rule validation, preview/confirm flow (BR-010), and Frontend trigger/preview UI.

**Architecture:** `ItineraryGenerationService` builds sanitized `AiTripContext` from `Trip`, invokes `AiItineraryClient` (`GeminiItineraryClient` with timeout/retry for `ERR-005`), validates `AiItineraryPayload` against strict schema (`ERR-006`) and `BR-004..006`/`BR-013`/`BR-015`, verifies places via `PlaceVerificationService` (`BR-014`), and returns a preview or persists `Itinerary`/`ItineraryDay`/`Activity` + `ItineraryVersion` (`BR-009`) inside `@Transactional`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring `RestClient`, Jackson, Bean Validation, MySQL/JPA, JUnit 5 + Mockito + MockMvc, React 19, TypeScript, `api-client.ts`, `useI18n()`.

**Spec:** [2026-12-28-fr-018-generate-itinerary-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-018-generate-itinerary-design.md)

## Global Constraints

- Keep root package `com.backend` unchanged; reuse `JwtPrincipal`, `GlobalExceptionHandler`, `ApiErrorResponse`, and `PlaceVerificationService`.
- `OPEN-008`: All LLM calls go through `AiItineraryClient` interface; automated tests MUST use mock/fixture `AiItineraryClient` (never call live Gemini API in tests).
- Never commit `GEMINI_API_KEY` or log secrets/PII; configure via `app.ai.gemini.*` and `.env.example`.
- Enforce `BR-004..006`, `BR-008`, `BR-009`, `BR-010`, `BR-011`, `BR-013`, `BR-014`, `BR-015`, `ERR-005`, `ERR-006`.

## Review Focus

- **Prompt injection & PII:** `additionalNotes` is isolated in user-context section and never overrides system instructions; user email/password are excluded from `AiTripContext` (Task 1 & Task 2).
- **Malformed AI JSON (`ERR-006`):** Missing required fields, invalid time range, or day count mismatch rejects payload without touching DB (Task 2).
- **AI timeout / 5xx (`ERR-005`):** Retries up to `maxRetries` with backoff, then maps to `503/504 ERR-005` in `GlobalExceptionHandler` (Task 1 & Task 3).
- **Ownership (`BR-008`):** Non-owner receives `403 ERR-003` (Task 3).

---

### Task 1: `AiItineraryClient` Abstraction, `GeminiItineraryClient` & `ERR-005`/`ERR-006` Exceptions

**Files:**
- Create: `backend/src/main/java/com/backend/ai/client/AiItineraryClient.java`
- Create: `backend/src/main/java/com/backend/ai/client/GeminiItineraryClient.java`
- Create: `backend/src/main/java/com/backend/ai/config/GeminiProperties.java`
- Create: `backend/src/main/java/com/backend/ai/dto/AiTripContext.java`
- Create: `backend/src/main/java/com/backend/ai/dto/AiItineraryPayload.java`
- Create: `backend/src/main/java/com/backend/common/exception/AiServiceException.java`
- Create: `backend/src/main/java/com/backend/common/exception/AiSchemaValidationException.java`
- Modify: `backend/src/main/java/com/backend/common/exception/GlobalExceptionHandler.java`
- Modify: `backend/src/main/resources/application-dev.yaml`, `application-test.yaml`, `application-prod.yaml`, `backend/.env.example`
- Test: `backend/src/test/java/com/backend/ai/client/GeminiItineraryClientTest.java`

**Interfaces:**
- `AiItineraryClient`: `AiItineraryPayload generateItinerary(AiTripContext context)`
- `AiServiceException(HttpStatus status, String errorCode, String message)` -> mapped to `ERR-005`
- `AiSchemaValidationException(String message, List<ApiErrorResponse.FieldIssue> details)` -> mapped to `ERR-006`

- [ ] **Step 1: Write failing `GeminiItineraryClientTest`**
  Test: (1) valid Gemini JSON fixture parses to `AiItineraryPayload`; (2) HTTP 503 retries `maxRetries` times then throws `AiServiceException` (`ERR-005`); (3) malformed JSON throws `AiSchemaValidationException` (`ERR-006`); (4) blank API key throws `AiServiceException` (`503 ERR-005`).
- [ ] **Step 2: Run test to verify failure**
  Run: `.\gradlew.bat test --tests com.backend.ai.client.GeminiItineraryClientTest` -> FAIL (classes missing).
- [ ] **Step 3: Implement `GeminiProperties`, DTOs, exceptions, `GlobalExceptionHandler` mappings, and `GeminiItineraryClient`**
  Use `RestClient` with configured connect/read timeout, backoff retry, and strict `ObjectMapper` parsing.
- [ ] **Step 4: Run test to verify pass**
  Run: `.\gradlew.bat test --tests com.backend.ai.client.GeminiItineraryClientTest` -> PASS.

---

### Task 2: `AiPayloadValidator` & `ItineraryGenerationService`

**Files:**
- Create: `backend/src/main/java/com/backend/itinerary/service/AiPayloadValidator.java`
- Create: `backend/src/main/java/com/backend/itinerary/service/ItineraryGenerationService.java`
- Create: `backend/src/main/java/com/backend/itinerary/dto/GenerateItineraryRequest.java`
- Create: `backend/src/main/java/com/backend/itinerary/dto/ItineraryPreviewDto.java`
- Test: `backend/src/test/java/com/backend/itinerary/service/ItineraryGenerationServiceTest.java`

**Interfaces:**
- `ItineraryPreviewDto generatePreview(Long tripId, Long userId, GenerateItineraryRequest request)`
- `ItineraryResponseDto confirmGeneratedItinerary(Long tripId, Long userId, ConfirmItineraryRequest request)`

- [ ] **Step 1: Write failing `ItineraryGenerationServiceTest`**
  Test with mock `AiItineraryClient` and `PlaceVerificationService`:
  (1) valid payload produces preview with `totalEstimatedCost` (`BR-011`) and verified flags (`BR-014`);
  (2) overlapping activity times (`BR-006`) or `endTime <= startTime` (`BR-005`) throws `AiSchemaValidationException` (`ERR-006`);
  (3) `totalEstimatedCost > trip.budget` sets `budgetExceeded = true` (`BR-015`);
  (4) non-owner `userId` throws `ForbiddenException` (`ERR-003`);
  (5) `confirmGeneratedItinerary` saves `itinerary`, `itinerary_day`, `activity`, and `itinerary_version` (`BR-009`).
- [ ] **Step 2: Run test to verify failure**
  Run: `.\gradlew.bat test --tests com.backend.itinerary.service.ItineraryGenerationServiceTest` -> FAIL.
- [ ] **Step 3: Implement `AiPayloadValidator` and `ItineraryGenerationService`**
  Validate schema, trip date range & timezone (`BR-013`), time conflicts (`BR-004..006`), place verification (`BR-014`), and transactional persistence + version snapshot (`BR-009`).
- [ ] **Step 4: Run test to verify pass**
  Run: `.\gradlew.bat test --tests com.backend.itinerary.service.ItineraryGenerationServiceTest` -> PASS.

---

### Task 3: `ItineraryController` Endpoints & Security Integration

**Files:**
- Create: `backend/src/main/java/com/backend/itinerary/controller/ItineraryController.java`
- Test: `backend/src/test/java/com/backend/itinerary/controller/ItineraryControllerTest.java`

**Interfaces:**
- `POST /api/trips/{tripId}/itinerary/generate` -> `200 OK` (`ItineraryPreviewDto`)
- `POST /api/trips/{tripId}/itinerary/confirm` -> `200 OK` (`ItineraryResponseDto`)

- [ ] **Step 1: Write failing `ItineraryControllerTest` (`@WebMvcTest`)**
  Test: `401 ERR-004` without JWT, `403 ERR-003` for non-owner, `503 ERR-005` on AI outage, `422/502 ERR-006` on invalid AI schema, `200 OK` on valid preview & confirm.
- [ ] **Step 2: Run test to verify failure** -> FAIL.
- [ ] **Step 3: Implement `ItineraryController`** extracting `userId` from `@AuthenticationPrincipal JwtPrincipal`.
- [ ] **Step 4: Run test to verify pass** -> PASS.

---

### Task 4: Frontend Trigger, Loading/Error States & Preview Modal

**Files:**
- Create: `frontend/src/services/itinerary-api.ts`
- Modify: `frontend/src/features/itinerary/ItineraryPlanner.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`, `frontend/src/i18n/locales/en.ts`

- [ ] **Step 1: Add `generateItinerary` and `confirmGeneratedItinerary` in `itinerary-api.ts`** using `apiClient.post` with `timeoutMs: 60_000`.
- [ ] **Step 2: Wire "Tạo lịch trình bằng AI" button, loading skeleton, error banner (`ERR-005`/`ERR-006`), and Preview/Confirm dialog in `ItineraryPlanner.tsx`** using `useI18n()`, `formatDate`, `formatCurrencyVND`.
- [ ] **Step 3: Verify TypeScript & Vite build**
  Run: `npm run build` (in `frontend/`) -> PASS.
