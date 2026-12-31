# Bộ câu lệnh thực thi chi tiết các Spec & Plan — AI Travel Planner

> Tài liệu đồng hành cùng [cau_lenh_trien_khai.md](cau_lenh_trien_khai.md), cung cấp **câu lệnh thực thi đầy đủ, chi tiết và độc lập cho từng `CORE`, `FR-xxx`, `UI-001` và `QA-01`** bám sát **36 cặp Spec & Plan** đã tạo trong `docs/superpowers/specs/` và `docs/superpowers/plans/`.

---

## 0. Hiện trạng Spec & Plan, Quyết định `OPEN` & Quy tắc thực thi

### 0.1. Các quyết định `OPEN-001…008` đã chốt cho toàn bộ MVP
- **`OPEN-001` (Đối tượng người dùng):** Tất cả (Cá nhân + Nhóm bạn, gia đình).
- **`OPEN-002` (Phạm vi địa lý):** Việt Nam trước, sẵn sàng mở rộng Quốc tế.
- **`OPEN-003` (Vai trò AI):** Trợ lý hội thoại + tạo lịch trình (luôn qua Preview & Xác nhận `BR-010`).
- **`OPEN-004` (Ngân sách):** Dự toán + Theo dõi chi phí thực tế (`FR-034…040`).
- **`OPEN-006` (Nguồn dữ liệu địa điểm):** Kết hợp Stadia Maps API (`PlaceController` / `PlaceVerificationService`) + bảng `destination`/`place` trong DB.
- **`OPEN-007` (Bản đồ):** React Leaflet + Stadia Maps `alidade_smooth` (`MapView.tsx` / `map-config.ts`).
- **`OPEN-008` (Nhà cung cấp AI):** Google Gemini API qua interface trừu tượng (test tự động dùng mock/fixture LLM).

### 0.2. Bảng tổng hợp Spec & Plan (36/36 MVP)

| Giai đoạn | Mã | Spec (`docs/superpowers/specs/...`) | Plan (`docs/superpowers/plans/...`) | Trạng thái |
|---|---|---|---|---|
| **0** | `CORE-01` | [2026-12-24-core-01-db-migration-design.md](docs/superpowers/specs/2026-12-24-core-01-db-migration-design.md) | [2026-12-24-core-01-db-migration.md](docs/superpowers/plans/2026-12-24-core-01-db-migration.md) | **Đã triển khai** |
| **0** | `CORE-02` | [2026-12-28-core-02-security-jwt-design.md](docs/superpowers/specs/2026-12-28-core-02-security-jwt-design.md) | [2026-12-28-core-02-security-jwt.md](docs/superpowers/plans/2026-12-28-core-02-security-jwt.md) | **Đã triển khai** |
| **0** | `CORE-03` | [2026-12-28-core-03-frontend-shell-i18n-design.md](docs/superpowers/specs/2026-12-28-core-03-frontend-shell-i18n-design.md) | [2026-12-28-core-03-frontend-shell-i18n.md](docs/superpowers/plans/2026-12-28-core-03-frontend-shell-i18n.md) | **Đã triển khai** |
| **1** | `FR-001` | [2026-12-28-fr-001-register-design.md](docs/superpowers/specs/2026-12-28-fr-001-register-design.md) | [2026-12-28-fr-001-register.md](docs/superpowers/plans/2026-12-28-fr-001-register.md) | Sẵn sàng thực thi |
| **1** | `FR-002` | [2026-12-28-fr-002-login-design.md](docs/superpowers/specs/2026-12-28-fr-002-login-design.md) | [2026-12-28-fr-002-login.md](docs/superpowers/plans/2026-12-28-fr-002-login.md) | Sẵn sàng thực thi |
| **1** | `FR-003` | [2026-12-28-fr-003-logout-design.md](docs/superpowers/specs/2026-12-28-fr-003-logout-design.md) | [2026-12-28-fr-003-logout.md](docs/superpowers/plans/2026-12-28-fr-003-logout.md) | Sẵn sàng thực thi |
| **2** | `FR-007` | [2026-12-28-fr-007-search-destination-design.md](docs/superpowers/specs/2026-12-28-fr-007-search-destination-design.md) | [2026-12-28-fr-007-search-destination.md](docs/superpowers/plans/2026-12-28-fr-007-search-destination.md) | Sẵn sàng thực thi |
| **2** | `FR-008` | [2026-12-28-fr-008-destination-detail-design.md](docs/superpowers/specs/2026-12-28-fr-008-destination-detail-design.md) | [2026-12-28-fr-008-destination-detail.md](docs/superpowers/plans/2026-12-28-fr-008-destination-detail.md) | Sẵn sàng thực thi |
| **2** | `FR-012` | [2026-12-28-fr-012-create-trip-design.md](docs/superpowers/specs/2026-12-28-fr-012-create-trip-design.md) | [2026-12-28-fr-012-create-trip.md](docs/superpowers/plans/2026-12-28-fr-012-create-trip.md) | Sẵn sàng thực thi |
| **2** | `FR-013` | [2026-12-28-fr-013-edit-trip-design.md](docs/superpowers/specs/2026-12-28-fr-013-edit-trip-design.md) | [2026-12-28-fr-013-edit-trip.md](docs/superpowers/plans/2026-12-28-fr-013-edit-trip.md) | Sẵn sàng thực thi |
| **2** | `FR-015` | [2026-12-28-fr-015-list-trips-design.md](docs/superpowers/specs/2026-12-28-fr-015-list-trips-design.md) | [2026-12-28-fr-015-list-trips.md](docs/superpowers/plans/2026-12-28-fr-015-list-trips.md) | Sẵn sàng thực thi |
| **2** | `FR-016` | [2026-12-28-fr-016-trip-detail-design.md](docs/superpowers/specs/2026-12-28-fr-016-trip-detail-design.md) | [2026-12-28-fr-016-trip-detail.md](docs/superpowers/plans/2026-12-28-fr-016-trip-detail.md) | Sẵn sàng thực thi |
| **3** | `FR-018` | [2026-12-28-fr-018-generate-itinerary-design.md](docs/superpowers/specs/2026-12-28-fr-018-generate-itinerary-design.md) | [2026-12-28-fr-018-generate-itinerary.md](docs/superpowers/plans/2026-12-28-fr-018-generate-itinerary.md) | Sẵn sàng thực thi |
| **3** | `FR-019` | [2026-12-28-fr-019-daily-schedule-design.md](docs/superpowers/specs/2026-12-28-fr-019-daily-schedule-design.md) | [2026-12-28-fr-019-daily-schedule.md](docs/superpowers/plans/2026-12-28-fr-019-daily-schedule.md) | Sẵn sàng thực thi |
| **3** | `FR-020` | [2026-12-28-fr-020-place-recommendation-design.md](docs/superpowers/specs/2026-12-28-fr-020-place-recommendation-design.md) | [2026-12-28-fr-020-place-recommendation.md](docs/superpowers/plans/2026-12-28-fr-020-place-recommendation.md) | Sẵn sàng thực thi |
| **3** | `FR-021` | [2026-12-28-fr-021-activity-recommendation-design.md](docs/superpowers/specs/2026-12-28-fr-021-activity-recommendation-design.md) | [2026-12-28-fr-021-activity-recommendation.md](docs/superpowers/plans/2026-12-28-fr-021-activity-recommendation.md) | Sẵn sàng thực thi |
| **3** | `FR-041` | [2026-12-28-fr-041-view-daily-itinerary-design.md](docs/superpowers/specs/2026-12-28-fr-041-view-daily-itinerary-design.md) | [2026-12-28-fr-041-view-daily-itinerary.md](docs/superpowers/plans/2026-12-28-fr-041-view-daily-itinerary.md) | Sẵn sàng thực thi |
| **3** | `FR-042` | [2026-12-28-fr-042-view-map-design.md](docs/superpowers/specs/2026-12-28-fr-042-view-map-design.md) | [2026-12-28-fr-042-view-map.md](docs/superpowers/plans/2026-12-28-fr-042-view-map.md) | Sẵn sàng thực thi |
| **3** | `FR-043` | [2026-12-28-fr-043-manual-edit-activity-design.md](docs/superpowers/specs/2026-12-28-fr-043-manual-edit-activity-design.md) | [2026-12-28-fr-043-manual-edit-activity.md](docs/superpowers/plans/2026-12-28-fr-043-manual-edit-activity.md) | Sẵn sàng thực thi |
| **3** | `FR-045` | [2026-12-28-fr-045-save-version-design.md](docs/superpowers/specs/2026-12-28-fr-045-save-version-design.md) | [2026-12-28-fr-045-save-version.md](docs/superpowers/plans/2026-12-28-fr-045-save-version.md) | Sẵn sàng thực thi |
| **4** | `FR-025` | [2026-12-28-fr-025-ai-chat-design.md](docs/superpowers/specs/2026-12-28-fr-025-ai-chat-design.md) | [2026-12-28-fr-025-ai-chat.md](docs/superpowers/plans/2026-12-28-fr-025-ai-chat.md) | Sẵn sàng thực thi |
| **4** | `FR-026` | [2026-12-28-fr-026-modify-itinerary-design.md](docs/superpowers/specs/2026-12-28-fr-026-modify-itinerary-design.md) | [2026-12-28-fr-026-modify-itinerary.md](docs/superpowers/plans/2026-12-28-fr-026-modify-itinerary.md) | Sẵn sàng thực thi |
| **4** | `FR-027` | [2026-12-28-fr-027-ai-add-activity-design.md](docs/superpowers/specs/2026-12-28-fr-027-ai-add-activity-design.md) | [2026-12-28-fr-027-ai-add-activity.md](docs/superpowers/plans/2026-12-28-fr-027-ai-add-activity.md) | Sẵn sàng thực thi |
| **4** | `FR-028` | [2026-12-28-fr-028-ai-remove-activity-design.md](docs/superpowers/specs/2026-12-28-fr-028-ai-remove-activity-design.md) | [2026-12-28-fr-028-ai-remove-activity.md](docs/superpowers/plans/2026-12-28-fr-028-ai-remove-activity.md) | Sẵn sàng thực thi |
| **4** | `FR-030` | [2026-12-28-fr-030-ai-change-budget-design.md](docs/superpowers/specs/2026-12-28-fr-030-ai-change-budget-design.md) | [2026-12-28-fr-030-ai-change-budget.md](docs/superpowers/plans/2026-12-28-fr-030-ai-change-budget.md) | Sẵn sàng thực thi |
| **4** | `FR-032` | [2026-12-28-fr-032-preview-changes-design.md](docs/superpowers/specs/2026-12-28-fr-032-preview-changes-design.md) | [2026-12-28-fr-032-preview-changes.md](docs/superpowers/plans/2026-12-28-fr-032-preview-changes.md) | Sẵn sàng thực thi |
| **4** | `FR-033` | [2026-12-28-fr-033-confirm-changes-design.md](docs/superpowers/specs/2026-12-28-fr-033-confirm-changes-design.md) | [2026-12-28-fr-033-confirm-changes.md](docs/superpowers/plans/2026-12-28-fr-033-confirm-changes.md) | Sẵn sàng thực thi |
| **5** | `FR-034` | [2026-12-28-fr-034-budget-estimation-design.md](docs/superpowers/specs/2026-12-28-fr-034-budget-estimation-design.md) | [2026-12-28-fr-034-budget-estimation.md](docs/superpowers/plans/2026-12-28-fr-034-budget-estimation.md) | Sẵn sàng thực thi |
| **5** | `FR-035` | [2026-12-28-fr-035-expense-breakdown-design.md](docs/superpowers/specs/2026-12-28-fr-035-expense-breakdown-design.md) | [2026-12-28-fr-035-expense-breakdown.md](docs/superpowers/plans/2026-12-28-fr-035-expense-breakdown.md) | Sẵn sàng thực thi |
| **5** | `FR-036` | [2026-12-28-fr-036-add-expense-design.md](docs/superpowers/specs/2026-12-28-fr-036-add-expense-design.md) | [2026-12-28-fr-036-add-expense.md](docs/superpowers/plans/2026-12-28-fr-036-add-expense.md) | Sẵn sàng thực thi |
| **5** | `FR-037` | [2026-12-28-fr-037-edit-expense-design.md](docs/superpowers/specs/2026-12-28-fr-037-edit-expense-design.md) | [2026-12-28-fr-037-edit-expense.md](docs/superpowers/plans/2026-12-28-fr-037-edit-expense.md) | Sẵn sàng thực thi |
| **5** | `FR-038` | [2026-12-28-fr-038-delete-expense-design.md](docs/superpowers/specs/2026-12-28-fr-038-delete-expense-design.md) | [2026-12-28-fr-038-delete-expense.md](docs/superpowers/plans/2026-12-28-fr-038-delete-expense.md) | Sẵn sàng thực thi |
| **5** | `FR-039` | [2026-12-28-fr-039-budget-warning-design.md](docs/superpowers/specs/2026-12-28-fr-039-budget-warning-design.md) | [2026-12-28-fr-039-budget-warning.md](docs/superpowers/plans/2026-12-28-fr-039-budget-warning.md) | Sẵn sàng thực thi |
| **5** | `FR-040` | [2026-12-28-fr-040-budget-comparison-design.md](docs/superpowers/specs/2026-12-28-fr-040-budget-comparison-design.md) | [2026-12-28-fr-040-budget-comparison.md](docs/superpowers/plans/2026-12-28-fr-040-budget-comparison.md) | Sẵn sàng thực thi |
| **6** | `UI-001` | [2026-12-28-ui-001-landing-page-design.md](docs/superpowers/specs/2026-12-28-ui-001-landing-page-design.md) | [2026-12-28-ui-001-landing-page.md](docs/superpowers/plans/2026-12-28-ui-001-landing-page.md) | Sẵn sàng thực thi |
| **6** | `QA-01` | [2026-12-28-qa-01-mvp-testing-design.md](docs/superpowers/specs/2026-12-28-qa-01-mvp-testing-design.md) | [2026-12-28-qa-01-mvp-testing.md](docs/superpowers/plans/2026-12-28-qa-01-mvp-testing.md) | Sẵn sàng thực thi |

### Quy tắc bắt buộc trong mọi câu lệnh thực thi
1. **Đọc đủ ngữ cảnh trước khi sửa code:** `AGENTS.md` + Spec + Plan tương ứng.
2. **Tuân thủ TDD:** Viết test fail trước, chạy xác nhận fail, code tối thiểu để pass, rồi mới chuyển Task tiếp theo.
3. **Đúng phạm vi:** Không gộp thay đổi ngoài Plan, không tự `git push` hay chạy migration phá hủy dữ liệu.
4. **Kiểm chứng & báo cáo đầy đủ:** Dùng `verification-before-completion` chạy test/lint/build thực tế, kiểm tra `git status --short` và `git diff --stat`.

---

## 1. GIAI ĐOẠN 0 — Nền tảng kỹ thuật *(Đã hoàn thành)*

- `CORE-01` ([Spec](docs/superpowers/specs/2026-12-24-core-01-db-migration-design.md) · [Plan](docs/superpowers/plans/2026-12-24-core-01-db-migration.md)): Flyway `V1__init_schema.sql` (13 bảng), profiles `dev`/`test`/`prod`.
- `CORE-02` ([Spec](docs/superpowers/specs/2026-12-28-core-02-security-jwt-design.md) · [Plan](docs/superpowers/plans/2026-12-28-core-02-security-jwt.md)): `JwtService`, `JwtAuthenticationFilter`, `SecurityConfig`, `GlobalExceptionHandler`, `frontend/src/services/api-client.ts`.
- `CORE-03` ([Spec](docs/superpowers/specs/2026-12-28-core-03-frontend-shell-i18n-design.md) · [Plan](docs/superpowers/plans/2026-12-28-core-03-frontend-shell-i18n.md)): `AppShell`, `wouter` + `PrivateRoute`, `I18nProvider` VI/EN + `Intl` formatters, `vite.config.ts` + ESLint 9.

---

## 2. GIAI ĐOẠN 1 — Xác thực tài khoản MVP (`FR-001` → `FR-003`)

### 2.1. `FR-001` — Register (Đăng ký tài khoản) ****
```text
Đọc AGENTS.md, DESIGN.md, Spec docs/superpowers/specs/2026-12-28-fr-001-register-design.md và Plan docs/superpowers/plans/2026-12-28-fr-001-register.md.
Plan FR-001 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: POST /api/auth/register, validate (@Valid email, mật khẩu đủ mạnh), băm mật khẩu BCrypt, lưu bảng app_user, xử lý trùng email trả lỗi chuẩn (không lộ thông tin thừa), không trả passwordHash trong response hay log.
- Frontend: Màn hình UI-002 dùng useI18n() VI/EN, đủ trạng thái loading/error/success, input có label và lỗi gắn với từng trường (accessibility).
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 2.2. `FR-002` — Login (Đăng nhập) ****
```text
Đọc AGENTS.md, DESIGN.md, Spec docs/superpowers/specs/2026-12-28-fr-002-login-design.md và Plan docs/superpowers/plans/2026-12-28-fr-002-login.md.
Plan FR-002 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: POST /api/auth/login và POST /api/auth/refresh; sai email hoặc mật khẩu trả thông báo chung; phát hành access/refresh token qua JwtService.
- Frontend: Màn hình UI-003 kết nối api-client.ts + AuthContext.setSession, điều hướng về ?redirect= hoặc /dashboard sau khi đăng nhập thành công.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 2.3. `FR-003` — Logout (Đăng xuất) ****
```text
Đọc AGENTS.md, Spec docs/superpowers/specs/2026-12-28-fr-003-logout-design.md và Plan docs/superpowers/plans/2026-12-28-fr-003-logout.md.
Plan FR-003 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: POST /api/auth/logout vô hiệu hóa phiên/refresh token theo cơ chế đã chốt trong Spec.
- Frontend: Nút đăng xuất trong AppShell/Profile gọi API logout, xóa token qua AuthContext.logout() và chuyển về /login.
- Test Stage Gate 1: Đăng ký -> Đăng nhập -> Gọi API private (200) -> Đăng xuất -> Gọi lại API private hoặc refresh bằng token cũ bị từ chối 401 (ERR-004).
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

---

## 3. GIAI ĐOẠN 2 — Khám phá điểm đến & Quản lý chuyến đi (`FR-007`, `FR-008`, `FR-012` → `FR-016`)

### 3.1. `FR-012` — Create Trip & Trip Builder (`UI-006`) ****
```text
Đọc AGENTS.md, DESIGN.md (mục 4), Spec docs/superpowers/specs/2026-12-28-fr-012-create-trip-design.md và Plan docs/superpowers/plans/2026-12-28-fr-012-create-trip.md.
Plan FR-012 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: POST /api/trips gắn với user hiện tại; validate BR-001 (endDate >= startDate), BR-002 (budget > 0, DECIMAL), BR-003 (numberOfPeople nguyên > 0), BR-013 (múi giờ chuyến đi).
- Frontend: Trip Builder nhiều bước UI-006; chip chọn sở thích có dấu tích (không chỉ đổi màu); quay lại bước trước không mất dữ liệu; lỗi validation gắn với trường.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 3.2. `FR-015` — List Trips / Dashboard (`UI-004`) ****
```text
Đọc AGENTS.md, DESIGN.md, Spec docs/superpowers/specs/2026-12-28-fr-015-list-trips-design.md và Plan docs/superpowers/plans/2026-12-28-fr-015-list-trips.md.
Plan FR-015 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: GET /api/trips phân trang (page, size, sort) + lọc/tìm kiếm, chỉ trả chuyến đi của user hiện tại (BR-008), tránh N+1 query.
- Frontend: Dashboard UI-004 với TripCard, skeleton loading, empty state, error retry, formatDate (dd/MM/yyyy) và formatCurrencyVND qua Intl.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 3.3. `FR-016` — Trip Detail (`UI-007`) ****
```text
Đọc AGENTS.md, DESIGN.md, Spec docs/superpowers/specs/2026-12-28-fr-016-trip-detail-design.md và Plan docs/superpowers/plans/2026-12-28-fr-016-trip-detail.md.
Plan FR-016 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: GET /api/trips/{id} kiểm tra quyền sở hữu (BR-008, AC-013): của người khác trả 403 (ERR-003), không tồn tại trả 404 (ERR-002).
- Frontend: Màn hình UI-007 hiển thị tổng quan chuyến đi, xử lý trạng thái loading / 403 / 404 qua useI18n().
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 3.4. `FR-013` — Edit Trip (Chỉnh sửa chuyến đi) ****
```text
Đọc AGENTS.md, Spec docs/superpowers/specs/2026-12-28-fr-013-edit-trip-design.md và Plan docs/superpowers/plans/2026-12-28-fr-013-edit-trip.md.
Plan FR-013 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: PUT/PATCH /api/trips/{id} kiểm tra quyền sở hữu (BR-008 -> 403/404), validate BR-001..003, BR-013 và cảnh báo nếu rút ngắn ngày làm hoạt động cũ nằm ngoài chuyến đi.
- Frontend: Form chỉnh sửa chuyến đi đủ validation, loading/error và cảnh báo thay đổi ngày.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 3.5. `FR-007` — Search Destination (Tìm kiếm điểm đến) ****
```text
Đọc AGENTS.md, Spec docs/superpowers/specs/2026-12-28-fr-007-search-destination-design.md và Plan docs/superpowers/plans/2026-12-28-fr-007-search-destination.md.
Plan FR-007 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: Kết hợp GET /api/destinations (DB) và GET /api/places/search (StadiaGeocodingClient đã có), graceful fallback khi provider lỗi/timeout (ERR-007).
- Frontend: Giao diện tìm kiếm điểm đến có debounce, trạng thái loading / empty / error rõ ràng.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 3.6. `FR-008` — Destination Detail (`UI-005`) ****
```text
Đọc AGENTS.md, DESIGN.md, Spec docs/superpowers/specs/2026-12-28-fr-008-destination-detail-design.md và Plan docs/superpowers/plans/2026-12-28-fr-008-destination-detail.md.
Plan FR-008 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: GET /api/destinations/{id} trả chi tiết điểm đến chuẩn DTO, không tồn tại trả 404 (ERR-002).
- Frontend: Màn hình UI-005 hiển thị thông tin, ảnh có alt, nút "Tạo chuyến đi tới đây" truyền sẵn điểm đến sang Trip Builder (UI-006).
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

---

## 4. GIAI ĐOẠN 3 — AI tạo lịch trình & Itinerary Planner

### 4.1. `FR-018` — Generate Itinerary (Core AI Gateway + Schema Validator) ****
```text
Đọc AGENTS.md (mục 5, 6, 18, 19), Spec docs/superpowers/specs/2026-12-28-fr-018-generate-itinerary-design.md và Plan docs/superpowers/plans/2026-12-28-fr-018-generate-itinerary.md.
Plan FR-018 đã được duyệt. Dùng skill subagent-driven-development triển khai và review kỹ từng Task theo đúng TDD:
- Backend: Interface LLM trừu tượng + adapter Google Gemini (test tự động dùng mock/fixture LLM), prompt template có phiên bản lưu file riêng (chống prompt injection, không gửi PII), timeout & retry backoff (ERR-005), JSON Schema Validator trước khi lưu (ERR-006), tôn trọng ngân sách cứng (BR-015), lưu Itinerary + ItineraryDay + Activity + ItineraryVersion (version 1) trong MỘT @Transactional (BR-009).
- Frontend: Trạng thái đang xử lý (NFR-002) và xử lý lỗi khi AI không khả dụng.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 4.2. `FR-019` — Daily Schedule ****
```text
Đọc AGENTS.md, Spec docs/superpowers/specs/2026-12-28-fr-019-daily-schedule-design.md và Plan docs/superpowers/plans/2026-12-28-fr-019-daily-schedule.md.
Plan FR-019 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Phân chia hoạt động theo ngày và khung giờ Sáng/Trưa/Chiều/Tối theo múi giờ chuyến đi (BR-013), đảm bảo BR-005 (end > start) và BR-006 (không trùng giờ).
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 4.3. `FR-020` — Place Recommendation & Verification ****
```text
Đọc AGENTS.md (mục 5, 6), Spec docs/superpowers/specs/2026-12-28-fr-020-place-recommendation-design.md và Plan docs/superpowers/plans/2026-12-28-fr-020-place-recommendation.md.
Plan FR-020 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: Gắn PlaceVerificationService và StadiaGeocodingClient vào luồng sau khi AI sinh địa điểm; đặt is_verified (BR-014); không làm gãy luồng khi Stadia trả 429/5xx/timeout (ERR-007).
- Frontend: Hiển thị huy hiệu "Chưa xác minh" (icon + chữ) cho địa điểm có is_verified=false.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 4.4. `FR-021` — Activity Recommendation ****
```text
Đọc AGENTS.md, Spec docs/superpowers/specs/2026-12-28-fr-021-activity-recommendation-design.md và Plan docs/superpowers/plans/2026-12-28-fr-021-activity-recommendation.md.
Plan FR-021 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Đề xuất hoạt động khớp sở thích chuyến đi (hoặc fallback khi không chọn sở thích), gắn nhãn chi phí "Ước tính" cho mọi chi phí từ AI (BR-011).
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 4.5. `FR-041` — View Daily Itinerary ****
```text
Đọc AGENTS.md, DESIGN.md, Spec docs/superpowers/specs/2026-12-28-fr-041-view-daily-itinerary-design.md và Plan docs/superpowers/plans/2026-12-28-fr-041-view-daily-itinerary.md.
Plan FR-041 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: GET lịch trình theo ngày của Trip (kiểm tra BR-008 -> 403/404).
- Frontend: Kết nối ItineraryPlanner.tsx với API thật, đủ trạng thái loading/empty/error, hiển thị nhãn "Ước tính" và huy hiệu xác minh.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 4.6. `FR-042` — View Map ****
```text
Đọc AGENTS.md (mục 9), DESIGN.md, Spec docs/superpowers/specs/2026-12-28-fr-042-view-map-design.md và Plan docs/superpowers/plans/2026-12-28-fr-042-view-map.md.
Plan FR-042 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Kết nối MapView.tsx với dữ liệu lịch trình thật; đồng bộ 2 chiều thẻ hoạt động <-> marker Stadia Maps; bỏ qua an toàn hoạt động thiếu tọa độ; xử lý lỗi khi bản đồ không tải được (ERR-007).
Xong dùng verification-before-completion chạy npm run lint; npm run typecheck; npm run build trong frontend/, báo cáo git diff --stat.
```

### 4.7. `FR-043` — Manual Edit Activity ****
```text
Đọc AGENTS.md (mục 5, 8), Spec docs/superpowers/specs/2026-12-28-fr-043-manual-edit-activity-design.md và Plan docs/superpowers/plans/2026-12-28-fr-043-manual-edit-activity.md.
Plan FR-043 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: API thêm/sửa/xóa/đổi thứ tự hoạt động; kiểm tra BR-008, BR-004, BR-005, BR-006 (trùng giờ 409 ERR-009), tính lại tổng chi phí (BR-007) và lưu ItineraryVersion trong 1 @Transactional (BR-009).
- Frontend: Form thêm/sửa hoạt động, hỗ trợ kéo thả dnd-kit VÀ nút lên/xuống cho cảm ứng & bàn phím.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 4.8. `FR-045` — Save & Restore Version
```text
Đọc AGENTS.md (mục 5, 15), Spec docs/superpowers/specs/2026-12-28-fr-045-save-version-design.md và Plan docs/superpowers/plans/2026-12-28-fr-045-save-version.md.
Plan FR-045 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: API xem danh sách/chi tiết ItineraryVersion và khôi phục phiên bản cũ (tạo phiên bản mới trong 1 @Transactional, kiểm tra BR-008 -> 403/404).
- Frontend: UI lịch sử phiên bản và nút khôi phục có dialog xác nhận.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

---

## 5. GIAI ĐOẠN 4 — Trợ lý AI chỉnh sửa hội thoại & Preview (`FR-025` → `FR-033`)

> **Nguyên tắc bất biến (`BR-010`):** AI **không bao giờ** tự ghi đè lịch trình. Trước khi người dùng bấm **Xác nhận áp dụng**, DB lịch trình không được phép thay đổi.

### 5.1. `FR-025` — AI Chat (`UI-009`)
```text
Đọc AGENTS.md (mục 18), Spec docs/superpowers/specs/2026-12-28-fr-025-ai-chat-design.md và Plan docs/superpowers/plans/2026-12-28-fr-025-ai-chat.md.
Plan FR-025 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: Quản lý AIConversation / AIMessage cho từng Trip (BR-008), chống prompt injection, không gửi PII, timeout & retry (ERR-005).
- Frontend: Khung chat UI-009 có trạng thái đang xử lý, lịch sử hội thoại, chặn gửi lệnh liên tục tránh race condition.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 5.2. `FR-026` — Modify Itinerary Parser
```text
Đọc AGENTS.md (mục 18), Spec docs/superpowers/specs/2026-12-28-fr-026-modify-itinerary-design.md và Plan docs/superpowers/plans/2026-12-28-fr-026-modify-itinerary.md.
Plan FR-026 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: Parser câu lệnh ngôn ngữ tự nhiên thành JSON patch có cấu trúc; validate schema (sai schema -> ERR-006, không áp dụng); chỉ cho phép action trong whitelist; test bằng mock/fixture LLM.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 5.3. `FR-027` — Add Activity by AI
```text
Đọc AGENTS.md, Spec docs/superpowers/specs/2026-12-28-fr-027-ai-add-activity-design.md và Plan docs/superpowers/plans/2026-12-28-fr-027-ai-add-activity.md.
Plan FR-027 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Thêm hoạt động qua AI phải xác minh địa điểm (BR-014), kiểm tra trùng giờ (BR-006) và đi qua cơ chế Preview (FR-032) + Confirm (FR-033).
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 5.4. `FR-028` — Remove Activity by AI
```text
Đọc AGENTS.md, Spec docs/superpowers/specs/2026-12-28-fr-028-ai-remove-activity-design.md và Plan docs/superpowers/plans/2026-12-28-fr-028-ai-remove-activity.md.
Plan FR-028 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Xác định đúng hoạt động trong phạm vi Trip, không xóa ngoài phạm vi yêu cầu (BR-010), hiển thị gạch ngang ở Preview và chỉ xóa khi Confirm.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 5.5. `FR-030` — Change Budget by AI
```text
Đọc AGENTS.md, Spec docs/superpowers/specs/2026-12-28-fr-030-ai-change-budget-design.md và Plan docs/superpowers/plans/2026-12-28-fr-030-ai-change-budget.md.
Plan FR-030 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Tôn trọng ngân sách cứng (BR-015), tính lại tổng ước tính (BR-007) ở Preview và chỉ lưu khi Confirm.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 5.6. `FR-032` — Preview Changes
```text
Đọc AGENTS.md (mục 5, 8, 18), Spec docs/superpowers/specs/2026-12-28-fr-032-preview-changes-design.md và Plan docs/superpowers/plans/2026-12-28-fr-032-preview-changes.md.
Plan FR-032 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: Sinh Pending Preview (diff trước/sau, chênh lệch chi phí, cảnh báo) KHÔNG ghi đè bảng Itinerary/Activity (BR-010).
- Frontend: Thẻ Preview trong UI-009 hiển thị mục thêm ("Mới" + icon), mục xóa (gạch ngang + icon), chênh lệch chi phí (không chỉ dùng màu).
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 5.7. `FR-033` — Confirm / Cancel Changes
```text
Đọc AGENTS.md (mục 5, 15), Spec docs/superpowers/specs/2026-12-28-fr-033-confirm-changes-design.md và Plan docs/superpowers/plans/2026-12-28-fr-033-confirm-changes.md.
Plan FR-033 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: API Confirm (áp dụng Pending Preview + lưu ItineraryVersion gắn ai_message_id trong MỘT @Transactional theo BR-009, BR-010) và Cancel (không đổi DB); chống bấm Confirm trùng/race condition.
- Frontend: Nút "Xác nhận áp dụng" và "Hủy" có loading/disabled, cập nhật lại Planner & Map sau khi Confirm.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

---

## 6. GIAI ĐOẠN 5 — Ngân sách & Chi phí (`FR-034` → `FR-040`)

### 6.1. `FR-034` — Budget Estimation
```text
Đọc AGENTS.md (mục 5, 8, 20), Spec docs/superpowers/specs/2026-12-28-fr-034-budget-estimation-design.md và Plan docs/superpowers/plans/2026-12-28-fr-034-budget-estimation.md.
Plan FR-034 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: Tính tổng chi phí dự kiến từ Activity bằng BigDecimal (BR-007), gắn nhãn ước tính (BR-011).
- Frontend: Thẻ KPI ngân sách trên UI-010 phân biệt rõ số "Ước tính" và ngân sách mục tiêu, định dạng VND qua Intl.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 6.2. `FR-035` — Expense Breakdown
```text
Đọc AGENTS.md (mục 8, 20), Spec docs/superpowers/specs/2026-12-28-fr-035-expense-breakdown-design.md và Plan docs/superpowers/plans/2026-12-28-fr-035-expense-breakdown.md.
Plan FR-035 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: API tổng hợp chi phí theo danh mục bằng BigDecimal.
- Frontend: Biểu đồ Recharts trên UI-010 có nhãn, chú giải (legend), tách biệt dữ liệu "Ước tính" và "Thực tế", xử lý empty state.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 6.3. `FR-036` — Add Expense
```text
Đọc AGENTS.md, Spec docs/superpowers/specs/2026-12-28-fr-036-add-expense-design.md và Plan docs/superpowers/plans/2026-12-28-fr-036-add-expense.md.
Plan FR-036 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: POST /api/trips/{tripId}/expenses (kiểm tra BR-008 -> 403/404, amount > 0 dùng DECIMAL(15,2)).
- Frontend: Form thêm khoản chi thực tế với validation, label gắn trường và cập nhật KPI/biểu đồ.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 6.4. `FR-037` — Edit Expense
```text
Đọc AGENTS.md, Spec docs/superpowers/specs/2026-12-28-fr-037-edit-expense-design.md và Plan docs/superpowers/plans/2026-12-28-fr-037-edit-expense.md.
Plan FR-037 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: PUT/PATCH khoản chi thuộc Trip (kiểm tra quyền sở hữu BR-008 -> 403/404, validate amount > 0).
- Frontend: Sửa khoản chi trực tiếp trên UI-010 và cập nhật lại biểu đồ.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 6.5. `FR-038` — Delete Expense
```text
Đọc AGENTS.md, Spec docs/superpowers/specs/2026-12-28-fr-038-delete-expense-design.md và Plan docs/superpowers/plans/2026-12-28-fr-038-delete-expense.md.
Plan FR-038 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: DELETE khoản chi thuộc Trip (kiểm tra BR-008 -> 403/404).
- Frontend: Xóa khoản chi có Dialog xác nhận (DESIGN.md mục 4) và cập nhật lại KPI/biểu đồ.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 6.6. `FR-039` — Budget Warning
```text
Đọc AGENTS.md (mục 5, 8), Spec docs/superpowers/specs/2026-12-28-fr-039-budget-warning-design.md và Plan docs/superpowers/plans/2026-12-28-fr-039-budget-warning.md.
Plan FR-039 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: Tính tỷ lệ/mức vượt ngân sách (BR-012) từ chi phí ước tính & thực tế.
- Frontend: Banner cảnh báo vượt ngân sách màu warning + icon + chữ + % vượt (không chỉ dùng màu).
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

### 6.7. `FR-040` — Budget Comparison
```text
Đọc AGENTS.md (mục 8, 20), Spec docs/superpowers/specs/2026-12-28-fr-040-budget-comparison-design.md và Plan docs/superpowers/plans/2026-12-28-fr-040-budget-comparison.md.
Plan FR-040 đã được duyệt. Dùng skill executing-plans triển khai từng Task theo đúng TDD:
- Backend: API so sánh dự toán AI vs chi phí thực tế theo từng danh mục/ngày.
- Frontend: Biểu đồ cột Recharts trên UI-010 (BudgetChart.tsx) có nhãn/chú giải rõ ràng, `tabular-nums`, định dạng VND qua Intl.
Xong dùng verification-before-completion chạy .\gradlew.bat test (backend/) và npm run lint; npm run typecheck; npm run build (frontend/), báo cáo git diff --stat.
```

---

## 7. GIAI ĐOẠN 6 — Hoàn thiện MVP & Kiểm thử QA (`UI-001`, `QA-01`)

### 7.1. `UI-001` — Landing Page
```text
Đọc AGENTS.md (mục 8), DESIGN.md (mục 1, 3, 7), Spec docs/superpowers/specs/2026-12-28-ui-001-landing-page-design.md và Plan docs/superpowers/plans/2026-12-28-ui-001-landing-page.md.
Plan UI-001 đã được duyệt. Dùng skill executing-plans triển khai theo đúng Plan:
- Phong cách Modern Editorial + AI SaaS, dùng Playfair Display chọn lọc cho headline, Motion scroll-reveal tôn trọng prefers-reduced-motion.
- Kiểm tra responsive 390px / 768px / 1280px, ảnh có alt, điều hướng bàn phím, không lỗi console.
Xong dùng verification-before-completion chạy npm run lint; npm run typecheck; npm run build trong frontend/, báo cáo git diff --stat.
```

### 7.2. `QA-01` — Kiểm thử toàn diện MVP, Edge Cases & AI Evaluation
```text
Đọc AGENTS.md (mục 10, 11, 19), SRS mục 11.2, 11.3, 13.4, Spec docs/superpowers/specs/2026-12-28-qa-01-mvp-testing-design.md và Plan docs/superpowers/plans/2026-12-28-qa-01-mvp-testing.md.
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
