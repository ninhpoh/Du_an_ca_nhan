# QA-01: MVP Testing & AI Evaluation Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`), Frontend (`frontend/`), & AI Evaluation (`backend/src/test/`)  
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (§13.4 MVP Flows, AC-010..014, ERR-001..010)
- `AGENTS.md` (§10 Testing, §18 AI Integration, §19 Testing Conventions)

---

## 1. Intent & Why

Establish a repeatable, automated MVP quality gate and AI evaluation harness before release, covering all required edge cases (`AGENTS.md` §10 & §19), security boundaries (`AC-013`, `401`/`403`), AI failure/malformed output handling (`ERR-005`..`ERR-007`), and UI responsiveness/accessibility checks.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **External Services in Tests** | **100% Mocked / Fixture-based** | Zero live LLM or Stadia Maps API calls in automated tests (`AGENTS.md` §19). |
| **Backend Test Runtime** | **JUnit 5 + Mockito + MockMvc + H2 (`application-test.yaml`)** | Fast, deterministic, zero-Docker execution via `.\gradlew.bat test`. |
| **AI Evaluation Metrics** | **6-dimension deterministic scorer on fixture outputs** | Relevance, feasibility, time/budget consistency, location validity, instruction following, JSON schema compliance. |
| **Frontend Test Tooling** | **Vitest + React Testing Library + `typecheck`/`lint`/`build`** | Verifies forms, AI preview/confirm/cancel, budget warnings, and i18n formatting without a flaky browser dependency. |

---

## 3. Edge-Case Coverage Matrix (`AGENTS.md` §10 & §19)

| Scenario | Layer | Expected Result |
|---|---|---|
| Low budget / hard budget exceeded (`BR-012`, `BR-015`) | Backend + UI | Warning `ERR-008` or blocked hard-budget AI plan |
| 1-day trip (`startDate == endDate`) | Backend | Valid `1` `ItineraryDay` generated (`BR-001`) |
| No preferences selected | Backend | Valid itinerary generated using balanced defaults |
| `endDate < startDate` (`BR-001`) | Backend + UI | `400 ERR-001` with `endDate` field error |
| Unverified place (`BR-014`) | Backend | Marked `isVerified=false`, never silently marked verified |
| Activity time overlap (`BR-006`) | Backend | `409 Conflict` with `ERR-009` |
| Malformed AI JSON (`ERR-006`) | Backend | Rejected before DB save, logged without secrets |
| Rapid repeated AI requests (`FR-055`) | Backend | Rate-limited `429 Too Many Requests` |
| Cross-user trip access (`AC-013`) | Backend | `403 ERR-003` (unauthenticated → `401 ERR-004`) |
| AI / Stadia Maps unavailable | Backend | `ERR-005` / `ERR-007` graceful fallback + retry |

---

## 4. Architecture & Detailed Design

### 4.1. Backend MVP Integration & Security Suite (`com.backend.qa`)

- `MvpEdgeCaseIntegrationTest`: End-to-end MockMvc tests against H2 (`@ActiveProfiles("test")`) covering auth (`401`/`403` `AC-013`), trip date validation (`ERR-001`), 1-day trip, no-preferences trip, time-overlap (`409 ERR-009`), rate limit (`429`), and Stadia/AI outage (`ERR-005`/`ERR-007`) via `@MockitoBean`.
- `AiEvaluationSuiteTest`: Runs deterministic evaluators over curated JSON fixtures (`src/test/resources/ai-fixtures/*.json`) checking schema validity (`ERR-006`), time monotonicity (`start < end`), budget consistency (`BR-012`/`BR-015`), place verification flags (`BR-014`), and prompt-injection resistance.

### 4.2. Frontend Component & Accessibility Verification (`frontend/`)

- Vitest + React Testing Library tests for: Trip Builder validation, AI Assistant preview/confirm/cancel (`BR-010`), Budget Warning banner (icon + text + `%`), and `formatDate`/`formatCurrencyVND`.
- Manual/automated checklist for `390px` / `768px` / `1280px` viewports, keyboard navigation, `prefers-reduced-motion`, and zero console errors.
