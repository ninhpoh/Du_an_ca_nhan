# FR-036: Add Expense Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement `Expense` JPA entity/repository, `POST /api/trips/{tripId}/expenses` & `GET /api/trips/{tripId}/expenses`, and the `UI-010` Add Expense modal form with validation and list/summary refresh.

**Architecture:** Backend adds `Expense`, `ExpenseRepository`, `ExpenseService`, and `ExpenseController` under `com.backend.budget`, validating `amount > 0`, `category`, `currency == trip.currency`, and trip ownership (`BR-008`). Frontend adds `createExpense`/`listExpenses` to `budget-api.ts` and `ExpenseFormModal.tsx` + `ExpenseList.tsx` to `BudgetDashboardPage.tsx`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring Data JPA, Jakarta Bean Validation, JUnit 5 + MockMvc, React 19, TypeScript, Tailwind CSS 4.

**Spec:** [2026-12-28-fr-036-add-expense-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-036-add-expense-design.md)

## Global Constraints

- Map `Expense` strictly to existing `expense` table in `V1__init_schema.sql`; do not return JPA Entities from controllers.
- Validate all inputs on Backend (`@Valid` + service checks); return `ApiErrorResponse` (`ERR-001` for `amount <= 0` or invalid category/currency).
- Frontend form inputs must have explicit `<label>`, `aria-invalid`, and field-level error messages via `useI18n()`.

## Review Focus

- **Negative or zero amount (`amount <= 0`):** Rejected with `400 ERR-001` and field detail on `amount` (verified in Task 1 & Task 2).
- **Currency mismatch:** Submitting `"USD"` for a `"VND"` trip returns `400 ERR-001` (verified in Task 1).
- **Cross-user `POST` (`AC-013`):** Non-owner receives `403 ERR-003` and no row is persisted (verified in Task 2).
- **Keyboard & loading state:** Modal traps/manages focus, disables submit during request, and refreshes budget summary on `201` (verified in Task 3).

---

### Task 1: Backend `Expense` Entity, Repository & `ExpenseService.createExpense`

**Files:**
- Create: `backend/src/main/java/com/backend/budget/model/Expense.java`
- Create: `backend/src/main/java/com/backend/budget/repository/ExpenseRepository.java`
- Create: `backend/src/main/java/com/backend/budget/dto/CreateExpenseRequest.java`
- Create: `backend/src/main/java/com/backend/budget/dto/ExpenseResponse.java`
- Create: `backend/src/main/java/com/backend/budget/service/ExpenseService.java`
- Test: `backend/src/test/java/com/backend/budget/service/ExpenseServiceTest.java`

- [ ] **Step 1: Write failing `ExpenseServiceTest`** (valid creation, `amount <= 0` rejection, currency mismatch, non-owner `ForbiddenException`).
- [ ] **Step 2: Run `ExpenseServiceTest` to verify it fails**.
- [ ] **Step 3: Implement `Expense`, `ExpenseRepository`, DTOs, and `ExpenseService` (`createExpense`, `listExpenses`)**.
- [ ] **Step 4: Run `ExpenseServiceTest` to verify it passes**.

---

### Task 2: Backend `ExpenseController` (`GET` & `POST /api/trips/{tripId}/expenses`)

**Files:**
- Create: `backend/src/main/java/com/backend/budget/controller/ExpenseController.java`
- Test: `backend/src/test/java/com/backend/budget/controller/ExpenseControllerTest.java`

- [ ] **Step 1: Write failing `ExpenseControllerTest`** (`401`, `403`, `400 ERR-001`, `201 Created`, paginated `200 OK`).
- [ ] **Step 2: Run `ExpenseControllerTest` to verify it fails**.
- [ ] **Step 3: Implement `ExpenseController`**.
- [ ] **Step 4: Run `ExpenseControllerTest` to verify it passes**.

---

### Task 3: Frontend `ExpenseFormModal.tsx` & `ExpenseList.tsx`

**Files:**
- Modify: `frontend/src/types/budget.ts`
- Modify: `frontend/src/services/budget-api.ts`
- Create: `frontend/src/components/budget/ExpenseFormModal.tsx`
- Create: `frontend/src/components/budget/ExpenseList.tsx`
- Modify: `frontend/src/pages/BudgetDashboardPage.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`

- [ ] **Step 1: Add i18n keys (`budget.expenseForm.*`, `budget.expenseList.*`) to `vi.ts` and `en.ts`**.
- [ ] **Step 2: Add `ExpenseItem`, `CreateExpensePayload`, `listExpenses`, `createExpense` to `budget-api.ts`**.
- [ ] **Step 3: Build `ExpenseFormModal.tsx` and `ExpenseList.tsx`** (using `formatCurrencyVND`, `formatDate`, empty state, loading state).
- [ ] **Step 4: Integrate into `BudgetDashboardPage.tsx` and run `typecheck`, `lint`, `build`**.
