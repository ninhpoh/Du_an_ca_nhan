# FR-012: Create Trip + Trip Builder Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement `POST /api/trips` with `BR-001`..`BR-003` business validation and the 3-step Trip Builder UI (`UI-006`) at `/trips/new`.

**Architecture:** Backend adds `Trip` and `TripMember` JPA entities mapped to `V1__init_schema.sql`, `TripService.createTrip` (creating `Trip` + `TripMember("OWNER")` in `@Transactional`), `BusinessValidationException` mapped to `400 ERR-001`, and `TripController`. Frontend adds `trip-api.ts` and `TripBuilderPage.tsx` wired to `/trips/new` in `App.tsx`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring Data JPA, JUnit 5 + MockMvc, React 19, TypeScript, Tailwind CSS, `wouter`.

**Spec:** [2026-12-28-fr-012-create-trip-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-012-create-trip-design.md)

## Global Constraints

- `OPEN-001`: Support solo (`1`), couple (`2`), and family/group (`>= 3`) trips (`numberOfPeople >= 1`).
- Enforce `BR-001` (`endDate >= startDate`), `BR-002` (`budget > 0`), `BR-003` (`numberOfPeople >= 1`) in Backend (`GlobalExceptionHandler` -> `400 ERR-001`).
- Derive `userId` strictly from `@AuthenticationPrincipal JwtPrincipal` (never trust a `userId` in request body).

## Review Focus

- **`BR-001` (`endDate < startDate`):** Rejected with `400 ERR-001` and `FieldIssue("endDate", ...)` (`AC-003`) (verified in Task 2 & Task 3).
- **Atomic `Trip` + `TripMember("OWNER")`:** Both records persist in the same `@Transactional` boundary (verified in Task 2).
- **Multi-step Trip Builder state:** Navigating Back/Next preserves values and pre-fills `?destinationId=` when coming from Explore/Detail (verified in Task 4).

---

### Task 1: `Trip` & `TripMember` Entities + Repositories

**Files:**
- Create: `backend/src/main/java/com/backend/trip/entity/Trip.java`
- Create: `backend/src/main/java/com/backend/trip/entity/TripMember.java`
- Create: `backend/src/main/java/com/backend/trip/repository/TripRepository.java`
- Create: `backend/src/main/java/com/backend/trip/repository/TripMemberRepository.java`
- Test: `backend/src/test/java/com/backend/trip/repository/TripRepositoryTest.java`

**Interfaces:**
- Produces: `TripRepository`, `TripMemberRepository`.

- [ ] **Step 1: Write failing `TripRepositoryTest`**
  Test saving `Trip` and `TripMember("OWNER")` and querying by `userId`.
- [ ] **Step 2: Run `.\gradlew.bat test --tests com.backend.trip.repository.TripRepositoryTest`**
  Expected: FAIL.
- [ ] **Step 3: Implement `Trip`, `TripMember`, and repositories** matching `V1__init_schema.sql`.
- [ ] **Step 4: Run `.\gradlew.bat test --tests com.backend.trip.repository.TripRepositoryTest`**
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(trip): add Trip and TripMember entities and repositories (FR-012)"`

---

### Task 2: `TripService.createTrip`, DTOs & `BusinessValidationException`

**Files:**
- Create: `backend/src/main/java/com/backend/common/exception/BusinessValidationException.java`
- Modify: `backend/src/main/java/com/backend/common/exception/GlobalExceptionHandler.java`
- Create: `backend/src/main/java/com/backend/trip/dto/CreateTripRequest.java`
- Create: `backend/src/main/java/com/backend/trip/dto/TripResponse.java`
- Create: `backend/src/main/java/com/backend/trip/service/TripService.java`
- Test: `backend/src/test/java/com/backend/trip/service/TripServiceCreateTest.java`

**Interfaces:**
- Consumes: `TripRepository`, `TripMemberRepository`, `DestinationRepository`.
- Produces: `TripService.createTrip(Long userId, CreateTripRequest) -> TripResponse`.

- [ ] **Step 1: Write failing `TripServiceCreateTest`**
  Test: (1) valid request creates `Trip("DRAFT", "VND")` + `TripMember("OWNER")`; (2) `endDate < startDate` throws `BusinessValidationException` (`BR-001`); (3) unknown `destinationId` throws `ResourceNotFoundException`.
- [ ] **Step 2: Run `.\gradlew.bat test --tests com.backend.trip.service.TripServiceCreateTest`**
  Expected: FAIL.
- [ ] **Step 3: Implement `BusinessValidationException` (`400 ERR-001`), DTOs, and `TripService.createTrip`**
- [ ] **Step 4: Run `.\gradlew.bat test --tests com.backend.trip.service.TripServiceCreateTest`**
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(trip): implement TripService.createTrip with BR-001..003 validation (FR-012)"`

---

### Task 3: `TripController` (`POST /api/trips`)

**Files:**
- Create: `backend/src/main/java/com/backend/trip/controller/TripController.java`
- Test: `backend/src/test/java/com/backend/trip/controller/TripControllerCreateTest.java`

**Interfaces:**
- Produces: `POST /api/trips` -> `201 Created` (`TripResponse`), `400 ERR-001`, `401 ERR-004`, `404 ERR-002`.

- [ ] **Step 1: Write failing `TripControllerCreateTest`**
  Test `201 Created` with `JwtPrincipal`, `401 ERR-004` without token, `400 ERR-001` for `budget <= 0`, `numberOfPeople < 1`, or `endDate < startDate`.
- [ ] **Step 2: Run `.\gradlew.bat test --tests com.backend.trip.controller.TripControllerCreateTest`**
  Expected: FAIL.
- [ ] **Step 3: Implement `TripController.createTrip`**
- [ ] **Step 4: Run `.\gradlew.bat test`**
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(trip): expose POST /api/trips endpoint (FR-012)"`

---

### Task 4: Frontend `trip-api.ts` & 3-Step `TripBuilderPage.tsx`

**Files:**
- Create: `frontend/src/services/trip-api.ts`
- Create: `frontend/src/pages/TripBuilderPage.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`
- Modify: `frontend/src/App.tsx`

**Interfaces:**
- Consumes: `apiClient`, `destinationApi`, `formatCurrencyVND`, `useI18n()`.
- Produces: `tripApi.createTrip`, `<TripBuilderPage />` at `/trips/new`.

- [ ] **Step 1: Add `tripBuilder.*` keys to `vi.ts` and `en.ts`**
- [ ] **Step 2: Create `trip-api.ts`** with `TripResponse`, `CreateTripPayload`, `createTrip`.
- [ ] **Step 3: Implement `TripBuilderPage.tsx` and wire `/trips/new` in `App.tsx`**
  3-step wizard with `?destinationId=` prefill, client validation (`endDate >= startDate`, `budget > 0`, `numberOfPeople >= 1`), solo/couple/group presets, accessible stepper, and redirect to `/trips/:id`.
- [ ] **Step 4: Verify Frontend**
  Run `npm run typecheck`, `npm run lint`, `npm run build` in `frontend/`.
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(frontend): add 3-step TripBuilderPage and trip-api client (FR-012)"`
