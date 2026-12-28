# FR-036: Add Expense Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-036, BR-008, ERR-001..004)
- `AGENTS.md` (§5–8, §15–17)
- `backend/src/main/resources/db/migration/V1__init_schema.sql` (`expense`)

---

## 1. Intent & Why

Allow authenticated trip owners to record actual expenses (`expense` table) for a trip, keeping actual spending strictly separated from AI-estimated itinerary costs (`OPEN-004`, `BR-011`).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **DB Mapping** | **`Expense` JPA Entity → `expense` table** | Columns: `id`, `trip_id`, `category`, `amount`, `currency`, `description`, `expense_date`, `created_at`. |
| **Currency** | **Default to `trip.currency` (`VND`)** | Reject mismatched currency with `400 ERR-001` until FX is supported. |
| **Validation** | **Bean Validation + Service rules** | `amount > 0` (`@DecimalMin("0.01")`), `category` required (`ExpenseCategory`), `description <= 255`, `expenseDate` non-null. |
| **Ownership** | **Enforced in `ExpenseService`** | Verify `trip.user_id == currentUserId` (`BR-008`); return `403 ERR-003` or `404 ERR-002`. |

---

## 3. Non-Goals (Out of Scope)

- Receipt photo upload / OCR.
- Splitting expenses among `trip_member`s.

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.budget`)

- **Entity (`Expense.java`):** maps `expense` table with `@ManyToOne(fetch = LAZY)` to `Trip`.
- **Repository (`ExpenseRepository`):** `findByTripIdOrderByExpenseDateDescCreatedAtDesc(Long tripId, Pageable pageable)` + `sumAmountByTripId(Long tripId)`.
- **DTOs:**
  - `CreateExpenseRequest`: `ExpenseCategory category`, `BigDecimal amount`, `String currency`, `String description`, `LocalDate expenseDate`.
  - `ExpenseResponse`: `Long id`, `Long tripId`, `ExpenseCategory category`, `BigDecimal amount`, `String currency`, `String description`, `LocalDate expenseDate`, `Instant createdAt`.
- **Endpoints (`ExpenseController`):**
  - `GET /api/trips/{tripId}/expenses` (paginated `page`, `size`) → `200 OK`
  - `POST /api/trips/{tripId}/expenses` (`@Valid @RequestBody CreateExpenseRequest`) → `201 Created` with `ExpenseResponse`.

### 4.2. Frontend (`UI-010` Add Expense Form)

- **Component (`frontend/src/components/budget/ExpenseFormModal.tsx`):**
  - Accessible modal/dialog with `<label>` + `aria-describedby` error messages for: Category (`<select>`), Amount (`inputMode="decimal"`, > 0), Date (`type="date"`), Description (max 255 chars).
  - Disables submit button while pending (`isSubmitting`), displays inline API error (`ERR-001`..`ERR-004`), and triggers refresh of `summary`, `breakdown`, and `expenses` list on success.
