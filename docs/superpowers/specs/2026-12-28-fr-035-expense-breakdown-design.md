# FR-035: Expense Breakdown Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-035, UI-010)
- `AGENTS.md` (§8 UI/UX, §15–17, §20 i18n)
- `backend/src/main/resources/db/migration/V1__init_schema.sql` (`expense.category`, `activity.estimated_cost`)

---

## 1. Intent & Why

Break down trip expenses into standardized categories (`ACCOMMODATION`, `FOOD`, `TRANSPORT`, `ACTIVITIES`, `SHOPPING`, `OTHER`) so travelers see where their budget goes—both for **estimated** itinerary costs and **actual** recorded expenses—via API and accessible Recharts visualizations in `UI-010`.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Category Enum** | **`ExpenseCategory`** (`ACCOMMODATION`, `FOOD`, `TRANSPORT`, `ACTIVITIES`, `SHOPPING`, `OTHER`) | Matches SRS §3.6 list (lưu trú, ăn uống, di chuyển, tham quan/giải trí, mua sắm, phát sinh). |
| **Zero-amount Categories** | **Include all 6 categories in breakdown response** | Simplifies chart rendering and category table parity across VI/EN. |
| **Chart Library** | **Recharts (`ResponsiveContainer`, `BarChart` / `PieChart`)** | Already installed; reuse Design System tokens (`--color-secondary`, `--color-accent`, `--color-primary`). |

---

## 3. Non-Goals (Out of Scope)

- Custom user-defined categories (`V1__init_schema.sql` uses `VARCHAR(50)`).
- Time-series daily comparison (`FR-040`).

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.budget`)

- **Enum (`ExpenseCategory`):** `ACCOMMODATION`, `FOOD`, `TRANSPORT`, `ACTIVITIES`, `SHOPPING`, `OTHER`.
- **DTO (`CategoryBreakdownDto`):**
  ```java
  public record CategoryBreakdownItemDto(
      ExpenseCategory category,
      BigDecimal estimatedAmount,
      BigDecimal actualAmount,
      BigDecimal sharePercent
  ) {}
  ```
- **Service (`BudgetService.getCategoryBreakdown(Long tripId, Long currentUserId)`):**
  - Verifies trip ownership (`BR-008`).
  - Aggregates `expense.amount` grouped by `expense.category` (actual) and `activity.estimated_cost` mapped via place/activity category (fallback `ACTIVITIES` / `OTHER`).
  - Computes `sharePercent` using `RoundingMode.HALF_UP` (scale 2); returns `0.00` when total is `0`.
- **Controller:** `GET /api/trips/{tripId}/budget/breakdown` → `200 OK` with `List<CategoryBreakdownItemDto>`.

### 4.2. Frontend (`UI-010` Breakdown View)

- **Component (`frontend/src/components/budget/ExpenseBreakdownSection.tsx`):**
  - Renders a Recharts chart (`ResponsiveContainer`) + accessible data table fallback/companion (`<table>` with category name, estimated amount, actual amount, `%`).
  - Never relies on color alone: each category row/legend displays icon/text label + formatted `formatCurrencyVND` + percentage (`AGENTS.md` §8).
  - Empty state when both estimated and actual are `0`.
