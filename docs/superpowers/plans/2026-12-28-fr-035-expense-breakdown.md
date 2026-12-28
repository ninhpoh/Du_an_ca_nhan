# FR-035: Expense Breakdown Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement category-based expense breakdown (`ACCOMMODATION`, `FOOD`, `TRANSPORT`, `ACTIVITIES`, `SHOPPING`, `OTHER`) via `GET /api/trips/{tripId}/budget/breakdown` and render an accessible Recharts breakdown + table in `UI-010`.

**Architecture:** Backend defines `ExpenseCategory` enum and `BudgetService.getCategoryBreakdown` returning all 6 categories with `BigDecimal` totals and `sharePercent`. Frontend renders `ExpenseBreakdownSection.tsx` with Recharts + accessible `<table>` and `useI18n()` category translations.

**Tech Stack:** Java 21, Spring Boot 4.2.0, JUnit 5 + MockMvc, React 19, TypeScript, Recharts, Tailwind CSS 4.

**Spec:** [2026-12-28-fr-035-expense-breakdown-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-035-expense-breakdown-design.md)

## Global Constraints

- Do not add DB migrations; `expense.category` is `VARCHAR(50)` in `V1__init_schema.sql`.
- Return all 6 `ExpenseCategory` items in deterministic order even when amounts are `0.00`.
- Recharts tooltips and labels must use `formatCurrencyVND` and `useI18n()`; never use color alone to distinguish categories.

## Review Focus

- **Division by zero when total spent is 0:** `sharePercent` must safely return `0.00` without `ArithmeticException` (verified in Task 1).
- **Unknown/legacy category strings in DB:** Map unknown strings defensively to `ExpenseCategory.OTHER` instead of throwing `IllegalArgumentException` (verified in Task 1).
- **Accessibility:** Chart includes legend + companion `<table>` with `th` headers for screen readers (verified in Task 3).

---

### Task 1: Backend `ExpenseCategory` & Breakdown Aggregation

**Files:**
- Create: `backend/src/main/java/com/backend/budget/model/ExpenseCategory.java`
- Create: `backend/src/main/java/com/backend/budget/dto/CategoryBreakdownItemDto.java`
- Modify: `backend/src/main/java/com/backend/budget/service/BudgetService.java`
- Test: `backend/src/test/java/com/backend/budget/service/BudgetBreakdownServiceTest.java`

**Interfaces:**
- Produces:
  - `ExpenseCategory` enum (`ACCOMMODATION`, `FOOD`, `TRANSPORT`, `ACTIVITIES`, `SHOPPING`, `OTHER`)
  - `BudgetService.getCategoryBreakdown(Long tripId, Long currentUserId): List<CategoryBreakdownItemDto>`

- [ ] **Step 1: Write failing `BudgetBreakdownServiceTest`**
  - Test `shouldReturnAllSixCategoriesWithZeroTotalSafely`.
  - Test `shouldAggregateActualExpensesAndCalculateSharePercent`.
  - Test `shouldMapUnknownCategoryToOther`.
- [ ] **Step 2: Run test to verify it fails**
  - Run `.\gradlew.bat test --tests com.backend.budget.service.BudgetBreakdownServiceTest`. Expected: FAIL.
- [ ] **Step 3: Implement `ExpenseCategory`, `CategoryBreakdownItemDto`, and `getCategoryBreakdown`**
- [ ] **Step 4: Run test to verify it passes**
  - Run `.\gradlew.bat test --tests com.backend.budget.service.BudgetBreakdownServiceTest`. Expected: PASS.

---

### Task 2: Backend Endpoint `GET /api/trips/{tripId}/budget/breakdown`

**Files:**
- Modify: `backend/src/main/java/com/backend/budget/controller/BudgetController.java`
- Test: `backend/src/test/java/com/backend/budget/controller/BudgetBreakdownControllerTest.java`

**Interfaces:**
- Produces: `GET /api/trips/{tripId}/budget/breakdown` → `200 OK` `List<CategoryBreakdownItemDto>`.

- [ ] **Step 1: Write failing `BudgetBreakdownControllerTest`** (401, 403, 200 cases).
- [ ] **Step 2: Run test to verify it fails**.
- [ ] **Step 3: Add endpoint to `BudgetController`**.
- [ ] **Step 4: Run test to verify it passes**.

---

### Task 3: Frontend `ExpenseBreakdownSection.tsx`

**Files:**
- Modify: `frontend/src/types/budget.ts`
- Modify: `frontend/src/services/budget-api.ts`
- Create: `frontend/src/components/budget/ExpenseBreakdownSection.tsx`
- Modify: `frontend/src/pages/BudgetDashboardPage.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`

**Interfaces:**
- Produces: `getCategoryBreakdown(tripId: number): Promise<CategoryBreakdownItem[]>` and `ExpenseBreakdownSection` component.

- [ ] **Step 1: Add category i18n keys (`budget.categories.*`) to `vi.ts` and `en.ts`**
- [ ] **Step 2: Add `CategoryBreakdownItem` type and `getCategoryBreakdown` to `budget-api.ts`**
- [ ] **Step 3: Implement `ExpenseBreakdownSection.tsx`**
  - Recharts `BarChart` / `PieChart` using CSS token colors + `formatCurrencyVND` tooltip + accessible summary `<table>` + empty state.
- [ ] **Step 4: Wire into `BudgetDashboardPage.tsx` and run `typecheck`, `lint`, `build`**.
