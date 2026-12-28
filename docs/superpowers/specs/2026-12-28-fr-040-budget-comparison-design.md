# FR-040: Budget Comparison Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-040, UI-010, BR-011)
- `AGENTS.md` (§8 Budget, §15–17, §20 i18n)
- `frontend/src/demo/BudgetChart.tsx` (existing Recharts reference)

---

## 1. Intent & Why

Enable travelers to compare **AI-estimated costs** against **actual recorded expenses** by day and by category (`FR-040`, `OPEN-004`), highlighting variances without ever mixing estimated and actual figures (`BR-011`).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Comparison Dimensions** | **By Day (`daily`) AND By Category (`byCategory`)** | Matches `BudgetChart.tsx` (per-day grouped bar) and `FR-035` category breakdown. |
| **Variance Formula** | **`variance = actual - estimated`** | Positive = over estimate; negative = under estimate. |
| **Frontend Chart** | **Promote/refactor `BudgetChart.tsx` to `src/components/budget/BudgetChart.tsx`** | Props-driven Recharts grouped `BarChart` (`estimated` vs `actual`), `useI18n()` legend/labels, `formatCurrencyVND` tooltip. |

---

## 3. Non-Goals (Out of Scope)

- Exporting comparison charts to PDF/CSV.
- Multi-trip historical benchmarking.

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.budget`)

- **DTO (`BudgetComparisonDto`):**
  ```java
  public record DailyComparisonItemDto(
      int dayNumber,
      LocalDate date,
      BigDecimal estimatedAmount,
      BigDecimal actualAmount,
      BigDecimal variance
  ) {}

  public record BudgetComparisonDto(
      Long tripId,
      String currency,
      BigDecimal totalEstimated,
      BigDecimal totalActual,
      BigDecimal totalVariance,
      List<DailyComparisonItemDto> daily
  ) {}
  ```
- **Service (`BudgetService.getBudgetComparison(Long tripId, Long currentUserId)`):**
  - Verifies trip ownership (`BR-008`).
  - Maps `itinerary_day` (`dayNumber`, `date`) → sum of `activity.estimated_cost` for `estimatedAmount`, and matches `expense.expense_date == itinerary_day.date` for `actualAmount`.
  - Expenses with `expense_date` outside itinerary days are still reflected in `totalActual` and surfaced in an `"unscheduledActual"` field or summary note so totals always reconcile.
- **Controller:** `GET /api/trips/{tripId}/budget/comparison` → `200 OK` `BudgetComparisonDto`.

### 4.2. Frontend (`BudgetChart.tsx` & Comparison Table)

- **`frontend/src/components/budget/BudgetChart.tsx`:**
  - Accepts `data: DailyComparisonItem[]`, `locale: Locale`.
  - Uses `var(--color-secondary)` for `"Ước tính (AI)"` and `var(--color-accent)` for `"Thực tế"`, `formatCurrencyVND` in `<Tooltip>`, and `formatDate` for day subtitles.
  - Renders empty state when `daily.length === 0`.
- **Variance Table:** Displays Day, Date (`formatDate`), Estimated (`"Ước tính"`), Actual (`"Thực tế"`), and Variance (`+`/`-` with icon + text, never color alone).
