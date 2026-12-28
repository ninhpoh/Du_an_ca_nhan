# FR-045: Save & Restore Itinerary Version Design

**Date:** 2026-12-28
**Status:** Draft (Pending User Approval)
**Scope:** Backend (`com.backend.itinerary`) & Frontend (`ItineraryPlanner.tsx`, `itinerary-api.ts`)
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-045, BR-008, BR-009)
- `backend/src/main/resources/db/migration/V1__init_schema.sql` (`itinerary`, `itinerary_version`)

---

## 1. Intent & Why

Đáp ứng **BR-009** (mọi thay đổi lịch trình phải được lưu lịch sử/phiên bản) và **FR-045** (người dùng có thể lưu mốc phiên bản thủ công kèm ghi chú, xem danh sách lịch sử phiên bản, và khôi phục về một phiên bản trước đó).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Snapshot Format** | JSON serialize từ `ItinerarySnapshotDto` lưu vào `itinerary_version.snapshot` | Khớp cột `snapshot JSON` trong `V1__init_schema.sql`; không phụ thuộc cấu trúc Entity nội bộ. |
| **Version Numbering** | Tăng tuần tự `itinerary.current_version + 1` (`uq_itinerary_version_number`) | Đảm bảo duy nhất theo `(itinerary_id, version_number)`. |
| **Restore Semantics** | Khôi phục tạo **phiên bản mới** (`current_version + 1`) từ snapshot cũ | Không xóa lịch sử các phiên bản sau đó (`BR-009` audit trail nguyên vẹn). |

---

## 3. Architecture & Detailed Design

### 3.1. Backend (`com.backend.itinerary`)

1. **Entity & Repository:**
   - `ItineraryVersionEntity` ánh xạ `itinerary_version(id, itinerary_id, version_number, snapshot, change_summary, created_by, ai_message_id, created_at)`.
   - `ItineraryVersionRepository` hỗ trợ phân trang (`Page<ItineraryVersionEntity> findByItineraryIdOrderByVersionNumberDesc(Long itineraryId, Pageable pageable)` theo `AGENTS.md` §15).
2. **`ItineraryVersionService` (`@Transactional`):**
   - `createSnapshot(ItineraryEntity itinerary, String changeSummary, Long createdBy, Long aiMessageId)`: serialize trạng thái `days` + `activities` hiện tại thành JSON `snapshot`, tăng `itinerary.currentVersion`, lưu `itinerary_version`.
   - `listVersions(Long tripId, Long userId, Pageable pageable)`: kiểm tra quyền sở hữu `Trip` (`BR-008`), trả danh sách tóm tắt (`versionId`, `versionNumber`, `changeSummary`, `createdAt`, `createdBy`, `aiMessageId`).
   - `saveManualVersion(Long tripId, Long userId, SaveVersionRequest request)`: lưu mốc thủ công với `changeSummary` người dùng nhập.
   - `restoreVersion(Long tripId, Long versionId, Long userId)`: kiểm tra quyền sở hữu (`BR-008`), parse JSON `snapshot`, thay thế `itinerary_day` & `activity` hiện tại (tính lại `total_estimated_cost` BR-007), và tạo bản ghi `itinerary_version` mới (`change_summary = "Khôi phục từ phiên bản v" + target.versionNumber`).

### 3.2. Endpoints

- `GET /api/trips/{tripId}/itinerary/versions?page=0&size=20` → `200 OK`
- `POST /api/trips/{tripId}/itinerary/versions` → `201 Created` (lưu mốc thủ công)
- `POST /api/trips/{tripId}/itinerary/versions/{versionId}/restore` → `200 OK` (`ItineraryResponseDto`)

### 3.3. Frontend (`ItineraryPlanner.tsx` & `itinerary-api.ts`)

- Nút "Lưu phiên bản" (nhập tóm tắt tùy chọn) và nút/drawer "Lịch sử phiên bản" hiển thị danh sách phiên bản (`versionNumber`, `formatDate(createdAt)`, `changeSummary`), kèm nút "Khôi phục" có xác nhận.

---

## 4. Non-Goals

- Diff chi tiết từng dòng JSON giữa hai phiên bản ở giai đoạn MVP (chỉ cần tóm tắt + khôi phục).
