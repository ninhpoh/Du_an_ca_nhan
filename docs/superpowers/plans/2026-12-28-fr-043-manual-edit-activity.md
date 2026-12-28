# FR-043: Manual Edit Activity Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement manual CRUD + reorder endpoints for itinerary activities (`POST`, `PUT`, `DELETE`, `PATCH /reorder`) with `409 ERR-009` conflict checks, transactional cost recalculation + `ItineraryVersion` snapshots (`BR-007`, `BR-009`), and Frontend edit/add/delete/reorder UI.

**Architecture:** `ManualActivityService` enforces ownership (`BR-008`), delegates time validation (`BR-004..006`, `BR-013`, `ERR-009`) to `DailyScheduleValidator`, recalculates `itinerary.total_estimated_cost` (`BR-007`), and records a version snapshot via `ItineraryVersionService` (`BR-009`) in a single `@Transactional` boundary.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring Data JPA, MySQL, JUnit 5 + Mockito + MockMvc, React 19, TypeScript, `@dnd-kit/sortable`, `useI18n()`.

**Spec:** [2026-12-28-fr-043-manual-edit-activity-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-043-manual-edit-activity-design.md)

## Global Constraints

- Enforce `BR-004..006` (`409 ERR-009` on time overlap), `BR-007`, `BR-008` (`403 ERR-003`), `BR-009` (atomic version snapshot), `BR-013`, `BR-015`.
- Keyboard/touch accessibility (`AGENTS.md` §8): keep `MoveUp`/`MoveDown` controls alongside `dnd-kit` drag-and-drop.

## Review Focus

- **Self-overlap exclusion on update:** Updating an activity's description or shifting its time by 15 minutes must exclude its own `activityId` from conflict detection (Task 1).
- **Cross-trip ID tampering:** Modifying `activityId` that does not belong to `tripId` must be rejected with `404 ERR-002` or `403 ERR-003` (Task 1 & Task 2).
- **Atomic version + cost update:** Every add/edit/delete/reorder increments `current_version` and writes `itinerary_version` in the same transaction (Task 1).

---

### Task 1: `ManualActivityService` & Request/Response DTOs

**Files:**
- Create: `backend/src/main/java/com/backend/itinerary/dto/ActivityUpsertRequest.java`
- Create: `backend/src/main/java/com/backend/itinerary/dto/ReorderActivitiesRequest.java`
- Create: `backend/src/main/java/com/backend/itinerary/service/ManualActivityService.java`
- Test: `backend/src/test/java/com/backend/itinerary/service/ManualActivityServiceTest.java`

- [ ] **Step 1: Write failing `ManualActivityServiceTest`**
  Test: (1) add activity succeeds, recalculates `totalEstimatedCost`, creates version snapshot; (2) overlapping time throws `ScheduleConflictException` (`409 ERR-009`); (3) update same activity without conflict succeeds; (4) delete activity updates `totalEstimatedCost` and creates snapshot; (5) non-owner throws `ForbiddenException` (`403 ERR-003`).
- [ ] **Step 2: Run test to verify failure**
  Run: `.\gradlew.bat test --tests com.backend.itinerary.service.ManualActivityServiceTest` -> FAIL.
- [ ] **Step 3: Implement DTOs and `@Transactional` `ManualActivityService`**.
- [ ] **Step 4: Run test to verify pass** -> PASS.

---

### Task 2: Controller Endpoints (`POST`, `PUT`, `DELETE`, `PATCH /reorder`)

**Files:**
- Modify: `backend/src/main/java/com/backend/itinerary/controller/ItineraryController.java`
- Test: `backend/src/test/java/com/backend/itinerary/controller/ItineraryControllerTest.java`

- [ ] **Step 1: Add MockMvc tests** for `POST .../activities`, `PUT .../activities/{activityId}`, `DELETE .../activities/{activityId}`, `PATCH .../activities/reorder` (`400 ERR-001`, `401 ERR-004`, `403 ERR-003`, `409 ERR-009`, `200`/`201`).
- [ ] **Step 2: Implement controller endpoints** and run `.\gradlew.bat test --tests com.backend.itinerary.controller.ItineraryControllerTest` -> PASS.

---

### Task 3: Frontend Activity Form, Delete Confirm & Reorder Persistence

**Files:**
- Modify: `frontend/src/services/itinerary-api.ts`
- Modify: `frontend/src/features/itinerary/ItineraryPlanner.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`, `frontend/src/i18n/locales/en.ts`

- [ ] **Step 1: Add `addActivity`, `updateActivity`, `deleteActivity`, `reorderActivities` to `itinerary-api.ts`**.
- [ ] **Step 2: Add accessible Activity Edit/Create form, delete confirmation, `409 ERR-009` conflict alert, and persisted `MoveUp`/`MoveDown` + `dnd-kit` reorder in `ItineraryPlanner.tsx`**.
- [ ] **Step 3: Verify build**
  Run: `npm run build` (in `frontend/`) -> PASS.
