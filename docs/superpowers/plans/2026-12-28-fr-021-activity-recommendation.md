# FR-021: Activity Recommendation by Preferences Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Recommend preference-aware activities (with safe fallback when interests are empty) via `AiItineraryClient` and expose `POST /api/trips/{tripId}/itinerary/days/{dayId}/suggest-activities` as a non-mutating preview (`BR-010`).

**Architecture:** `ActivityRecommendationService` merges `Trip.travelStyle` and `UserPreference.interests` (with default fallback), passes existing day activities to avoid time conflicts (`BR-006`), validates AI JSON (`ERR-006`), verifies places (`BR-014`), and returns `List<ActivitySuggestionDto>` without mutating DB.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Jackson, JUnit 5 + Mockito + MockMvc, React 19, TypeScript, `api-client.ts`, `useI18n()`.

**Spec:** [2026-12-28-fr-021-activity-recommendation-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-021-activity-recommendation-design.md)

## Global Constraints

- Automated tests MUST mock `AiItineraryClient` and `PlaceVerificationService`.
- Enforce `BR-010` (preview only, no silent DB write), `BR-011` (`estimatedCost` marked estimated), `BR-014` (place verification), `ERR-005`, `ERR-006`.
- Handle empty `interests` gracefully (`AGENTS.md` §10).

## Review Focus

- **Empty preferences:** `interests == null` or blank uses balanced default interests without throwing (Task 1).
- **No silent mutation:** `suggest-activities` never writes `activity` or `itinerary_version` rows (Task 1 & Task 2).
- **Ownership check:** Non-owner gets `403 ERR-003` (Task 2).

---

### Task 1: `ActivityRecommendationService` & `AiItineraryClient.suggestActivities`

**Files:**
- Modify: `backend/src/main/java/com/backend/ai/client/AiItineraryClient.java`
- Modify: `backend/src/main/java/com/backend/ai/client/GeminiItineraryClient.java`
- Create: `backend/src/main/java/com/backend/itinerary/dto/SuggestActivitiesRequest.java`
- Create: `backend/src/main/java/com/backend/itinerary/dto/ActivitySuggestionDto.java`
- Create: `backend/src/main/java/com/backend/itinerary/service/ActivityRecommendationService.java`
- Test: `backend/src/test/java/com/backend/itinerary/service/ActivityRecommendationServiceTest.java`

- [ ] **Step 1: Write failing `ActivityRecommendationServiceTest`**
  Test: (1) empty `interests` falls back to default interests; (2) returns verified/unverified suggestions with `isEstimated = true`; (3) invalid AI schema throws `AiSchemaValidationException` (`ERR-006`); (4) non-owner throws `ForbiddenException` (`ERR-003`).
- [ ] **Step 2: Run test to verify failure**
  Run: `.\gradlew.bat test --tests com.backend.itinerary.service.ActivityRecommendationServiceTest` -> FAIL.
- [ ] **Step 3: Implement `suggestActivities` in `AiItineraryClient`/`GeminiItineraryClient` and `ActivityRecommendationService`**
- [ ] **Step 4: Run test to verify pass** -> PASS.

---

### Task 2: Controller Endpoint & Frontend Suggestion Drawer

**Files:**
- Modify: `backend/src/main/java/com/backend/itinerary/controller/ItineraryController.java`
- Test: `backend/src/test/java/com/backend/itinerary/controller/ItineraryControllerTest.java`
- Modify: `frontend/src/services/itinerary-api.ts`
- Modify: `frontend/src/features/itinerary/ItineraryPlanner.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`, `frontend/src/i18n/locales/en.ts`

- [ ] **Step 1: Add `POST /api/trips/{tripId}/itinerary/days/{dayId}/suggest-activities` in `ItineraryController`** + MockMvc test (`401`, `403`, `200`).
- [ ] **Step 2: Add `suggestActivities` in `itinerary-api.ts` and suggestion panel in `ItineraryPlanner.tsx`** with "Thêm vào lịch trình" action.
- [ ] **Step 3: Verify build**
  Run: `npm run build` (in `frontend/`) -> PASS.
