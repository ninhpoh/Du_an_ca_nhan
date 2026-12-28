# FR-028: Remove Activity by AI Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement `RemoveActivityProposalHandler` to validate AI-proposed activity removals against the trip's current itinerary snapshot, enrich removal metadata for before/after preview, and prevent cross-trip or hallucinated `activityId` removals.

**Architecture:** `ItineraryChangeValidator` invokes `RemoveActivityProposalHandler` before `AddActivityProposalHandler` so freed time slots in the same batch are recognized. Validated removals are stored in `ai_message.proposed_changes` (`PENDING`) with snapshot fields (`title`, `dayNumber`, `estimatedCost`).

**Tech Stack:** Java 21, Spring Boot 4.2.0, JUnit 5 + Mockito.

**Spec:** [2026-12-28-fr-028-ai-remove-activity-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-028-ai-remove-activity-design.md)

## Global Constraints

- Never delete from `activity` table during proposal generation (BR-010).
- Reject `null`, non-existent, duplicate, or cross-trip `activityId` with `InvalidAiResponseException` (`422 ERR-006`).

## Review Focus

- **Cross-trip / hallucinated `activityId`:** Rejected with `ERR-006` when `activityId` is not present in `TripContextSnapshot` (verified in Task 1).
- **Duplicate `REMOVE_ACTIVITY` for same `activityId`:** Rejected cleanly so cost diff is never double-counted (verified in Task 1).
- **Cost snapshot enrichment:** `estimatedCost` from existing `ActivityEntity` is preserved on the operation for `FR-032` preview and negative cost delta calculation (verified in Task 1).

---

### Task 1: `RemoveActivityProposalHandler` & Unit Tests

**Files:**
- Create: `backend/src/main/java/com/backend/ai/operation/RemoveActivityProposalHandler.java`
- Modify: `backend/src/main/java/com/backend/ai/parser/ItineraryChangeValidator.java`
- Test: `backend/src/test/java/com/backend/ai/operation/RemoveActivityProposalHandlerTest.java`

**Interfaces:**
- Produces:
  - `RemoveActivityProposalHandler.prepare(AiChangeOperation op, TripContextSnapshot ctx, Set<Long> seenIds): AiChangeOperation`

- [ ] **Step 1: Write failing `RemoveActivityProposalHandlerTest`**

Test cases:
1. `shouldEnrichRemovalWithExistingActivityMetadataAndCost`
2. `shouldRejectWhenActivityIdIsNullOrNotInTrip`
3. `shouldRejectDuplicateRemovalInSameBatch`

- [ ] **Step 2: Run test to verify failure**

Run in `backend/`: `.\gradlew.bat test --tests com.backend.ai.operation.RemoveActivityProposalHandlerTest`
Expected: FAIL.

- [ ] **Step 3: Implement `RemoveActivityProposalHandler` and wire into `ItineraryChangeValidator`**

Process `REMOVE_ACTIVITY` operations first and pass `removedIds` to `AddActivityProposalHandler`.

- [ ] **Step 4: Run tests to verify pass**

Run in `backend/`: `.\gradlew.bat test --tests "com.backend.ai.*"`
Expected: PASS.
