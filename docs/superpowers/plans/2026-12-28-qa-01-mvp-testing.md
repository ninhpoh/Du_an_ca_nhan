# QA-01: MVP Testing & AI Evaluation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement the complete MVP QA test suite and mocked AI Evaluation harness covering all `AGENTS.md` §10 & §19 edge cases, security boundaries (`401`/`403` `AC-013`), AI/map outage fallbacks (`ERR-005`..`ERR-007`), and Frontend component/accessibility verification.

**Architecture:** Backend adds `MvpEdgeCaseIntegrationTest` (MockMvc + H2 `@ActiveProfiles("test")` + `@MockitoBean` for AI/Stadia clients) and `AiEvaluationSuiteTest` reading `src/test/resources/ai-fixtures/*.json`. Frontend adds Vitest + React Testing Library tests for core MVP forms, AI preview/confirm, and budget warnings alongside a responsive/a11y verification checklist.

**Tech Stack:** Java 21, Spring Boot 4.2.0, JUnit 5, Mockito, MockMvc, H2, Vitest, React Testing Library, TypeScript.

**Spec:** [2026-12-28-qa-01-mvp-testing-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-qa-01-mvp-testing-design.md)

## Global Constraints

- Never call live AI or Stadia Maps APIs in automated tests; use `@MockitoBean` and JSON fixtures.
- Never log secrets, JWTs, or user PII in test output or application logs.
- Every test must be independent and repeatable (`AGENTS.md` §19).

## Review Focus

- **Complete edge-case matrix:** All 10 edge cases from `AGENTS.md` §10 (low budget, 1-day trip, no preferences, `endDate < startDate`, unverified place, time overlap `409`, malformed AI JSON `ERR-006`, rapid requests `429`, cross-user `403`, AI/Stadia unavailable `ERR-005`/`ERR-007`) have dedicated assertions (verified in Task 1).
- **AI Evaluation 6-dimension checks:** Fixtures cover both passing itineraries and adversarial/malformed cases (schema error, prompt injection, over-budget, overlapping times) (verified in Task 2).
- **Frontend UI & A11y gate:** Covers form validation, AI preview/confirm/cancel, budget warning non-color-only rendering, `390/768/1280px`, keyboard focus, `prefers-reduced-motion`, and zero console errors (verified in Task 3).

---

### Task 1: Backend `MvpEdgeCaseIntegrationTest` (MockMvc + H2)

**Files:**
- Create: `backend/src/test/java/com/backend/qa/MvpEdgeCaseIntegrationTest.java`

- [ ] **Step 1: Write integration tests for auth & validation edge cases**
  - `shouldReturn401WhenUnauthenticated` (`ERR-004`).
  - `shouldReturn403WhenAccessingOtherUsersTrip` (`AC-013`, `ERR-003`).
  - `shouldReturn400WhenEndDateBeforeStartDate` (`BR-001`, `ERR-001`).
  - `shouldCreateOneDayTripAndNoPreferencesTrip`.
  - `shouldReturn409WhenActivityTimesOverlap` (`BR-006`, `ERR-009`).
- [ ] **Step 2: Write integration tests for resilience & rate limits**
  - `shouldNotPersistAndReturnErr006WhenAiReturnsMalformedJson`.
  - `shouldReturnErr005WhenAiProviderTimesOut` and `shouldReturnErr007WhenStadiaUnavailable`.
  - `shouldReturn429OnRapidRepeatedAiRequests`.
  - `shouldFlagLowOrHardBudgetExceededWithErr008`.
- [ ] **Step 3: Run `.\gradlew.bat test --tests com.backend.qa.MvpEdgeCaseIntegrationTest`** (in `backend/`). Expected: PASS.

---

### Task 2: Backend AI Evaluation Suite (`AiEvaluationSuiteTest` + Fixtures)

**Files:**
- Create: `backend/src/test/resources/ai-fixtures/valid-3day-trip.json`
- Create: `backend/src/test/resources/ai-fixtures/malformed-missing-fields.json`
- Create: `backend/src/test/resources/ai-fixtures/over-budget-and-overlap.json`
- Create: `backend/src/test/java/com/backend/qa/AiEvaluationSuiteTest.java`

- [ ] **Step 1: Create fixture JSONs** for valid, malformed (`ERR-006`), and rule-violating (over-budget, overlapping times, unverified place) AI outputs.
- [ ] **Step 2: Implement `AiEvaluationSuiteTest`** verifying all 6 dimensions:
  1. Data structure / schema compliance (`ERR-006`)
  2. Time consistency (`startTime < endTime`, no overlaps)
  3. Budget consistency (`totalEstimatedCost <= budget` or `ERR-008` flagged)
  4. Location validity (`isVerified` check per `BR-014`)
  5. Feasibility & relevance (1-day / multi-day activity count bounds)
  6. Instruction following (no unrequested destructive edits, prompt-injection resistance)
- [ ] **Step 3: Run `.\gradlew.bat test --tests com.backend.qa.AiEvaluationSuiteTest`**. Expected: PASS.

---

### Task 3: Frontend Component Tests & Responsive/A11y Verification

**Files:**
- Modify: `frontend/package.json` (add `vitest`, `@testing-library/react`, `@testing-library/jest-dom`, `jsdom` if not present, `"test": "vitest run"`)
- Create: `frontend/src/test/setup.ts`
- Create: `frontend/src/test/MvpUiFlows.test.tsx`

- [ ] **Step 1: Install Vitest + React Testing Library** (if not yet configured) and add `"test": "vitest run"`.
- [ ] **Step 2: Write `MvpUiFlows.test.tsx`** covering:
  - Trip Builder date validation (`endDate < startDate`).
  - AI Assistant preview/confirm/cancel (`BR-010`).
  - Budget Dashboard KPI separation (`"Ước tính"` vs `"Thực tế"`) and `BudgetWarningBanner` icon + text + `%`.
  - `formatDate` (`dd/MM/yyyy`) and `formatCurrencyVND` (`VND`).
- [ ] **Step 3: Run full verification gate**
  - Backend: `.\gradlew.bat test` (in `backend/`).
  - Frontend: `npm run typecheck; if ($?) { npm run lint }; if ($?) { npm test }; if ($?) { npm run build }` (in `frontend/`).
  - Manual UI check at `390px`, `768px`, `1280px` for keyboard navigation, `prefers-reduced-motion`, and zero console errors.
