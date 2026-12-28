# FR-030: Change Budget by AI Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement `AdjustBudgetProposalHandler` to validate AI-proposed budget changes (`BigDecimal > 0`, BR-002), evaluate projected itinerary cost against the new budget (BR-012 soft warning vs BR-015 hard budget enforcement), and attach budget diff metadata to `PENDING` `proposed_changes`.

**Architecture:** `ItineraryChangeValidator` computes `projectedTotalCost` across `REMOVE_ACTIVITY` and `ADD_ACTIVITY` operations in the proposal, then invokes `AdjustBudgetProposalHandler` to validate `newBudget` and set `overBudgetWarning` or reject hard-budget violations.

**Tech Stack:** Java 21, Spring Boot 4.2.0, `BigDecimal`, JUnit 5 + Mockito.

**Spec:** [2026-12-28-fr-030-ai-change-budget-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-030-ai-change-budget-design.md)

## Global Constraints

- Always use `BigDecimal` (never `float`/`double`) for `newBudget` and `estimatedCost`.
- Never mutate `trip.budget` during proposal generation (BR-010).
- Enforce BR-015 strictly when `trip.hardBudget` is true.

## Review Focus

- **Non-positive budget (BR-002):** `newBudget <= 0` or `null` throws `InvalidAiResponseException` (`422 ERR-006`) (verified in Task 1).
- **Hard budget violation (BR-015):** When `hardBudget == true` and `projectedTotalCost > newBudget`, proposal is rejected with `ERR-006`; when paired with `REMOVE_ACTIVITY` bringing cost `<= newBudget`, it succeeds (verified in Task 1).
- **Soft budget warning (BR-012):** When `hardBudget == false` and `projectedTotalCost > newBudget`, `overBudgetWarning = true` is set on `ProposedChangesDto` (verified in Task 1).

---

### Task 1: `AdjustBudgetProposalHandler` & Unit Tests

**Files:**
- Create: `backend/src/main/java/com/backend/ai/operation/AdjustBudgetProposalHandler.java`
- Modify: `backend/src/main/java/com/backend/ai/dto/ProposedChangesDto.java` (add `previousBudget`, `newBudget`, `overBudgetWarning`)
- Modify: `backend/src/main/java/com/backend/ai/parser/ItineraryChangeValidator.java`
- Test: `backend/src/test/java/com/backend/ai/operation/AdjustBudgetProposalHandlerTest.java`

**Interfaces:**
- Produces:
  - `AdjustBudgetProposalHandler.validateAndCompute(BigDecimal newBudget, TripContextSnapshot ctx, BigDecimal projectedTotalCost): BudgetImpact`

- [ ] **Step 1: Write failing `AdjustBudgetProposalHandlerTest`**

Test cases:
1. `shouldRejectZeroOrNegativeBudget`
2. `shouldSetOverBudgetWarningForSoftBudgetWhenProjectedCostExceedsNewBudget`
3. `shouldRejectForHardBudgetWhenProjectedCostExceedsNewBudget`
4. `shouldPassForHardBudgetWhenBundledRemovalsBringCostWithinBudget`

- [ ] **Step 2: Run test to verify failure**

Run in `backend/`: `.\gradlew.bat test --tests com.backend.ai.operation.AdjustBudgetProposalHandlerTest`
Expected: FAIL.

- [ ] **Step 3: Implement `AdjustBudgetProposalHandler` and wire into `ItineraryChangeValidator`**

Compute `projectedTotalCost` from `ctx.currentTotalEstimatedCost()` + additions - removals, then evaluate `AdjustBudgetProposalHandler`.

- [ ] **Step 4: Run tests to verify pass**

Run in `backend/`: `.\gradlew.bat test --tests "com.backend.ai.*"`
Expected: PASS.
