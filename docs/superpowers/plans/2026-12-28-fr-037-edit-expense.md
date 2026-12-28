# FR-037: Edit Expense Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement `PUT /api/trips/{tripId}/expenses/{expenseId}` with strict trip-ownership + expense-trip scoping, and wire edit mode into `ExpenseFormModal.tsx` and `ExpenseList.tsx`.

**Architecture:** Backend adds `UpdateExpenseRequest`, `ExpenseRepository.findByIdAndTripId`, `ExpenseService.updateExpense`, and `PUT` endpoint on `ExpenseController`. Frontend adds `updateExpense` to `budget-api.ts` and reuses `ExpenseFormModal.tsx` in edit mode.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring Data JPA, JUnit 5 + MockMvc, React 19, TypeScript.

**Spec:** [2026-12-28-fr-037-edit-expense-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-037-edit-expense-design.md)

## Global Constraints

- Reuse `ExpenseFormModal.tsx` instead of duplicating a separate Edit modal.
- Enforce both `trip.user_id == currentUserId` (`403 ERR-003`) and `expense.trip_id == tripId` (`404 ERR-002`).
- Return `400 ERR-001` for `amount <= 0` or invalid fields.

## Review Focus

- **Cross-trip IDOR:** Calling `PUT /api/trips/{tripA}/expenses/{expenseInTripB}` must return `404 ERR-002` even if the user owns both trips (verified in Task 1 & Task 2).
- **Non-owner edit (`AC-013`):** Returns `403 ERR-003` without modifying the row (verified in Task 2).
- **Form pre-fill & dashboard refresh:** Editing an expense updates `totalActualSpent` and budget warning state immediately upon save (verified in Task 3).

---

### Task 1: Backend `UpdateExpenseRequest` & `ExpenseService.updateExpense`

**Files:**
- Modify: `backend/src/main/java/com/backend/budget/repository/ExpenseRepository.java`
- Create: `backend/src/main/java/com/backend/budget/dto/UpdateExpenseRequest.java`
- Modify: `backend/src/main/java/com/backend/budget/service/ExpenseService.java`
- Test: `backend/src/test/java/com/backend/budget/service/ExpenseServiceUpdateTest.java`

- [ ] **Step 1: Write failing `ExpenseServiceUpdateTest`** (happy path update, `findByIdAndTripId` mismatch → `ResourceNotFoundException`, non-owner → `ForbiddenException`).
- [ ] **Step 2: Run test to verify it fails**.
- [ ] **Step 3: Implement `findByIdAndTripId`, `UpdateExpenseRequest`, and `ExpenseService.updateExpense`**.
- [ ] **Step 4: Run test to verify it passes**.

---

### Task 2: Backend `PUT /api/trips/{tripId}/expenses/{expenseId}`

**Files:**
- Modify: `backend/src/main/java/com/backend/budget/controller/ExpenseController.java`
- Test: `backend/src/test/java/com/backend/budget/controller/ExpenseControllerUpdateTest.java`

- [ ] **Step 1: Write failing `ExpenseControllerUpdateTest`** (`401`, `403`, `404`, `400 ERR-001`, `200 OK`).
- [ ] **Step 2: Run test to verify it fails**.
- [ ] **Step 3: Add `PUT` handler to `ExpenseController`**.
- [ ] **Step 4: Run test to verify it passes**.

---

### Task 3: Frontend Edit Mode in `ExpenseFormModal.tsx` & `ExpenseList.tsx`

**Files:**
- Modify: `frontend/src/services/budget-api.ts`
- Modify: `frontend/src/components/budget/ExpenseFormModal.tsx`
- Modify: `frontend/src/components/budget/ExpenseList.tsx`
- Modify: `frontend/src/pages/BudgetDashboardPage.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`

- [ ] **Step 1: Add edit i18n keys (`budget.expenseForm.editTitle`, `budget.expenseList.editAria`)**.
- [ ] **Step 2: Add `updateExpense(tripId, expenseId, payload)` to `budget-api.ts`**.
- [ ] **Step 3: Update `ExpenseFormModal.tsx` (`initialExpense?: ExpenseItem`) and add Edit button to `ExpenseList.tsx`**.
- [ ] **Step 4: Run `npm run typecheck; if ($?) { npm run lint }; if ($?) { npm run build }`**.
