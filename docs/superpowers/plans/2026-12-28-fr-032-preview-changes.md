# FR-032: Preview Changes (UI-009) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build `AiPreviewService` + `GET /api/trips/{tripId}/ai-chat/messages/{messageId}/preview` on Backend and `AiChangePreviewCard.tsx` on Frontend (`UI-009`) showing before/after cost diff, `"Mới"` badge on added items, strikethrough on removed items, budget warnings, and `"Xác nhận áp dụng"` / `"Hủy"` actions.

**Architecture:** `AiPreviewService` projects `ProposedChangesDto` into `ChangePreviewDto` (embedded in `AiMessageResponse` and served via the preview endpoint). Frontend `AiChangePreviewCard.tsx` renders accessible diffs using `useI18n()` and `formatCurrencyVND()` from `src/lib/formatters.ts`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, JUnit 5 + MockMvc, React 19, TypeScript, Tailwind CSS 4, shadcn/ui `Badge`/`Button`/`Card`.

**Spec:** [2026-12-28-fr-032-preview-changes-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-032-preview-changes-design.md)

## Global Constraints

- Never use color alone to convey added/removed/warning states (pair with badges, icons, and text labels).
- Format all currency values via `formatCurrencyVND()` and all labels via `useI18n()`.
- Minimum `44x44px` touch targets on action buttons; respect `prefers-reduced-motion`.

## Review Focus

- **Cost diff & budget projection accuracy:** `costDiff = afterTotalCost - beforeTotalCost` and `overBudgetWarning` match `ProposedChangesDto` (verified in Task 1).
- **Ownership check (BR-008):** `GET .../preview` returns `403 ERR-003` for non-owners and `404 ERR-002` when message does not belong to `tripId` (verified in Task 1).
- **UI accessibility & states:** Added items show `"Mới"` badge, removed items show `line-through` + `"Xóa"` badge, unverified places show verification notice, and non-`PENDING` cards hide action buttons (verified in Task 2).

---

### Task 1: Backend `ChangePreviewDto`, `AiPreviewService` & Preview Endpoint

**Files:**
- Create: `backend/src/main/java/com/backend/ai/dto/PreviewActivityItem.java`
- Create: `backend/src/main/java/com/backend/ai/dto/ChangePreviewDto.java`
- Create: `backend/src/main/java/com/backend/ai/service/AiPreviewService.java`
- Modify: `backend/src/main/java/com/backend/ai/dto/AiMessageResponse.java`
- Modify: `backend/src/main/java/com/backend/ai/controller/AiChatController.java`
- Test: `backend/src/test/java/com/backend/ai/service/AiPreviewServiceTest.java`

**Interfaces:**
- Produces:
  - `AiPreviewService.buildPreview(ProposedChangesDto proposed, TripContextSnapshot ctx): ChangePreviewDto`
  - `GET /api/trips/{tripId}/ai-chat/messages/{messageId}/preview` -> `ChangePreviewDto`

- [ ] **Step 1: Write failing `AiPreviewServiceTest`**

Test: added + removed + budget diff calculation, `overBudgetWarning` propagation, and `404`/`403` when message/trip ownership fails.

- [ ] **Step 2: Implement `ChangePreviewDto`, `AiPreviewService`, and controller endpoint**

Run in `backend/`: `.\gradlew.bat test --tests "com.backend.ai.*"`
Expected: PASS.

---

### Task 2: Frontend `AiChangePreviewCard.tsx` & i18n Keys

**Files:**
- Modify: `frontend/src/types/ai-chat.ts`
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`
- Create: `frontend/src/features/ai-assistant/AiChangePreviewCard.tsx`
- Modify: `frontend/src/features/ai-assistant/AiAssistantPanel.tsx`

**Interfaces:**
- Produces:
  - `AiChangePreviewCard({ messageId, changeStatus, preview, isSubmitting, onConfirm, onCancel })`

- [ ] **Step 1: Add `ChangePreviewDto` types and i18n keys (`"Mới"`, `"Xóa"`, `"Xác nhận áp dụng"`, `"Hủy"`, budget warning, AI estimate label)**

- [ ] **Step 2: Implement `AiChangePreviewCard.tsx` and render inside `AiAssistantPanel.tsx`**

Use `formatCurrencyVND()`, `Badge`, `Button`, `line-through` on removed items, and `min-h-[44px]` on buttons.

- [ ] **Step 3: Run Frontend checks**

Run in `frontend/`: `npm run typecheck; if ($?) { npm run lint }; if ($?) { npm run build }`
Expected: Exit code 0.
