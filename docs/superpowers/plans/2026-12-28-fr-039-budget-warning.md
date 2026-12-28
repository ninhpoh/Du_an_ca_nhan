# FR-039: Budget Warning Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement backend `BudgetWarningEvaluator` (`SAFE < 80%`, `APPROACHING 80%–100%`, `EXCEEDED > 100%`, `ERR-008`) inside `BudgetSummaryDto` and render accessible non-color-only `BudgetWarningBanner.tsx` (icon + text + `%` + overage) in `UI-010`.

**Architecture:** Backend adds `BudgetWarningLevel`, `BudgetWarningStatusDto`, and pure `BudgetWarningEvaluator` unit-tested across boundary values (`79.99%`, `80.00%`, `100.00%`, `100.01%`). Frontend adds `BudgetWarningBanner.tsx` using `formatCurrencyVND` and `useI18n()`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, JUnit 5, React 19, TypeScript, Lucide React, Tailwind CSS 4.

**Spec:** [2026-12-28-fr-039-budget-warning-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-039-budget-warning-design.md)

## Global Constraints

- Never use color alone to convey warning severity; always include icon + text + percentage + formatted currency overage.
- Keep `estimated` warning and `actual` warning distinct (`BR-011`).
- Handle `trip.budget <= 0` defensively without division-by-zero exceptions.

## Review Focus

- **Boundary precision (`79.99%`, `80.00%`, `100.00%`, `100.01%`):** `80%` triggers `APPROACHING`, `100%` stays `APPROACHING`, `> 100%` triggers `EXCEEDED` + `ERR-008` (verified in Task 1).
- **Separate estimated vs actual warnings:** An itinerary over budget while actual expenses are `0` must warn on `estimated` without falsely claiming actual spending exceeded budget (verified in Task 1 & Task 3).
- **Screen reader semantics:** `EXCEEDED` uses `role="alert"`, `APPROACHING` uses `role="status"` (verified in Task 3).

---

### Task 1: Backend `BudgetWarningEvaluator` & `BudgetSummaryDto` Integration

**Files:**
- Create: `backend/src/main/java/com/backend/budget/model/BudgetWarningLevel.java`
- Create: `backend/src/main/java/com/backend/budget/dto/BudgetWarningStatusDto.java`
- Create: `backend/src/main/java/com/backend/budget/service/BudgetWarningEvaluator.java`
- Modify: `backend/src/main/java/com/backend/budget/dto/BudgetSummaryDto.java`
- Modify: `backend/src/main/java/com/backend/budget/service/BudgetService.java`
- Test: `backend/src/test/java/com/backend/budget/service/BudgetWarningEvaluatorTest.java`

- [ ] **Step 1: Write failing `BudgetWarningEvaluatorTest`** (boundary tests: 79.99% SAFE, 80.00% APPROACHING, 100.00% APPROACHING, 100.01% EXCEEDED with overage & `ERR-008`, zero budget guard).
- [ ] **Step 2: Run test to verify it fails**.
- [ ] **Step 3: Implement `BudgetWarningLevel`, `BudgetWarningStatusDto`, `BudgetWarningEvaluator`, and wire into `BudgetSummaryDto`**.
- [ ] **Step 4: Run `.\gradlew.bat test --tests com.backend.budget.*` to verify all pass**.

---

### Task 2: Frontend `BudgetWarningBanner.tsx` & `UI-010` Integration

**Files:**
- Modify: `frontend/src/types/budget.ts`
- Create: `frontend/src/components/budget/BudgetWarningBanner.tsx`
- Modify: `frontend/src/pages/BudgetDashboardPage.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`

- [ ] **Step 1: Add warning i18n keys (`budget.warning.approaching`, `budget.warning.exceeded`, `budget.warning.estimatedScope`, `budget.warning.actualScope`)**.
- [ ] **Step 2: Update `BudgetSummary` type in `frontend/src/types/budget.ts` with `warningStatus`**.
- [ ] **Step 3: Build `BudgetWarningBanner.tsx`** (icon + text + `%` + `formatCurrencyVND(overAmount)` + `role="alert"` / `role="status"`).
- [ ] **Step 4: Render in `BudgetDashboardPage.tsx` and run `typecheck`, `lint`, `build`**.
