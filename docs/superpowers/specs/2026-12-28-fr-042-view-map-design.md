# FR-042: View Map (Interactive Itinerary Map) Design

**Date:** 2026-12-28
**Status:** Draft (Pending User Approval)
**Scope:** Frontend (`MapView.tsx`, `ItineraryPlanner.tsx`, `map-config.ts`)
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (FR-042, ERR-007)
- Existing: `frontend/src/components/map/MapView.tsx`, `frontend/src/lib/map-config.ts`, `frontend/src/features/itinerary/ItineraryPlanner.tsx`

---

## 1. Intent & Why

Hiển thị các địa điểm trong lịch trình trên bản đồ tương tác (`React Leaflet` + `Stadia Maps` tiles), đồng bộ hai chiều giữa danh sách hoạt động theo ngày và marker trên bản đồ, tự động bỏ qua hoạt động chưa có tọa độ hợp lệ, và xử lý graceful fallback khi dịch vụ tile/bản đồ không khả dụng (**ERR-007**).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Map Component** | Tái sử dụng `MapView.tsx` & `map-config.ts` | Đã có sẵn `hasValidCoordinates`, `createNumberedIcon`, `usePrefersReducedMotion`, `MapViewportController`. |
| **Day Filter Sync** | Lọc `MapPoint[]` theo ngày đang chọn (hoặc toàn bộ chuyến đi) | Mỗi marker đánh số thứ tự `1..K` khớp với danh sách hoạt động có tọa độ trong ngày. |
| **Tile Fallback (ERR-007)** | Bắt sự kiện `tileerror` trên `TileLayer` trong `MapView.tsx` | Nếu vượt ngưỡng lỗi tile → hiển thị banner cảnh báo `ERR-007` kèm danh sách địa điểm dạng text, không làm crash trang. |
| **Responsive Mobile** | Tab chuyển đổi Danh sách / Bản đồ trên màn hình nhỏ; chia 2 cột trên Desktop | Đảm bảo không bị vỡ layout hoặc map size 0x0 (đã có `ResizeObserver` trong `MapView.tsx`). |

---

## 3. Architecture & Detailed Design

### 3.1. `MapView.tsx` Enhancements

- Bổ sung theo dõi `tileerror` trên `TileLayer`: nếu tile load thất bại liên tiếp (offline / Stadia outage / API key giới hạn), hiển thị fallback overlay thông báo dịch vụ bản đồ tạm thời không khả dụng (`useI18n()`), vẫn giữ danh sách hoạt động hoạt động bình thường (`ERR-007`).
- Hiển thị thêm badge "Chưa xác minh" (`BR-014`) trong `Popup` của marker nếu `point.isVerified === false`.
- Hỗ trợ `prefers-reduced-motion` khi `flyTo` / `fitBounds` (đã có `usePrefersReducedMotion` trong `MapView.tsx`).

### 3.2. `ItineraryPlanner.tsx` Integration

- Chuyển đổi danh sách `activities` (từ API FR-041) của ngày đang chọn thành `MapPoint[]` (gồm `id`, `lat`, `lng`, `label`, `order`, `subtitle`, `isVerified`).
- Hoạt động không có tọa độ (`lat == null || lng == null`) vẫn hiển thị trong danh sách kèm icon `MapPinOff` và không đưa vào marker bản đồ.
- Click hoạt động trong danh sách → cập nhật `activeId` → bản đồ focus & mở `Popup`; click marker trên bản đồ → highlight & scroll tới hoạt động tương ứng trong danh sách.

---

## 4. Non-Goals

- Tính toán routing/chỉ đường turn-by-turn giữa các điểm (thuộc FR-022/FR-023 hoặc mở rộng sau `OPEN-007`).
- Gọi Stadia Geocoding trực tiếp từ Frontend (mọi geocoding đi qua Backend `PlaceController` / `PlaceVerificationService` để bảo vệ API key).
