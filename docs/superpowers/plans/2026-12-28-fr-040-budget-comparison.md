# FR-040: Budget Comparison Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement `GET /api/trips/{tripId}/budget/comparison` (per-day estimated vs actual variance) and build the props-driven Recharts `BudgetChart.tsx` + variance table in `UI-010`.

**Architecture:** Backend adds `DailyComparisonItemDto`, `BudgetComparisonDto`, `BudgetService.getBudgetComparison`, and `BudgetController` endpoint. Frontend creates `src/components/budget/BudgetChart.tsx` (refactored from `src/demo/BudgetChart.tsx` with props, `useI18n()`, and `formatCurrencyVND`) and integrates it into `BudgetDashboardPage.tsx`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, JUnit 5 + MockMvc, React 19, TypeScript, Recharts, Tailwind CSS 4.

**Spec:** [2026-12-28-fr-040-budget-comparison-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-040-budget-comparison-design.md)

## Global Constraints

- Keep `src/demo/BudgetChart.tsx` working for `/demo` or update `/demo` cleanly if shared.
- Never mix estimated and actual numbers in a single series; label both clearly via `useI18n()`.
- Format all currency values with `formatCurrencyVND` and dates with `formatDate`.

## Review Focus

- **Expenses dated outside itinerary days:** `totalActual` still reconciles with `SUM(expense.amount)` so `BudgetSummaryDto` and `BudgetComparisonDto` never disagree (verified in Task 1).
- **Empty itinerary / zero expenses:** Chart renders a helpful empty state instead of an empty Recharts box (verified in Task 3).
- **Non-color-only variance indicator:** Over-estimate vs under-estimate rows include `+`/`-` prefix and icon alongside color (verified in Task 3).

---

### Task 1: Backend `BudgetComparisonDto` & `BudgetService.getBudgetComparison`

**Files:**
- Create: `backend/src/main/java/com/backend/budget/dto/DailyComparisonItemDto.java`
- Create: `backend/src/main/java/com/backend/budget/dto/BudgetComparisonDto.java`
- Modify: `backend/src/main/java/com/backend/budget/service/BudgetService.java`
- Test: `backend/src/test/java/com/backend/budget/service/BudgetComparisonServiceTest.java`

- [ ] **Step 1: Write failing `BudgetComparisonServiceTest`** (daily matching by `date`, variance calculation `actual - estimated`, off-schedule expense reconciliation).
- [ ] **Step 2: Run test to verify it fails**.
- [ ] **Step 3: Implement DTOs and `getBudgetComparison`**.
- [ ] **Step 4: Run test to verify it passes**.

---

### Task 2: Backend `GET /api/trips/{tripId}/budget/comparison`

**Files:**
- Modify: `backend/src/main/java/com/backend/budget/controller/BudgetController.java`
- Test: `backend/src/test/java/com/backend/budget/controller/BudgetComparisonControllerTest.java`

- [ ] **Step 1: Write failing `BudgetComparisonControllerTest`** (`401`, `403`, `200 OK`).
- [ ] **Step 2: Run test to verify it fails**.
- [ ] **Step 3: Add `GET /comparison` endpoint to `BudgetController`**.
- [ ] **Step 4: Run test to verify it passes**.

---

### Task 3: Frontend `BudgetChart.tsx` & Comparison Table

**Files:**
- Modify: `frontend/src/types/budget.ts`
- Modify: `frontend/src/services/budget-api.ts`
- Create: `frontend/src/components/budget/BudgetChart.tsx`
- Modify: `frontend/src/pages/BudgetDashboardPage.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`

- [ ] **Step 1: Add comparison i18n keys (`budget.comparison.*`)**.
- [ ] **Step 2: Add `BudgetComparison` type and `getBudgetComparison` to `budget-api.ts`**.
- [ ] **Step 3: Create `src/components/budget/BudgetChart.tsx` (Recharts grouped `BarChart`) and variance table in `BudgetDashboardPage.tsx`**.
- [ ] **Step 4: Run `npm run typecheck; if ($?) { npm run lint }; if ($?) { npm run build }`**.
