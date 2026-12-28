# FR-038: Delete Expense Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-038, BR-008, ERR-002..004)
- `AGENTS.md` (§5–8, §15–17)

---

## 1. Intent & Why

Allow trip owners to delete an erroneously recorded actual expense, with an explicit confirmation step in the UI to prevent accidental data loss, and automatically recalculate `totalActualSpent` and budget warnings.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **HTTP Endpoint** | **`DELETE /api/trips/{tripId}/expenses/{expenseId}` → `204 No Content`** | Standard REST semantics (`AGENTS.md` §16). |
| **Deletion Type** | **Hard delete on `expense` row** | Matches `V1__init_schema.sql` (`expense` has no `deleted_at` column). |
| **UI Confirmation** | **Accessible confirmation dialog before calling `DELETE`** | Displays expense description + `formatCurrencyVND(amount)` with Cancel / Confirm Delete buttons (`min-h-[44px]`). |

---

## 3. Non-Goals (Out of Scope)

- Soft-delete/trash recovery for `expense`.
- Bulk multi-select delete.

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.budget`)

- **Service (`ExpenseService.deleteExpense(Long tripId, Long expenseId, Long currentUserId)`):**
  - `@Transactional`: checks trip ownership (`404 ERR-002` / `403 ERR-003`), loads expense via `findByIdAndTripId` (`404 ERR-002`), deletes entity.
- **Controller (`ExpenseController`):** `DELETE /api/trips/{tripId}/expenses/{expenseId}` → `ResponseEntity.noContent().build()` (`204`).

### 4.2. Frontend (`UI-010` Delete Confirmation)

- **`DeleteExpenseDialog.tsx`:** Accessible dialog (`role="alertdialog"`, `aria-modal="true"`) with Cancel and Confirm buttons, disabled state while deleting, and inline error message if API fails.
- **`BudgetDashboardPage.tsx`:** Refreshes `summary`, `breakdown`, and `expenses` after `204` success.
