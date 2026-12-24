# CORE-01: Database Schema, Flyway Migration & Environment Profiles Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Configure Flyway database migrations, `dev`/`test`/`prod` Spring profiles, and the initial 13-table schema (`V1__init_schema.sql`) in `backend/` so `BackendApplicationTests` boots and passes without a local MySQL server.

**Architecture:** Split `application.yaml` into shared config plus `application-dev.yaml` (local MySQL 8), `application-test.yaml` (H2 in-memory `MODE=MySQL`), and `application-prod.yaml` (strict env vars). Translate `docs/diagrams/ai_travel_planner.dbml` into `V1__init_schema.sql` with `user` renamed to `app_user` and `ai_conversation`/`ai_message` ordered before `itinerary_version`. Keep root package `com.backend` unchanged per approved Spec.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Gradle, Flyway (`spring-boot-starter-flyway`, `flyway-mysql`), H2 (`MODE=MySQL`), MySQL 8.x.

**Spec:** [2026-12-24-core-01-db-migration-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-24-core-01-db-migration-design.md)

## Global Constraints

- Keep root package `com.backend` unchanged (no package refactoring).
- Rename `user` table to `app_user` everywhere in `V1__init_schema.sql`.
- Store timestamps in UTC (`spring.jpa.properties.hibernate.jdbc.time_zone: UTC`) and money as `DECIMAL(15,2)`.
- Never commit real credentials or secrets in `application*.yaml` or `.env.example`; `application-prod.yaml` must have no default credential values.
- Do not create JPA `@Entity` classes, Spring Data repositories, or seed data (`V2__seed_data.sql`) in this plan.

## Review Focus

- H2 `MODE=MySQL` rejecting MySQL-specific `ENGINE=`/`COLLATE=` clauses in `V1__init_schema.sql` — omit table-level engine/charset options and verify in Task 2.
- Foreign key creation order failing when `itinerary_version.ai_message_id` references `ai_message.id` — create `ai_conversation` and `ai_message` before `itinerary_version` in Task 2.
- `application-prod.yaml` accidentally falling back to default `localhost`/`root` credentials — enforce `${DB_URL}`, `${DB_USERNAME}`, `${DB_PASSWORD}` without defaults in Task 1.
- `BackendApplicationTests` failing when no local MySQL server is running — annotate with `@ActiveProfiles("test")` in Task 1.
- Missing or misnamed tables from `ai_travel_planner.dbml` — assert all 13 expected table names exist in `INFORMATION_SCHEMA.TABLES` in Task 2.

---

### Task 1: Dependencies & Environment Profiles (`dev` / `test` / `prod`)

**Files:**
- Modify: `backend/build.gradle`
- Modify: `backend/src/main/resources/application.yaml`
- Create: `backend/src/main/resources/application-dev.yaml`
- Create: `backend/src/main/resources/application-test.yaml`
- Create: `backend/src/main/resources/application-prod.yaml`
- Modify: `backend/.env.example`
- Modify: `backend/src/test/java/com/backend/BackendApplicationTests.java`

**Interfaces:**
- Produces: Active `test` profile with H2 (`MODE=MySQL`) and Flyway enabled, allowing `@SpringBootTest` with `@ActiveProfiles("test")` to boot without local MySQL.

- [ ] **Step 1: Activate `test` profile on `BackendApplicationTests`**

Update `backend/src/test/java/com/backend/BackendApplicationTests.java` to add `@ActiveProfiles("test")` on `BackendApplicationTests`.

- [ ] **Step 2: Run `BackendApplicationTests` to verify it fails before datasource/profile setup**

Run: `.\gradlew.bat test --tests com.backend.BackendApplicationTests` (in `backend/`)
Expected: FAIL because no datasource URL/driver is configured in `application.yaml`.

- [ ] **Step 3: Add Flyway and H2 dependencies in `backend/build.gradle`**

Add to `dependencies` in `backend/build.gradle`:
- `implementation 'org.springframework.boot:spring-boot-starter-flyway'`
- `implementation 'org.flywaydb:flyway-mysql'`
- `testRuntimeOnly 'com.h2database:h2'`

- [ ] **Step 4: Configure shared and profile-specific YAML files**

Update `backend/src/main/resources/application.yaml`:
- Keep `spring.application.name: backend` and all existing `stadia.geocoding.*` properties.
- Add `spring.profiles.active: ${SPRING_PROFILES_ACTIVE:dev}`
- Add `spring.jpa.open-in-view: false`
- Add `spring.jpa.properties.hibernate.jdbc.time_zone: UTC`
- Add `spring.flyway.enabled: true` and `spring.flyway.locations: classpath:db/migration`

Create `backend/src/main/resources/application-dev.yaml`:
- `spring.datasource.url: ${DB_URL:jdbc:mysql://localhost:3306/ai_travel_planner?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC}`
- `spring.datasource.username: ${DB_USERNAME:root}`
- `spring.datasource.password: ${DB_PASSWORD:}`
- `spring.datasource.driver-class-name: com.mysql.cj.jdbc.Driver`
- `spring.jpa.hibernate.ddl-auto: validate`

Create `backend/src/main/resources/application-test.yaml`:
- `spring.datasource.url: jdbc:h2:mem:travelplanner;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1`
- `spring.datasource.username: sa`
- `spring.datasource.password:` (empty)
- `spring.datasource.driver-class-name: org.h2.Driver`
- `spring.jpa.hibernate.ddl-auto: validate`
- `spring.flyway.enabled: true`

Create `backend/src/main/resources/application-prod.yaml`:
- `spring.datasource.url: ${DB_URL}`
- `spring.datasource.username: ${DB_USERNAME}`
- `spring.datasource.password: ${DB_PASSWORD}`
- `spring.datasource.driver-class-name: com.mysql.cj.jdbc.Driver`
- `spring.jpa.hibernate.ddl-auto: validate`

- [ ] **Step 5: Document DB env vars in `backend/.env.example`**

Add `SPRING_PROFILES_ACTIVE=dev`, `DB_URL=`, `DB_USERNAME=`, `DB_PASSWORD=` placeholders to `backend/.env.example`.

- [ ] **Step 6: Run `.\gradlew.bat test` to verify Spring context boots on H2**

Run: `.\gradlew.bat test` (in `backend/`)
Expected: PASS (all existing tests + `BackendApplicationTests.contextLoads()` pass without MySQL local).

- [ ] **Step 7: Commit**

```bash
git add backend/build.gradle backend/.env.example backend/src/main/resources/application*.yaml backend/src/test/java/com/backend/BackendApplicationTests.java
git commit -m "chore(backend): configure Flyway, H2 test DB, and dev/test/prod profiles (CORE-01)"
```

---

### Task 2: Initial Flyway Schema (`V1__init_schema.sql`) & Migration Verification

**Files:**
- Create: `backend/src/main/resources/db/migration/V1__init_schema.sql`
- Modify: `backend/src/test/java/com/backend/BackendApplicationTests.java`

**Interfaces:**
- Consumes: Flyway + H2 `test` profile from Task 1.
- Produces: All 13 database tables (`app_user`, `user_preference`, `destination`, `place`, `trip`, `trip_member`, `itinerary`, `itinerary_day`, `activity`, `ai_conversation`, `ai_message`, `itinerary_version`, `expense`) with PKs, FKs, unique constraints, and indexes.

- [ ] **Step 1: Add failing schema verification test in `BackendApplicationTests.java`**

Add `shouldCreateAllSchemaTablesViaFlyway()` in `backend/src/test/java/com/backend/BackendApplicationTests.java` injecting `JdbcTemplate` (or `DataSource`) and asserting that `INFORMATION_SCHEMA.TABLES` in the `PUBLIC` schema contains all 13 lowercase table names:
`app_user`, `user_preference`, `destination`, `place`, `trip`, `trip_member`, `itinerary`, `itinerary_day`, `activity`, `itinerary_version`, `expense`, `ai_conversation`, `ai_message`.

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat test --tests com.backend.BackendApplicationTests` (in `backend/`)
Expected: FAIL because `V1__init_schema.sql` does not exist yet.

- [ ] **Step 3: Create `backend/src/main/resources/db/migration/V1__init_schema.sql`**

Implement the 13-table DDL from `docs/diagrams/ai_travel_planner.dbml` and Spec §5.3:
- Rename `user` -> `app_user`.
- Create `ai_conversation` and `ai_message` before `itinerary_version` so `itinerary_version.ai_message_id` FK resolves.
- Use `BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY`, `DECIMAL(15,2)` for money, `DATETIME(6)` for timestamps, `JSON` for `ai_message.proposed_changes` and `itinerary_version.snapshot`, and exact `ON DELETE` rules (`CASCADE`, `RESTRICT`, `SET NULL`) and indexes from DBML.
- Omit MySQL-specific `ENGINE=`/`COLLATE=` table options so DDL executes cleanly on both MySQL 8 and H2 `MODE=MySQL`.

- [ ] **Step 4: Run full test suite to verify migration and all tests pass**

Run: `.\gradlew.bat test` (in `backend/`)
Expected: PASS (`BackendApplicationTests`, `StadiaGeocodingClientTest`, `PlaceControllerTest`, `PlaceVerificationServiceTest` all pass).

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/resources/db/migration/V1__init_schema.sql backend/src/test/java/com/backend/BackendApplicationTests.java
git commit -m "feat(db): add V1__init_schema.sql Flyway migration from DBML (CORE-01)"
```

---

### Task 3: Final Build Verification & Spec Alignment Check

**Files:**
- Modify: `docs/diagrams/ai_travel_planner.dbml` (optional note update if needed; only if out-of-sync)

- [ ] **Step 1: Run full Gradle clean test & build**

Run: `.\gradlew.bat clean test build` (in `backend/`)
Expected: `BUILD SUCCESSFUL` with 0 test failures.

- [ ] **Step 2: Review `git diff` against Global Constraints**

Run: `git status` and `git diff`
Verify:
- Root package `com.backend` is untouched.
- No real secrets or passwords in `application*.yaml` or `.env.example`.
- No JPA entities, repositories, or unrelated files modified.
