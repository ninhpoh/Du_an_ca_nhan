# FR-034: Budget Estimation Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-034, BR-007, BR-011, AC-011)
- `AGENTS.md` (§5 Business Rules, §8 UI/UX, §15–17 Backend/DB, §20 i18n & Formatting)
- `backend/src/main/resources/db/migration/V1__init_schema.sql` (`trip`, `itinerary`, `activity`)

---

## 1. Intent & Why

Provide accurate, server-calculated total estimated trip cost (`itinerary.total_estimated_cost`) derived from all `activity.estimated_cost` items across a trip's `itinerary_day`s, clearly labeled as **AI/estimated ("Ước tính")** per `BR-011` and `OPEN-004`, and displayed in `UI-010` Budget Dashboard alongside `trip.budget`.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Source of Truth** | **Backend `BudgetEstimationService`** | Recalculates `itinerary.total_estimated_cost` from `activity.estimated_cost` in `@Transactional` scope (`BR-007`). |
| **Precision & Currency** | **`BigDecimal` (`DECIMAL(15,2)`) + `trip.currency`** | Default `VND`; never use `float`/`double` (`AGENTS.md` §16–17). |
| **Null Activity Cost** | **Treat `NULL` `estimated_cost` as `0.00`** | Prevents `NullPointerException` while tracking unpriced activities count. |
| **Estimated vs Actual** | **Strict separation (`BR-011`, `OPEN-004`)** | Estimated total is never merged into `expense` actuals; UI labels it `"Ước tính (AI)"` / `"Estimated (AI)"`. |

---

## 3. Non-Goals (Out of Scope)

- Multi-currency FX conversion (all costs use `trip.currency`).
- Actual expense CRUD (`FR-036`..`FR-038`) or category breakdown charts (`FR-035`).

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.budget`)

- **Entity / Repository access:**
  - `BudgetSummaryDto`:
    ```java
    public record BudgetSummaryDto(
        Long tripId,
        BigDecimal plannedBudget,
        BigDecimal totalEstimatedCost,
        BigDecimal totalActualSpent,
        BigDecimal remainingFromBudget,
        String currency,
        int unpricedActivityCount
    ) {}
    ```
- **Service (`BudgetService`):**
  - `BigDecimal recalculateEstimatedCost(Long itineraryId)`: sums `COALESCE(a.estimated_cost, 0)` for all activities in the itinerary, updates `itinerary.total_estimated_cost`, and persists within the active transaction.
  - `BudgetSummaryDto getBudgetSummary(Long tripId, Long currentUserId)`: verifies trip ownership (`BR-008`, throws `404 ERR-002` or `403 ERR-003`), reads `trip.budget`, `itinerary.total_estimated_cost` (or `0` if no itinerary yet), and `SUM(expense.amount)`.
- **Controller (`BudgetController`):**
  - `GET /api/trips/{tripId}/budget/summary` → returns `200 OK` with `BudgetSummaryDto`.

### 4.2. Frontend (`UI-010` KPI Cards)

- **Service (`frontend/src/services/budget-api.ts`):**
  - `getBudgetSummary(tripId: number): Promise<BudgetSummary>` using `apiClient`.
- **Component (`frontend/src/pages/BudgetDashboardPage.tsx`):**
  - Renders 3 top KPI cards:
    1. **Planned Budget** (`trip.budget`)
    2. **Estimated Cost (AI)** (`totalEstimatedCost`) — explicitly badged `"Ước tính"` / `"Estimated"` (`BR-011`)
    3. **Actual Spent** (`totalActualSpent`) — `"Thực tế"` / `"Actual"`
  - Formats all amounts with `formatCurrencyVND(amount, locale)` and all labels via `useI18n()`.
  - Handles loading skeleton, empty state (when no itinerary exists yet), and error state with retry.
