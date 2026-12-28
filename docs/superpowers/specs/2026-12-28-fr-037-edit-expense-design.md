# FR-037: Edit Expense Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-037, BR-008, ERR-001..004)
- `AGENTS.md` (§5–8, §15–17)
- `docs/superpowers/specs/2026-12-28-fr-036-add-expense-design.md`

---

## 1. Intent & Why

Allow trip owners to update an existing actual expense (`category`, `amount`, `description`, `expense_date`) when correcting typos or updating actual payments, while preventing IDOR across trips or users.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **HTTP Method** | **`PUT /api/trips/{tripId}/expenses/{expenseId}`** | Full update of editable expense fields (`category`, `amount`, `description`, `expenseDate`). |
| **IDOR Guard** | **Verify `trip.user_id == currentUserId` AND `expense.trip_id == tripId`** | Mismatched `tripId`/`expenseId` returns `404 ERR-002`; non-owner returns `403 ERR-003`. |
| **Frontend Reuse** | **Extend `ExpenseFormModal.tsx` with optional `initialExpense`** | Single modal component handles both Create (`FR-036`) and Edit (`FR-037`) without duplicating form logic. |

---

## 3. Non-Goals (Out of Scope)

- Changing `expense.trip_id` or `expense.currency` after creation.
- Audit log table for individual expense edits.

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.budget`)

- **DTO (`UpdateExpenseRequest`):** `@NotNull ExpenseCategory category`, `@NotNull @DecimalMin("0.01") BigDecimal amount`, `@Size(max = 255) String description`, `@NotNull LocalDate expenseDate`.
- **Service (`ExpenseService.updateExpense(Long tripId, Long expenseId, Long currentUserId, UpdateExpenseRequest req)`):**
  - `@Transactional`: loads `Trip` (404 if missing, 403 if non-owner), loads `Expense` by `id` and `tripId` (`findByIdAndTripId`, 404 if missing), updates fields, saves, returns `ExpenseResponse`.
- **Controller (`ExpenseController`):** `PUT /api/trips/{tripId}/expenses/{expenseId}` → `200 OK` with `ExpenseResponse`.

### 4.2. Frontend (`UI-010` Edit Expense Flow)

- **`ExpenseList.tsx`:** Each expense row includes an accessible Edit button (`min-h-[44px] min-w-[44px]`, `aria-label` via `useI18n()`).
- **`ExpenseFormModal.tsx`:** Pre-populates fields from `initialExpense`, calls `updateExpense(tripId, expense.id, payload)` on submit, and refreshes dashboard summary, breakdown, and list.
