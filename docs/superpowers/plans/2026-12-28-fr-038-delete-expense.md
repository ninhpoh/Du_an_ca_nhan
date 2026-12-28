# FR-038: Delete Expense Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement `DELETE /api/trips/{tripId}/expenses/{expenseId}` (`204 No Content`) with ownership/trip scoping and an accessible delete confirmation dialog in `UI-010`.

**Architecture:** Backend adds `ExpenseService.deleteExpense` and `DELETE` endpoint on `ExpenseController`. Frontend adds `deleteExpense` to `budget-api.ts` and `DeleteExpenseDialog.tsx` wired to `ExpenseList.tsx`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, JUnit 5 + MockMvc, React 19, TypeScript, Tailwind CSS 4.

**Spec:** [2026-12-28-fr-038-delete-expense-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-038-delete-expense-design.md)

## Global Constraints

- Verify both `trip.user_id == currentUserId` (`403 ERR-003`) and `expense.trip_id == tripId` (`404 ERR-002`).
- Return `204 No Content` with empty body on success.
- Never delete immediately on click without user confirmation in the UI.

## Review Focus

- **Cross-trip or cross-user delete (`AC-013`):** Deleting another trip's or another user's expense returns `404 ERR-002` or `403 ERR-003` and leaves DB unchanged (verified in Task 1 & Task 2).
- **Double-click / in-flight delete:** Confirm button disables during pending request and handles `404` gracefully (verified in Task 3).
- **Keyboard accessibility:** `Escape` or Cancel closes dialog and returns focus cleanly (verified in Task 3).

---

### Task 1: Backend `ExpenseService.deleteExpense`

**Files:**
- Modify: `backend/src/main/java/com/backend/budget/service/ExpenseService.java`
- Test: `backend/src/test/java/com/backend/budget/service/ExpenseServiceDeleteTest.java`

- [ ] **Step 1: Write failing `ExpenseServiceDeleteTest`** (owner deletes → removed; wrong tripId → `ResourceNotFoundException`; non-owner → `ForbiddenException`).
- [ ] **Step 2: Run test to verify it fails**.
- [ ] **Step 3: Implement `ExpenseService.deleteExpense`**.
- [ ] **Step 4: Run test to verify it passes**.

---

### Task 2: Backend `DELETE /api/trips/{tripId}/expenses/{expenseId}`

**Files:**
- Modify: `backend/src/main/java/com/backend/budget/controller/ExpenseController.java`
- Test: `backend/src/test/java/com/backend/budget/controller/ExpenseControllerDeleteTest.java`

- [ ] **Step 1: Write failing `ExpenseControllerDeleteTest`** (`401`, `403`, `404`, `204 No Content`).
- [ ] **Step 2: Run test to verify it fails**.
- [ ] **Step 3: Add `DELETE` handler to `ExpenseController`**.
- [ ] **Step 4: Run test to verify it passes**.

---

### Task 3: Frontend `DeleteExpenseDialog.tsx` & `ExpenseList.tsx`

**Files:**
- Modify: `frontend/src/services/budget-api.ts`
- Create: `frontend/src/components/budget/DeleteExpenseDialog.tsx`
- Modify: `frontend/src/components/budget/ExpenseList.tsx`
- Modify: `frontend/src/pages/BudgetDashboardPage.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`

- [ ] **Step 1: Add delete confirmation i18n keys (`budget.deleteDialog.*`)**.
- [ ] **Step 2: Add `deleteExpense(tripId, expenseId)` to `budget-api.ts`**.
- [ ] **Step 3: Create `DeleteExpenseDialog.tsx` and wire Delete button in `ExpenseList.tsx`**.
- [ ] **Step 4: Run `npm run typecheck; if ($?) { npm run lint }; if ($?) { npm run build }`**.
