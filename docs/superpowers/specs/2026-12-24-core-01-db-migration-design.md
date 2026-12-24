# CORE-01: Database Schema, Flyway Migration & Environment Profiles Design

**Date:** 2026-12-24  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`)  
**References:**
- `AGENTS.md` (§14 Naming, §15 Backend conventions, §17 Database conventions)
- `docs/diagrams/ai_travel_planner.dbml`
- `docs/srs/AI_Travel_Planner_SRS.md`

---

## 1. Intent & Why

Establish the foundational database schema, versioned migration pipeline, and environment-specific configuration profiles (`dev`, `test`, `prod`) for `backend/` before implementing authentication (`CORE-02`) and domain modules (`FR-xxx`).

Currently, `backend/src/main/resources/application.yaml` only configures `stadia.geocoding.*` and has no `datasource`, `jpa`, or profile separation. Adding Flyway migrations and `dev`/`test`/`prod` profiles ensures:
1. All 13 core tables from `ai_travel_planner.dbml` are created reproducibly via versioned SQL migrations.
2. `BackendApplicationTests` and automated tests can boot the full Spring context and verify migrations without requiring a local MySQL server or Docker.
3. Sensitive credentials in `dev`/`prod` are injected via environment variables, never committed to the repository.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **DB Migration Tool** | **Flyway** | SQL-first migrations under `src/main/resources/db/migration/`. |
| **Root Java Package** | **Keep `com.backend`** | Existing `com.backend.*` packages (`common`, `config`, `place`) remain unchanged to avoid unnecessary churn. |
| **User Table Name** | **`app_user`** | Renamed from `user` (per DBML note) to avoid SQL reserved keyword conflicts in H2 and MySQL queries. |
| **Test DB Strategy** | **H2 in MySQL mode** *(proposed call)* | `test` profile uses H2 in-memory (`MODE=MySQL`) for fast, zero-Docker test execution; `dev` and `prod` use MySQL 8.x. |

---

## 3. Approaches Considered

1. **Migration Tool: Flyway vs. Liquibase**
   - *Liquibase* provides XML/YAML/JSON changelogs and multi-DB abstraction, which adds verbosity when targeting MySQL only.
   - **Flyway (Selected):** Clean, reviewable pure MySQL DDL (`V1__init_schema.sql`), native Spring Boot integration, minimal boilerplate.
2. **Test Database: H2 MySQL Mode vs. Testcontainers**
   - *Testcontainers* runs real MySQL in Docker, giving 100% dialect fidelity at the cost of requiring Docker Desktop and slower test startup.
   - **H2 MySQL Mode (Selected):** Enables `.\gradlew.bat test` to run immediately in any local/CI environment without Docker, provided `V1__init_schema.sql` uses H2-compatible MySQL DDL (such as `app_user` instead of `user`).
3. **Root Package: `com.backend` vs. `com.travelplanner`**
   - **Keep `com.backend` (Selected):** Preserves existing code and tests without touching unrelated files.

---

## 4. Non-Goals (Out of Scope)

- Creating JPA `@Entity` classes or Spring Data `Repository` interfaces (deferred to `CORE-02` for `app_user` and individual `FR-xxx` tasks).
- Implementing JWT authentication, `SecurityConfig` changes, or `GlobalExceptionHandler` updates (`CORE-02`).
- Adding seed data (`V2__seed_data.sql`) or destructive migrations.

---

## 5. Architecture & Detailed Design

### 5.1. Dependencies (`backend/build.gradle`)

Add Flyway and H2 test dependencies compatible with Spring Boot `4.2.0`:
- `implementation 'org.springframework.boot:spring-boot-starter-flyway'`
- `implementation 'org.flywaydb:flyway-mysql'`
- `testRuntimeOnly 'com.h2database:h2'`

*(Note: Builder should verify exact artifact resolution with Spring Boot 4.2.0 / Gradle during implementation.)*

### 5.2. Environment Profiles (`backend/src/main/resources/`)

Split configuration into a shared base file and three profile-specific files:

1. **`application.yaml`** (shared):
   - `spring.application.name: backend`
   - `spring.profiles.active: ${SPRING_PROFILES_ACTIVE:dev}`
   - `spring.jpa.open-in-view: false`
   - `spring.jpa.properties.hibernate.jdbc.time_zone: UTC` (ensures UTC storage per `AGENTS.md` §17)
   - `spring.flyway.enabled: true`
   - `spring.flyway.locations: classpath:db/migration`
   - Existing `stadia.geocoding.*` properties preserved unchanged.

2. **`application-dev.yaml`** (local MySQL 8.x):
   - `spring.datasource.url: ${DB_URL:jdbc:mysql://localhost:3306/ai_travel_planner?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC}`
   - `spring.datasource.username: ${DB_USERNAME:root}`
   - `spring.datasource.password: ${DB_PASSWORD:}`
   - `spring.datasource.driver-class-name: com.mysql.cj.jdbc.Driver`
   - `spring.jpa.hibernate.ddl-auto: validate`

3. **`application-test.yaml`** (H2 in-memory MySQL mode):
   - `spring.datasource.url: jdbc:h2:mem:travelplanner;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1`
   - `spring.datasource.username: sa`
   - `spring.datasource.password:` *(empty)*
   - `spring.datasource.driver-class-name: org.h2.Driver`
   - `spring.jpa.hibernate.ddl-auto: validate`
   - `spring.flyway.enabled: true`

4. **`application-prod.yaml`** (production MySQL 8.x — strict env vars, no defaults for credentials):
   - `spring.datasource.url: ${DB_URL}`
   - `spring.datasource.username: ${DB_USERNAME}`
   - `spring.datasource.password: ${DB_PASSWORD}`
   - `spring.datasource.driver-class-name: com.mysql.cj.jdbc.Driver`
   - `spring.jpa.hibernate.ddl-auto: validate`

5. **`backend/.env.example`**:
   - Document `SPRING_PROFILES_ACTIVE=dev`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` alongside existing `STADIA_*` variables.

### 5.3. Initial Migration (`backend/src/main/resources/db/migration/V1__init_schema.sql`)

Translate all 13 tables from `docs/diagrams/ai_travel_planner.dbml` into MySQL/H2-compatible DDL:

1. **`app_user`** (renamed from `user`):
   - `id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY`
   - `full_name VARCHAR(150) NOT NULL`
   - `email VARCHAR(255) NOT NULL UNIQUE`
   - `password_hash VARCHAR(255) NOT NULL`
   - `status VARCHAR(30) NOT NULL`
   - `created_at DATETIME(6) NOT NULL`
   - `updated_at DATETIME(6) NOT NULL`
2. **`user_preference`**: `id`, `user_id` (`NOT NULL UNIQUE`, FK -> `app_user.id` `ON DELETE CASCADE`), `travel_style`, `interests`, `preferred_transport`, `default_currency`, `created_at`, `updated_at`.
3. **`destination`**: `id`, `name` (`NOT NULL`), `country`, `region`, `description`, `image_url`, `latitude DECIMAL(10,7)`, `longitude DECIMAL(10,7)`, `created_at`, `updated_at`.
4. **`place`**: `id`, `destination_id` (`NOT NULL`, FK -> `destination.id` `ON DELETE CASCADE`), `name` (`NOT NULL`), `category`, `description`, `address`, `latitude DECIMAL(10,7)`, `longitude DECIMAL(10,7)`, `opening_hours`, `estimated_cost DECIMAL(15,2)`, `is_verified BOOLEAN NOT NULL DEFAULT FALSE`, `external_ref`, `created_at`, `updated_at`.
5. **`trip`**: `id`, `user_id` (`NOT NULL`, FK -> `app_user.id` `ON DELETE RESTRICT`), `destination_id` (nullable, FK -> `destination.id` `ON DELETE SET NULL`), `name` (`NOT NULL`), `origin`, `start_date DATE NOT NULL`, `end_date DATE NOT NULL`, `budget DECIMAL(15,2) NOT NULL`, `currency VARCHAR(10) NOT NULL DEFAULT 'VND'`, `number_of_people INT NOT NULL`, `travel_style`, `status VARCHAR(30) NOT NULL`, `created_at`, `updated_at`. Indexes on `user_id`, `destination_id`.
6. **`trip_member`**: `id`, `trip_id` (`NOT NULL`, FK -> `trip.id` `ON DELETE CASCADE`), `user_id` (`NOT NULL`, FK -> `app_user.id` `ON DELETE CASCADE`), `role VARCHAR(30) NOT NULL`, `joined_at DATETIME(6)`. Unique index on `(trip_id, user_id)`.
7. **`itinerary`**: `id`, `trip_id` (`NOT NULL UNIQUE`, FK -> `trip.id` `ON DELETE CASCADE`), `total_estimated_cost DECIMAL(15,2)`, `current_version INT NOT NULL DEFAULT 1`, `status VARCHAR(30)`, `created_at`, `updated_at`.
8. **`itinerary_day`**: `id`, `itinerary_id` (`NOT NULL`, FK -> `itinerary.id` `ON DELETE CASCADE`), `day_number INT NOT NULL`, `date DATE`, `summary TEXT`. Unique index on `(itinerary_id, day_number)`.
9. **`activity`**: `id`, `itinerary_day_id` (`NOT NULL`, FK -> `itinerary_day.id` `ON DELETE CASCADE`), `place_id` (nullable, FK -> `place.id` `ON DELETE SET NULL`), `title VARCHAR(200) NOT NULL`, `description TEXT`, `start_time DATETIME(6) NOT NULL`, `end_time DATETIME(6) NOT NULL`, `estimated_cost DECIMAL(15,2)`, `notes TEXT`, `status VARCHAR(30) NOT NULL`. Indexes on `itinerary_day_id`, `place_id`.
10. **`ai_conversation`**: `id`, `trip_id` (`NOT NULL`, FK -> `trip.id` `ON DELETE CASCADE`), `user_id` (nullable, FK -> `app_user.id` `ON DELETE SET NULL`), `created_at`, `updated_at`.
11. **`ai_message`**: `id`, `conversation_id` (`NOT NULL`, FK -> `ai_conversation.id` `ON DELETE CASCADE`), `role VARCHAR(20) NOT NULL`, `content TEXT NOT NULL`, `proposed_changes JSON`, `change_status VARCHAR(30)`, `created_at DATETIME(6) NOT NULL`.
12. **`itinerary_version`** *(created after `ai_message` so FK `ai_message_id` resolves cleanly)*: `id`, `itinerary_id` (`NOT NULL`, FK -> `itinerary.id` `ON DELETE CASCADE`), `version_number INT NOT NULL`, `snapshot JSON`, `change_summary VARCHAR(500)`, `created_by` (nullable, FK -> `app_user.id` `ON DELETE SET NULL`), `ai_message_id` (nullable, FK -> `ai_message.id` `ON DELETE SET NULL`), `created_at DATETIME(6) NOT NULL`. Unique index on `(itinerary_id, version_number)`.
13. **`expense`**: `id`, `trip_id` (`NOT NULL`, FK -> `trip.id` `ON DELETE CASCADE`), `category VARCHAR(50) NOT NULL`, `amount DECIMAL(15,2) NOT NULL`, `currency VARCHAR(10) NOT NULL`, `description VARCHAR(255)`, `expense_date DATE`, `created_at DATETIME(6) NOT NULL`. Index on `trip_id`.

**DDL Ordering & Compatibility Notes:**
- Create `ai_conversation` and `ai_message` before `itinerary_version` because `itinerary_version.ai_message_id` references `ai_message.id`.
- Use `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci` only if compatible with H2 `MODE=MySQL`; if H2 rejects `ENGINE=` or `COLLATE` clauses, omit table-level engine/charset options in `V1__init_schema.sql` (MySQL 8 defaults to InnoDB + utf8mb4) or configure MySQL database-level defaults.

### 5.4. Test Verification (`BackendApplicationTests`)

- Annotate `BackendApplicationTests` with `@ActiveProfiles("test")` (or configure Gradle `test` task / `src/test/resources/application.yaml`) so `@SpringBootTest` uses `application-test.yaml`.
- Add a test assertion (or `JdbcTemplate` / `DataSource` check in `BackendApplicationTests`) verifying that Flyway executed `V1__init_schema.sql` and all 13 tables exist in the `test` database.

---

## 6. Verification Criteria

1. Running `.\gradlew.bat test` in `backend/` passes 100% with **no local MySQL server or Docker running**.
2. `BackendApplicationTests` boots the Spring context, runs Flyway `V1__init_schema.sql` on H2 MySQL mode without errors, and confirms all 13 tables exist.
3. Existing tests (`StadiaGeocodingClientTest`, `PlaceControllerTest`, `PlaceVerificationServiceTest`) continue to pass.
4. No secrets or real database passwords are committed in `application*.yaml` or `.env.example`.
