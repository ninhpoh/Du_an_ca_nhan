# FR-039: Budget Warning Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-039, BR-012, BR-015, ERR-008)
- `AGENTS.md` (§5, §8 Accessibility: never use color alone)

---

## 1. Intent & Why

Detect when a trip's **estimated cost** or **actual spending** approaches or exceeds `trip.budget` (`BR-012`), surface structured warning metadata (`ERR-008`) from the backend, and render accessible non-color-only warning banners (icon + text + percentage + overage amount) in `UI-010` Budget Dashboard and Itinerary views.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Warning Thresholds** | **`SAFE` (`< 80%`), `APPROACHING` (`80%–100%`), `EXCEEDED` (`> 100%`)** | Computed independently for `estimated` and `actual` against `trip.budget`. |
| **Hard Budget Guard (`BR-015`)** | **Flag `exceedsBudget` in AI/budget validation** | When `hardBudget=true` (or strict mode), AI proposals exceeding `trip.budget` are blocked/flagged with `ERR-008` instead of silently saved. |
| **Accessibility (`AGENTS.md` §8)** | **Icon + Text + `%` + `formatCurrencyVND` overage** | Never rely on red/amber background color alone. |

---

## 3. Non-Goals (Out of Scope)

- Email/push notifications when budget is exceeded.
- Changing `trip.budget` automatically.

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.budget`)

- **Enum (`BudgetWarningLevel`):** `SAFE`, `APPROACHING`, `EXCEEDED`.
- **DTO (`BudgetWarningStatusDto`):**
  ```java
  public record BudgetWarningStatusDto(
      BudgetWarningLevel estimatedLevel,
      BigDecimal estimatedPercent,
      BigDecimal estimatedOverAmount,
      BudgetWarningLevel actualLevel,
      BigDecimal actualPercent,
      BigDecimal actualOverAmount,
      String warningCode // null when SAFE, "ERR-008" when EXCEEDED
  ) {}
  ```
- **Service (`BudgetWarningEvaluator`):**
  - Pure, testable component computing `BudgetWarningLevel`, `percentOfBudget`, and `overAmount = max(0, spent - budget)`.
  - Embedded into `BudgetSummaryDto` (so `GET /api/trips/{tripId}/budget/summary` always returns up-to-date warning status).

### 4.2. Frontend (`BudgetWarningBanner.tsx`)

- **Component (`frontend/src/components/budget/BudgetWarningBanner.tsx`):**
  - Renders `role="status"` (for `APPROACHING`) or `role="alert"` (for `EXCEEDED`).
  - Displays Lucide icon (`AlertTriangle` / `AlertOctagon`), localized heading (`useI18n()`), percentage (`112%`), and formatted overage amount (`formatCurrencyVND`), clearly distinguishing whether the warning is for **Estimated (AI)** or **Actual Spent**.
