# FR-020: Place Recommendation & Verification Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Persist AI-recommended places in `place` table with `BR-014` verification via existing `PlaceVerificationService` and `StadiaGeocodingClient`, graceful `ERR-007` fallback, and Frontend unverified-place badge.

**Architecture:** `PlacePersistenceService` deduplicates by `(destination_id, name)` / `external_ref`, delegates coordinate/name verification to `PlaceVerificationService`, sets `is_verified` accordingly (never failing itinerary generation on `GeocodingException` `ERR-007`), and exposes verified/unverified flags in activity DTOs.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring Data JPA, MySQL, JUnit 5 + Mockito, React 19, TypeScript, `useI18n()`.

**Spec:** [2026-12-28-fr-020-place-recommendation-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-020-place-recommendation-design.md)

## Global Constraints

- Reuse existing `PlaceVerificationService`, `StadiaGeocodingClient`, and `VerifiablePlace` in `com.backend.place` without breaking `PlaceControllerTest`.
- Enforce `BR-014`: never mark `is_verified = true` without Stadia match within `verificationThresholdKm`.
- Enforce `ERR-007`: Stadia outage/timeout must degrade gracefully to `is_verified = false`.
- Automated tests MUST mock `StadiaGeocodingClient` (never call live Stadia API).

## Review Focus

- **Unverified place handling (`BR-014`):** AI-hallucinated place with no Stadia match is saved with `is_verified = false` and surfaced with a clear non-color-only badge in UI (Task 1 & Task 2).
- **Stadia outage (`ERR-007`):** `GeocodingException` from `StadiaGeocodingClient` does not abort itinerary save (Task 1).
- **Deduplication:** Re-suggesting the same verified place under the same destination reuses the existing `place` row (Task 1).

---

### Task 1: `PlaceEntity`, `PlaceRepository` & `PlacePersistenceService`

**Files:**
- Create: `backend/src/main/java/com/backend/place/entity/PlaceEntity.java`
- Create: `backend/src/main/java/com/backend/place/repository/PlaceRepository.java`
- Create: `backend/src/main/java/com/backend/place/service/PlacePersistenceService.java`
- Test: `backend/src/test/java/com/backend/place/service/PlacePersistenceServiceTest.java`

**Interfaces:**
- `PlaceEntity resolveOrCreatePlace(Long destinationId, String destinationName, AiPlaceCandidate candidate)`

- [ ] **Step 1: Write failing `PlacePersistenceServiceTest`**
  Test: (1) verified candidate sets `isVerified = true`; (2) unmatched candidate sets `isVerified = false` (`BR-014`); (3) `PlaceVerificationService` returning `false` on Stadia `ERR-007` still persists `place` with `isVerified = false`; (4) existing `(destinationId, name)` reuses row instead of duplicating.
- [ ] **Step 2: Run test to verify failure**
  Run: `.\gradlew.bat test --tests com.backend.place.service.PlacePersistenceServiceTest` -> FAIL.
- [ ] **Step 3: Implement `PlaceEntity`, `PlaceRepository`, and `PlacePersistenceService`** matching `V1__init_schema.sql` columns (`is_verified`, `external_ref`, `latitude`, `longitude`, etc.).
- [ ] **Step 4: Run test to verify pass**
  Run: `.\gradlew.bat test --tests com.backend.place.service.PlacePersistenceServiceTest` -> PASS.

---

### Task 2: Frontend Verification Badge in `ItineraryPlanner.tsx`

**Files:**
- Modify: `frontend/src/features/itinerary/ItineraryPlanner.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`, `frontend/src/i18n/locales/en.ts`

- [ ] **Step 1: Add `isVerified?: boolean` to activity place model and render accessible Badge (icon + i18n label)** when `isVerified === false`.
- [ ] **Step 2: Verify build**
  Run: `npm run build` (in `frontend/`) -> PASS.
