# FR-007: Search Destination Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement hybrid destination search (`GET /api/destinations`) combining MySQL `destination` table (Vietnam-first seed) with `StadiaGeocodingClient`, and build the Frontend `/explore` page (`UI-005`).

**Architecture:** Backend adds Flyway `V2__seed_vietnam_destinations.sql`, `Destination` JPA entity, `DestinationRepository`, `DestinationService` (with graceful degradation if Stadia fails), and `DestinationController`. Frontend adds `destination-api.ts` and `ExplorePage.tsx` wired to `/explore` in `App.tsx`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring Data JPA, Flyway, `StadiaGeocodingClient`, JUnit 5 + MockMvc, React 19, TypeScript, Tailwind CSS, `wouter`.

**Spec:** [2026-12-28-fr-007-search-destination-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-007-search-destination-design.md)

## Global Constraints

- `OPEN-002`: Seed Vietnam destinations first while keeping `country` nullable/extensible for international destinations.
- `OPEN-006`: Combine DB `destination` + `StadiaGeocodingClient`; never fail the entire search if Stadia throws `GeocodingException` (set `externalDegraded = true`).
- Keep `PlaceController` (`/api/places/search`) intact.
- Do not hardcode UI strings; use `useI18n()`.

## Review Focus

- **Graceful Stadia degradation (`ERR-007`):** When `StadiaGeocodingClient.search()` throws `GeocodingException`, `DestinationService` logs a warning, returns DB results, and sets `externalDegraded: true` (verified in Task 2).
- **Pagination & validation:** `page < 0` or `size < 1 || size > 50` returns `400 ERR-001` (verified in Task 3).
- **Frontend states & accessibility:** `/explore` handles loading, empty, error, `externalDegraded` banner, and image `alt`/fallback (verified in Task 4).

---

### Task 1: `Destination` Entity, Repository & Vietnam Seed Migration

**Files:**
- Create: `backend/src/main/resources/db/migration/V2__seed_vietnam_destinations.sql`
- Create: `backend/src/main/java/com/backend/destination/entity/Destination.java`
- Create: `backend/src/main/java/com/backend/destination/repository/DestinationRepository.java`
- Test: `backend/src/test/java/com/backend/destination/repository/DestinationRepositoryTest.java`

**Interfaces:**
- Produces: `DestinationRepository.searchByKeyword(String q, String country, Pageable pageable)`.

- [ ] **Step 1: Write failing `DestinationRepositoryTest`**
  Test case-insensitive keyword matching on `name`, `region`, `country` and optional `country` filter with `Pageable`.
- [ ] **Step 2: Run `.\gradlew.bat test --tests com.backend.destination.repository.DestinationRepositoryTest`**
  Expected: FAIL.
- [ ] **Step 3: Create `V2__seed_vietnam_destinations.sql` (8–10 Vietnam destinations with coordinates) and implement `Destination` + `DestinationRepository`**
- [ ] **Step 4: Run `.\gradlew.bat test --tests com.backend.destination.repository.DestinationRepositoryTest`**
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(destination): add Destination entity, repository, and Vietnam seed (FR-007)"`

---

### Task 2: `DestinationService` (Hybrid DB + Stadia)

**Files:**
- Create: `backend/src/main/java/com/backend/destination/dto/DestinationSummaryDto.java`
- Create: `backend/src/main/java/com/backend/destination/dto/DestinationSearchResponse.java`
- Create: `backend/src/main/java/com/backend/destination/service/DestinationService.java`
- Test: `backend/src/test/java/com/backend/destination/service/DestinationServiceTest.java`

**Interfaces:**
- Consumes: `DestinationRepository`, `StadiaGeocodingClient`.
- Produces: `DestinationService.search(String q, String country, int page, int size) -> DestinationSearchResponse`.

- [ ] **Step 1: Write failing `DestinationServiceTest`**
  Test: (1) blank `q` returns DB page without calling Stadia; (2) `q` >= 2 chars merges non-duplicate Stadia results with `source="STADIA"`; (3) `GeocodingException` from Stadia returns DB results with `externalDegraded=true`.
- [ ] **Step 2: Run `.\gradlew.bat test --tests com.backend.destination.service.DestinationServiceTest`**
  Expected: FAIL.
- [ ] **Step 3: Implement DTOs and `DestinationService`**
- [ ] **Step 4: Run `.\gradlew.bat test --tests com.backend.destination.service.DestinationServiceTest`**
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(destination): add hybrid DestinationService with Stadia fallback (FR-007)"`

---

### Task 3: `DestinationController` (`GET /api/destinations`)

**Files:**
- Create: `backend/src/main/java/com/backend/destination/controller/DestinationController.java`
- Test: `backend/src/test/java/com/backend/destination/controller/DestinationControllerTest.java`

**Interfaces:**
- Produces: `GET /api/destinations` -> `200 OK` (`DestinationSearchResponse`), `400 ERR-001`, `401 ERR-004`.

- [ ] **Step 1: Write failing `DestinationControllerTest`**
  Test unauthenticated `401 ERR-004`, authenticated `200 OK`, and invalid `page`/`size` `400 ERR-001`.
- [ ] **Step 2: Run `.\gradlew.bat test --tests com.backend.destination.controller.DestinationControllerTest`**
  Expected: FAIL.
- [ ] **Step 3: Implement `DestinationController`** (`@Validated`, `@Min(0) page`, `@Min(1) @Max(50) size`).
- [ ] **Step 4: Run `.\gradlew.bat test`**
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(destination): expose GET /api/destinations search endpoint (FR-007)"`

---

### Task 4: Frontend `destination-api.ts` & `ExplorePage.tsx`

**Files:**
- Create: `frontend/src/services/destination-api.ts`
- Create: `frontend/src/pages/ExplorePage.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`
- Modify: `frontend/src/App.tsx`

**Interfaces:**
- Consumes: `apiClient`, `useI18n()`.
- Produces: `destinationApi.searchDestinations(...)`, `<ExplorePage />` at `/explore`.

- [ ] **Step 1: Add `explore.*` keys to `vi.ts` and `en.ts`**
- [ ] **Step 2: Create `destination-api.ts`**
- [ ] **Step 3: Implement `ExplorePage.tsx` and wire `/explore` in `App.tsx`**
  Include debounced search input, country filter, loading skeleton, empty state, error retry, degraded notice, and CTA links to `/destinations/:id` and `/trips/new`.
- [ ] **Step 4: Verify Frontend**
  Run `npm run typecheck`, `npm run lint`, `npm run build` in `frontend/`.
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(frontend): add ExplorePage and destination search client (FR-007)"`
