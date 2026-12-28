# FR-041: View Daily Itinerary Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement `GET /api/trips/{tripId}/itinerary` (with ownership check, N+1-free query, `totalEstimatedCost` & `budgetExceeded` calculation) and wire `ItineraryPlanner.tsx` to live API data with loading/empty/error states and i18n formatting.

**Architecture:** `ItineraryQueryService` loads `Itinerary` -> `ItineraryDay` -> `Activity` -> `Place` for an authorized `JwtPrincipal`, computes totals (`BR-007`, `BR-011`, `BR-015`), and returns `ItineraryResponseDto`. Frontend fetches via `itinerary-api.ts` and renders via `ItineraryPlanner.tsx` using `useI18n()`, `formatDate`, and `formatCurrencyVND`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring Data JPA, MySQL, JUnit 5 + Mockito + MockMvc, React 19, TypeScript, `api-client.ts`.

**Spec:** [2026-12-28-fr-041-view-daily-itinerary-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-041-view-daily-itinerary-design.md)

## Global Constraints

- Reuse `V1__init_schema.sql` tables (`itinerary`, `itinerary_day`, `activity`, `place`).
- Enforce `BR-007` (sum of activity estimated costs), `BR-008` (ownership check -> `403 ERR-003`), `BR-011` (estimated label), `BR-015` (budget warning).
- Avoid N+1 queries when fetching days, activities, and places.

## Review Focus

- **Ownership & 404:** Non-existent trip returns `404 ERR-002`; non-owner returns `403 ERR-003`; unauthenticated returns `401 ERR-004` (Task 1 & Task 2).
- **Empty itinerary state:** Trip without generated itinerary returns empty days without throwing 500, and UI renders empty-state CTA (Task 1 & Task 3).
- **i18n & accessibility:** All labels use `useI18n()`, budget warning includes icon + text (not color alone) (Task 3).

---

### Task 1: JPA Entities, Repositories & `ItineraryQueryService`

**Files:**
- Create: `backend/src/main/java/com/backend/itinerary/entity/ItineraryEntity.java`
- Create: `backend/src/main/java/com/backend/itinerary/entity/ItineraryDayEntity.java`
- Create: `backend/src/main/java/com/backend/itinerary/entity/ActivityEntity.java`
- Create: `backend/src/main/java/com/backend/itinerary/repository/ItineraryRepository.java`
- Create: `backend/src/main/java/com/backend/itinerary/dto/ItineraryResponseDto.java`
- Create: `backend/src/main/java/com/backend/itinerary/service/ItineraryQueryService.java`
- Test: `backend/src/test/java/com/backend/itinerary/service/ItineraryQueryServiceTest.java`

- [ ] **Step 1: Write failing `ItineraryQueryServiceTest`**
  Test: (1) returns sorted days and activities with `totalEstimatedCost` and `budgetExceeded`; (2) trip with no itinerary returns `hasItinerary = false` and `days = []`; (3) missing trip throws `ResourceNotFoundException` (`404 ERR-002`); (4) non-owner throws `ForbiddenException` (`403 ERR-003`).
- [ ] **Step 2: Run test to verify failure**
  Run: `.\gradlew.bat test --tests com.backend.itinerary.service.ItineraryQueryServiceTest` -> FAIL.
- [ ] **Step 3: Implement entities, repositories, DTOs, and `ItineraryQueryService`**
- [ ] **Step 4: Run test to verify pass** -> PASS.

---

### Task 2: `GET /api/trips/{tripId}/itinerary` Endpoint

**Files:**
- Modify: `backend/src/main/java/com/backend/itinerary/controller/ItineraryController.java`
- Test: `backend/src/test/java/com/backend/itinerary/controller/ItineraryControllerTest.java`

- [ ] **Step 1: Add MockMvc tests for `GET /api/trips/{tripId}/itinerary`** (`401`, `403`, `404`, `200`).
- [ ] **Step 2: Implement controller method** and run `.\gradlew.bat test --tests com.backend.itinerary.controller.ItineraryControllerTest` -> PASS.

---

### Task 3: Frontend `ItineraryPlanner.tsx` API Integration

**Files:**
- Modify: `frontend/src/services/itinerary-api.ts`
- Modify: `frontend/src/features/itinerary/ItineraryPlanner.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`, `frontend/src/i18n/locales/en.ts`

- [ ] **Step 1: Add `getItinerary(tripId)` to `itinerary-api.ts`**.
- [ ] **Step 2: Connect `ItineraryPlanner.tsx` to `getItinerary(tripId)`** with loading skeleton, empty state, error retry, `formatDate`/`formatCurrencyVND`, and budget warning banner (`BR-015`).
- [ ] **Step 3: Verify build**
  Run: `npm run build` (in `frontend/`) -> PASS.
