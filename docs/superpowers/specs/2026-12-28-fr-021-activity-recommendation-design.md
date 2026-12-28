# FR-021: Activity Recommendation by Preferences Design

**Date:** 2026-12-28
**Status:** Draft (Pending User Approval)
**Scope:** Backend (`com.backend.ai`, `com.backend.itinerary`) & Frontend (`ItineraryPlanner.tsx`)
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-021, BR-011, BR-015, ERR-005, ERR-006)
- `AGENTS.md` (§10 tình huống không chọn sở thích, §18)

---

## 1. Intent & Why

Đề xuất các hoạt động cụ thể phù hợp với sở thích (`user_preference.interests`, `travel_style`), số người (`trip.number_of_people`), và ngân sách (`trip.budget`), đồng thời xử lý tốt trường hợp người dùng **không chọn sở thích** (`AGENTS.md` §10) và gợi ý thêm hoạt động vào một ngày cụ thể khi người dùng yêu cầu.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Preference Fallback** | Nếu `interests` rỗng → dùng bộ cân bằng mặc định (`tham quan, ẩm thực địa phương, văn hóa`) | Tránh lỗi prompt trống hoặc kết quả lệch chủ đề (`AGENTS.md` §10). |
| **On-Demand Activity Suggestion** | `POST /api/trips/{tripId}/itinerary/days/{dayId}/suggest-activities` | Trả về danh sách 3–5 `ActivitySuggestionDto` (preview, chưa tự lưu DB theo BR-010). |
| **Cost Labeling (BR-011)** | Mọi `estimatedCost` từ AI gắn `isEstimated = true` | Không tính là chi phí thực tế. |

---

## 3. Architecture & Detailed Design

### 3.1. Backend (`com.backend.ai` & `com.backend.itinerary`)

1. **Tích hợp trong FR-018 & On-Demand Endpoint:**
   - `AiTripContext` lấy `travelStyle` từ `Trip` (fallback `UserPreference.travelStyle`) và `interests` từ `UserPreference` (fallback mặc định nếu rỗng).
   - Endpoint gợi ý bổ sung cho 1 ngày: `POST /api/trips/{tripId}/itinerary/days/{dayId}/suggest-activities`
     - Auth: `JwtPrincipal` + kiểm tra quyền sở hữu `Trip` (BR-008).
     - Input (`SuggestActivitiesRequest`): `period` (`MORNING`/`AFTERNOON`/`EVENING`, tùy chọn), `notes` (tùy chọn, sanitize).
     - Gọi `AiItineraryClient.suggestActivities(context, day, existingActivities, request)` → validate schema (`ERR-006`), lọc/cảnh báo trùng giờ với `existingActivities` (BR-006), xác minh địa điểm (`PlaceVerificationService`, BR-014), kiểm tra ngân sách còn lại (BR-015).
     - Trả `List<ActivitySuggestionDto>` để người dùng chọn thêm vào lịch trình (preview trước khi lưu, BR-010).

### 3.2. Frontend (`ItineraryPlanner.tsx`)

- Nút "Gợi ý hoạt động" trên từng ngày → mở drawer/panel hiển thị danh sách đề xuất kèm chi phí ước tính (`formatCurrencyVND`), nhãn xác minh địa điểm, và nút "Thêm vào lịch trình" (gọi endpoint thêm hoạt động ở FR-043).
- Xử lý loading / empty / error (`ERR-005`, `ERR-006`).

---

## 4. Non-Goals

- Tự động chèn hoạt động vào DB mà không có thao tác xác nhận của người dùng (vi phạm BR-010).
