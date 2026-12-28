# Bộ câu lệnh triển khai chi tiết theo từng giai đoạn — AI Travel Planner

> Tài liệu này hướng dẫn từng bước và cung cấp **câu lệnh copy-paste chi tiết cho từng `CORE` và từng `FR-xxx`** trong [ke_hoach.md](ke_hoach.md), tuân thủ [AGENTS.md](AGENTS.md), [DESIGN.md](DESIGN.md) và quy trình Superpowers v7.0.2 (`docs/vendor/superpowers/`).

---

## 0. Quy tắc vận hành chung trước khi gửi câu lệnh

1. **Mỗi chức năng = 1 vòng đời 4 bước độc lập:** `Spec (brainstorming)` → `Plan (writing-plans)` → `Code (executing-plans / subagent-driven-development)` → `Verify (verification-before-completion + requesting-code-review)`.
2. **Không nhảy bước:** Chỉ gửi lệnh Bước 2 khi bạn đã đọc và duyệt file Spec ở Bước 1; chỉ gửi lệnh Bước 3 khi đã duyệt Plan ở Bước 2.
3. **Chốt `OPEN-001…008` trước khi code:** Nếu câu lệnh yêu cầu chốt `OPEN-xxx`, hãy trả lời agent rõ ràng lựa chọn của bạn trước khi agent viết Plan.
4. **Mỗi `FR` xong nên tách commit riêng** (agent chỉ chuẩn bị `git status` / `git diff` / commit message, không tự `push`).
5. **Khi phiên chat dài (> 15–20 lượt):** gõ `/compact` hoặc mở phiên mới với câu lệnh bàn giao ở Mục 9.

---

## 1. GIAI ĐOẠN 0 — Nền tảng kỹ thuật, DB & Bảo mật (`CORE-01`, `CORE-02`, `CORE-03`)

**Mục tiêu:** Dựng khung DB migration, JWT Security, Error Handler chuẩn và Frontend AppShell để mọi `FR` phía sau bám vào làm nhanh, không sửa đi sửa lại nền móng.

### 1.1. `CORE-01` — Schema DB, Migration & Chuẩn hóa Package Backend
- **File đích:**
  - Spec: `docs/superpowers/specs/YYYY-MM-DD-core-01-db-migration-design.md`
  - Plan: `docs/superpowers/plans/YYYY-MM-DD-core-01-db-migration.md`
- **Bước 1 (Viết Spec):**
```text
Dùng skill brainstorming, đọc AGENTS.md (mục 14, 15, 17), docs/diagrams/ai_travel_planner.dbml và thư mục backend/ hiện tại. Hỏi tôi để chốt:
1) Chọn Flyway hay Liquibase cho DB migration.
2) Tên package gốc thay cho com.backend (ví dụ com.travelplanner).
3) Cách chạy test DB (H2 MySQL mode hay Testcontainers) và profile dev/test/prod.
Sau khi tôi trả lời, hãy viết Spec cho CORE-01 vào docs/superpowers/specs/.
```
- **Bước 2 (Viết Plan):**
```text
Spec CORE-01 đã duyệt. Dùng skill writing-plans viết Implementation Plan cho CORE-01 vào docs/superpowers/plans/. Chia Task rõ ràng: refactor package gốc, thêm application-dev/test/prod.yaml, tạo migration V1__init_schema.sql từ ai_travel_planner.dbml, và kiểm chứng BackendApplicationTests chạy pass không cần MySQL local.
```
- **Bước 3 (Thực thi):**
```text
Plan CORE-01 đã duyệt. Dùng skill executing-plans triển khai từng Task theo TDD, không gộp thay đổi ngoài phạm vi.
```
- **Bước 4 (Kiểm chứng):**
```text
Dùng skill verification-before-completion: chạy .\gradlew.bat test trong backend/ và kiểm tra migration + khởi động test context pass 100%, báo cáo diff để tôi review.
```
ĐÃ XONGGGG

### 1.2. `CORE-02` — Hạ tầng Security JWT, Error Handling & API Client
- **File đích:**
  - Spec: `docs/superpowers/specs/YYYY-MM-DD-core-02-security-jwt-design.md`
  - Plan: `docs/superpowers/plans/YYYY-MM-DD-core-02-security-jwt.md`
- **Bước 1 (Viết Spec):**
```text
Dùng skill brainstorming, đọc AGENTS.md (mục 6, 7, 15, 16) và SecurityConfig.java / GlobalExceptionHandler.java hiện tại. Viết Spec cho CORE-02 gồm:
- JWT Access Token + Refresh Token (thời hạn, thuật toán ký, biến môi trường JWT_SECRET).
- Quy tắc phân quyền mặc định (public /api/auth/**, private mọi /api/** còn lại -> 401 ERR-004).
- Chuẩn hóa ApiErrorResponse cho ERR-001, ERR-002, ERR-003, ERR-004, ERR-010.
- Lớp frontend/src/services/api-client.ts xử lý gắn token, refresh/đăng xuất khi 401, parse lỗi chuẩn.
```
- **Bước 2 (Viết Plan):**
```text
Spec CORE-02 đã duyệt. Dùng skill writing-plans viết Plan cho CORE-02 vào docs/superpowers/plans/, kèm Review Focus cho token hết hạn, token sai chữ ký, thiếu JWT_SECRET và lỗi mạng ở Frontend.
```
- **Bước 3 (Thực thi) & Bước 4 (Kiểm chứng):**
```text
Plan CORE-02 đã duyệt. Dùng skill executing-plans triển khai từng Task theo TDD (viết test trước). Xong chạy verification-before-completion với .\gradlew.bat test và npm run typecheck && npm run build.
```
ĐÃ XONGGGG

### 1.3. `CORE-03` — Frontend AppShell, Router, i18n & Công cụ Lint
- **File đích:**
  - Spec: `docs/superpowers/specs/YYYY-MM-DD-core-03-frontend-shell-design.md`
  - Plan: `docs/superpowers/plans/YYYY-MM-DD-core-03-frontend-shell.md`
- **Bước 1 (Viết Spec):**
```text
Dùng skill brainstorming, đọc DESIGN.md (mục 5, 8, 9) và AGENTS.md (mục 20). Viết Spec cho CORE-03 gồm:
- AppShell responsive (Desktop sidebar trái, Tablet thu gọn, Mobile thanh điều hướng đáy).
- Router (React Router hoặc giải pháp nhẹ tương thích React 19) + PrivateRoute guard.
- Hạ tầng i18n VI/EN (không hard-code chuỗi UI) + formatter ngày dd/MM/yyyy và tiền VND qua Intl.
- Chuyển frontend/vite.config.js sang vite.config.ts và thêm ESLint + script npm run lint.
```
- **Bước 2 → 4:**
```text
Spec CORE-03 đã duyệt. Dùng skill writing-plans viết Plan cho CORE-03. Sau khi tôi duyệt Plan, triển khai bằng executing-plans và kiểm chứng npm run lint, npm run typecheck, npm run build.
```

### Stage Gate (Điều kiện qua Giai đoạn 0)
- `cd backend; .\gradlew.bat test` → **PASS** (toàn bộ test kể cả `BackendApplicationTests`).
- `cd frontend; npm run lint; npm run typecheck; npm run build` → **PASS**.
ĐÃ XONGGGG

---

## 2. GIAI ĐOẠN 1 — Xác thực tài khoản MVP (`FR-001`, `FR-002`, `FR-003`)

*(Nếu muốn làm luôn Hồ sơ người dùng ở giai đoạn này thì chạy thêm `FR-004`, `FR-005`, `FR-006` theo mẫu tương tự.)*

### 2.1. `FR-001` — Register (Đăng ký tài khoản)
- **Bước 1 (Spec):**
```text
Dùng skill brainstorming viết Spec cho FR-001 (Register) vào docs/superpowers/specs/ dựa trên SRS mục 3.1, 7.2 (User), 8.3 (POST /api/auth/register) và DESIGN.md. Quy định rõ: validate email/password, băm mật khẩu BCrypt/Argon2, trả lỗi khi email đã tồn tại (không lộ thông tin thừa), màn hình UI-002 đủ trạng thái loading/error/accessibility.
```
- **Bước 2 (Plan):**
```text
Spec FR-001 đã duyệt. Dùng skill writing-plans viết Plan cho FR-001 vào docs/superpowers/plans/ theo chuẩn TDD (Backend controller/service/repository tests + Frontend form validation).
```
- **Bước 3 & 4 (Code & Verify):**
```text
Plan FR-001 đã duyệt. Dùng skill executing-plans triển khai từng Task. Xong dùng verification-before-completion chạy test Backend + typecheck/lint/build Frontend và kiểm tra không trả passwordHash trong response/log.
```

### 2.2. `FR-002` — Login (Đăng nhập)
- **Bước 1 (Spec):**
```text
Dùng skill brainstorming viết Spec cho FR-002 (Login) vào docs/superpowers/specs/ theo SRS mục 3.1, 8.3 (POST /api/auth/login, POST /api/auth/refresh). Nêu rõ xử lý sai email/mật khẩu (thông báo chung không tiết lộ email nào tồn tại), trả access/refresh token, màn hình UI-003 và điều hướng vào Dashboard sau khi đăng nhập.
```
- **Bước 2 → 4:**
```text
Spec FR-002 đã duyệt. Dùng skill writing-plans viết Plan cho FR-002. Sau khi duyệt Plan, dùng executing-plans triển khai theo TDD và chạy verification-before-completion kiểm chứng cả Backend và Frontend.
```

### 2.3. `FR-003` — Logout (Đăng xuất)
- **Bước 1 → 4:**
```text
Dùng skill brainstorming viết Spec cho FR-003 (Logout) theo SRS mục 8.3 (POST /api/auth/logout): thu hồi/vô hiệu refresh token ở Backend (nếu lưu DB/blacklist) và xóa phiên ở Frontend, điều hướng về Login/Landing. Sau khi tôi duyệt Spec, dùng writing-plans viết Plan và executing-plans triển khai + chạy test kiểm chứng.
```

### Stage Gate (Điều kiện qua Giai đoạn 1)
- Luồng **Đăng ký → Đăng nhập → Gọi API private → Đăng xuất → Gọi lại API private bị 401 (`ERR-004`)** đều có test tự động pass.

---

## 3. GIAI ĐOẠN 2 — Khám phá điểm đến & Quản lý chuyến đi (`FR-007`, `FR-008`, `FR-012` → `FR-016`)

**Chốt trước khi bắt đầu:** `OPEN-001` (Đối tượng người dùng), `OPEN-002` (Việt Nam hay Quốc tế), `OPEN-006` (Nguồn dữ liệu địa điểm).

### 3.1. `FR-012` — Create Trip (Tạo chuyến đi & Trip Builder `UI-006`)
- **Bước 1 (Spec):**
```text
Bắt đầu Giai đoạn 2 với FR-012. Dùng skill brainstorming:
1) Hỏi tôi chốt OPEN-001, OPEN-002, OPEN-006 trước.
2) Viết Spec cho FR-012 (POST /api/trips + UI-006 Trip Builder nhiều bước) theo SRS mục 3.3, UC-03, BR-001 (endDate >= startDate), BR-002 (budget > 0), BR-003 (numberOfPeople > 0), BR-013 (múi giờ), DESIGN.md mục 4 (chip chọn sở thích có dấu tích, không chỉ đổi màu).
```
- **Bước 2 (Plan):**
```text
Spec FR-012 đã duyệt. Dùng skill writing-plans viết Plan cho FR-012, kèm Review Focus cho: endDate < startDate, budget <= 0, không chọn sở thích nào, quay lại bước trước không mất dữ liệu ở Trip Builder.
```
- **Bước 3 & 4:**
```text
Plan FR-012 đã duyệt. Dùng skill executing-plans triển khai theo TDD và chạy verification-before-completion.
```

### 3.2. `FR-015` (List Trips / Dashboard `UI-004`), `FR-016` (Trip Detail `UI-007`), `FR-013` (Edit Trip)
*(Các tính năng này độc lập tương đối sau khi đã có Entity/Service nền từ `FR-012`, có thể chạy lần lượt hoặc dùng `/teamwork`.)*
- **Chạy từng FR (khuyến nghị để dễ review):**
```text
Dùng skill brainstorming viết Spec cho FR-015 (GET /api/trips phân trang, tìm/lọc cơ bản, Dashboard UI-004) và đảm bảo chỉ trả chuyến đi của user hiện tại (BR-008). Chờ tôi duyệt Spec trước khi viết Plan.
```
```text
Dùng skill brainstorming viết Spec cho FR-016 (GET /api/trips/{id} + UI-007 Trip Detail) theo BR-008 (truy cập chuyến đi người khác trả 403 ERR-003, không tồn tại trả 404 ERR-002). Chờ tôi duyệt Spec trước khi viết Plan.
```
```text
Dùng skill brainstorming viết Spec cho FR-013 (PUT/PATCH /api/trips/{id}) kiểm tra lại BR-001..003, BR-008 và cảnh báo nếu rút ngắn ngày làm hoạt động cũ nằm ngoài chuyến đi. Chờ tôi duyệt Spec trước khi viết Plan.
```
- *(Sau mỗi Spec được duyệt, dùng cùng mẫu Bước 2 `writing-plans` → Bước 3 `executing-plans` → Bước 4 `verification-before-completion`.)*

### 3.3. `FR-007` (Search Destination) & `FR-008` (Destination Detail) — `UI-005`
```text
Dùng skill brainstorming viết Spec cho FR-007 (Tìm kiếm điểm đến, kết nối GET /api/destinations và GET /api/places/search đã có) và FR-008 (Chi tiết điểm đến UI-005, nút "Tạo chuyến đi tới đây" chuyển sang Trip Builder). Tách thành 2 Spec và 2 Plan riêng theo ke_hoach.md.
```

### Stage Gate (Điều kiện qua Giai đoạn 2)
- Test `AC-013` (truy cập chuyến đi của tài khoản khác bị từ chối `403`) pass.
- Test `BR-001…003` (ngày, ngân sách, số người) pass ở cả Backend và Frontend.

---

## 4. GIAI ĐOẠN 3 — AI tạo lịch trình & Itinerary Planner (`FR-018` → `FR-021`, `FR-041` → `FR-043`, `FR-045`)

**Chốt trước khi bắt đầu:** `OPEN-003` (Vai trò AI), `OPEN-008` (Nhà cung cấp AI / LLM, model, timeout, hạn mức).

### 4.1. `FR-018` — Generate Itinerary (Core AI Gateway + Schema Validator)
- **Bước 1 (Spec):**
```text
/boost
Bắt đầu Giai đoạn 3 với FR-018. Dùng skill brainstorming hỏi tôi chốt OPEN-003 và OPEN-008 trước. Sau đó viết Spec chi tiết cho FR-018 (POST /api/trips/{id}/generate-itinerary):
- Prompt template có phiên bản, tách system instruction / trip context / user preferences, chống prompt injection, không gửi PII.
- Timeout, retry có backoff (ERR-005), ghi nhận usage (FR-055).
- JSON Schema Validator bắt buộc trước khi lưu (ERR-006: sai cấu trúc không lưu, ghi log an toàn).
- Lưu Itinerary + ItineraryDay + Activity + ItineraryVersion (version 1) trong MỘT @Transactional (BR-009).
- Xử lý ngân sách cứng (BR-015).
```
- **Bước 2 (Plan):**
```text
Spec FR-018 đã duyệt. Dùng skill writing-plans viết Plan cho FR-018, bắt buộc dùng mock/fixture LLM trong test tự động (không gọi API thật), phủ đủ Review Focus: AI trả thiếu trường (ERR-006), AI timeout (ERR-005), chuyến 1 ngày, không chọn sở thích, ngân sách cứng quá thấp (BR-015).
```
- **Bước 3 & 4:**
```text
Plan FR-018 đã duyệt. Dùng skill subagent-driven-development để triển khai và review kỹ từng Task. Xong chạy verification-before-completion.
```

### 4.2. `FR-019` (Daily Schedule), `FR-020` (Place Recommendation + Verification), `FR-021` (Activity Recommendation)
- **Lệnh viết Spec cho `FR-020` (gắn với `PlaceVerificationService` đã có):**
```text
Dùng skill brainstorming viết Spec cho FR-020: gắn PlaceVerificationService và StadiaGeocodingClient đã có vào luồng sau khi AI sinh địa điểm, đặt is_verified (BR-014), giữ luồng không gãy khi Stadia trả 429/5xx/timeout (ERR-007) và hiển thị huy hiệu "Chưa xác minh" trên UI.
```
- **Lệnh viết Spec cho `FR-019` & `FR-021`:**
```text
Dùng skill brainstorming viết Spec riêng cho FR-019 (phân chia theo ngày & khung Sáng/Trưa/Chiều/Tối, xử lý múi giờ BR-013) và FR-021 (đề xuất hoạt động khớp sở thích chuyến đi, gắn nhãn chi phí "Ước tính" BR-011).
```

### 4.3. `FR-041` (View Daily Itinerary), `FR-042` (View Map), `FR-043` (Manual Edit Activity), `FR-045` (Save Version)
- **Lệnh kết nối `ItineraryPlanner.tsx` & `MapView.tsx` với Backend thật:**
```text
Dùng skill brainstorming viết Spec cho FR-041 (GET lịch trình theo ngày) và FR-042 (View Map): thay dữ liệu mẫu trong ItineraryPlanner.tsx bằng API thật, giữ đồng bộ 2 chiều thẻ hoạt động <-> marker Stadia Maps, bỏ qua marker thiếu tọa độ.
```
- **Lệnh chỉnh sửa thủ công `FR-043` & lưu phiên bản `FR-045`:**
```text
Dùng skill brainstorming viết Spec cho FR-043 (Thêm/sửa/xóa/đổi thứ tự hoạt động thủ công: kiểm tra BR-004 nằm trong ngày đi, BR-005 giờ kết thúc > bắt đầu, BR-006 trùng giờ trả 409 ERR-009, hỗ trợ cả dnd-kit và nút lên/xuống) và FR-045 (lưu & xem/khôi phục ItineraryVersion theo BR-009). Tách thành 2 Spec và 2 Plan riêng.
```

### Stage Gate (Điều kiện qua Giai đoạn 3)
- Tạo chuyến đi → AI sinh lịch trình (mock/dev) → xác minh địa điểm (`is_verified`) → xem & sửa hoạt động trên `ItineraryPlanner` + `MapView` → kiểm tra `ItineraryVersion` lưu đúng trong DB.

---

## 5. GIAI ĐOẠN 4 — Trợ lý AI chỉnh sửa hội thoại & Preview (`FR-025` → `FR-033`)

**Nguyên tắc bất biến (`BR-010`):** AI **không bao giờ** tự ghi đè lịch trình. Mọi chỉnh sửa phải qua **Pending Preview** → người dùng bấm **Xác nhận áp dụng** mới lưu DB và tạo `ItineraryVersion` mới.

### 5.1. `FR-025` (AI Chat), `FR-032` (Preview Changes), `FR-033` (Confirm/Cancel Changes)
- **Bước 1 (Spec — làm 3 Spec hoặc Spec khung cho từng FR theo `ke_hoach.md`):**
```text
/grill-me
Bắt đầu Giai đoạn 4: tôi muốn chốt thiết kế cho FR-025 (AI Chat & AIConversation/AIMessage), FR-032 (Preview Changes trước/sau) và FR-033 (Confirm/Cancel Changes + lưu ItineraryVersion trong 1 @Transactional). Hãy phỏng vấn tôi các điểm cần làm rõ rồi viết 3 Spec tương ứng vào docs/superpowers/specs/.
```
- **Bước 2 → 4:** Sau khi duyệt từng Spec, chạy `writing-plans` → `executing-plans` → `verification-before-completion` (bắt buộc có test: *trước khi Confirm, DB lịch trình không đổi; Cancel không làm thay đổi lịch trình; gửi lệnh liên tục không tạo race condition*).

### 5.2. Các thao tác chỉnh sửa bằng AI (`FR-026`, `FR-027`, `FR-028`, `FR-030`, `FR-029`, `FR-031`)
```text
Dùng skill brainstorming viết Spec & Plan lần lượt cho từng lệnh chỉnh sửa AI:
- FR-026 (Parser câu lệnh thành patch có cấu trúc + validate schema)
- FR-027 (Thêm hoạt động qua AI + xác minh địa điểm)
- FR-028 (Xóa hoạt động qua AI)
- FR-030 (Điều chỉnh ngân sách qua AI, tôn trọng BR-015)
Đảm bảo mỗi lệnh đều đi qua cơ chế Preview của FR-032 và Confirm của FR-033.
```

### Stage Gate (Điều kiện qua Giai đoạn 4)
- Giao diện `UI-009` hiển thị thẻ xem trước trước/sau (mục thêm "Mới", mục xóa gạch ngang, chênh lệch chi phí), nút **Xác nhận áp dụng** / **Hủy**, không tự sửa DB khi chưa bấm xác nhận.

---

## 6. GIAI ĐOẠN 5 — Ngân sách & Chi phí (`FR-034`, `FR-035` + `FR-036…040`)

**Chốt trước khi bắt đầu:** `OPEN-004` (Chỉ dự toán hay Dự toán + Theo dõi thực tế).

```text
Bắt đầu Giai đoạn 5 theo ke_hoach.md:
1) Hỏi tôi chốt OPEN-004 trước.
2) Dùng skill brainstorming viết Spec riêng cho FR-034 (Budget Estimation - tổng chi phí dự kiến từ Activity, BR-007/BR-011) và FR-035 (Expense Breakdown - biểu đồ Recharts phân loại chi phí có nhãn/chú giải, tách biệt số "Ước tính" và "Thực tế").
```
*(Nếu `OPEN-004` chọn cả theo dõi thực tế, chạy tiếp chu kỳ 4 bước cho `FR-036` Add Expense → `FR-037` Edit → `FR-038` Delete → `FR-039` Budget Warning `BR-012` → `FR-040` Budget Comparison.)*

### Stage Gate (Điều kiện qua Giai đoạn 5)
- Thay đổi chi phí hoạt động hoặc khoản chi thực tế → thẻ KPI & biểu đồ Recharts ở `UI-010` cập nhật đúng; vượt ngân sách hiện banner `warning` (icon + chữ + % vượt, không chỉ đổi màu).

---

## 7. GIAI ĐOẠN 6 — Hoàn thiện MVP & Kiểm thử QA (`UI-001`, `QA-01`)

### 7.1. `UI-001` — Landing Page
```text
Dùng skill brainstorming viết Spec cho UI-001 (Landing Page) theo DESIGN.md mục 1, 3, 7 (Modern Editorial, Playfair Display chọn lọc, Motion scroll-reveal tôn trọng prefers-reduced-motion, responsive 390 / 768 / 1280px). Sau khi duyệt Spec, viết Plan và triển khai.
```

### 7.2. `QA-01` — Kiểm thử toàn diện MVP, Edge Cases & AI Evaluation
```text
/plan
Thực hiện QA-01 theo ke_hoach.md, AGENTS.md mục 10, 19 và SRS mục 11.2, 11.3, 13.4:
1) Viết Spec & Plan cho bộ test tự động phủ toàn bộ tình huống đặc biệt: ngân sách quá thấp, chuyến 1 ngày, không chọn sở thích, ngày kết thúc < ngày bắt đầu, địa điểm không tồn tại, hoạt động trùng giờ, AI trả thiếu trường (ERR-006), gửi lệnh liên tục, truy cập chuyến đi người khác (403 AC-013), AI/Stadia không khả dụng (ERR-005/ERR-007).
2) Chạy AI Evaluation suite với mock/fixture.
3) Kiểm tra responsive 390 / 768 / 1280px, keyboard focus và prefers-reduced-motion.
```

---

## 8. Giai đoạn Mở rộng (Sau khi MVP ổn định)

Chỉ bắt đầu khi toàn bộ **Giai đoạn 0 → 6** đã pass Stage Gate:
- **Should Have còn lại:** `FR-004…006` (Profile & Reset mật khẩu), `FR-014` (Xóa chuyến đi), `FR-017` (Lịch sử chuyến đi), `FR-022…024` (Thời gian di chuyển, tối ưu tuyến, tạo lại lịch trình), `FR-051…053`, `FR-055` (Admin `UI-012`).
- **Could Have:** `FR-009…011`, `FR-044`, `FR-046` (Xuất PDF), `FR-047…050` (Chia sẻ & cộng tác), `FR-054`, `FR-056`.

Câu lệnh mẫu khi làm từng tính năng mở rộng:
```text
Dùng skill brainstorming viết Spec cho <MÃ_FR> vào docs/superpowers/specs/, kiểm tra ảnh hưởng tới schema DB (migration mới) và các tính năng MVP hiện có (không làm gãy test cũ). Chờ tôi duyệt Spec trước khi viết Plan.
```

---

## 9. Câu lệnh xử lý sự cố & quản lý phiên làm việc

### Khi gặp bug hoặc test fail bất ngờ
```text
Dùng skill systematic-debugging: không đoán mò hay sửa thử. Hãy tái hiện lỗi bằng test thất bại trước, tìm nguyên nhân gốc, sửa tối thiểu và chạy verification-before-completion xác nhận pass.
```

### Khi phiên chat dài và cần chuyển sang phiên mới
1. Gõ `/compact` nếu muốn giữ lại cùng phiên chat.
2. Hoặc mở phiên chat mới và dán câu lệnh bàn giao:
```text
Đọc AGENTS.md, ke_hoach.md và kiểm tra các file mới nhất trong docs/superpowers/specs/ và docs/superpowers/plans/. Hiện tại dự án đã hoàn thành tới <MÃ_FR_VỪA_XONG>. Hãy tiếp tục Bước <1/2/3/4> cho <MÃ_FR_TIẾP_THEO>.
```

### Lệnh kiểm tra nhanh trước khi commit mỗi `FR`
```powershell
# Backend
cd backend; .\gradlew.bat test

# Frontend
cd frontend; npm run lint; npm run typecheck; npm run build

# Kiểm tra thay đổi (ở thư mục gốc)
git status --short
git diff --stat
```
