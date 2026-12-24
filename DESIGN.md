# DESIGN.md — AI Travel Planner
 
Hệ thống thiết kế cho giao diện web AI Travel Planner. Agent và công cụ thiết kế (Google Stitch, Claude, Cursor, …) **phải đọc file này trước mọi thay đổi giao diện**.
 
Nguồn: SRS v1.4 mục 18 (UI/UX & Design System) và mục 19 (thư viện). Các giá trị đánh dấu _(đề xuất)_ là bổ sung của file này, chưa có trong SRS, nên được duyệt khi làm prototype.
 
---
 
## 1. Bầu không khí thiết kế (Visual Theme & Atmosphere)
 
**Phong cách:** Modern Editorial + AI SaaS Dashboard + Interactive Map.
 
- **Cảm giác:** ấm, thư thả, đáng tin cậy, như một tạp chí du lịch gọn gàng chứ không phải trang đặt vé nhiều khuyến mãi. Màu nền kem ấm, xanh rừng sâu làm điểm neo, cam hoàng hôn làm điểm nhấn.
- **Hai chế độ thể hiện:**
  - *Editorial* (Landing Page, khám phá điểm đến): ảnh du lịch lớn, tiêu đề serif lớn, khoảng trắng rộng.
  - *Dashboard* (Dashboard, lịch trình, ngân sách, AI): thẻ gọn, thông tin có phân cấp rõ, ưu tiên khả năng đọc và thao tác.
- **Nguyên tắc:**
  1. Ảnh điểm đến chất lượng cao, có ngữ cảnh; không để ảnh làm giảm độ đọc của chữ.
  2. Phân cấp thông tin nhất quán giữa các màn hình.
  3. Thao tác chính (tạo chuyến đi, tạo lịch trình, gửi yêu cầu AI, xác nhận thay đổi) luôn dễ nhận biết.
  4. Animation chỉ hỗ trợ phản hồi và chuyển trạng thái, không trang trí quá mức.
  5. Mọi trạng thái (loading, empty, error, success, disabled) đều được thiết kế.
- **Ngôn ngữ giao diện:** Tiếng Việt là chính; hỗ trợ thêm Tiếng Anh. Nội dung mẫu dùng ngữ cảnh Việt Nam (Đà Nẵng, Hội An, Đà Lạt, Phú Quốc; tiền VND).
 
## 2. Bảng màu & vai trò (Color Palette & Roles)
 
### Màu thương hiệu (SRS)
 
| Token | Hex | Tên | Vai trò |
|---|---|---|---|
| `primary` | `#173F35` | Deep Forest | Nút chính, điều hướng, tiêu đề nhấn, marker bản đồ |
| `secondary` | `#D7E7D8` | Sage Green | Nền phụ, thẻ thông tin, nhãn nhẹ |
| `background` | `#F5F2E9` | Warm Cream | Nền trang |
| `accent` | `#E99A62` | Sunset Orange | Điểm nhấn, CTA phụ, marker đang chọn, gạch chân tiêu đề |
 
### Màu bổ trợ _(đề xuất)_
 
| Token | Hex | Vai trò |
|---|---|---|
| `foreground` | `#1B2420` | Chữ chính trên nền kem |
| `muted` | `#E9E5D8` | Nền khu vực phụ, skeleton |
| `muted-foreground` | `#5B6A63` | Chữ phụ, chú thích |
| `card` | `#FFFDF8` | Nền thẻ |
| `border` | `#D9D4C5` | Viền, đường kẻ |
| `ring` | `#173F35` | Viền focus (kết hợp offset) |
| `primary-foreground` | `#FFFFFF` | Chữ trên nút chính |
| `secondary-foreground` | `#173F35` | Chữ trên nền sage |
| `accent-foreground` | `#173F35` | Chữ trên nền cam (không dùng chữ trắng trên cam) |
| `success` | `#2E7D4F` | Thành công, thay đổi được thêm |
| `warning` | `#B26A00` | Cảnh báo (vượt ngân sách, trùng giờ) |
| `destructive` | `#B3261E` | Lỗi, xóa, thay đổi bị loại bỏ |
 
> Cần kiểm tra độ tương phản thực tế bằng công cụ (mục tiêu WCAG AA) trước khi chốt các màu bổ trợ.
 
### Quy tắc dùng màu
 
- **Không dùng màu làm tín hiệu duy nhất.** Lỗi, cảnh báo, thành công luôn kèm **biểu tượng + chữ**.
- Chữ trên ảnh nền phải có lớp phủ gradient tối để đạt độ tương phản.
- Màu hiển thị trên biểu đồ ngân sách: lấy từ `primary`, `accent`, `secondary` và biến thể đậm/nhạt của chúng; luôn có nhãn/chú giải.
- Không hard-code mã màu trong component; dùng token (`bg-primary`, `text-muted-foreground`, …).
 
### Triển khai trong shadcn/ui + Tailwind
 
Thay giá trị các biến trong `:root` của `src/index.css` (file do shadcn tạo ra) theo bảng trên. Ví dụ rút gọn (chuyển sang định dạng màu mà bản shadcn của bạn dùng):
 
```css
:root {
  --radius: 1rem;
  --background: #F5F2E9;
  --foreground: #1B2420;
  --card: #FFFDF8;
  --card-foreground: #1B2420;
  --popover: #FFFDF8;
  --popover-foreground: #1B2420;
  --primary: #173F35;
  --primary-foreground: #FFFFFF;
  --secondary: #D7E7D8;
  --secondary-foreground: #173F35;
  --muted: #E9E5D8;
  --muted-foreground: #5B6A63;
  --accent: #E99A62;
  --accent-foreground: #173F35;
  --destructive: #B3261E;
  --border: #D9D4C5;
  --input: #D9D4C5;
  --ring: #173F35;
}
```
 
Thêm `success` và `warning` thành token riêng (ví dụ `--success`, `--warning`) và ánh xạ vào cấu hình theme của Tailwind.
 
## 3. Typography
 
| Vai trò | Font | Dùng cho |
|---|---|---|
| Heading | **Plus Jakarta Sans** | Tiêu đề trang, mục, thẻ |
| Body | **Inter** | Nội dung, biểu mẫu, bảng, chat |
| Display | **Playfair Display** | Tiêu đề lớn mang tính editorial (hero Landing Page, điểm đến nổi bật), **dùng có chọn lọc** |
 
- Tải bằng Google Fonts với `display=swap` và **bao gồm subset `vietnamese`** để dấu tiếng Việt hiển thị đúng. Luôn khai báo fallback: `system-ui, sans-serif` (và `serif` cho Playfair).
- Thang chữ _(đề xuất)_: Display 48–64px · H1 36–40px · H2 28px · H3 22px · H4 18px · Body 16px · Small 14px · Caption 12px. Line-height thân bài 1.5, tiêu đề 1.2.
- Số tiền, ngày giờ dùng số có độ rộng cố định (`tabular-nums`) trong bảng và thẻ chi phí.
- Không dùng Playfair Display trong form, bảng hay dashboard dày thông tin.
 
## 4. Component (Component Styling)
 
Nền tảng: **shadcn/ui** (Button, Card, Input, Dialog, Tabs, Sonner/Toast, Accordion, …). Tùy chỉnh bằng token ở mục 2, không tự viết lại component đã có.
 
**Mọi component tương tác phải có đủ trạng thái:** default, hover, focus-visible, active, disabled, error (và loading nếu có).
 
### Nút (Button)
- **Primary:** nền `primary`, chữ trắng, bo góc lớn; dùng cho hành động chính (Tạo chuyến đi, Tạo lịch trình, Xác nhận áp dụng). Mỗi khu vực chỉ có **một** nút primary nổi bật.
- **Secondary:** nền `secondary`, chữ `secondary-foreground`.
- **Accent:** nền `accent`, chữ `accent-foreground`; CTA phụ trên Landing Page.
- **Outline / Ghost:** cho thao tác phụ (Hủy, Quay lại).
- **Destructive:** chỉ cho xóa, luôn có bước xác nhận.
- Loading: spinner + chữ "Đang xử lý…", nút bị khóa.
 
### Trường nhập (Input / Select / Date picker)
- Nhãn hiển thị phía trên; không dùng placeholder thay nhãn.
- Lỗi: viền `destructive` + biểu tượng + câu thông báo cụ thể gắn với trường (ví dụ "Ngày kết thúc phải sau ngày bắt đầu").
- Chip chọn sở thích (Ẩm thực, Biển, Văn hóa, Phiêu lưu, Nghỉ dưỡng, Mua sắm): chọn được nhiều, trạng thái chọn có dấu tích, không chỉ đổi màu.
 
### Thẻ (Card)
- Nền `card`, viền `border` mảnh, bóng nhẹ, bo góc **16–24px** (thẻ lớn 24px, thẻ nhỏ 16px).
- **Thẻ chuyến đi:** ảnh điểm đến, tên, điểm đến, ngày, huy hiệu trạng thái, ngân sách.
- **Thẻ điểm đến (editorial):** ảnh lớn, tên, mô tả ngắn, lớp phủ gradient cho chữ.
- **Bento Grid:** các ô kích thước khác nhau trên Dashboard và Landing Page.
 
### Huy hiệu trạng thái (Badge)
- Chuyến đi: Nháp · Đã có lịch trình · Hoàn thành.
- Dữ liệu: **"Ước tính"** (chi phí do AI đưa ra) tách biệt rõ với số liệu thực tế người dùng nhập; **"Chưa xác minh"** cho địa điểm chưa được xác minh (BR-014).
- Luôn gồm chữ; biểu tượng đi kèm nếu là cảnh báo.
 
### Lịch trình (Itinerary Planner)
- Tab chọn ngày (Ngày 1…N), nhóm theo **Sáng / Trưa / Chiều / Tối**.
- **Thẻ hoạt động:** khung giờ, tên, địa điểm, thời lượng, chi phí VND, ghi chú; biểu tượng sửa/xóa; tay nắm kéo thả (nếu bật).
- Đường timeline dọc nối các hoạt động.
- Cảnh báo ngay trên thẻ: trùng giờ, nằm ngoài ngày đi, làm vượt ngân sách (biểu tượng + chữ).
- **Kéo thả là Should Have và không được là cách duy nhất** đổi thứ tự: luôn có nút lên/xuống hoặc menu thao tác.
 
### Bản đồ
- React Leaflet, tile Stadia Maps style `alidade_smooth` (hợp tông kem/xanh), có attribution bắt buộc.
- Marker tròn đánh số theo thứ tự hoạt động; nền `primary`, chữ trắng. Marker đang chọn: nền `accent`, phóng to nhẹ.
- Popup tên địa điểm; bản đồ bo góc như thẻ lớn.
 
### Trợ lý AI (AI Assistant)
- Khung chat: tin nhắn người dùng căn phải (nền `primary`), tin nhắn AI căn trái (nền `card`/`secondary`).
- Gợi ý prompt dạng chip ("Thêm quán cà phê gần khách sạn", "Sắp xếp lại để đi lại ít hơn", "Giảm ngân sách").
- Trạng thái đang xử lý: chỉ báo "AI đang suy nghĩ…" có thể dừng/thử lại.
- **Thẻ xem trước thay đổi:** so sánh trước/sau — mục bị xóa (biểu tượng + gạch ngang), mục thêm (biểu tượng + nhãn "Mới"), chênh lệch chi phí, tổng mới; hai nút **"Xác nhận áp dụng"** (primary) và **"Hủy"**. Luôn ghi rõ: *thay đổi chưa được áp dụng cho tới khi bạn xác nhận*.
 
### Ngân sách (Budget Dashboard)
- Thẻ KPI: Tổng ngân sách · Chi phí dự kiến (Ước tính) · Chi phí thực tế · Còn lại.
- Biểu đồ tròn theo nhóm chi phí + biểu đồ cột dự kiến so với thực tế (Recharts), có nhãn và chú giải.
- Banner cảnh báo khi vượt ngân sách: màu `warning` + biểu tượng + câu chữ cụ thể ("Vượt ngân sách 8%").
 
### Phản hồi hệ thống
- **Toast (Sonner)** cho thành công/lỗi ngắn; **Dialog** cho xác nhận nguy hiểm; **Skeleton** khi tải; **Empty state** có hướng dẫn hành động tiếp theo.
 
## 5. Bố cục & khoảng cách (Layout & Spacing)
 
- Hệ khoảng cách cơ sở **4px** (4, 8, 12, 16, 24, 32, 48, 64, 96).
- Khung nội dung tối đa ~1200px (Landing Page có phần tràn viền); lưới 12 cột trên desktop.
- **Desktop:** sidebar trái + nội dung; Itinerary Planner chia đôi danh sách lịch trình | bản đồ.
- **Tablet:** thu gọn sidebar, giảm số cột; bản đồ thành tab/panel riêng.
- **Mobile (≈390px):** một cột, điều hướng đáy (Lịch trình · Bản đồ · AI · Ngân sách), chọn ngày bằng chip cuộn ngang, nút AI nổi, bản đồ ở tab riêng.
- Khoảng trắng rộng ở trang editorial; mật độ cao hơn ở dashboard nhưng không chật.
 
**Bản đồ màn hình** (theo SRS): Landing · Register · Login · Dashboard · Destination Discovery · Trip Builder (form nhiều bước, có chỉ báo tiến trình) · Trip Detail · Itinerary Planner · AI Assistant · Budget Dashboard · Profile · Admin Dashboard.
 
## 6. Chiều sâu & hiệu ứng (Depth & Elevation)
 
- Bóng mềm, nhiều lớp, độ mờ thấp; không dùng bóng đen đậm.
- 3 mức: **phẳng** (nền trang) · **nổi nhẹ** (thẻ) · **nổi cao** (popover, dialog, menu).
- Viền mảnh `border` kết hợp bóng nhẹ thay vì bóng nặng.
- Lớp phủ gradient tối trên ảnh để chữ rõ; modal có nền mờ phía sau.
 
## 7. Chuyển động (Motion)
 
- Thư viện: **Motion** là mặc định. GSAP/Lenis/Three.js chỉ thêm khi có yêu cầu rõ và được duyệt.
- Mục đích hợp lệ: phản hồi thao tác (hover, nhấn), chuyển trạng thái, mở/đóng modal, hiện toast, cập nhật danh sách, chuyển ngày trong lịch trình.
- Thời lượng 150–250ms cho vi tương tác, tối đa ~400ms cho chuyển trang/panel; easing nhẹ (ease-out).
- Parallax, scroll-reveal, nền chuyển động: **chủ yếu ở Landing Page**, không chạy hiệu ứng nặng liên tục ở Dashboard hoặc Itinerary Planner.
- Ưu tiên `transform` và `opacity`; tránh làm thay đổi bố cục (layout shift).
- **Bắt buộc hỗ trợ `prefers-reduced-motion`:** tắt hoặc giảm hiệu ứng khi người dùng bật chế độ này.
 
## 8. Nên và không nên (Do's and Don'ts)
 
**Nên**
- Dùng token màu/spacing/bo góc chung; dùng component shadcn/ui có sẵn.
- Luôn có trạng thái loading/empty/error/success cho mọi màn hình dữ liệu.
- Biểu thị lỗi/cảnh báo bằng biểu tượng + chữ + màu.
- Giữ một nút chính rõ ràng trên mỗi khu vực.
- Cho phép dùng toàn bộ chức năng chính bằng bàn phím; focus nhìn thấy rõ.
- Alt text cho ảnh nội dung; alt rỗng cho ảnh trang trí.
- Phân biệt rõ số liệu "Ước tính" của AI và số liệu thực tế.
 
**Không nên**
- Không hard-code màu, px, font lặp lại; không dùng thư viện UI khác (MUI, Ant Design, Bootstrap, Chakra…).
- Không dùng màu làm dấu hiệu duy nhất; không dùng chữ trắng trên nền cam `accent`.
- Không để kéo thả là cách duy nhất để sắp xếp hoạt động.
- Không tự động áp dụng thay đổi do AI đề xuất khi chưa có xác nhận người dùng.
- Không lạm dụng Playfair Display, parallax hoặc hiệu ứng nặng.
- Không đặt chữ trực tiếp lên ảnh phức tạp khi chưa có lớp phủ.
- Không để lộ thông tin kỹ thuật (stack trace) trong thông báo lỗi.
 
## 9. Responsive & khả năng tiếp cận
 
- Breakpoint _(đề xuất, theo Tailwind)_: `sm` 640 · `md` 768 · `lg` 1024 · `xl` 1280.
- Vùng chạm tối thiểu ~44×44px trên thiết bị cảm ứng.
- Trường nhập có nhãn; lỗi validation gắn với trường (`aria-describedby`); thứ tự tab hợp lý.
- Độ tương phản chữ đạt tối thiểu WCAG AA; focus ring rõ trên mọi nền.
- Hỗ trợ giảm chuyển động (mục 7).
- Định dạng hiển thị: ngày `dd/MM/yyyy`, tiền `VND` có phân cách hàng nghìn (dùng `Intl`), kèm đơn vị tiền tệ.
- Ảnh tối ưu kích thước/định dạng, tải lười (lazy-load); tránh layout shift.
 
---
 
## Hướng dẫn cho agent khi làm giao diện (Agent Prompt Guide)
 
**Trước khi viết code:** đọc `AGENTS.md`, file này, và SRS mục 18–19. Liệt kê component shadcn/ui, thư viện và file sẽ dùng/tạo; chờ duyệt.
 
**Cụm mô tả nhanh để dùng trong prompt**
- "Nền kem `#F5F2E9`, thẻ `#FFFDF8` viền mảnh, bo góc 24px, bóng nhẹ."
- "Nút chính nền xanh rừng `#173F35`, chữ trắng; CTA phụ cam `#E99A62` chữ xanh đậm."
- "Tiêu đề Plus Jakarta Sans, nội dung Inter, hero Playfair Display."
- "Cảnh báo = biểu tượng + chữ + màu `warning`, không chỉ đổi màu."
- "Thay đổi từ AI luôn hiển thị thẻ xem trước trước/sau với nút Xác nhận và Hủy."
 
**Nếu dùng Google Stitch:** dán mục 1–3 và danh sách màn hình ở mục 5 làm "Design tokens + style" trước, rồi sinh từng màn một. Khi chuyển HTML từ Stitch sang dự án: đổi sang React + TypeScript, thay phần tử thô bằng component shadcn/ui, dùng Lucide cho biểu tượng, Motion cho animation, và token ở mục 2 — **không sao chép nguyên HTML**.
 
**Kiểm tra sau khi làm:** không có màu hard-code ngoài token; đủ trạng thái hover/focus/disabled/error; responsive 390 / 768 / 1280px; điều hướng bằng bàn phím; hoạt động khi bật `prefers-reduced-motion`; `npm run build` và lint đều qua.
 