# FR-026: Modify Itinerary Parser & Validator Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement strict JSON schema parsing (`AiResponseParser`) and business-rule validation (`ItineraryChangeValidator`) for AI-proposed itinerary modifications, rejecting malformed/invalid outputs with `422 ERR-006` before saving `PENDING` `proposed_changes`.

**Architecture:** `AiChatService` passes raw LLM output through `AiResponseParser` (Jackson deserialization + schema checks) and `ItineraryChangeValidator` (BR-004..006, BR-011, BR-013). Valid operations produce a `ProposedChangesDto` stored in `ai_message.proposed_changes` with `change_status = PENDING`; pure Q&A produces `NONE`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Jackson, Bean Validation, JUnit 5 + Mockito.

**Spec:** [2026-12-28-fr-026-modify-itinerary-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-026-modify-itinerary-design.md)

## Global Constraints

- Keep `V1__init_schema.sql` unchanged.
- Never persist invalid AI JSON into `ai_message.proposed_changes` (ERR-006).
- All AI costs must remain flagged as estimated (BR-011); never mutate `itinerary`/`activity` directly (BR-010).

## Review Focus

- **Malformed JSON / missing required fields:** `AiResponseParser` throws `InvalidAiResponseException` (`422 ERR-006`) and `AiChatService` does not save `proposed_changes` (verified in Task 1 & Task 3).
- **Unknown operation type / negative cost / `endTime <= startTime`:** Rejected with `ERR-006` (verified in Task 2).
- **Pure conversational reply (no operations):** Validated cleanly with `changeStatus = NONE` and `proposedChanges = null` (verified in Task 1 & Task 3).

---

### Task 1: `ProposedChangesDto` Schema & `AiResponseParser`

**Files:**
- Create: `backend/src/main/java/com/backend/ai/dto/OperationType.java`
- Create: `backend/src/main/java/com/backend/ai/dto/AiChangeOperation.java`
- Create: `backend/src/main/java/com/backend/ai/dto/ProposedChangesDto.java`
- Create: `backend/src/main/java/com/backend/ai/dto/AiStructuredResponse.java`
- Create: `backend/src/main/java/com/backend/common/exception/InvalidAiResponseException.java`
- Modify: `backend/src/main/java/com/backend/common/exception/GlobalExceptionHandler.java`
- Create: `backend/src/main/java/com/backend/ai/parser/AiResponseParser.java`
- Test: `backend/src/test/java/com/backend/ai/parser/AiResponseParserTest.java`

**Interfaces:**
- Produces:
  - `OperationType`: `ADD_ACTIVITY`, `REMOVE_ACTIVITY`, `ADJUST_BUDGET`
  - `AiResponseParser.parse(String rawContent): AiStructuredResponse` (throws `InvalidAiResponseException`)

- [ ] **Step 1: Write failing `AiResponseParserTest`**

Test: valid JSON with operations, valid JSON wrapped in markdown code fence, valid Q&A with empty operations, malformed JSON (`ERR-006`), missing `schemaVersion` (`ERR-006`), unknown `OperationType` (`ERR-006`).

- [ ] **Step 2: Run test to verify failure**

Run in `backend/`: `.\gradlew.bat test --tests com.backend.ai.parser.AiResponseParserTest`
Expected: FAIL.

- [ ] **Step 3: Implement DTOs, `InvalidAiResponseException` (`422 ERR-006`), and `AiResponseParser`**

Wire `InvalidAiResponseException` in `GlobalExceptionHandler` to return `422 Unprocessable Entity` with `code = "ERR-006"`.

- [ ] **Step 4: Run `AiResponseParserTest` to verify pass**

Run in `backend/`: `.\gradlew.bat test --tests com.backend.ai.parser.AiResponseParserTest`
Expected: PASS.

---

### Task 2: `ItineraryChangeValidator`

**Files:**
- Create: `backend/src/main/java/com/backend/ai/parser/ItineraryChangeValidator.java`
- Test: `backend/src/test/java/com/backend/ai/parser/ItineraryChangeValidatorTest.java`

**Interfaces:**
- Produces:
  - `ItineraryChangeValidator.validate(ProposedChangesDto proposed, TripContextSnapshot tripContext): ProposedChangesDto`

- [ ] **Step 1: Write failing `ItineraryChangeValidatorTest`**

Test: out-of-range `dayNumber` (BR-004), `endTime <= startTime` (BR-005), time overlap with existing activity (BR-006), negative `estimatedCost`, and valid multi-operation payload.

- [ ] **Step 2: Implement `ItineraryChangeValidator` and run tests**

Run in `backend/`: `.\gradlew.bat test --tests com.backend.ai.parser.ItineraryChangeValidatorTest`
Expected: PASS.

---

### Task 3: Integrate Parser & Validator into `AiChatService`

**Files:**
- Modify: `backend/src/main/java/com/backend/ai/service/AiChatService.java`
- Modify: `backend/src/test/java/com/backend/ai/service/AiChatServiceTest.java`

- [ ] **Step 1: Add test cases in `AiChatServiceTest`**

Verify: valid `proposedChanges` saves `AiMessageEntity` with `changeStatus = PENDING`; invalid AI output throws `InvalidAiResponseException` (`ERR-006`) and does not persist invalid assistant message.

- [ ] **Step 2: Wire `AiResponseParser` + `ItineraryChangeValidator` in `AiChatService` and run tests**

Run in `backend/`: `.\gradlew.bat test --tests "com.backend.ai.*"`
Expected: PASS.
