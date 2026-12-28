# FR-030: Change Budget by AI Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`com.backend.ai.operation`)  
**References:**
- `AGENTS.md` (§5 BR-002, BR-010, BR-011, BR-012, BR-015)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-030, ERR-001, ERR-006)

---

## 1. Intent & Why

Cho phép người dùng điều chỉnh ngân sách chuyến đi bằng câu lệnh tự nhiên (ví dụ: *"Giảm ngân sách xuống 5 triệu đồng và cắt bớt hoạt động đắt tiền"*), kiểm tra ngân sách mới > 0 (`BR-002`), đối chiếu tổng chi phí dự kiến sau điều chỉnh (`BR-012`, `BR-015`), và lưu đề xuất ở trạng thái `PENDING` (`BR-010`).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Budget Validation (BR-002)** | **`newBudget > 0` (`BigDecimal`)** | Từ chối `newBudget <= 0` hoặc `null` với `422 ERR-006`. |
| **Hard vs Soft Budget (BR-012, BR-015)** | **Check `trip.isHardBudget`** | Nếu `projectedTotalCost > newBudget`: với soft budget → gắn `overBudgetWarning = true` để cảnh báo ở preview; với hard budget → từ chối phương án vượt ngân sách (`422 ERR-006`) trừ khi batch có `REMOVE_ACTIVITY` đưa tổng chi phí về `<= newBudget`. |
| **Decimal Precision** | **`BigDecimal` (`DECIMAL(15,2)`) + `currency = "VND"`** | Không dùng `float`/`double` cho tiền tệ (`AGENTS.md` §16). |

---

## 3. Non-Goals (Out of Scope)

- Ghi đè `trip.budget` trước khi người dùng xác nhận (`FR-033`).
- Quản lý chi tiêu thực tế `expense` (`FR-034`..`039`).

---

## 4. Architecture & Detailed Design

1. **`AdjustBudgetProposalHandler`**:
   - Đầu vào: `AiChangeOperation(type = ADJUST_BUDGET, newBudget)` + `TripContextSnapshot` + `projectedTotalCost` (sau khi đã cộng `ADD_ACTIVITY` và trừ `REMOVE_ACTIVITY` trong cùng batch).
   - Kiểm tra `newBudget != null && newBudget.compareTo(BigDecimal.ZERO) > 0` (BR-002).
   - Nếu `trip.hardBudget == true` và `projectedTotalCost > newBudget` → ném `InvalidAiResponseException` (`422 ERR-006`, BR-015: không âm thầm tạo phương án vượt ngân sách cứng).
   - Nếu `trip.hardBudget == false` và `projectedTotalCost > newBudget` → đánh dấu `overBudgetWarning = true` trên `ProposedChangesDto` (BR-012).
2. **Persistence**:
   - Lưu `previousBudget`, `newBudget`, `overBudgetWarning` trong `ai_message.proposed_changes` (`PENDING`).
   - Khi xác nhận (`FR-033`), `AiChangeApplier` cập nhật `trip.budget = newBudget` cùng các thay đổi hoạt động trong cùng 1 `@Transactional`.
