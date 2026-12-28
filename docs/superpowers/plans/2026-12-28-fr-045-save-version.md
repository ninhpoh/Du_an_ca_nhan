# FR-045: Save & Restore Itinerary Version Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement `ItineraryVersionService` (automatic snapshots for `FR-018`/`FR-043`, manual version save, paginated history list, and non-destructive restore) plus Frontend version history drawer.

**Architecture:** `ItineraryVersionService` serializes `ItinerarySnapshotDto` to `itinerary_version.snapshot` JSON, increments `itinerary.current_version` atomically inside `@Transactional`, exposes `GET /versions`, `POST /versions`, and `POST /versions/{versionId}/restore` with ownership checks (`BR-008`), and wires into `ItineraryPlanner.tsx`.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring Data JPA, Jackson, MySQL, JUnit 5 + Mockito + MockMvc, React 19, TypeScript, `useI18n()`, `formatDate`.

**Spec:** [2026-12-28-fr-045-save-version-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-045-save-version-design.md)

## Global Constraints

- Reuse `itinerary_version` table from `V1__init_schema.sql` (`uq_itinerary_version_number`).
- Enforce `BR-008` (ownership check -> `403 ERR-003`), `BR-009` (non-destructive history; restore creates a new version).
- Paginate version history queries (`Pageable`) per `AGENTS.md` §15.

## Review Focus

- **Non-destructive restore:** Restoring v2 when at v5 creates v6 from v2's snapshot without deleting v3..v5 (Task 1).
- **Cross-trip version access:** Requesting or restoring `versionId` belonging to another trip/user returns `404 ERR-002` or `403 ERR-003` (Task 1 & Task 2).
- **Snapshot integrity:** Restored activities retain `place_id`, `start_time`, `end_time`, `estimated_cost`, and recalculate `total_estimated_cost` (Task 1).

---

### Task 1: `ItineraryVersionEntity`, `ItineraryVersionRepository` & `ItineraryVersionService`

**Files:**
- Create: `backend/src/main/java/com/backend/itinerary/entity/ItineraryVersionEntity.java`
- Create: `backend/src/main/java/com/backend/itinerary/repository/ItineraryVersionRepository.java`
- Create: `backend/src/main/java/com/backend/itinerary/dto/ItinerarySnapshotDto.java`
- Create: `backend/src/main/java/com/backend/itinerary/dto/ItineraryVersionSummaryDto.java`
- Create: `backend/src/main/java/com/backend/itinerary/dto/SaveVersionRequest.java`
- Create: `backend/src/main/java/com/backend/itinerary/service/ItineraryVersionService.java`
- Test: `backend/src/test/java/com/backend/itinerary/service/ItineraryVersionServiceTest.java`

- [ ] **Step 1: Write failing `ItineraryVersionServiceTest`**
  Test: (1) `createSnapshot` increments `currentVersion` and serializes JSON snapshot; (2) `listVersions` returns paginated descending versions and rejects non-owner (`403 ERR-003`); (3) `restoreVersion` replaces days/activities from snapshot and creates a new `versionNumber = currentVersion + 1`; (4) `versionId` from different itinerary throws `ResourceNotFoundException` (`404 ERR-002`).
- [ ] **Step 2: Run test to verify failure**
  Run: `.\gradlew.bat test --tests com.backend.itinerary.service.ItineraryVersionServiceTest` -> FAIL.
- [ ] **Step 3: Implement entity, repository, DTOs, and `@Transactional` `ItineraryVersionService`**.
- [ ] **Step 4: Run test to verify pass** -> PASS.

---

### Task 2: Version Endpoints in `ItineraryController`

**Files:**
- Modify: `backend/src/main/java/com/backend/itinerary/controller/ItineraryController.java`
- Test: `backend/src/test/java/com/backend/itinerary/controller/ItineraryControllerTest.java`

- [ ] **Step 1: Add MockMvc tests** for `GET /api/trips/{tripId}/itinerary/versions`, `POST /api/trips/{tripId}/itinerary/versions`, and `POST /api/trips/{tripId}/itinerary/versions/{versionId}/restore` (`401`, `403`, `404`, `200`/`201`).
- [ ] **Step 2: Implement controller endpoints** and run `.\gradlew.bat test --tests com.backend.itinerary.controller.ItineraryControllerTest` -> PASS.

---

### Task 3: Frontend Save Version & History Drawer

**Files:**
- Modify: `frontend/src/services/itinerary-api.ts`
- Modify: `frontend/src/features/itinerary/ItineraryPlanner.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`, `frontend/src/i18n/locales/en.ts`

- [ ] **Step 1: Add `listVersions`, `saveVersion`, `restoreVersion` to `itinerary-api.ts`**.
- [ ] **Step 2: Add "Lưu phiên bản" action and "Lịch sử phiên bản" drawer** with `formatDate` and restore confirmation in `ItineraryPlanner.tsx`.
- [ ] **Step 3: Verify build**
  Run: `npm run build` (in `frontend/`) -> PASS.
