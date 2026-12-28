# FR-008: Destination Detail Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement destination detail endpoint (`GET /api/destinations/{id}`) with associated `place` records and the Frontend `/destinations/:id` page with `MapView`.

**Architecture:** Backend adds `Place` JPA entity & `PlaceRepository` mapped to `V1__init_schema.sql`, extends `DestinationService` and `DestinationController` with `getDetail(id)` returning `404 ERR-002` when missing. Frontend extends `destination-api.ts`, creates `DestinationDetailPage.tsx` reusing `MapView` and `formatCurrencyVND`, and registers `/destinations/:id` in `App.tsx`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring Data JPA, JUnit 5 + MockMvc, React 19, TypeScript, React Leaflet (`MapView`), `wouter`.

**Spec:** [2026-12-28-fr-008-destination-detail-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-008-destination-detail-design.md)

## Global Constraints

- Depends on FR-007 (`Destination`, `DestinationRepository`, `DestinationService`, `DestinationController`).
- Keep `place` table columns from `V1__init_schema.sql` unchanged.
- Never crash `MapView` when `latitude` or `longitude` is null; render a fallback state instead.

## Review Focus

- **404 handling (`ERR-002`):** Missing destination ID throws `ResourceNotFoundException` and returns `404 ERR-002` (verified in Task 2).
- **Verified badge distinction:** Places render `isVerified` status clearly without relying on color alone (`AGENTS.md` §8) (verified in Task 3).

---

### Task 1: `Place` Entity, `PlaceRepository` & Sample Places Seed

**Files:**
- Create: `backend/src/main/java/com/backend/place/entity/Place.java`
- Create: `backend/src/main/java/com/backend/place/repository/PlaceRepository.java`
- Create: `backend/src/main/resources/db/migration/V3__seed_vietnam_places.sql`
- Test: `backend/src/test/java/com/backend/place/repository/PlaceRepositoryTest.java`

**Interfaces:**
- Produces: `PlaceRepository.findByDestinationIdOrderByIsVerifiedDescNameAsc(Long destinationId)`.

- [ ] **Step 1: Write failing `PlaceRepositoryTest`**
  Test querying places by `destinationId` ordered with verified places first.
- [ ] **Step 2: Run `.\gradlew.bat test --tests com.backend.place.repository.PlaceRepositoryTest`**
  Expected: FAIL.
- [ ] **Step 3: Implement `Place`, `PlaceRepository`, and `V3__seed_vietnam_places.sql`**
- [ ] **Step 4: Run `.\gradlew.bat test --tests com.backend.place.repository.PlaceRepositoryTest`**
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(place): add Place entity, repository, and sample places seed (FR-008)"`

---

### Task 2: `DestinationService.getDetail` & `GET /api/destinations/{id}`

**Files:**
- Create: `backend/src/main/java/com/backend/destination/dto/PlaceSummaryDto.java`
- Create: `backend/src/main/java/com/backend/destination/dto/DestinationDetailDto.java`
- Modify: `backend/src/main/java/com/backend/destination/service/DestinationService.java`
- Modify: `backend/src/main/java/com/backend/destination/controller/DestinationController.java`
- Test: `backend/src/test/java/com/backend/destination/controller/DestinationControllerDetailTest.java`

**Interfaces:**
- Consumes: `DestinationRepository.findById`, `PlaceRepository.findByDestinationIdOrderByIsVerifiedDescNameAsc`.
- Produces: `GET /api/destinations/{id}` -> `200 OK` (`DestinationDetailDto`), `404 ERR-002`.

- [ ] **Step 1: Write failing `DestinationControllerDetailTest`**
  Test `200 OK` with places list, `404 ERR-002` when destination does not exist, and `401 ERR-004` without token.
- [ ] **Step 2: Run `.\gradlew.bat test --tests com.backend.destination.controller.DestinationControllerDetailTest`**
  Expected: FAIL.
- [ ] **Step 3: Implement DTOs, `DestinationService.getDetail`, and `DestinationController.getDetail`**
- [ ] **Step 4: Run `.\gradlew.bat test`**
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(destination): add GET /api/destinations/{id} detail endpoint (FR-008)"`

---

### Task 3: Frontend `DestinationDetailPage.tsx` & Route

**Files:**
- Modify: `frontend/src/services/destination-api.ts`
- Create: `frontend/src/pages/DestinationDetailPage.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`
- Modify: `frontend/src/App.tsx`

**Interfaces:**
- Consumes: `destinationApi.getDestinationDetail`, `MapView`, `formatCurrencyVND`, `useI18n()`.
- Produces: `<DestinationDetailPage />` at `/destinations/:id`.

- [ ] **Step 1: Add `destinationDetail.*` keys to `vi.ts` and `en.ts`**
- [ ] **Step 2: Add `getDestinationDetail(id)` to `destination-api.ts`**
- [ ] **Step 3: Implement `DestinationDetailPage.tsx` and wire `/destinations/:id` in `App.tsx`**
  Render hero, CTA to `/trips/new?destinationId=:id`, `MapView` (guarded against null coordinates), places list with `isVerified` badge, loading/404/error states.
- [ ] **Step 4: Verify Frontend**
  Run `npm run typecheck`, `npm run lint`, `npm run build` in `frontend/`.
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(frontend): add DestinationDetailPage with MapView (FR-008)"`
