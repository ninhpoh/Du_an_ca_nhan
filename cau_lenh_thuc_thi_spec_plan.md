# Bộ câu lệnh thực thi chi tiết các Spec & Plan — AI Travel Planner

> Tài liệu đồng hành cùng [cau_lenh_trien_khai.md](cau_lenh_trien_khai.md), cung cấp **câu lệnh thực thi đầy đủ, chi tiết và độc lập cho từng `CORE`, `FR-xxx`, `UI-001` và `QA-01`** sau khi đã có Spec (`docs/superpowers/specs/`) và Plan (`docs/superpowers/plans/`).

---

## 0. Hiện trạng Spec & Plan & Quy tắc thực thi

| Mã | Spec | Plan | Trạng thái |
|---|---|---|---|
| `CORE-01` | [2026-12-24-core-01-db-migration-design.md](docs/superpowers/specs/2026-12-24-core-01-db-migration-design.md) | [2026-12-24-core-01-db-migration.md](docs/superpowers/plans/2026-12-24-core-01-db-migration.md) | Đã tạo Spec & Plan — **Sẵn sàng thực thi** |
| Các mục từ `CORE-02` trở đi | `docs/superpowers/specs/<YYYY-MM-DD>-<mã>-design.md` | `docs/superpowers/plans/<YYYY-MM-DD>-<mã>.md` | Dùng câu lệnh tương ứng bên dưới ngay sau khi tạo xong Spec & Plan |

### Quy tắc bắt buộc trong mọi câu lệnh thực thi
1. **Đọc đủ ngữ cảnh trước khi sửa code:** `AGENTS.md` + Spec + Plan tương ứng.
2. **Tuân thủ TDD:** Viết test fail trước (hoặc xác nhận fail), code tối thiểu để pass, rồi mới chuyển Task tiếp theo.
3. **Đúng phạm vi:** Không gộp thay đổi ngoài Plan, không tự `git push` hay chạy migration phá hủy dữ liệu.
4. **Kiểm chứng & báo cáo đầy đủ:** Dùng `verification-before-completion` chạy test/lint/build thực tế, kiểm tra `git status` / `git diff --stat`, và ghi nhật ký thay đổi (nếu dự án bật quy tắc Changelog).

---

## 1. GIAI ĐOẠN 0 — Nền tảng kỹ thuật, DB & Bảo mật

### 1.1. `CORE-01` — Schema DB, Flyway Migration & Environment Profiles *(Đã có Spec & Plan)*
- **Spec:** [2026-12-24-core-01-db-migration-design.md](docs/superpowers/specs/2026-12-24-core-01-db-migration-design.md)
- **Plan:** [2026-12-24-core-01-db-migration.md](docs/superpowers/plans/2026-12-24-core-01-db-migration.md)

- **Câu lệnh thực thi (Bước 3 — `executing-plans`):**
```text
Đọc AGENTS.md (mục 14, 15, 17), Spec docs/superpowers/specs/2026-12-24-core-01-db-migration-design.md và Plan docs/superpowers/plans/2026-12-24-core-01-db-migration.md.
Plan CORE-01 đã được duyệt. Dùng skill executing-plans triển khai lần lượt từng Task theo đúng TDD và các ràng buộc trong Plan:
- Giữ nguyên root package com.backend (không refactor package).
- Task 1: Thêm Flyway (spring-boot-starter-flyway, flyway-mysql) và H2 testRuntimeOnly vào backend/build.gradle; tách application.yaml, application-dev.yaml, application-test.yaml, application-prod.yaml (không đặt giá trị mặc định cho DB_URL/DB_USERNAME/DB_PASSWORD ở prod); cập nhật backend/.env.example; gắn @ActiveProfiles("test") cho BackendApplicationTests và xác nhận test fail trước khi cấu hình xong.
- Task 2: Chuyển docs/diagrams/ai_travel_planner.dbml thành V1__init_schema.sql (đổi bảng user -> app_user, tạo ai_conversation và ai_message trước itinerary_version, bỏ ENGINE=/COLLATE= để tương thích H2 MODE=MySQL, lưu UTC và tiền DECIMAL(15,2)); viết test kiểm tra đủ 13 bảng trong INFORMATION_SCHEMA.TABLES.
- Không tạo JPA @Entity, Repository hay seed data V2__seed_data.sql trong phạm vi CORE-01.
```

- **Câu lệnh thực thi thay thế bằng Subagent (`subagent-driven-development`):**
```text
Đọc AGENTS.md, Spec docs/superpowers/specs/2026-12-24-core-01-db-migration-design.md và Plan docs/superpowers/plans/2026-12-24-core-01-db-migration.md.
Plan CORE-01 đã được duyệt. Dùng skill subagent-driven-development để triển khai từng Task theo TDD và review kỹ theo mục Review Focus trong Plan (H2 MODE=MySQL compatibility, thứ tự FK ai_message -> itinerary_version, không lộ secret ở prod, đủ 13 bảng).
```

- **Câu lệnh kiểm chứng & review (`Bước 4`):**
```text
Dùng skill verification-before-completion và requesting-code-review:
1) Chạy .\gradlew.bat test trong backend/, xác nhận BackendApplicationTests và test kiểm tra 13 bảng Flyway V1__init_schema.sql pass 100% không cần MySQL local.
2) Kiểm tra diff đối chiếu với Spec & Plan CORE-01: không có secret thật, không có file ngoài phạm vi, không có Entity/Repository thừa.
3) Chạy git status --short và git diff --stat, đề xuất commit message theo Conventional Commits (không tự push).
```

---

### 1.2. `CORE-02` — Hạ tầng Security JWT, Error Handling & API Client
- **Câu lệnh thực thi & kiểm chứng trọn vẹn:**
```text
Đọc AGENTS.md (mục 6, 7, 15, 16), Spec CORE-02 (docs/superpowers/specs/*core-02-security-jwt-design.md) và Plan CORE-02 (docs/superpowers/plans/*core-02-security-jwt.md).
Plan CORE-02 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: Cấu hình JWT Access Token + Refresh Token (đọc JWT_SECRET từ biến môi trường, không hard-code), phân quyền public cho /api/auth/** và private cho mọi /api/** còn lại (trả 401 ERR-004 khi chưa xác thực), chuẩn hóa ApiErrorResponse (code, message, details, traceId) trong GlobalExceptionHandler cho ERR-001, ERR-002, ERR-003, ERR-004, ERR-010.
- Test Backend bắt buộc: token hợp lệ, token hết hạn, token sai chữ ký, thiếu JWT_SECRET/header, response lỗi không lộ stack trace hay thông tin nhạy cảm.
- Frontend: Triển khai frontend/src/services/api-client.ts xử lý tự gắn Bearer token, cơ chế refresh token hoặc đăng xuất khi gặp 401, parse ApiErrorResponse chuẩn và xử lý lỗi mạng/timeout.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run typecheck; npm run build (frontend/), sau đó báo cáo git status và git diff --stat.
```

---

### 1.3. `CORE-03` — Frontend AppShell, Router, i18n & Công cụ Lint
- **Câu lệnh thực thi & kiểm chứng trọn vẹn:**
```text
Đọc AGENTS.md (mục 8, 10, 20), DESIGN.md (mục 5, 8, 9), Spec CORE-03 (docs/superpowers/specs/*core-03-frontend-shell-design.md) và Plan CORE-03 (docs/superpowers/plans/*core-03-frontend-shell.md).
Plan CORE-03 đã được duyệt. Dùng skill executing-plans triển khai từng Task:
- Dựng AppShell responsive (Desktop sidebar trái, Tablet thu gọn, Mobile thanh điều hướng đáy) theo đúng Design System tokens (#173F35, #D7E7D8, #F5F2E9, #E99A62).
- Cấu hình Router tương thích React 19 + PrivateRoute guard bảo vệ các route cần đăng nhập.
- Thiết lập hạ tầng i18n VI/EN (không hard-code chuỗi UI trong component) và helper định dạng ngày dd/MM/yyyy, tiền VND qua Intl.
- Chuyển frontend/vite.config.js sang vite.config.ts, cấu hình ESLint và thêm script npm run lint trong frontend/package.json.
Xong dùng verification-before-completion chạy npm run lint; npm run typecheck; npm run build trong frontend/, kiểm tra không lỗi console, keyboard focus và responsive 390 / 768 / 1280px, rồi báo cáo git diff --stat.
```

---

## 2. GIAI ĐOẠN 1 — Xác thực tài khoản MVP (`FR-001` → `FR-003`)

### 2.1. `FR-001` — Register (Đăng ký tài khoản)
```text
Đọc AGENTS.md, DESIGN.md, Spec FR-001 (docs/superpowers/specs/*fr-001*.md) và Plan FR-001 (docs/superpowers/plans/*fr-001*.md).
Plan FR-001 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: Tạo DTO request/response, validation (@Valid email, mật khẩu đủ mạnh), băm mật khẩu bằng BCrypt/Argon2, lưu vào bảng app_user, xử lý trùng email trả lỗi chuẩn (không lộ thông tin thừa), không trả passwordHash trong response hay log.
- Test Backend: Unit/Integration test cho đăng ký thành công (201), email sai định dạng (400 ERR-001), mật khẩu yếu (400), email đã tồn tại.
- Frontend: Màn hình UI-002 dùng i18n VI/EN, đủ trạng thái loading / error / success, input có label và lỗi gắn với từng trường (accessibility).
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), kiểm tra không lộ passwordHash và báo cáo diff.
```

### 2.2. `FR-002` — Login (Đăng nhập)
```text
Đọc AGENTS.md, DESIGN.md, Spec FR-002 (docs/superpowers/specs/*fr-002*.md) và Plan FR-002 (docs/superpowers/plans/*fr-002*.md).
Plan FR-002 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: Endpoint POST /api/auth/login và POST /api/auth/refresh; kiểm tra mật khẩu băm; sai email hoặc sai mật khẩu trả thông báo chung (không tiết lộ email có tồn tại hay không); trả access token + refresh token chuẩn DTO.
- Test Backend: Đăng nhập thành công, sai mật khẩu, email không tồn tại, refresh token hợp lệ, refresh token hết hạn/không hợp lệ.
- Frontend: Màn hình UI-003, lưu phiên an toàn qua api-client/auth context, điều hướng vào Dashboard sau khi đăng nhập thành công, xử lý đủ loading/error/accessibility.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 2.3. `FR-003` — Logout (Đăng xuất)
```text
Đọc AGENTS.md, Spec FR-003 (docs/superpowers/specs/*fr-003*.md) và Plan FR-003 (docs/superpowers/plans/*fr-003*.md).
Plan FR-003 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: Endpoint POST /api/auth/logout thu hồi/vô hiệu hóa refresh token (theo cơ chế đã chốt trong Spec).
- Frontend: Gọi API logout, xóa token/state phiên hiện tại, điều hướng về Login/Landing.
- Test tích hợp bắt buộc (Stage Gate Giai đoạn 1): Đăng ký -> Đăng nhập -> Gọi API private (200) -> Đăng xuất -> Gọi lại API private hoặc refresh bằng token cũ bị từ chối 401 (ERR-004).
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

---

## 3. GIAI ĐOẠN 2 — Khám phá điểm đến & Quản lý chuyến đi (`FR-007`, `FR-008`, `FR-012` → `FR-016`)

### 3.1. `FR-012` — Create Trip (Tạo chuyến đi & Trip Builder `UI-006`)
```text
Đọc AGENTS.md, DESIGN.md (mục 4), Spec FR-012 (docs/superpowers/specs/*fr-012*.md) và Plan FR-012 (docs/superpowers/plans/*fr-012*.md).
Plan FR-012 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: POST /api/trips tạo chuyến đi gắn với user hiện tại; validate chặt chẽ BR-001 (endDate >= startDate), BR-002 (budget > 0, DECIMAL), BR-003 (numberOfPeople nguyên > 0), BR-013 (lưu múi giờ chuyến đi).
- Test Backend: Tạo thành công (201), endDate < startDate (400/422 ERR-001), budget <= 0, numberOfPeople <= 0, chưa đăng nhập (401).
- Frontend: Trip Builder nhiều bước UI-006; chip chọn sở thích phải có dấu tích/trạng thái rõ ràng (không chỉ đổi màu); quay lại bước trước không mất dữ liệu đã nhập; hiển thị lỗi validation gắn với trường.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 3.2. `FR-015` — List Trips (Danh sách chuyến đi / Dashboard `UI-004`)
```text
Đọc AGENTS.md, DESIGN.md, Spec FR-015 (docs/superpowers/specs/*fr-015*.md) và Plan FR-015 (docs/superpowers/plans/*fr-015*.md).
Plan FR-015 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: GET /api/trips hỗ trợ phân trang (page, size, sort) và lọc/tìm kiếm cơ bản; bắt buộc chỉ truy vấn chuyến đi của user hiện tại (BR-008), tránh N+1 query.
- Test Backend: Trả đúng danh sách phân trang của user hiện tại, không rò rỉ chuyến đi của user khác.
- Frontend: Dashboard UI-004 hiển thị danh sách TripCard, đầy đủ trạng thái loading (skeleton), empty (CTA tạo chuyến đi), error (nút thử lại), định dạng ngày dd/MM/yyyy và tiền tệ VND qua Intl.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 3.3. `FR-016` — Trip Detail (Chi tiết chuyến đi `UI-007`)
```text
Đọc AGENTS.md, DESIGN.md, Spec FR-016 (docs/superpowers/specs/*fr-016*.md) và Plan FR-016 (docs/superpowers/plans/*fr-016*.md).
Plan FR-016 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: GET /api/trips/{id} kiểm tra quyền sở hữu (BR-008, AC-013): chuyến đi của người khác trả 403 (ERR-003), không tồn tại trả 404 (ERR-002).
- Test Backend: Chủ sở hữu xem thành công (200), user khác xem bị 403 (AC-013), id không tồn tại trả 404.
- Frontend: Màn hình UI-007 hiển thị thông tin tổng quan chuyến đi, trạng thái loading/403/404 thân thiện bằng i18n.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 3.4. `FR-013` — Edit Trip (Chỉnh sửa thông tin chuyến đi)
```text
Đọc AGENTS.md, Spec FR-013 (docs/superpowers/specs/*fr-013*.md) và Plan FR-013 (docs/superpowers/plans/*fr-013*.md).
Plan FR-013 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: PUT/PATCH /api/trips/{id} kiểm tra quyền sở hữu (BR-008 -> 403/404), validate lại BR-001..003, BR-013; phát hiện và cảnh báo/xử lý theo Spec nếu rút ngắn ngày làm hoạt động cũ nằm ngoài khoảng thời gian chuyến đi.
- Test Backend: Cập nhật thành công, vi phạm ngày/ngân sách/số người, user khác sửa bị 403, trường hợp rút ngắn ngày khi đã có hoạt động.
- Frontend: Form chỉnh sửa chuyến đi với đầy đủ validation, loading/error và cảnh báo rõ ràng khi thay đổi ngày.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 3.5. `FR-007` — Search Destination (Tìm kiếm điểm đến)
```text
Đọc AGENTS.md, Spec FR-007 (docs/superpowers/specs/*fr-007*.md) và Plan FR-007 (docs/superpowers/plans/*fr-007*.md).
Plan FR-007 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: Kết nối/hoàn thiện GET /api/destinations và GET /api/places/search đã có, chuẩn hóa DTO phân trang/lọc và xử lý graceful fallback khi dịch vụ bản đồ/geocoding lỗi hoặc timeout (ERR-007).
- Test Backend: Tìm kiếm có kết quả, không có kết quả, lỗi/timeout từ provider ngoài (mock).
- Frontend: Giao diện tìm kiếm điểm đến có debounce, trạng thái loading/empty/error rõ ràng.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 3.6. `FR-008` — Destination Detail (Chi tiết điểm đến `UI-005`)
```text
Đọc AGENTS.md, DESIGN.md, Spec FR-008 (docs/superpowers/specs/*fr-008*.md) và Plan FR-008 (docs/superpowers/plans/*fr-008*.md).
Plan FR-008 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: GET /api/destinations/{id} trả chi tiết điểm đến chuẩn DTO, không tồn tại trả 404 (ERR-002).
- Frontend: Màn hình UI-005 hiển thị thông tin điểm đến, ảnh có alt đầy đủ, nút "Tạo chuyến đi tới đây" truyền sẵn thông tin điểm đến sang Trip Builder (UI-006).
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

---

## 4. GIAI ĐOẠN 3 — AI tạo lịch trình & Itinerary Planner

### 4.1. `FR-018` — Generate Itinerary (Core AI Gateway + Schema Validator)
```text
Đọc AGENTS.md (mục 5, 6, 18, 19), Spec FR-018 (docs/superpowers/specs/*fr-018*.md) và Plan FR-018 (docs/superpowers/plans/*fr-018*.md).
Plan FR-018 đã được duyệt. Dùng skill subagent-driven-development triển khai và review kỹ từng Task theo đúng TDD:
- Backend AI Gateway: Prompt template có phiên bản lưu thành file riêng (tách system instruction / trip context / user preferences), chống prompt injection, không gửi PII (NFR-013); cấu hình timeout, retry có backoff (ERR-005), ghi nhận usage (FR-055).
- Schema Validator & Nghiệp vụ: Validate JSON AI trả về theo schema cố định trước khi lưu (sai cấu trúc/thiếu trường -> ERR-006, không lưu, ghi log an toàn); tôn trọng ngân sách cứng (BR-015); kiểm tra quyền sở hữu Trip (BR-008).
- Persistence: Lưu Itinerary + ItineraryDay + Activity + ItineraryVersion (version 1) trong MỘT @Transactional (BR-009).
- Test bắt buộc (dùng mock/fixture LLM, KHÔNG gọi API thật): thành công, AI trả thiếu trường (ERR-006), AI timeout/lỗi (ERR-005), chuyến đi 1 ngày, không chọn sở thích, ngân sách cứng quá thấp (BR-015), user khác gọi bị 403.
- Frontend: Nút tạo lịch trình có trạng thái đang xử lý (NFR-002), thông báo lỗi rõ ràng khi AI không khả dụng.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 4.2. `FR-019` — Daily Schedule (Phân chia lịch trình theo ngày & khung giờ)
```text
Đọc AGENTS.md, Spec FR-019 (docs/superpowers/specs/*fr-019*.md) và Plan FR-019 (docs/superpowers/plans/*fr-019*.md).
Plan FR-019 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Tổ chức hoạt động theo từng ItineraryDay và khung giờ Sáng/Trưa/Chiều/Tối, xử lý thời gian theo múi giờ chuyến đi (BR-013), đảm bảo không trùng giờ (BR-006) và giờ kết thúc > giờ bắt đầu (BR-005).
- Test các case chuyến 1 ngày, nhiều ngày, múi giờ khác UTC.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 4.3. `FR-020` — Place Recommendation & Verification (Xác minh địa điểm)
```text
Đọc AGENTS.md (mục 5, 6), Spec FR-020 (docs/superpowers/specs/*fr-020*.md) và Plan FR-020 (docs/superpowers/plans/*fr-020*.md).
Plan FR-020 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: Gắn PlaceVerificationService và StadiaGeocodingClient đã có vào luồng sau khi AI sinh địa điểm; đặt cờ is_verified (BR-014); khi Stadia trả 429/5xx/timeout (ERR-007) vẫn giữ luồng không gãy và đánh dấu chưa xác minh.
- Test Backend (mock Stadia): địa điểm xác minh được (is_verified=true), địa điểm không tồn tại (is_verified=false), Stadia lỗi/429/timeout.
- Frontend: Hiển thị rõ huy hiệu "Chưa xác minh" (kèm icon + chữ, không chỉ dùng màu) cho địa điểm có is_verified=false.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 4.4. `FR-021` — Activity Recommendation (Đề xuất hoạt động theo sở thích & chi phí ước tính)
```text
Đọc AGENTS.md, Spec FR-021 (docs/superpowers/specs/*fr-021*.md) và Plan FR-021 (docs/superpowers/plans/*fr-021*.md).
Plan FR-021 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Đề xuất hoạt động khớp sở thích chuyến đi (hoặc fallback hợp lý khi không chọn sở thích), gắn nhãn chi phí "Ước tính" cho mọi chi phí từ AI (BR-011), không tự ý sửa dữ liệu ngoài phạm vi yêu cầu.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 4.5. `FR-041` — View Daily Itinerary (Xem lịch trình theo ngày trên `ItineraryPlanner`)
```text
Đọc AGENTS.md, DESIGN.md, Spec FR-041 (docs/superpowers/specs/*fr-041*.md) và Plan FR-041 (docs/superpowers/plans/*fr-041*.md).
Plan FR-041 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: Endpoint GET lịch trình theo ngày của chuyến đi (kiểm tra BR-008 -> 403/404).
- Frontend: Thay toàn bộ dữ liệu mẫu trong ItineraryPlanner.tsx bằng API thật; hiển thị danh sách ngày, hoạt động, chi phí "Ước tính", huy hiệu xác minh; đủ trạng thái loading/empty/error; tối ưu render tránh lag.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 4.6. `FR-042` — View Map (Bản đồ tương tác `MapView` đồng bộ 2 chiều)
```text
Đọc AGENTS.md (mục 9), DESIGN.md, Spec FR-042 (docs/superpowers/specs/*fr-042*.md) và Plan FR-042 (docs/superpowers/plans/*fr-042*.md).
Plan FR-042 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Kết nối MapView.tsx với dữ liệu lịch trình thật; đồng bộ 2 chiều thẻ hoạt động <-> marker Stadia Maps/React Leaflet; bỏ qua an toàn các hoạt động thiếu tọa độ (không crash map); xử lý trạng thái khi bản đồ/tile không tải được (ERR-007).
Xong dùng verification-before-completion chạy npm run lint; npm run typecheck; npm run build trong frontend/ và kiểm tra không lỗi console, báo cáo diff.
```

### 4.7. `FR-043` — Manual Edit Activity (Thêm / Sửa / Xóa / Đổi thứ tự thủ công)
```text
Đọc AGENTS.md (mục 5, 8), Spec FR-043 (docs/superpowers/specs/*fr-043*.md) và Plan FR-043 (docs/superpowers/plans/*fr-043*.md).
Plan FR-043 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: API thêm/sửa/xóa/sắp xếp hoạt động; kiểm tra BR-008 (quyền sở hữu), BR-004 (nằm trong ngày chuyến đi), BR-005 (giờ kết thúc > bắt đầu), BR-006 (trùng giờ trả 409 ERR-009), cập nhật tổng chi phí dự kiến (BR-007) và lưu ItineraryVersion trong 1 @Transactional (BR-009).
- Test Backend: thêm/sửa/xóa thành công, giờ kết thúc <= bắt đầu, ngoài ngày chuyến đi, trùng giờ (409), user khác thao tác (403).
- Frontend: Form thêm/sửa hoạt động, hỗ trợ kéo thả dnd-kit VÀ bắt buộc có nút thay thế lên/xuống cho cảm ứng & bàn phím (accessibility).
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 4.8. `FR-045` — Save & Restore Version (Lưu & khôi phục phiên bản lịch trình)
```text
Đọc AGENTS.md (mục 5, 15), Spec FR-045 (docs/superpowers/specs/*fr-045*.md) và Plan FR-045 (docs/superpowers/plans/*fr-045*.md).
Plan FR-045 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: API xem danh sách ItineraryVersion, xem chi tiết phiên bản và khôi phục về phiên bản cũ (tạo phiên bản mới ghi nhận thao tác khôi phục trong 1 @Transactional, kiểm tra BR-008 -> 403/404).
- Test Backend: liệt kê phiên bản, khôi phục đúng dữ liệu ngày/hoạt động và tăng số phiên bản, truy cập trái phép (403).
- Frontend: UI xem lịch sử phiên bản và nút khôi phục có xác nhận rõ ràng.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

---

## 5. GIAI ĐOẠN 4 — Trợ lý AI chỉnh sửa hội thoại & Preview (`FR-025` → `FR-033`)

> **Nguyên tắc bất biến (`BR-010`):** AI **không bao giờ** tự ghi đè lịch trình. Trước khi người dùng bấm **Xác nhận áp dụng**, DB lịch trình không được phép thay đổi.

### 5.1. `FR-025` — AI Chat (Hội thoại trợ lý AI `UI-009`)
```text
Đọc AGENTS.md (mục 18), Spec FR-025 (docs/superpowers/specs/*fr-025*.md) và Plan FR-025 (docs/superpowers/plans/*fr-025*.md).
Plan FR-025 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: Quản lý AIConversation / AIMessage cho từng Trip (BR-008); chống prompt injection; không gửi PII; timeout & retry (ERR-005); báo rõ khi AI không hiểu hoặc cần thêm thông tin.
- Frontend: Khung chat UI-009 có trạng thái đang xử lý, lịch sử hội thoại, chặn/xử lý gửi lệnh liên tục tránh race condition.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 5.2. `FR-032` — Preview Changes (Xem trước thay đổi trước/sau)
```text
Đọc AGENTS.md (mục 5, 8, 18), Spec FR-032 (docs/superpowers/specs/*fr-032*.md) và Plan FR-032 (docs/superpowers/plans/*fr-032*.md).
Plan FR-032 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: Sinh bản Pending Preview (diff trước/sau: mục thêm, mục sửa, mục xóa, chênh lệch chi phí, cảnh báo ngân sách/trùng giờ) mà KHÔNG ghi đè bảng Itinerary/Activity hiện tại (BR-010).
- Test Backend: Xác nhận DB lịch trình giữ nguyên 100% sau khi tạo Preview.
- Frontend: Thẻ Preview trong UI-009 hiển thị rõ mục thêm ("Mới" + icon), mục xóa (gạch ngang + icon), chênh lệch chi phí (không chỉ dùng màu).
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 5.3. `FR-033` — Confirm / Cancel Changes (Xác nhận hoặc Hủy thay đổi AI)
```text
Đọc AGENTS.md (mục 5, 15), Spec FR-033 (docs/superpowers/specs/*fr-033*.md) và Plan FR-033 (docs/superpowers/plans/*fr-033*.md).
Plan FR-033 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: API Confirm (áp dụng Pending Preview + lưu ItineraryVersion mới gắn ai_message_id trong MỘT @Transactional theo BR-009, BR-010) và API Cancel (đánh dấu hủy, không đổi lịch trình).
- Test Backend bắt buộc: Trước Confirm DB không đổi; Cancel không đổi DB; Confirm tạo version mới đúng dữ liệu; bấm Confirm 2 lần liên tiếp hoặc gửi lệnh liên tục không tạo race condition/lỗi trùng.
- Frontend: Nút "Xác nhận áp dụng" và "Hủy" có loading/disabled khi đang gửi, cập nhật lại Planner & Map sau khi Confirm.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 5.4. Các lệnh chỉnh sửa AI (`FR-026`, `FR-027`, `FR-028`, `FR-030`, `FR-029`, `FR-031`)
- **`FR-026` (Parser câu lệnh thành patch có cấu trúc):**
```text
Đọc Spec và Plan FR-026 trong docs/superpowers/. Dùng skill executing-plans triển khai theo TDD: validate schema JSON patch của AI (sai schema -> ERR-006, không áp dụng), chỉ cho phép các action nằm trong whitelist, test đủ với mock/fixture LLM. Xong chạy verification-before-completion.
```
- **`FR-027` (Thêm hoạt động qua AI):**
```text
Đọc Spec và Plan FR-027 trong docs/superpowers/. Dùng skill executing-plans triển khai theo TDD: thêm hoạt động qua AI phải xác minh địa điểm (BR-014), kiểm tra trùng giờ (BR-006) và đi qua cơ chế Preview (FR-032) + Confirm (FR-033). Xong chạy verification-before-completion.
```
- **`FR-028` (Xóa hoạt động qua AI):**
```text
Đọc Spec và Plan FR-028 trong docs/superpowers/. Dùng skill executing-plans triển khai theo TDD: xác định đúng hoạt động trong phạm vi Trip, không xóa ngoài phạm vi yêu cầu (BR-010), hiển thị gạch ngang ở Preview và chỉ xóa khi Confirm. Xong chạy verification-before-completion.
```
- **`FR-030` (Điều chỉnh ngân sách qua AI):**
```text
Đọc Spec và Plan FR-030 trong docs/superpowers/. Dùng skill executing-plans triển khai theo TDD: tôn trọng ngân sách cứng (BR-015), tính lại tổng ước tính (BR-007) ở Preview và chỉ lưu khi Confirm. Xong chạy verification-before-completion.
```
- **`FR-029` & `FR-031` (Sửa / Sắp xếp lại hoạt động qua AI nếu có trong phạm vi):**
```text
Đọc Spec và Plan của <FR-029 / FR-031> trong docs/superpowers/. Dùng skill executing-plans triển khai theo TDD: kiểm tra BR-004..006, đi qua Preview (FR-032) + Confirm (FR-033). Xong chạy verification-before-completion.
```

---

## 6. GIAI ĐOẠN 5 — Ngân sách & Chi phí (`FR-034`, `FR-035` và `FR-036` → `FR-040`)

### 6.1. `FR-034` — Budget Estimation (Dự toán tổng chi phí)
```text
Đọc AGENTS.md (mục 5, 8, 20), Spec FR-034 (docs/superpowers/specs/*fr-034*.md) và Plan FR-034 (docs/superpowers/plans/*fr-034*.md).
Plan FR-034 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: Tính tổng chi phí dự kiến từ các Activity/hạng mục bằng BigDecimal (BR-007), gắn nhãn ước tính (BR-011), kiểm tra ngưỡng cảnh báo ngân sách (BR-012).
- Frontend: Thẻ KPI ngân sách trên UI-010 phân biệt rõ số "Ước tính" và ngân sách mục tiêu, định dạng tiền tệ VND qua Intl.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 6.2. `FR-035` — Expense Breakdown (Biểu đồ phân bổ chi phí)
```text
Đọc AGENTS.md (mục 8, 20), Spec FR-035 (docs/superpowers/specs/*fr-035*.md) và Plan FR-035 (docs/superpowers/plans/*fr-035*.md).
Plan FR-035 đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: API tổng hợp chi phí theo danh mục (ăn uống, di chuyển, lưu trú, tham quan...) dùng BigDecimal.
- Frontend: Biểu đồ Recharts trên UI-010 có đầy đủ nhãn, chú giải (legend), tách biệt rõ dữ liệu "Ước tính" và "Thực tế", xử lý trạng thái empty khi chưa có chi phí.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

### 6.3. `FR-036` → `FR-040` — Quản lý chi tiêu thực tế & Cảnh báo vượt ngân sách *(khi `OPEN-004` chọn theo dõi thực tế)*
```text
Đọc Spec và Plan của <FR-036 / FR-037 / FR-038 / FR-039 / FR-040> trong docs/superpowers/.
Plan đã được duyệt. Dùng skill executing-plans triển khai theo đúng TDD:
- Backend: CRUD Expense gắn với Trip (kiểm tra BR-008 -> 403/404, số tiền > 0 dùng DECIMAL(15,2)), tính chênh lệch ngân sách vs ước tính vs thực tế, trả cờ/thông tin cảnh báo khi vượt ngân sách (BR-012).
- Frontend: Form thêm/sửa/xóa khoản chi, banner cảnh báo vượt ngân sách (có icon + chữ + % vượt, không chỉ đổi màu), cập nhật KPI & biểu đồ Recharts tức thì.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo diff.
```

---

## 7. GIAI ĐOẠN 6 — Hoàn thiện MVP & Kiểm thử QA (`UI-001`, `QA-01`)

### 7.1. `UI-001` — Landing Page
```text
Đọc AGENTS.md (mục 8), DESIGN.md (mục 1, 3, 7), Spec UI-001 (docs/superpowers/specs/*ui-001*.md) và Plan UI-001 (docs/superpowers/plans/*ui-001*.md).
Plan UI-001 đã được duyệt. Dùng skill executing-plans triển khai theo đúng Plan:
- Phong cách Modern Editorial + AI SaaS, dùng Playfair Display chọn lọc cho headline, Motion scroll-reveal tôn trọng prefers-reduced-motion.
- Kiểm tra responsive ở 390px, 768px, 1280px; mọi ảnh có alt, nút/link dùng được bằng bàn phím, không lỗi console.
Xong dùng verification-before-completion chạy npm run lint; npm run typecheck; npm run build trong frontend/, báo cáo diff.
```

### 7.2. `QA-01` — Kiểm thử toàn diện MVP, Edge Cases & AI Evaluation
```text
Đọc AGENTS.md (mục 10, 11, 19), SRS mục 11.2, 11.3, 13.4, Spec QA-01 (docs/superpowers/specs/*qa-01*.md) và Plan QA-01 (docs/superpowers/plans/*qa-01*.md).
Plan QA-01 đã được duyệt. Dùng skill executing-plans triển khai đầy đủ bộ kiểm thử:
1) Edge cases bắt buộc: ngân sách quá thấp, chuyến 1 ngày, không chọn sở thích, ngày kết thúc < ngày bắt đầu, địa điểm không tồn tại/đóng cửa, hoạt động trùng giờ (409), AI trả thiếu trường (ERR-006), gửi lệnh liên tục, truy cập chuyến đi của người khác (403 AC-013), API private không token (401), AI/Stadia không khả dụng (ERR-005/ERR-007).
2) AI Evaluation suite dùng mock/fixture (không gọi API thật tốn phí).
3) Kiểm tra UI responsive 390 / 768 / 1280px, keyboard focus, prefers-reduced-motion.
Xong dùng verification-before-completion chạy toàn bộ test Backend và lint/typecheck/build Frontend, tổng hợp báo cáo kết quả và các phần chưa kiểm chứng (nếu có).
```

---

## 8. Điều phối khi thực thi Plan bị gián đoạn, gặp lỗi hoặc bàn giao phiên mới

### 8.1. Tiếp tục Plan đang làm dở ở phiên chat mới
```text
Đọc AGENTS.md, Spec <ĐƯỜNG_DẪN_SPEC> và Plan <ĐƯỜNG_DẪN_PLAN>. Chạy git status --short và git diff --stat để xác định những Task/Step đã hoàn thành. Dùng skill executing-plans tiếp tục từ Task tiếp theo chưa xong, không làm lại phần đã pass.
```

### 8.2. Khi một Task bị fail test hoặc lỗi build
```text
Task <SỐ_TASK> trong Plan <ĐƯỜNG_DẪN_PLAN> đang bị lỗi. Dùng skill systematic-debugging: giữ nguyên phạm vi Plan, tìm nguyên nhân gốc từ log lỗi/test thất bại (không đoán mò hay sửa thử), viết/chạy test tái hiện, sửa tối thiểu rồi chạy verification-before-completion xác nhận pass trước khi qua Task kế tiếp.
```

### 8.3. Bộ lệnh kiểm chứng chuẩn trước khi commit mỗi `CORE` / `FR`
```powershell
# Backend (từ thư mục gốc)
cd backend; .\gradlew.bat test

# Frontend (từ thư mục gốc)
cd frontend; npm run lint; npm run typecheck; npm run build

# Kiểm tra phạm vi thay đổi (ở thư mục gốc)
git status --short
git diff --stat
```
