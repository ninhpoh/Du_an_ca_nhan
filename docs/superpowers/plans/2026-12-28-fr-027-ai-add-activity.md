# FR-027: Add Activity by AI Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement the `ADD_ACTIVITY` proposal handler (`AddActivityProposalHandler`) that validates day/time bounds, checks time conflicts, verifies places via `PlaceVerificationService` (BR-014), computes estimated cost impact (BR-011/012), and outputs enriched `PENDING` `proposed_changes` without mutating `activity`.

**Architecture:** `ItineraryChangeValidator` delegates `OperationType.ADD_ACTIVITY` to `AddActivityProposalHandler`, which uses `PlaceVerificationService` (mocked in unit tests) and the trip's existing `ItineraryDay`/`Activity` snapshot to enrich and validate each proposed activity.

**Tech Stack:** Java 21, Spring Boot 4.2.0, JUnit 5 + Mockito.

**Spec:** [2026-12-28-fr-027-ai-add-activity-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-027-ai-add-activity-design.md)

## Global Constraints

- Never insert into `activity` during proposal generation (BR-010).
- Never invent coordinates for unverified places; set `placeVerified = false` and `placeId = null` (BR-014).
- All tests must mock `PlaceVerificationService` / geocoding client (no live network calls).

## Review Focus

- **Place verification (BR-014):** Verified place populates `placeId` and `placeVerified = true`; unverified place sets `placeVerified = false` without failing silently or fabricating coordinates (verified in Task 1).
- **Time overlap (BR-006):** Overlapping `ADD_ACTIVITY` rejects with `InvalidAiResponseException` (`ERR-006`), unless the conflicting activity is removed in the same proposal batch (verified in Task 1).
- **Estimated cost & budget warning (BR-011, BR-012):** `costIsEstimated = true` is always set and `overBudgetWarning` triggers when `projectedTotalCost > trip.budget` (verified in Task 1).

---

### Task 1: `AddActivityProposalHandler` & Unit Tests

**Files:**
- Create: `backend/src/main/java/com/backend/ai/operation/AddActivityProposalHandler.java`
- Modify: `backend/src/main/java/com/backend/ai/dto/AiChangeOperation.java` (add `placeId`, `placeVerified`, `costIsEstimated`)
- Modify: `backend/src/main/java/com/backend/ai/parser/ItineraryChangeValidator.java`
- Test: `backend/src/test/java/com/backend/ai/operation/AddActivityProposalHandlerTest.java`

**Interfaces:**
- Produces:
  - `AddActivityProposalHandler.prepare(AiChangeOperation op, TripContextSnapshot ctx, Set<Long> removedIds): AiChangeOperation`

- [ ] **Step 1: Write failing `AddActivityProposalHandlerTest`**

Test cases:
1. `shouldEnrichVerifiedPlaceAndMarkCostAsEstimated`
2. `shouldFlagUnverifiedPlaceWithoutFabricatingCoordinates`
3. `shouldRejectWhenTimeOverlapsExistingActivity`
4. `shouldAllowSlotFreedByRemoveOperationInSameBatch`
5. `shouldRejectWhenTitleExceeds200CharsOrDayOutOfRange`

- [ ] **Step 2: Run test to verify failure**

Run in `backend/`: `.\gradlew.bat test --tests com.backend.ai.operation.AddActivityProposalHandlerTest`
Expected: FAIL.

- [ ] **Step 3: Implement `AddActivityProposalHandler` and wire into `ItineraryChangeValidator`**

Enforce BR-004, BR-005, BR-006, BR-011, BR-014.

- [ ] **Step 4: Run tests to verify pass**

Run in `backend/`: `.\gradlew.bat test --tests "com.backend.ai.*"`
Expected: PASS.
