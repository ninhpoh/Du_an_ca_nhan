# CORE-02: Security JWT & Standardized ApiErrorResponse Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement stateless JWT authentication (Access 15m / Refresh 7d, `HS256`), default route authorization in `SecurityConfig`, standardized `ApiErrorResponse` handling (`ERR-001`..`ERR-004`, `ERR-010`) in `GlobalExceptionHandler`, and the Frontend `api-client.ts` wrapper.

**Architecture:** Backend uses `io.jsonwebtoken:jjwt` (`0.12.6`) with `JwtService` and `JwtAuthenticationFilter` wired into `SecurityConfig` (`STATELESS`, `/api/auth/**` public, `/api/**` authenticated). `GlobalExceptionHandler` maps validation, not-found, forbidden, unauthorized, and database exceptions to `ApiErrorResponse(code, message, details, traceId)`. Frontend uses a native `fetch` wrapper in `frontend/src/services/api-client.ts` with single-flight `401` refresh locking and typed `ApiError` parsing.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Spring Security, `jjwt` 0.12.6, Jackson, JUnit 5 + MockMvc, TypeScript, Vite, native `fetch`.

**Spec:** [2026-12-28-core-02-security-jwt-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-core-02-security-jwt-design.md)

## Global Constraints

- Keep root package `com.backend` unchanged.
- Use stateless signed JWTs for both Access (`15m` / `900000ms`) and Refresh (`7d` / `604800000ms`) tokens; do not add a `refresh_token` DB table or Flyway `V2` migration.
- `application-prod.yaml` must require `${JWT_SECRET}` with no default value; dev/test fallbacks live only in `application-dev.yaml` and `application-test.yaml` (never hardcoded in Java or `.env.example`).
- Keep `ApiErrorResponse(String code, String message, List<FieldIssue> details, String traceId)` contract; never expose raw tokens, secrets, SQL errors, or stack traces in API responses or logs.
- Frontend `api-client.ts` must use native `fetch` (do not install `axios`).

## Review Focus

- **Expired JWT:** `JwtService.parseAndValidate` rejects expired tokens with `UnauthorizedException`, and `JwtAuthenticationFilter` clears `SecurityContext` so `AuthenticationEntryPoint` returns `401 ERR-004` (verified in Task 1 & Task 2).
- **Invalid signature or Refresh Token used as Access Token:** `JwtService` rejects tampered signatures and rejects `type="refresh"` when `TokenType.ACCESS` is expected, returning `401 ERR-004` (verified in Task 1 & Task 2).
- **Missing or weak `JWT_SECRET`:** `JwtService` / `JwtProperties` fails fast on startup if `app.jwt.secret` is blank or under 32 bytes, and `application-prod.yaml` defines `${JWT_SECRET}` without a default (verified in Task 1).
- **Frontend network failure / non-JSON error & concurrent `401`s:** `api-client.ts` catches `fetch` rejections (`ERR-NETWORK`), handles non-JSON `502`/`504` bodies (`ERR-UNKNOWN`), and deduplicates concurrent `401` refreshes via a single-flight `refreshPromise` (verified in Task 4).
- **`403 ERR-003` vs `401 ERR-004`:** Authenticated requests lacking authority hit `accessDeniedHandler` (`403 ERR-003`), distinct from unauthenticated `401 ERR-004` (verified in Task 2 & Task 3).

---

### Task 1: JWT Dependencies, Properties & `JwtService`

**Files:**
- Modify: `backend/build.gradle`
- Modify: `backend/src/main/resources/application-dev.yaml`
- Modify: `backend/src/main/resources/application-test.yaml`
- Modify: `backend/src/main/resources/application-prod.yaml`
- Modify: `backend/.env.example`
- Create: `backend/src/main/java/com/backend/security/JwtProperties.java`
- Create: `backend/src/main/java/com/backend/security/TokenType.java`
- Create: `backend/src/main/java/com/backend/security/JwtPrincipal.java`
- Create: `backend/src/main/java/com/backend/security/JwtClaims.java`
- Create: `backend/src/main/java/com/backend/security/JwtService.java`
- Create: `backend/src/main/java/com/backend/common/exception/UnauthorizedException.java`
- Test: `backend/src/test/java/com/backend/security/JwtServiceTest.java`

**Interfaces:**
- Produces:
  - `TokenType` enum: `ACCESS`, `REFRESH`
  - `JwtPrincipal` record: `(Long userId, String email)`
  - `JwtClaims` record: `(Long userId, String email, TokenType type)`
  - `JwtService`:
    - `String generateAccessToken(Long userId, String email)`
    - `String generateRefreshToken(Long userId, String email)`
    - `JwtClaims parseAndValidate(String token, TokenType expectedType)` (throws `UnauthorizedException`)

- [ ] **Step 1: Add `jjwt` dependencies and profile properties**

In `backend/build.gradle`, add:
- `implementation 'io.jsonwebtoken:jjwt-api:0.12.6'`
- `runtimeOnly 'io.jsonwebtoken:jjwt-impl:0.12.6'`
- `runtimeOnly 'io.jsonwebtoken:jjwt-jackson:0.12.6'`

In `backend/src/main/resources/application-dev.yaml` and `application-test.yaml`, add:
```yaml
app:
  jwt:
    secret: ${JWT_SECRET:dev-only-secret-key-at-least-32-bytes-long-2026}
    access-expiration-ms: ${JWT_ACCESS_EXPIRATION_MS:900000}
    refresh-expiration-ms: ${JWT_REFRESH_EXPIRATION_MS:604800000}
  cors:
    allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:5173}
```
In `backend/src/main/resources/application-prod.yaml`, add strict env vars without default for `secret`:
```yaml
app:
  jwt:
    secret: ${JWT_SECRET}
    access-expiration-ms: ${JWT_ACCESS_EXPIRATION_MS:900000}
    refresh-expiration-ms: ${JWT_REFRESH_EXPIRATION_MS:604800000}
  cors:
    allowed-origins: ${CORS_ALLOWED_ORIGINS}
```
Update `backend/.env.example` with `JWT_SECRET=replace-with-at-least-32-byte-secret`, `JWT_ACCESS_EXPIRATION_MS=900000`, `JWT_REFRESH_EXPIRATION_MS=604800000`, `CORS_ALLOWED_ORIGINS=http://localhost:5173`.

- [ ] **Step 2: Write failing `JwtServiceTest`**

Create `backend/src/test/java/com/backend/security/JwtServiceTest.java` testing:
1. `shouldGenerateAndValidateAccessToken`: `generateAccessToken(42L, "user@example.com")` -> `parseAndValidate(token, TokenType.ACCESS)` returns `userId=42L, email="user@example.com", type=ACCESS`.
2. `shouldGenerateAndValidateRefreshToken`: `generateRefreshToken(42L, "user@example.com")` -> `parseAndValidate(token, TokenType.REFRESH)` returns `type=REFRESH`.
3. `shouldRejectRefreshTokenWhenAccessTokenExpected`: `parseAndValidate(refreshToken, TokenType.ACCESS)` throws `UnauthorizedException`.
4. `shouldRejectExpiredToken`: `JwtService` with `accessExpirationMs = -1000L` generates token -> `parseAndValidate` throws `UnauthorizedException`.
5. `shouldRejectTokenWithInvalidSignature`: token signed by another secret -> `parseAndValidate` throws `UnauthorizedException`.
6. `shouldFailFastWhenSecretIsMissingOrTooShort`: constructing `JwtService` with blank or `< 32`-byte secret throws `IllegalStateException`.

- [ ] **Step 3: Run `JwtServiceTest` to verify it fails**

Run: `.\gradlew.bat test --tests com.backend.security.JwtServiceTest` (in `backend/`)
Expected: FAIL (compilation error: `JwtService` and `UnauthorizedException` do not exist).

- [ ] **Step 4: Implement `UnauthorizedException`, `JwtProperties`, `TokenType`, `JwtPrincipal`, `JwtClaims`, and `JwtService`**

- `UnauthorizedException(String message)` extends `RuntimeException`.
- `JwtProperties`: `@ConfigurationProperties(prefix = "app.jwt")` with `secret`, `accessExpirationMs`, `refreshExpirationMs`.
- `JwtService`: `@Service` (also `@EnableConfigurationProperties(JwtProperties.class)` on config or `@ConfigurationPropertiesScan`). Validate `secret != null && secret.getBytes(UTF_8).length >= 32` in constructor (throw `IllegalStateException` otherwise). Sign with `Jwts.SIG.HS256` and `Keys.hmacShaKeyFor(secret.getBytes(UTF_8))`. Set `sub`, `email`, `type`, `jti`, `iat`, `exp`. Catch `JwtException | IllegalArgumentException` in `parseAndValidate` and throw `UnauthorizedException("Token không hợp lệ hoặc đã hết hạn")`.

- [ ] **Step 5: Run `JwtServiceTest` to verify it passes**

Run: `.\gradlew.bat test --tests com.backend.security.JwtServiceTest`
Expected: PASS (all 6 tests green).

- [ ] **Step 6: Commit**

```bash
git add backend/build.gradle backend/src/main/resources/ backend/.env.example backend/src/main/java/com/backend/security/ backend/src/main/java/com/backend/common/exception/UnauthorizedException.java backend/src/test/java/com/backend/security/JwtServiceTest.java
git commit -m "feat(security): add JwtService with HS256 access/refresh tokens (CORE-02)"
```

---

### Task 2: `JwtAuthenticationFilter` & `SecurityConfig` Default Rules

**Files:**
- Create: `backend/src/main/java/com/backend/security/JwtAuthenticationFilter.java`
- Modify: `backend/src/main/java/com/backend/config/SecurityConfig.java`
- Modify: `backend/src/test/java/com/backend/place/controller/PlaceControllerTest.java`
- Test: `backend/src/test/java/com/backend/config/SecurityConfigTest.java`

**Interfaces:**
- Consumes: `JwtService.parseAndValidate(String, TokenType)`
- Produces:
  - `SecurityFilterChain` with `/api/auth/**` & `/error` permitted, `/api/**` & `anyRequest()` authenticated
  - `401 ERR-004` JSON via `ObjectMapper`, `403 ERR-003` JSON via `ObjectMapper`
  - `PasswordEncoder` bean (`BCryptPasswordEncoder`)
  - `CorsConfigurationSource` bean

- [ ] **Step 1: Write failing `SecurityConfigTest`**

Create `backend/src/test/java/com/backend/config/SecurityConfigTest.java` using `@WebMvcTest` with an embedded test `@RestController` exposing `/api/auth/ping`, `/api/private/ping`, and `/api/private/admin` (annotated `@PreAuthorize` or throwing `AccessDeniedException`), importing `SecurityConfig`, `JwtAuthenticationFilter`, `JwtService`, `JwtProperties`, `GlobalExceptionHandler`:
1. `shouldPermitPublicAuthEndpointsWithoutToken`: `GET /api/auth/ping` -> `200 OK`.
2. `shouldRejectPrivateEndpointWithoutTokenWith401Err004`: `GET /api/private/ping` -> `401`, `$.code == "ERR-004"`, `$.traceId` not empty.
3. `shouldAllowPrivateEndpointWithValidAccessToken`: `GET /api/private/ping` with `Authorization: Bearer <accessToken>` -> `200 OK` and principal `userId` matches.
4. `shouldRejectExpiredOrInvalidBearerTokenWith401Err004`: `GET /api/private/ping` with `Authorization: Bearer invalid.token.here` -> `401`, `$.code == "ERR-004"`.
5. `shouldReturn403Err003WhenAccessDenied`: `GET /api/private/admin` with valid token -> `403`, `$.code == "ERR-003"`.

- [ ] **Step 2: Run `SecurityConfigTest` to verify it fails**

Run: `.\gradlew.bat test --tests com.backend.config.SecurityConfigTest`
Expected: FAIL (`/api/auth/ping` returns `401` currently, `JwtAuthenticationFilter` missing).

- [ ] **Step 3: Implement `JwtAuthenticationFilter` and update `SecurityConfig`**

- `JwtAuthenticationFilter` extends `OncePerRequestFilter`: extract `Bearer ` token; if present, call `jwtService.parseAndValidate(token, TokenType.ACCESS)` and set `UsernamePasswordAuthenticationToken(new JwtPrincipal(claims.userId(), claims.email()), null, List.of())` in `SecurityContextHolder`; on `UnauthorizedException`, call `SecurityContextHolder.clearContext()` and continue filter chain.
- `SecurityConfig`:
  - `@EnableConfigurationProperties(JwtProperties.class)`
  - Inject `JwtAuthenticationFilter` and `ObjectMapper` (or `tools.jackson.databind.ObjectMapper` — match Spring Boot 4.2.0 Jackson package used in `backend/`).
  - Configure `cors`, `csrf.disable()`, `STATELESS`, `requestMatchers("/api/auth/**", "/error").permitAll()`, `anyRequest().authenticated()`, `addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)`.
  - `authenticationEntryPoint`: write `401` JSON `ApiErrorResponse("ERR-004", "Chưa xác thực người dùng", List.of(), traceId)`.
  - `accessDeniedHandler`: write `403` JSON `ApiErrorResponse("ERR-003", "Bạn không có quyền truy cập tài nguyên này", List.of(), traceId)`.
  - `@Bean PasswordEncoder passwordEncoder()` -> `new BCryptPasswordEncoder()`.
  - `@Bean CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins:http://localhost:5173}") List<String> allowedOrigins)`.

- [ ] **Step 4: Update `PlaceControllerTest` imports/mocks if needed and run full backend test suite**

Run: `.\gradlew.bat test`
Expected: PASS (`PlaceControllerTest`, `SecurityConfigTest`, `JwtServiceTest`, `BackendApplicationTests` all green).

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/backend/security/JwtAuthenticationFilter.java backend/src/main/java/com/backend/config/SecurityConfig.java backend/src/test/java/com/backend/config/SecurityConfigTest.java backend/src/test/java/com/backend/place/controller/PlaceControllerTest.java
git commit -m "feat(security): wire JwtAuthenticationFilter and default auth rules (CORE-02)"
```

---

### Task 3: Standardized Domain Exceptions & `GlobalExceptionHandler`

**Files:**
- Create: `backend/src/main/java/com/backend/common/exception/ResourceNotFoundException.java`
- Create: `backend/src/main/java/com/backend/common/exception/ForbiddenException.java`
- Modify: `backend/src/main/java/com/backend/common/exception/GlobalExceptionHandler.java`
- Test: `backend/src/test/java/com/backend/common/exception/GlobalExceptionHandlerTest.java`

**Interfaces:**
- Produces:
  - `ResourceNotFoundException(String message)` -> `404 ERR-002`
  - `ForbiddenException(String message)` -> `403 ERR-003`
  - `GlobalExceptionHandler` mapping `ERR-001`, `ERR-002`, `ERR-003`, `ERR-004`, `ERR-010`, `ERR-007`

- [ ] **Step 1: Write failing `GlobalExceptionHandlerTest`**

Create `backend/src/test/java/com/backend/common/exception/GlobalExceptionHandlerTest.java` using `@WebMvcTest` (with `@Import(GlobalExceptionHandler.class)` and security filters disabled via `@AutoConfigureMockMvc(addFilters = false)`) + a test controller triggering each case:
1. `shouldReturn400Err001WithDynamicFieldDetailsOnMethodArgumentNotValid`: `POST` invalid `@Valid` DTO (`email` blank) -> `400`, `$.code == "ERR-001"`, `$.details[0].field == "email"`.
2. `shouldReturn400Err001WithDynamicParamNameOnConstraintViolation`: `GET` with `@NotBlank String destination` -> `400`, `$.code == "ERR-001"`, `$.details[0].field` contains `"destination"` (not hardcoded `"q"`).
3. `shouldReturn400Err001OnMalformedJson`: `POST` invalid JSON body -> `400`, `$.code == "ERR-001"`, `$.details` is empty array.
4. `shouldReturn404Err002OnResourceNotFound`: `ResourceNotFoundException` -> `404`, `$.code == "ERR-002"`.
5. `shouldReturn403Err003OnForbiddenAndAccessDenied`: `ForbiddenException` and `AccessDeniedException` -> `403`, `$.code == "ERR-003"`.
6. `shouldReturn401Err004OnUnauthorizedException`: `UnauthorizedException` -> `401`, `$.code == "ERR-004"`.
7. `shouldReturn500Err010OnDataAccessExceptionWithoutLeakingSql`: `DataIntegrityViolationException("SELECT * FROM app_user...")` -> `500`, `$.code == "ERR-010"`, `$.message` does NOT contain `"SELECT"` or `"app_user"`, `$.traceId` not empty.

- [ ] **Step 2: Run `GlobalExceptionHandlerTest` to verify it fails**

Run: `.\gradlew.bat test --tests com.backend.common.exception.GlobalExceptionHandlerTest`
Expected: FAIL (`ResourceNotFoundException`, `ForbiddenException`, and handlers missing).

- [ ] **Step 3: Implement `ResourceNotFoundException`, `ForbiddenException`, and update `GlobalExceptionHandler`**

- Add `ResourceNotFoundException` and `ForbiddenException` in `com.backend.common.exception`.
- Update `GlobalExceptionHandler`:
  - `MethodArgumentNotValidException` -> map `ex.getBindingResult().getFieldErrors()` to `FieldIssue(fe.getField(), fe.getDefaultMessage())`, return `400 ERR-001`.
  - `ConstraintViolationException` -> extract leaf property name from `cv.getPropertyPath().toString()`, return `400 ERR-001`.
  - `HandlerMethodValidationException`, `MissingServletRequestParameterException`, `HttpMessageNotReadableException` -> return `400 ERR-001`.
  - `ResourceNotFoundException` -> `404 ERR-002`.
  - `ForbiddenException`, `AccessDeniedException` -> `403 ERR-003`.
  - `UnauthorizedException`, `AuthenticationException` -> `401 ERR-004`.
  - `DataAccessException` -> log `ERROR` with `traceId` and exception, return `500 ERR-010` with generic safe message `"Lỗi hệ thống cơ sở dữ liệu, vui lòng thử lại sau"`.
  - Fallback `Exception` -> log `ERROR` with `traceId`, return `500 ERR-010` with generic safe message `"Đã xảy ra lỗi hệ thống, vui lòng thử lại sau"`.

- [ ] **Step 4: Run full backend test suite**

Run: `.\gradlew.bat test`
Expected: PASS (all backend tests green).

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/backend/common/exception/ backend/src/test/java/com/backend/common/exception/GlobalExceptionHandlerTest.java
git commit -m "feat(error): standardize GlobalExceptionHandler for ERR-001..ERR-004 and ERR-010 (CORE-02)"
```

---

### Task 4: Frontend `api-client.ts` & Verification

**Files:**
- Create: `frontend/src/services/api-client.ts`

**Interfaces:**
- Produces:
  - `ApiFieldIssue`, `ApiErrorPayload`, `ApiError` class (`status`, `code`, `details`, `traceId`)
  - `tokenStorage`: `getAccessToken()`, `getRefreshToken()`, `setTokens(accessToken, refreshToken)`, `clearTokens()`
  - `registerUnauthorizedHandler(handler: () => void): () => void`
  - `apiClient`: `get<T>(path, options?)`, `post<T>(path, body?, options?)`, `put<T>(path, body?, options?)`, `patch<T>(path, body?, options?)`, `delete<T>(path, options?)`

- [ ] **Step 1: Implement `frontend/src/services/api-client.ts`**

Implement native `fetch` wrapper with:
- Base URL: `import.meta.env.VITE_API_BASE_URL ?? ""`
- `tokenStorage` reading/writing `localStorage` (`travel_access_token`, `travel_refresh_token`)
- Automatic `Authorization: Bearer <accessToken>` header when token exists and `!options?.skipAuth`
- Automatic `Content-Type: application/json` for non-`FormData` bodies
- Single-flight `refreshPromise: Promise<string> | null` on `401` (when `!skipAuth`, `!_retried`, and `refreshToken` exists): calls `POST /api/auth/refresh` with `{ refreshToken }`, saves `{ accessToken, refreshToken }`, retries original request once; on failure, calls `clearTokens()`, invokes registered unauthorized handler + dispatches `auth:unauthorized` CustomEvent, and throws `ApiError`
- Error parsing: parses `ApiErrorPayload` JSON into `new ApiError(response.status, payload)`; wraps `fetch` network errors as `ApiError(0, { code: "ERR-NETWORK", message: "Không thể kết nối tới máy chủ", details: [], traceId: "" })` and non-JSON HTTP errors as `ApiError(response.status, { code: "ERR-UNKNOWN", message: "Đã xảy ra lỗi không xác định", details: [], traceId: "" })`
- Handle `204 No Content` returning `undefined as T`.

- [ ] **Step 2: Run Frontend Typecheck & Production Build**

Run (in `frontend/`):
- `npm run typecheck`
- `npm run build`
Expected: Both exit with code 0, zero TypeScript or Vite bundling errors.

- [ ] **Step 3: Commit**

```bash
git add frontend/src/services/api-client.ts
git commit -m "feat(frontend): add api-client with token refresh and ApiError parsing (CORE-02)"
```
