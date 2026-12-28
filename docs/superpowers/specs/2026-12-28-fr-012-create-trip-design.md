# FR-012: Create Trip + Trip Builder Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Backend (`backend/`) & Frontend (`frontend/`)  
**References:**
- `AGENTS.md` (§5, §6, §7, §8, §14–16, §20)
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (`FR-012`, `UI-006`, `OPEN-001`, `OPEN-002`, `BR-001`..`BR-003`, `BR-008`, `AC-002`, `AC-003`, `ERR-001`)
- `backend/src/main/resources/db/migration/V1__init_schema.sql` (`trip`, `trip_member`, `destination`)

---

## 1. Intent & Why

Cho phép người dùng tạo chuyến đi mới (`FR-012`) thông qua biểu mẫu nhiều bước trực quan (`UI-006` Trip Builder) với đầy đủ thông tin: điểm xuất phát, điểm đến, ngày đi/về, số người, ngân sách, loại tiền tệ, và phong cách du lịch (`AC-002`). Backend đảm bảo kiểm tra chặt chẽ các quy tắc `BR-001`..`BR-003` (`AC-003`).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **OPEN-001 (Target Group)** | **Tất cả (Cá nhân + Nhóm bạn, gia đình)** | `numberOfPeople >= 1` (`BR-003`); hỗ trợ chọn nhanh nhóm (Cá nhân = 1, Cặp đôi = 2, Gia đình/Nhóm bạn ≥ 3) và nhập số nguyên tùy ý. |
| **Trip Ownership (`trip_member`)** | **Tạo `Trip` + `TripMember(role = "OWNER")`** | Khi tạo chuyến đi, đồng thời ghi `trip.user_id = principal.userId()` và `trip_member(role = "OWNER")` trong `@Transactional`. |
| **Destination Binding** | **`destinationId` (nullable) + `destinationName` fallback** | Nếu user chọn từ danh sách `destination` → kiểm tra `destinationId` tồn tại (`404 ERR-002` nếu không tồn tại); nếu user nhập tự do điểm đến mới (hoặc từ Stadia) → lưu `destinationId = null` (hoặc tạo/gắn sau) và lưu `name` chuyến đi. |
| **Default Currency & Status** | **`VND` & `"DRAFT"`** | `currency` mặc định `"VND"`, `status` khởi tạo `"DRAFT"`. |
| **Multi-step Form (FE)** | **3 bước có progress + validation từng bước** | Bước 1: Điểm đến & Điểm xuất phát; Bước 2: Thời gian & Số người; Bước 3: Ngân sách & Phong cách du lịch. |

---

## 3. Non-Goals (Out of Scope)

- Tự động gọi AI tạo lịch trình ngay trong API `POST /api/trips` (thuộc Stage 3 `FR-018`).
- Mời thành viên khác vào `trip_member` (chuẩn bị schema sẵn, UI mời thành viên làm ở giai đoạn sau).

---

## 4. Architecture & Detailed Design

### 4.1. Backend (`com.backend.trip`)

1. **Entities & Repositories:**
   - `Trip` (`trip`): `id`, `userId`, `destinationId`, `name`, `origin`, `startDate`, `endDate`, `budget` (`BigDecimal`), `currency`, `numberOfPeople`, `travelStyle`, `status`, `createdAt`, `updatedAt`.
   - `TripMember` (`trip_member`): `id`, `tripId`, `userId`, `role` (`"OWNER"`), `joinedAt`.
   - `TripRepository extends JpaRepository<Trip, Long>`: các query lọc theo `userId` + phân trang (dùng cho `FR-015`/`FR-016`).
   - `TripMemberRepository extends JpaRepository<TripMember, Long>`.
2. **DTOs (`com.backend.trip.dto`):**
   - `CreateTripRequest`:
     - `name`: `@NotBlank`, `@Size(max = 200)`
     - `destinationId`: `Long` (nullable)
     - `origin`: `@Size(max = 255)`
     - `startDate`: `@NotNull LocalDate`
     - `endDate`: `@NotNull LocalDate`
     - `budget`: `@NotNull`, `@DecimalMin(value = "0.01")` (`BR-002`)
     - `currency`: `@NotBlank`, `@Size(max = 10)` (mặc định `"VND"`)
     - `numberOfPeople`: `@NotNull`, `@Min(1)` (`BR-003`)
     - `travelStyle`: `@Size(max = 100)`
   - `TripResponse`: `id`, `userId`, `destinationId`, `destinationName`, `name`, `origin`, `startDate`, `endDate`, `budget`, `currency`, `numberOfPeople`, `travelStyle`, `status`, `createdAt`, `updatedAt`.
3. **Business Validation (`BR-001`..`BR-003`):**
   - Kiểm tra `endDate.isBefore(startDate)` → ném `BusinessValidationException` (hoặc `MethodArgumentNotValidException`/custom `400 ERR-001` với `FieldIssue("endDate", "BR-001: Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu")`).
   - Kiểm tra `destinationId != null` thì phải tồn tại trong `DestinationRepository`, không tồn tại → `ResourceNotFoundException` (`404 ERR-002`).
4. **Controller (`TripController` - `@RequestMapping("/api/trips")`):**
   - `POST /api/trips` (`@AuthenticationPrincipal JwtPrincipal principal`, `@Valid @RequestBody CreateTripRequest`) → `201 Created` + `TripResponse`.

### 4.2. Frontend (`frontend/src/`)

1. **API Service (`frontend/src/services/trip-api.ts`):**
   - `createTrip(payload: CreateTripPayload): Promise<TripResponse>`
2. **Page (`frontend/src/pages/TripBuilderPage.tsx`):**
   - Thay thế placeholder `/trips/new` trong `App.tsx`.
   - Đọc `?destinationId=` từ URL (nếu đi từ `ExplorePage` hoặc `DestinationDetailPage`) để prefill điểm đến và gợi ý tên chuyến đi.
   - Multi-step (3 bước) với thanh tiến trình accessible (`aria-current="step"`), nút Quay lại / Tiếp tục, giữ dữ liệu giữa các bước.
   - Bước 1: Tên chuyến đi, Điểm đến (chọn từ `destinationApi.searchDestinations` hoặc nhập tên), Điểm xuất phát.
   - Bước 2: `startDate`, `endDate` (validate `endDate >= startDate`), `numberOfPeople` (preset Cá nhân / Cặp đôi / Nhóm bạn, gia đình + input số ≥ 1).
   - Bước 3: `budget` (> 0, hiển thị preview `formatCurrencyVND`), `currency` (mặc định `VND`), `travelStyle` (Thư giãn, Khám phá, Ẩm thực, Văn hóa...).
   - Submit → loading state → `POST /api/trips` → điều hướng tới `/trips/:id`.

---

## 5. Verification Plan

- **Backend (`.\gradlew.bat test`):**
  - `TripServiceCreateTest`: tạo chuyến đi hợp lệ lưu `Trip` + `TripMember("OWNER")`; `endDate < startDate` bị từ chối (`BR-001`); `budget <= 0` (`BR-002`); `numberOfPeople < 1` (`BR-003`); `destinationId` không tồn tại ném `ResourceNotFoundException`.
  - `TripControllerCreateTest` (`@WebMvcTest`): `201 Created` với JWT hợp lệ; `401 ERR-004` khi thiếu JWT; `400 ERR-001` khi vi phạm `BR-001`/`BR-002`/`BR-003`.
- **Frontend:** `npm run typecheck`, `npm run lint`, `npm run build` pass; kiểm tra luồng 3 bước `/trips/new` trên mobile/desktop và điều hướng sang `/trips/:id`.
