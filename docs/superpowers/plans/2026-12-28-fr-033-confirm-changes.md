# FR-033: Confirm / Cancel Changes (UI-009) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement atomic confirmation (`POST .../confirm`) and cancellation (`POST .../cancel`) of `PENDING` AI proposals in a single `@Transactional` boundary with `ItineraryVersion` snapshot creation (BR-009/010), and wire the Frontend `"Xác nhận áp dụng"` and `"Hủy"` buttons.

**Architecture:** `AiChangeApplicationService` validates ownership and `PENDING` status (`409 Conflict` on replay), re-validates against current DB state, applies `REMOVE_ACTIVITY`/`ADD_ACTIVITY`/`ADJUST_BUDGET`, recalculates `itinerary.totalEstimatedCost`, increments `itinerary.currentVersion`, inserts `ItineraryVersionEntity` (`ai_message_id`), and marks `ai_message.change_status = CONFIRMED` atomically.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring Data JPA (`@Transactional`), JUnit 5 + Mockito + MockMvc, React 19, TypeScript.

**Spec:** [2026-12-28-fr-033-confirm-changes-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-033-confirm-changes-design.md)

## Global Constraints

- Confirm MUST execute inside a single `@Transactional` boundary; any failure rolls back all `activity`, `trip`, `itinerary`, `itinerary_version`, and `ai_message` changes.
- `ItineraryVersionEntity` MUST record `ai_message_id` and incremented `version_number`.
- Cancel MUST NOT touch `itinerary`, `activity`, `trip`, or `itinerary_version`.

## Review Focus

- **Atomic rollback on failure:** If `ItineraryVersionRepository.save` fails, `activity` and `ai_message.change_status` remain unchanged (verified in Task 1).
- **Double-confirm / post-cancel idempotency (`409 Conflict`):** Confirming or cancelling a `CONFIRMED` or `CANCELLED` message returns `409 Conflict` (verified in Task 1 & Task 2).
- **Ownership & cross-trip isolation (BR-008):** Non-owner receives `403 ERR-003`; message from another trip receives `404 ERR-002` (verified in Task 1 & Task 2).
- **Frontend double-submit protection & itinerary refresh:** Buttons disable during request and `onItineraryUpdated()` fires only on `confirm` success (verified in Task 3).

---

### Task 1: `ItineraryVersionEntity` & `AiChangeApplicationService`

**Files:**
- Create: `backend/src/main/java/com/backend/itinerary/model/ItineraryVersionEntity.java`
- Create: `backend/src/main/java/com/backend/itinerary/repository/ItineraryVersionRepository.java`
- Create: `backend/src/main/java/com/backend/common/exception/ConflictException.java`
- Modify: `backend/src/main/java/com/backend/common/exception/GlobalExceptionHandler.java` (`409 Conflict`)
- Create: `backend/src/main/java/com/backend/ai/service/AiChangeApplicationService.java`
- Test: `backend/src/test/java/com/backend/ai/service/AiChangeApplicationServiceTest.java`

**Interfaces:**
- Produces:
  - `AiChangeApplicationService.confirm(Long tripId, Long messageId, Long userId): AiMessageResponse`
  - `AiChangeApplicationService.cancel(Long tripId, Long messageId, Long userId): AiMessageResponse`

- [ ] **Step 1: Write failing `AiChangeApplicationServiceTest`**

Test cases:
1. `shouldApplyAddRemoveBudgetAndCreateItineraryVersionAtomically`
2. `shouldRejectConfirmWhenMessageAlreadyConfirmedOrCancelled` (`ConflictException` -> `409`)
3. `shouldCancelWithoutMutatingItineraryOrVersion`
4. `shouldThrowForbiddenWhenNonOwnerConfirmsOrCancels`

- [ ] **Step 2: Run test to verify failure**

Run in `backend/`: `.\gradlew.bat test --tests com.backend.ai.service.AiChangeApplicationServiceTest`
Expected: FAIL.

- [ ] **Step 3: Implement `ItineraryVersionEntity`, `ConflictException`, and `AiChangeApplicationService`**

Ensure `@Transactional` on `confirm` and `cancel`, and `itinerary.currentVersion` + `totalEstimatedCost` recalculation.

- [ ] **Step 4: Run tests to verify pass**

Run in `backend/`: `.\gradlew.bat test --tests com.backend.ai.service.AiChangeApplicationServiceTest`
Expected: PASS.

---

### Task 2: Confirm/Cancel Endpoints in `AiChatController`

**Files:**
- Modify: `backend/src/main/java/com/backend/ai/controller/AiChatController.java`
- Modify: `backend/src/test/java/com/backend/ai/controller/AiChatControllerTest.java`

**Interfaces:**
- Produces:
  - `POST /api/trips/{tripId}/ai-chat/messages/{messageId}/confirm` -> `200 OK` (`AiMessageResponse`)
  - `POST /api/trips/{tripId}/ai-chat/messages/{messageId}/cancel` -> `200 OK` (`AiMessageResponse`)

- [ ] **Step 1: Add MockMvc tests for `confirm` and `cancel` (`200`, `401`, `403`, `404`, `409`)**

- [ ] **Step 2: Wire endpoints in `AiChatController` and run full `com.backend.ai.*` suite**

Run in `backend/`: `.\gradlew.bat test --tests "com.backend.ai.*"`
Expected: PASS.

---

### Task 3: Frontend Confirm/Cancel Wiring in `ai-chat-api.ts` & `AiAssistantPanel`

**Files:**
- Modify: `frontend/src/services/ai-chat-api.ts`
- Modify: `frontend/src/features/ai-assistant/AiAssistantPanel.tsx`
- Modify: `frontend/src/features/ai-assistant/AiChangePreviewCard.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`

**Interfaces:**
- Produces:
  - `confirmAiChanges(tripId: number, messageId: number): Promise<AiMessageResponse>`
  - `cancelAiChanges(tripId: number, messageId: number): Promise<AiMessageResponse>`

- [ ] **Step 1: Add `confirmAiChanges` and `cancelAiChanges` to `ai-chat-api.ts` and i18n feedback keys**

- [ ] **Step 2: Wire handlers in `AiAssistantPanel.tsx` and `AiChangePreviewCard.tsx`**

Disable buttons while `submittingMessageId === messageId`, update local message status on response, and invoke `onItineraryUpdated()` after `confirmAiChanges` succeeds.

- [ ] **Step 3: Run Frontend checks**

Run in `frontend/`: `npm run typecheck; if ($?) { npm run lint }; if ($?) { npm run build }`
Expected: Exit code 0.
