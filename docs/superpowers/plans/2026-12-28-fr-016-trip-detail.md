# FR-016: Trip Detail Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement `GET /api/trips/{id}` with ownership enforcement (`BR-008`, `AC-013`) and build `TripDetailPage` (`UI-007`) at `/trips/:id`.

**Architecture:** Backend adds `TripDetailResponse`, `TripService.getTripDetail`, and `TripController.getTripDetail`. Frontend adds `getTripDetail` to `trip-api.ts` and creates `TripDetailPage.tsx` (integrating `EditTripDialog` from FR-013 and links to `/trips/:id/{itinerary,budget,ai}`), wired in `App.tsx`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring Data JPA, JUnit 5 + MockMvc, React 19, TypeScript, Tailwind CSS, `wouter`.

**Spec:** [2026-12-28-fr-016-trip-detail-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-016-trip-detail-design.md)

## Global Constraints

- Depends on FR-012 (`Trip`, `TripRepository`, `TripService`, `TripController`, `TripResponse`) and integrates `EditTripDialog` from FR-013.
- Enforce `BR-008` / `AC-013`: reading another user's trip must return `403 ERR-003`; non-existent trip returns `404 ERR-002`.
- Use `formatDate` and `formatCurrencyVND` from `src/lib/formatters.ts` and `useI18n()`.

## Review Focus

- **`AC-013` security check:** Requesting `/api/trips/{id}` owned by another user returns `403 ERR-003` without leaking trip fields (verified in Task 1 & Task 2).
- **`durationDays` calculation:** Inclusive day count (`ChronoUnit.DAYS.between(startDate, endDate) + 1`) returns `1` for a 1-day trip (`startDate == endDate`) (verified in Task 1).
- **Distinct `403` vs `404` UI states:** `TripDetailPage` renders clear localized messages and a back-to-dashboard link for `403` and `404` `ApiError` responses (verified in Task 3).

---

### Task 1: `TripDetailResponse` & `TripService.getTripDetail`

**Files:**
- Create: `backend/src/main/java/com/backend/trip/dto/TripDetailResponse.java`
- Modify: `backend/src/main/java/com/backend/trip/service/TripService.java`
- Test: `backend/src/test/java/com/backend/trip/service/TripServiceDetailTest.java`

**Interfaces:**
- Consumes: `TripRepository.findById`, `DestinationRepository.findById`.
- Produces: `TripService.getTripDetail(Long userId, Long tripId) -> TripDetailResponse`.

- [ ] **Step 1: Write failing `TripServiceDetailTest`**
  Test: (1) owner gets `TripDetailResponse` with inclusive `durationDays` (including 1-day trip = 1) and optional `DestinationSummaryDto`; (2) non-owner throws `ForbiddenException`; (3) unknown `tripId` throws `ResourceNotFoundException`.
- [ ] **Step 2: Run `.\gradlew.bat test --tests com.backend.trip.service.TripServiceDetailTest`**
  Expected: FAIL.
- [ ] **Step 3: Implement `TripDetailResponse` and `TripService.getTripDetail`**
- [ ] **Step 4: Run `.\gradlew.bat test --tests com.backend.trip.service.TripServiceDetailTest`**
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(trip): implement TripService.getTripDetail with BR-008 check (FR-016)"`

---

### Task 2: `TripController` (`GET /api/trips/{id}`)

**Files:**
- Modify: `backend/src/main/java/com/backend/trip/controller/TripController.java`
- Test: `backend/src/test/java/com/backend/trip/controller/TripControllerDetailTest.java`

**Interfaces:**
- Produces: `GET /api/trips/{id}` -> `200 OK` (`TripDetailResponse`), `401 ERR-004`, `403 ERR-003`, `404 ERR-002`.

- [ ] **Step 1: Write failing `TripControllerDetailTest`**
  Test `200 OK`, `401 ERR-004`, `403 ERR-003`, `404 ERR-002`.
- [ ] **Step 2: Run `.\gradlew.bat test --tests com.backend.trip.controller.TripControllerDetailTest`**
  Expected: FAIL.
- [ ] **Step 3: Add `getTripDetail` endpoint to `TripController`**
- [ ] **Step 4: Run `.\gradlew.bat test`**
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(trip): expose GET /api/trips/{id} endpoint (FR-016)"`

---

### Task 3: Frontend `getTripDetail` & `TripDetailPage.tsx`

**Files:**
- Modify: `frontend/src/services/trip-api.ts`
- Create: `frontend/src/pages/TripDetailPage.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`
- Modify: `frontend/src/App.tsx`

**Interfaces:**
- Consumes: `tripApi.getTripDetail`, `EditTripDialog`, `formatDate`, `formatCurrencyVND`, `useI18n()`.
- Produces: `<TripDetailPage />` at `/trips/:id`.

- [ ] **Step 1: Add `tripDetail.*` keys to `vi.ts` and `en.ts`**
- [ ] **Step 2: Add `getTripDetail(id)` to `trip-api.ts`**
- [ ] **Step 3: Implement `TripDetailPage.tsx` and wire `/trips/:id` in `App.tsx`**
  Render metadata, status badge, edit button opening `EditTripDialog`, sub-module cards (`/trips/:id/itinerary`, `/trips/:id/budget`, `/trips/:id/ai`), and distinct loading / `403` / `404` / error states.
- [ ] **Step 4: Verify Frontend**
  Run `npm run typecheck`, `npm run lint`, `npm run build` in `frontend/`.
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(frontend): add TripDetailPage and trip detail client (FR-016)"`
