# FR-034: Budget Estimation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement server-side total estimated cost calculation (`itinerary.total_estimated_cost` from `activity.estimated_cost`), `GET /api/trips/{tripId}/budget/summary`, and the `UI-010` Budget Dashboard KPI cards clearly separating `"Ước tính (AI)"` from `"Thực tế"`.

**Architecture:** Backend adds `com.backend.budget` (`BudgetService`, `BudgetController`, `BudgetSummaryDto`) using `BigDecimal` (`DECIMAL(15,2)`) and ownership checks (`BR-008`). Frontend adds `budget-api.ts` and the KPI summary header in `BudgetDashboardPage.tsx` using `formatCurrencyVND` and `useI18n()`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring Data JPA, JUnit 5 + MockMvc, React 19, TypeScript, Tailwind CSS 4, `Intl.NumberFormat`.

**Spec:** [2026-12-28-fr-034-budget-estimation-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-034-budget-estimation-design.md)

## Global Constraints

- Keep root package `com.backend`; do not modify `V1__init_schema.sql`.
- Use `BigDecimal` for all monetary math; never use `float`/`double`.
- Enforce trip ownership (`BR-008`) on every read/write; return `403 ERR-003` for non-owners and `404 ERR-002` for missing trips.
- Frontend must use `formatCurrencyVND` and `useI18n()` with zero hard-coded strings or hex colors.

## Review Focus

- **Null `estimated_cost` on activities:** `recalculateEstimatedCost` treats `NULL` as `BigDecimal.ZERO` and reports `unpricedActivityCount` (verified in Task 1).
- **Trip without an itinerary:** `getBudgetSummary` returns `totalEstimatedCost = 0` instead of `404`/`500` (verified in Task 1 & Task 2).
- **Cross-user access (`AC-013`):** Accessing another user's `/api/trips/{tripId}/budget/summary` returns `403 ERR-003` (verified in Task 2).
- **Estimated vs Actual label clarity (`BR-011`):** UI-010 KPI cards display distinct `"Ước tính (AI)"` and `"Thực tế"` badges (verified in Task 3).

---

### Task 1: Backend `BudgetSummaryDto` & `BudgetService`

**Files:**
- Create: `backend/src/main/java/com/backend/budget/dto/BudgetSummaryDto.java`
- Create: `backend/src/main/java/com/backend/budget/service/BudgetService.java`
- Test: `backend/src/test/java/com/backend/budget/service/BudgetServiceTest.java`

**Interfaces:**
- Produces:
  - `BudgetSummaryDto(Long tripId, BigDecimal plannedBudget, BigDecimal totalEstimatedCost, BigDecimal totalActualSpent, BigDecimal remainingFromBudget, String currency, int unpricedActivityCount)`
  - `BudgetService.recalculateEstimatedCost(Long itineraryId): BigDecimal`
  - `BudgetService.getBudgetSummary(Long tripId, Long currentUserId): BudgetSummaryDto`

- [ ] **Step 1: Write failing `BudgetServiceTest`**
  - Test `shouldSumActivityEstimatedCostsAndIgnoreNulls`: 3 activities (`500000`, `null`, `350000`) → `850000.00`, `unpricedActivityCount = 1`.
  - Test `shouldReturnZeroEstimatedCostWhenItineraryMissing`: trip exists without itinerary → `totalEstimatedCost = 0.00`.
  - Test `shouldThrowForbiddenWhenUserDoesNotOwnTrip`: non-owner → throws `ForbiddenException`.
- [ ] **Step 2: Run `BudgetServiceTest` to verify it fails**
  - Run `.\gradlew.bat test --tests com.backend.budget.service.BudgetServiceTest` (in `backend/`). Expected: FAIL.
- [ ] **Step 3: Implement `BudgetSummaryDto` and `BudgetService`**
  - Implement `@Transactional` `recalculateEstimatedCost` and `@Transactional(readOnly = true)` `getBudgetSummary` using `BigDecimal.ZERO` fallback.
- [ ] **Step 4: Run `BudgetServiceTest` to verify it passes**
  - Run `.\gradlew.bat test --tests com.backend.budget.service.BudgetServiceTest`. Expected: PASS.

---

### Task 2: Backend `BudgetController` (`GET /api/trips/{tripId}/budget/summary`)

**Files:**
- Create: `backend/src/main/java/com/backend/budget/controller/BudgetController.java`
- Test: `backend/src/test/java/com/backend/budget/controller/BudgetControllerTest.java`

**Interfaces:**
- Produces: `GET /api/trips/{tripId}/budget/summary` → `200 OK` `BudgetSummaryDto`.

- [ ] **Step 1: Write failing `BudgetControllerTest` (MockMvc)**
  - Test unauthenticated request → `401 ERR-004`.
  - Test non-owner request → `403 ERR-003`.
  - Test owner request → `200 OK` with JSON `plannedBudget`, `totalEstimatedCost`, `totalActualSpent`, `currency`.
- [ ] **Step 2: Run `BudgetControllerTest` to verify it fails**
  - Run `.\gradlew.bat test --tests com.backend.budget.controller.BudgetControllerTest`. Expected: FAIL.
- [ ] **Step 3: Implement `BudgetController`**
  - Extract `JwtPrincipal` from `@AuthenticationPrincipal`, delegate to `BudgetService.getBudgetSummary(tripId, principal.userId())`.
- [ ] **Step 4: Run `BudgetControllerTest` to verify it passes**
  - Run `.\gradlew.bat test --tests com.backend.budget.controller.BudgetControllerTest`. Expected: PASS.

---

### Task 3: Frontend `budget-api.ts` & `UI-010` Budget Summary KPI Cards

**Files:**
- Create: `frontend/src/types/budget.ts`
- Create: `frontend/src/services/budget-api.ts`
- Create: `frontend/src/pages/BudgetDashboardPage.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`

**Interfaces:**
- Produces:
  - `BudgetSummary` interface in `frontend/src/types/budget.ts`
  - `getBudgetSummary(tripId: number): Promise<BudgetSummary>` in `frontend/src/services/budget-api.ts`

- [ ] **Step 1: Add i18n keys (`budget.kpi.*`, `budget.estimatedBadge`, `budget.actualBadge`) to `vi.ts` and `en.ts`**
- [ ] **Step 2: Create `budget.ts` and `budget-api.ts` using `apiClient`**
- [ ] **Step 3: Build `BudgetDashboardPage.tsx` KPI cards**
  - Render 3 responsive cards (`grid-cols-1 md:grid-cols-3`) using `formatCurrencyVND(value, locale)`, explicit `"Ước tính (AI)"` / `"Thực tế"` badges, loading skeletons, and error retry banner.
- [ ] **Step 4: Verify Frontend build & checks**
  - Run `npm run typecheck; if ($?) { npm run lint }; if ($?) { npm run build }` (in `frontend/`). Expected: PASS.
