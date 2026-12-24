# Kế hoạch xây dựng Specs và Plans theo từng chức năng (Superpowers) — AI Travel Planner

> Tài liệu này phân tách **mỗi chức năng / tính năng thành một cặp Spec + Plan độc lập**, dựa trên:
> - **SRS:** `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (56 chức năng `FR-001` → `FR-056`, Use Case `UC-01…07`, `BR-001…015`, `UI-001…012`)
> - **Quy tắc dự án:** `AGENTS.md`, `DESIGN.md`, `docs/agent-workflow.md`
> - **Quy trình Superpowers (v7.0.2):** `docs/vendor/superpowers/` (`brainstorming` → `writing-plans` → `executing-plans` / `subagent-driven-development`)

---

## 1. Quy ước đường dẫn & quy trình cho MỖI chức năng

Mỗi tính năng có **1 Spec** và **1 Plan** riêng tại:

```text
docs/superpowers/
├── specs/
│   └── YYYY-MM-DD-<fr-code>-<ten-tinh-nang>-design.md   # Tạo bằng skill brainstorming
└── plans/
    └── YYYY-MM-DD-<fr-code>-<ten-tinh-nang>.md          # Tạo bằng skill writing-plans
```

### Quy trình chuẩn cho từng tính năng
1. **Kiểm tra điểm mở (`OPEN-001…008`)** nếu tính năng có liên quan → hỏi người dùng chốt.
2. **Viết Spec (`brainstorming`):** chốt phạm vi, input/output, API contract, quy tắc `BR-xxx`, mã lỗi `ERR-xxx`, UI/UX `UI-xxx`, tiêu chí `AC-xxx` → lưu vào `docs/superpowers/specs/` → **chờ duyệt**.
3. **Viết Plan (`writing-plans`):** tách thành các Task TDD nhỏ (viết test fail → chạy xác nhận fail → code tối thiểu → chạy xác nhận pass → chuẩn bị commit), có đủ `Global Constraints`, `Review Focus`, `Files`, `Interfaces` → lưu vào `docs/superpowers/plans/` → **chờ duyệt**.
4. **Triển khai (`executing-plans` hoặc `subagent-driven-development`):** làm đúng phạm vi Plan, không gộp tính năng khác.
5. **Nghiệm thu (`verification-before-completion` + `requesting-code-review`):** chạy test/build/typecheck, đối chiếu `AC-xxx` rồi mới báo xong.

---

## 2. Nền tảng kỹ thuật chung (Prerequisites — làm trước các FR)

| Mã | Hạng mục | Spec (`docs/superpowers/specs/...`) | Plan (`docs/superpowers/plans/...`) | Ghi chú |
|---|---|---|---|---|
| **CORE-01** | Schema DB & Migration ban đầu (`dbml`) | `YYYY-MM-DD-core-01-db-migration-design.md` | `YYYY-MM-DD-core-01-db-migration.md` | Flyway/Liquibase từ `ai_travel_planner.dbml`, tách profile `dev`/`test`/`prod`, đổi package `com.<org>.travelplanner` |
| **CORE-02** | Hạ tầng Security JWT & ApiErrorResponse | `YYYY-MM-DD-core-02-security-jwt-design.md` | `YYYY-MM-DD-core-02-security-jwt.md` | JWT filter, refresh token, `GlobalExceptionHandler` chuẩn `ERR-xxx`, Frontend `api-client.ts` |
| **CORE-03** | Khung giao diện & Điều hướng (`AppShell` + Router + i18n) | `YYYY-MM-DD-core-03-frontend-shell-design.md` | `YYYY-MM-DD-core-03-frontend-shell.md` | Layout desktop/tablet/mobile (`DESIGN.md` mục 5), route guard, bộ từ điển VI/EN, chuyển `vite.config.js` → `.ts`, thêm ESLint |

---

## 3. Danh sách Spec & Plan cho từng chức năng (`FR-001` → `FR-056`)

> Thứ tự ưu tiên triển khai: **Must Have (MVP)** → **Should Have** → **Could Have**.

### 3.1. Xác thực và quản lý tài khoản (SRS mục 3.1)

| Mã | Tính năng | Ưu tiên | Spec (`docs/superpowers/specs/...`) | Plan (`docs/superpowers/plans/...`) |
|---|---|---|---|---|
| **FR-001** | Register (Đăng ký tài khoản) | **Must Have** | `YYYY-MM-DD-fr-001-register-design.md` | `YYYY-MM-DD-fr-001-register.md` |
| **FR-002** | Login (Đăng nhập) | **Must Have** | `YYYY-MM-DD-fr-002-login-design.md` | `YYYY-MM-DD-fr-002-login.md` |
| **FR-003** | Logout (Đăng xuất) | **Must Have** | `YYYY-MM-DD-fr-003-logout-design.md` | `YYYY-MM-DD-fr-003-logout.md` |
| **FR-004** | View Profile (Xem hồ sơ cá nhân) | Should Have | `YYYY-MM-DD-fr-004-view-profile-design.md` | `YYYY-MM-DD-fr-004-view-profile.md` |
| **FR-005** | Update Profile (Cập nhật hồ sơ) | Should Have | `YYYY-MM-DD-fr-005-update-profile-design.md` | `YYYY-MM-DD-fr-005-update-profile.md` |
| **FR-006** | Password Reset (Đặt lại mật khẩu) | Should Have | `YYYY-MM-DD-fr-006-password-reset-design.md` | `YYYY-MM-DD-fr-006-password-reset.md` |

### 3.2. Khám phá điểm đến (SRS mục 3.2 — cần chốt `OPEN-002`, `OPEN-006`)

| Mã | Tính năng | Ưu tiên | Spec (`docs/superpowers/specs/...`) | Plan (`docs/superpowers/plans/...`) | Ghi chú |
|---|---|---|---|---|---|
| **FR-007** | Search Destination (Tìm kiếm điểm đến) | Should Have | `YYYY-MM-DD-fr-007-search-destination-design.md` | `YYYY-MM-DD-fr-007-search-destination.md` | Đã có `/api/places/search` ở Backend |
| **FR-008** | Destination Detail (Chi tiết điểm đến) | Should Have | `YYYY-MM-DD-fr-008-destination-detail-design.md` | `YYYY-MM-DD-fr-008-destination-detail.md` | |
| **FR-009** | Filter Destination (Lọc điểm đến) | Could Have | `YYYY-MM-DD-fr-009-filter-destination-design.md` | `YYYY-MM-DD-fr-009-filter-destination.md` | |
| **FR-010** | Popular Destination (Điểm đến phổ biến) | Could Have | `YYYY-MM-DD-fr-010-popular-destination-design.md` | `YYYY-MM-DD-fr-010-popular-destination.md` | |
| **FR-011** | Favorite Destination (Lưu yêu thích) | Could Have | `YYYY-MM-DD-fr-011-favorite-destination-design.md` | `YYYY-MM-DD-fr-011-favorite-destination.md` | |

### 3.3. Tạo và quản lý chuyến đi (SRS mục 3.3 — cần chốt `OPEN-001`)

| Mã | Tính năng | Ưu tiên | Spec (`docs/superpowers/specs/...`) | Plan (`docs/superpowers/plans/...`) |
|---|---|---|---|---|
| **FR-012** | Create Trip (Tạo chuyến đi + Trip Builder) | **Must Have** | `YYYY-MM-DD-fr-012-create-trip-design.md` | `YYYY-MM-DD-fr-012-create-trip.md` |
| **FR-013** | Edit Trip (Chỉnh sửa chuyến đi) | **Must Have** | `YYYY-MM-DD-fr-013-edit-trip-design.md` | `YYYY-MM-DD-fr-013-edit-trip.md` |
| **FR-014** | Delete Trip (Xóa chuyến đi) | Should Have | `YYYY-MM-DD-fr-014-delete-trip-design.md` | `YYYY-MM-DD-fr-014-delete-trip.md` |
| **FR-015** | List Trips (Danh sách chuyến đi / Dashboard) | **Must Have** | `YYYY-MM-DD-fr-015-list-trips-design.md` | `YYYY-MM-DD-fr-015-list-trips.md` |
| **FR-016** | Trip Detail (Chi tiết chuyến đi) | **Must Have** | `YYYY-MM-DD-fr-016-trip-detail-design.md` | `YYYY-MM-DD-fr-016-trip-detail.md` |
| **FR-017** | Trip History (Lịch sử chuyến đi) | Should Have | `YYYY-MM-DD-fr-017-trip-history-design.md` | `YYYY-MM-DD-fr-017-trip-history.md` |

### 3.4. Tạo lịch trình bằng AI (SRS mục 3.4 — cần chốt `OPEN-003`, `OPEN-008`)

| Mã | Tính năng | Ưu tiên | Spec (`docs/superpowers/specs/...`) | Plan (`docs/superpowers/plans/...`) | Ghi chú |
|---|---|---|---|---|---|
| **FR-018** | Generate Itinerary (Tạo lịch trình AI + Validate Schema) | **Must Have** | `YYYY-MM-DD-fr-018-generate-itinerary-design.md` | `YYYY-MM-DD-fr-018-generate-itinerary.md` | Core AI gateway, timeout, retry, `ERR-005`/`ERR-006` |
| **FR-019** | Daily Schedule (Phân chia theo ngày & khung giờ) | **Must Have** | `YYYY-MM-DD-fr-019-daily-schedule-design.md` | `YYYY-MM-DD-fr-019-daily-schedule.md` | Sáng/Trưa/Chiều/Tối, xử lý múi giờ `BR-013` |
| **FR-020** | Place Recommendation (Đề xuất & xác minh địa điểm) | **Must Have** | `YYYY-MM-DD-fr-020-place-recommendation-design.md` | `YYYY-MM-DD-fr-020-place-recommendation.md` | Gắn `PlaceVerificationService` (`BR-014`) đã có |
| **FR-021** | Activity Recommendation (Đề xuất theo sở thích) | **Must Have** | `YYYY-MM-DD-fr-021-activity-recommendation-design.md` | `YYYY-MM-DD-fr-021-activity-recommendation.md` | |
| **FR-022** | Travel Time Estimation (Ước tính thời gian di chuyển) | Should Have | `YYYY-MM-DD-fr-022-travel-time-estimation-design.md` | `YYYY-MM-DD-fr-022-travel-time-estimation.md` | |
| **FR-023** | Route Optimization (Tối ưu thứ tự tham quan) | Should Have | `YYYY-MM-DD-fr-023-route-optimization-design.md` | `YYYY-MM-DD-fr-023-route-optimization.md` | |
| **FR-024** | Regenerate Itinerary (Tạo lại lịch trình) | Should Have | `YYYY-MM-DD-fr-024-regenerate-itinerary-design.md` | `YYYY-MM-DD-fr-024-regenerate-itinerary.md` | Lưu phiên bản cũ trước khi tạo lại (`BR-009`) |

### 3.5. Chỉnh sửa lịch trình bằng ngôn ngữ tự nhiên (SRS mục 3.5)

| Mã | Tính năng | Ưu tiên | Spec (`docs/superpowers/specs/...`) | Plan (`docs/superpowers/plans/...`) |
|---|---|---|---|---|
| **FR-025** | AI Chat (Hội thoại & lưu `AIConversation`/`AIMessage`) | **Must Have** | `YYYY-MM-DD-fr-025-ai-chat-design.md` | `YYYY-MM-DD-fr-025-ai-chat.md` |
| **FR-026** | Modify Itinerary (Parser câu lệnh chỉnh sửa thành patch) | **Must Have** | `YYYY-MM-DD-fr-026-modify-itinerary-design.md` | `YYYY-MM-DD-fr-026-modify-itinerary.md` |
| **FR-027** | Add Activity by AI (Thêm hoạt động qua câu lệnh) | **Must Have** | `YYYY-MM-DD-fr-027-ai-add-activity-design.md` | `YYYY-MM-DD-fr-027-ai-add-activity.md` |
| **FR-028** | Remove Activity by AI (Xóa hoạt động qua câu lệnh) | **Must Have** | `YYYY-MM-DD-fr-028-ai-remove-activity-design.md` | `YYYY-MM-DD-fr-028-ai-remove-activity.md` |
| **FR-029** | Reorder Activity by AI (Đổi thứ tự qua câu lệnh) | Should Have | `YYYY-MM-DD-fr-029-ai-reorder-activity-design.md` | `YYYY-MM-DD-fr-029-ai-reorder-activity.md` |
| **FR-030** | Change Budget by AI (Điều chỉnh ngân sách qua câu lệnh) | **Must Have** | `YYYY-MM-DD-fr-030-ai-change-budget-design.md` | `YYYY-MM-DD-fr-030-ai-change-budget.md` |
| **FR-031** | Change Preference by AI (Đổi sở thích qua câu lệnh) | Should Have | `YYYY-MM-DD-fr-031-ai-change-preference-design.md` | `YYYY-MM-DD-fr-031-ai-change-preference.md` |
| **FR-032** | Preview Changes (Xem trước so sánh trước/sau) | **Must Have** | `YYYY-MM-DD-fr-032-preview-changes-design.md` | `YYYY-MM-DD-fr-032-preview-changes.md` |
| **FR-033** | Confirm Changes (Xác nhận / Hủy áp dụng + lưu version) | **Must Have** | `YYYY-MM-DD-fr-033-confirm-changes-design.md` | `YYYY-MM-DD-fr-033-confirm-changes.md` |

### 3.6. Quản lý ngân sách và chi phí (SRS mục 3.6 — cần chốt `OPEN-004`)

| Mã | Tính năng | Ưu tiên | Spec (`docs/superpowers/specs/...`) | Plan (`docs/superpowers/plans/...`) |
|---|---|---|---|---|
| **FR-034** | Budget Estimation (Tính tổng chi phí dự kiến từ hoạt động) | **Must Have** | `YYYY-MM-DD-fr-034-budget-estimation-design.md` | `YYYY-MM-DD-fr-034-budget-estimation.md` |
| **FR-035** | Expense Breakdown (Phân loại chi phí & biểu đồ Recharts) | **Must Have** | `YYYY-MM-DD-fr-035-expense-breakdown-design.md` | `YYYY-MM-DD-fr-035-expense-breakdown.md` |
| **FR-036** | Add Expense (Ghi nhận chi phí thực tế) | Should Have | `YYYY-MM-DD-fr-036-add-expense-design.md` | `YYYY-MM-DD-fr-036-add-expense.md` |
| **FR-037** | Edit Expense (Chỉnh sửa khoản chi thực tế) | Should Have | `YYYY-MM-DD-fr-037-edit-expense-design.md` | `YYYY-MM-DD-fr-037-edit-expense.md` |
| **FR-038** | Delete Expense (Xóa khoản chi thực tế) | Should Have | `YYYY-MM-DD-fr-038-delete-expense-design.md` | `YYYY-MM-DD-fr-038-delete-expense.md` |
| **FR-039** | Budget Warning (Cảnh báo vượt ngân sách) | Should Have | `YYYY-MM-DD-fr-039-budget-warning-design.md` | `YYYY-MM-DD-fr-039-budget-warning.md` |
| **FR-040** | Budget Comparison (So sánh dự toán vs thực tế) | Could Have | `YYYY-MM-DD-fr-040-budget-comparison-design.md` | `YYYY-MM-DD-fr-040-budget-comparison.md` |

### 3.7. Quản lý lịch trình (SRS mục 3.7)

| Mã | Tính năng | Ưu tiên | Spec (`docs/superpowers/specs/...`) | Plan (`docs/superpowers/plans/...`) | Ghi chú |
|---|---|---|---|---|---|
| **FR-041** | View Daily Itinerary (Xem lịch trình theo ngày) | **Must Have** | `YYYY-MM-DD-fr-041-view-daily-itinerary-design.md` | `YYYY-MM-DD-fr-041-view-daily-itinerary.md` | Kết nối UI `ItineraryPlanner.tsx` với API thật |
| **FR-042** | View Map (Xem địa điểm & đồng bộ trên bản đồ) | Should Have | `YYYY-MM-DD-fr-042-view-map-design.md` | `YYYY-MM-DD-fr-042-view-map.md` | Đã có `MapView.tsx` + `map-config.ts` |
| **FR-043** | Manual Edit Activity (Thêm/sửa/xóa/đổi thứ tự thủ công) | **Must Have** | `YYYY-MM-DD-fr-043-manual-edit-activity-design.md` | `YYYY-MM-DD-fr-043-manual-edit-activity.md` | Kiểm tra `BR-004…006` (`409` `ERR-009`), nút lên/xuống + `dnd-kit` |
| **FR-044** | Complete Activity (Đánh dấu hoàn thành) | Could Have | `YYYY-MM-DD-fr-044-complete-activity-design.md` | `YYYY-MM-DD-fr-044-complete-activity.md` | |
| **FR-045** | Save Itinerary Version (Lưu & khôi phục phiên bản) | Should Have | `YYYY-MM-DD-fr-045-save-itinerary-version-design.md` | `YYYY-MM-DD-fr-045-save-itinerary-version.md` | Bắt buộc theo `BR-009` |
| **FR-046** | Export PDF (Xuất lịch trình PDF) | Could Have | `YYYY-MM-DD-fr-046-export-pdf-design.md` | `YYYY-MM-DD-fr-046-export-pdf.md` | |

### 3.8. Chia sẻ và cộng tác (SRS mục 3.8 — ngoài MVP, Could Have)

| Mã | Tính năng | Ưu tiên | Spec (`docs/superpowers/specs/...`) | Plan (`docs/superpowers/plans/...`) |
|---|---|---|---|---|
| **FR-047** | Share Trip (Chia sẻ bằng đường dẫn) | Could Have | `YYYY-MM-DD-fr-047-share-trip-design.md` | `YYYY-MM-DD-fr-047-share-trip.md` |
| **FR-048** | Invite Member (Mời thành viên) | Could Have | `YYYY-MM-DD-fr-048-invite-member-design.md` | `YYYY-MM-DD-fr-048-invite-member.md` |
| **FR-049** | Collaborative Editing (Cùng chỉnh sửa) | Could Have | `YYYY-MM-DD-fr-049-collaborative-editing-design.md` | `YYYY-MM-DD-fr-049-collaborative-editing.md` |
| **FR-050** | Manage Member Permission (Phân quyền thành viên) | Could Have | `YYYY-MM-DD-fr-050-manage-member-permission-design.md` | `YYYY-MM-DD-fr-050-manage-member-permission.md` |

### 3.9. Quản trị hệ thống (SRS mục 3.9 — Admin Dashboard `UI-012`)

| Mã | Tính năng | Ưu tiên | Spec (`docs/superpowers/specs/...`) | Plan (`docs/superpowers/plans/...`) |
|---|---|---|---|---|
| **FR-051** | Manage Users (Quản lý người dùng) | Should Have | `YYYY-MM-DD-fr-051-manage-users-design.md` | `YYYY-MM-DD-fr-051-manage-users.md` |
| **FR-052** | Manage Destinations (Quản lý điểm đến) | Should Have | `YYYY-MM-DD-fr-052-manage-destinations-design.md` | `YYYY-MM-DD-fr-052-manage-destinations.md` |
| **FR-053** | Manage Places (Quản lý địa điểm) | Should Have | `YYYY-MM-DD-fr-053-manage-places-design.md` | `YYYY-MM-DD-fr-053-manage-places.md` |
| **FR-054** | View Reports (Xem báo cáo hệ thống) | Could Have | `YYYY-MM-DD-fr-054-view-reports-design.md` | `YYYY-MM-DD-fr-054-view-reports.md` |
| **FR-055** | Monitor AI Usage (Theo dõi mức sử dụng AI) | Should Have | `YYYY-MM-DD-fr-055-monitor-ai-usage-design.md` | `YYYY-MM-DD-fr-055-monitor-ai-usage.md` |
| **FR-056** | System Configuration (Cấu hình hệ thống) | Could Have | `YYYY-MM-DD-fr-056-system-configuration-design.md` | `YYYY-MM-DD-fr-056-system-configuration.md` |

### 3.10. Màn hình & Kiểm thử tổng thể ngoài bảng FR (SRS mục 11 & 18)

| Mã | Hạng mục | Ưu tiên | Spec (`docs/superpowers/specs/...`) | Plan (`docs/superpowers/plans/...`) |
|---|---|---|---|---|
| **UI-001** | Landing Page (Editorial Hero, Motion, CTA) | Should Have | `YYYY-MM-DD-ui-001-landing-page-design.md` | `YYYY-MM-DD-ui-001-landing-page.md` |
| **QA-01** | Kiểm thử E2E MVP, Edge Cases & AI Evaluation (SRS 11.2–11.3) | **Must Have** | `YYYY-MM-DD-qa-01-mvp-e2e-ai-eval-design.md` | `YYYY-MM-DD-qa-01-mvp-e2e-ai-eval.md` |

---

## 4. Mẫu chuẩn (Template) cho mỗi file Spec và file Plan

### A. Mẫu file Spec (`docs/superpowers/specs/YYYY-MM-DD-<fr-code>-<ten>-design.md`)
```markdown
# [FR-xxx] <Tên tính năng> — Design Spec

- **SRS:** `FR-xxx`, `UC-xx`, `BR-xxx`, `AC-xxx`, `UI-xxx`
- **Ưu tiên:** Must Have / Should Have / Could Have
- **Điểm mở đã chốt:** OPEN-xxx (nếu có)

## 1. Mục tiêu & Phạm vi (In / Out)
## 2. Thiết kế dữ liệu & API Contract
- Entity/Migration thay đổi (nếu có)
- Endpoint, Request DTO, Response DTO, HTTP status
## 3. Quy tắc nghiệp vụ, Bảo mật & Xử lý lỗi
- Validation, kiểm tra quyền sở hữu, `ERR-xxx`
## 4. Giao diện & Trạng thái UI (nếu có)
- Responsive (390 / 768 / 1280px), loading / empty / error / success, accessibility
## 5. Tiêu chí kiểm chứng (`AC-xxx`)
```

### B. Mẫu file Plan (`docs/superpowers/plans/YYYY-MM-DD-<fr-code>-<ten>.md`)
```markdown
# [FR-xxx] <Tên tính năng> Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** [1 câu mô tả kết quả của FR-xxx]
**Architecture:** [2–3 câu về cách tiếp cận Backend + Frontend]
**Tech Stack:** [Spring Boot / JPA / React / TypeScript / ...]
**Spec:** `docs/superpowers/specs/YYYY-MM-DD-<fr-code>-<ten>-design.md`

## Global Constraints
[Copy nguyên văn ràng buộc liên quan từ Spec & AGENTS.md]

## Review Focus
[Liệt kê 5 edge case / failure mode dễ sót từ Spec + SRS mục 11.2, mỗi mục gắn với test trong Task tương ứng]

---

### Task 1: [Tên thành phần]
**Files:**
- Create: `...`
- Modify: `...`
- Test: `...`

**Interfaces:**
- Consumes: `...`
- Produces: `...`

- [ ] **Step 1: Write the failing test**
- [ ] **Step 2: Run test to verify it fails**
- [ ] **Step 3: Implement minimal code**
- [ ] **Step 4: Run test to verify it passes**
- [ ] **Step 5: Prepare commit**
```

---

## 5. Đề xuất thứ tự bắt đầu ngay

1. Làm 3 gói nền tảng **CORE-01 → CORE-02 → CORE-03** (mỗi gói 1 Spec + 1 Plan).
2. Tiếp theo đi hết nhóm **Must Have (MVP)** theo luồng nghiệp vụ SRS mục 13.4:
   `FR-001` → `FR-002` → `FR-003` → `FR-015` → `FR-012` → `FR-016` → `FR-013` → `FR-018` → `FR-019` → `FR-020` → `FR-021` → `FR-041` → `FR-043` → `FR-025` → `FR-026` → `FR-027` → `FR-028` → `FR-030` → `FR-032` → `FR-033` → `FR-034` → `FR-035` → `QA-01`.
3. Sau khi MVP chạy thông suốt, triển khai tiếp **Should Have** (`FR-042`, `FR-045`, `FR-036…039`, `FR-007…008`, v.v.) rồi **Could Have**.
