# FR-019: Daily Schedule (Split Itinerary by Day) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement deterministic daily schedule partitioning and validation (`ItineraryDay` 1..N matching `trip.start_date..end_date`, `BR-004..006`, `BR-013`, `ERR-009`) plus Frontend day-by-day grouping.

**Architecture:** `DailyScheduleValidator` and `DailyScheduleBuilder` in `com.backend.itinerary` normalize dates to trip timezone, verify 1..N day coverage (including 1-day trips), sort activities by `startTime`, and reject overlaps (`ERR-006` for AI, `409 ERR-009` for manual edits).

**Tech Stack:** Java 21, Spring Boot 4.2.0, JPA/MySQL, JUnit 5, React 19, TypeScript, `useI18n()`, `formatDate`.

**Spec:** [2026-12-28-fr-019-daily-schedule-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-fr-019-daily-schedule-design.md)

## Global Constraints

- Reuse `itinerary_day` and `activity` tables from `V1__init_schema.sql` without schema changes.
- Enforce `BR-004` (activity within trip dates), `BR-005` (`end_time > start_time`), `BR-006` (no overlap), `BR-013` (trip timezone).
- Support 1-day trips (`start_date == end_date`).

## Review Focus

- **1-day trip edge case:** `start_date == end_date` produces exactly 1 `ItineraryDay` with `dayNumber = 1` (Task 1).
- **Adjacent vs overlapping times:** `10:00–11:00` followed by `11:00–12:00` is valid (touching boundary allowed); `10:00–11:30` and `11:00–12:00` is rejected (Task 1).
- **Cross-midnight / out-of-range activity:** Activity outside `day.date` is rejected (Task 1).

---

### Task 1: `DailyScheduleValidator`, `DailyScheduleBuilder` & `ScheduleConflictException`

**Files:**
- Create: `backend/src/main/java/com/backend/common/exception/ScheduleConflictException.java`
- Modify: `backend/src/main/java/com/backend/common/exception/GlobalExceptionHandler.java`
- Create: `backend/src/main/java/com/backend/itinerary/service/DailyScheduleValidator.java`
- Create: `backend/src/main/java/com/backend/itinerary/service/DailyScheduleBuilder.java`
- Test: `backend/src/test/java/com/backend/itinerary/service/DailyScheduleValidatorTest.java`

**Interfaces:**
- `DailyScheduleValidator.validateDayActivities(LocalDate dayDate, List<ActivityTimeSlot> slots)`
- `DailyScheduleBuilder.buildDays(Trip trip, List<AiDayPayload> aiDays)` -> `List<ItineraryDay>`

- [ ] **Step 1: Write failing `DailyScheduleValidatorTest`**
  Test: (1) 1-day trip builds 1 day; (2) touching slots `10:00-11:00` & `11:00-12:00` pass; (3) overlapping slots throw `ScheduleConflictException` (`409 ERR-009`); (4) `endTime <= startTime` throws validation error (`BR-005`); (5) activity on wrong date throws validation error (`BR-004`).
- [ ] **Step 2: Run test to verify failure**
  Run: `.\gradlew.bat test --tests com.backend.itinerary.service.DailyScheduleValidatorTest` -> FAIL.
- [ ] **Step 3: Implement `ScheduleConflictException`, `GlobalExceptionHandler` (`409 ERR-009`), `DailyScheduleValidator`, and `DailyScheduleBuilder`**
- [ ] **Step 4: Run test to verify pass**
  Run: `.\gradlew.bat test --tests com.backend.itinerary.service.DailyScheduleValidatorTest` -> PASS.

---

### Task 2: Frontend Day Grouping & Empty-Day State

**Files:**
- Modify: `frontend/src/features/itinerary/ItineraryPlanner.tsx`
- Modify: `frontend/src/i18n/locales/vi.ts`, `frontend/src/i18n/locales/en.ts`

- [ ] **Step 1: Derive day period label (`Sáng`/`Trưa`/`Chiều`/`Tối`) from `startTime` using i18n keys** instead of hardcoded Vietnamese strings.
- [ ] **Step 2: Render day selector tabs + empty-day placeholder** when `day.activities.length === 0`.
- [ ] **Step 3: Verify build**
  Run: `npm run build` (in `frontend/`) -> PASS.
