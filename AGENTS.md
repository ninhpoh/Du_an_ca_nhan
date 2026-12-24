# AGENTS.md — AI Travel Planner

Quy tắc chung cho AI coding agent (Antigravity, Claude Code, Codex, Cursor, …) làm việc trong repository này.
Nguồn yêu cầu gốc: `docs/srs/AI_Travel_Planner_SRS.md` (SRS v1.3, trạng thái **Draft**). Quy trình chi tiết: `docs/agent-workflow.md`.

---

## 1. Tổng quan dự án

AI Travel Planner là ứng dụng web lập kế hoạch du lịch: người dùng nhập điểm đến, thời gian, ngân sách, số người, sở thích → AI tạo lịch trình theo ngày → người dùng chỉnh sửa thủ công hoặc bằng câu lệnh ngôn ngữ tự nhiên (có xem trước và xác nhận).

- Nền tảng: Web (Desktop / Tablet / Mobile). Ngôn ngữ giao diện: Tiếng Việt / Tiếng Anh.
- **Ngoài phạm vi MVP:** đặt vé/khách sạn, thanh toán online, mạng xã hội du lịch, app mobile native. Không tự ý làm các phần này.

## 2. Công nghệ (stack tham khảo — chưa chốt chính thức)

| Lớp | Công nghệ |
|---|---|
| Frontend | React + Vite, Tailwind CSS, shadcn/ui |
| UI/Animation | Magic UI, Motion (animation chính), Lucide React; Aceternity UI chỉ lấy từ website/registry chính thức |
| Bản đồ / biểu đồ / kéo thả | React Leaflet, Recharts, dnd-kit |
| Backend | Java Spring Boot (WebMVC/REST), Spring Security + JWT, Spring Data JPA |
| Database | MySQL |
| Hạ tầng | Docker |

Tùy chọn, **không thêm vào MVP nếu chưa có yêu cầu rõ**: GSAP, Lenis, Three.js, React Three Fiber.

## 3. Cấu trúc thư mục

```text
AI-TRAVEL-PLANNER/
├── AGENTS.md
├── docs/
│   ├── srs/            # SRS và các tài liệu đặc tả
│   ├── diagrams/       # use case, activity, sequence, ERD
│   ├── prototypes/
│   └── agent-workflow.md
├── frontend/
├── backend/
├── ai-service/
└── README.md
```

## 4. Quy tắc làm việc bắt buộc

1. **Đọc trước khi sửa:** đọc SRS, file này, README, cấu trúc thư mục và code liên quan.
2. **Làm rõ yêu cầu:** nếu thiếu quy tắc nghiệp vụ, input/output hoặc tiêu chí nghiệm thu → nêu giả định hoặc hỏi lại. Các điểm còn mở ở SRS mục 16 (OPEN-001…008) **không tự quyết**.
3. **Lập kế hoạch:** với tính năng lớn, chia bước nhỏ, nêu file dự kiến đổi, cách kiểm chứng, rủi ro.
4. **Test trước và sau:** bug phải có test tái hiện trước khi sửa (nếu có thể).
5. **Đúng phạm vi:** không tự đổi kiến trúc, dependency, schema DB, API contract hoặc style toàn dự án khi task không yêu cầu. Không gộp thay đổi không liên quan.
6. **Kiểm tra UI:** responsive, loading/empty/error, keyboard focus, reduced motion, không lỗi console.
7. **Báo cáo minh bạch:** nêu file đã sửa, hành vi thay đổi, lệnh test/build đã chạy + kết quả, phần chưa kiểm chứng.
8. **Không tự phát hành:** không tự `push`, deploy, đổi secrets, chạy migration phá hủy dữ liệu khi chưa được cho phép rõ ràng. Để người dùng review trước khi commit.

### Quy trình mỗi task

1. Đọc yêu cầu trong SRS, xác định acceptance criteria (AC-xxx).
2. Khảo sát code hiện tại, xác định phạm vi file.
3. Dùng quy trình phù hợp của Superpowers (brainstorm/đặc tả, lập kế hoạch, TDD, debugging, review).
4. Viết test / xác định cách kiểm thử.
5. Triển khai từng bước nhỏ.
6. Chạy test, lint, build, kiểm tra giao diện theo phạm vi task.
7. Đọc diff, bỏ thay đổi ngoài phạm vi, cập nhật tài liệu nếu API/hành vi đổi.
8. Báo cáo kết quả.

## 5. Quy tắc nghiệp vụ cốt lõi (SRS mục 6)

- Ngày kết thúc ≥ ngày bắt đầu; ngân sách > 0; số người là số nguyên > 0 (BR-001…003).
- Hoạt động nằm trong thời gian chuyến đi, giờ kết thúc sau giờ bắt đầu, không trùng giờ nếu không cho phép (BR-004…006).
- Tổng chi phí dự kiến tính từ các hạng mục; chi phí do AI đưa ra chỉ là **ước tính** (BR-007, BR-011).
- Người dùng chỉ truy cập/sửa chuyến đi của mình (BR-008).
- Mọi thay đổi lịch trình phải được lưu lịch sử/phiên bản (BR-009).
- **AI không tự ý đổi dữ liệu ngoài phạm vi yêu cầu**; thay đổi quan trọng **phải có preview + xác nhận** của người dùng (BR-010).
- Vượt ngân sách phải cảnh báo; nếu ngân sách cứng thì không âm thầm tạo phương án vượt (BR-012, BR-015).
- Thời gian xử lý theo múi giờ của chuyến đi (BR-013).
- Địa điểm do AI đề xuất phải được xác minh trước khi coi là tồn tại (BR-014).

## 6. Bảo mật & AI

- API key / secret **không bao giờ** đặt trong Frontend hay commit vào repo; dùng biến môi trường.
- Mật khẩu băm bằng BCrypt hoặc Argon2. API riêng tư phải xác thực + phân quyền; kiểm tra quyền sở hữu trước mọi đọc/ghi chuyến đi.
- Dữ liệu AI trả về **phải được validate theo schema** trước khi lưu; sai cấu trúc → không lưu, ghi log (ERR-006).
- Có timeout, trạng thái xử lý và retry cho AI; xử lý khi AI hoặc dịch vụ bản đồ không khả dụng (ERR-005, ERR-007).
- Không trả thông tin nhạy cảm trong response/log.

## 7. Quy ước API

- JSON cho request/response; HTTP status code phù hợp; cấu trúc lỗi thống nhất.
- Phân trang cho danh sách lớn; validation ở Backend (không chỉ ở Frontend).
- Endpoint trong SRS mục 8.3 là **đề xuất ban đầu**, chưa phải contract cuối. Đổi contract phải được người dùng duyệt và cập nhật tài liệu.

| Lỗi | Xử lý |
|---|---|
| Input sai | Trả lỗi validation (ERR-001) |
| Không thấy chuyến đi | 404 · Không có quyền: 403 · Chưa xác thực: 401 |
| Lỗi DB | Rollback giao dịch nếu cần + thông báo lỗi (ERR-010) |

## 8. UI/UX & Design System (SRS mục 18)

- Phong cách: Modern Editorial + AI SaaS Dashboard + Interactive Map.
- Token đề xuất: Primary `#173F35`, Secondary `#D7E7D8`, Background `#F5F2E9`, Accent `#E99A62`; font Plus Jakarta Sans (heading), Inter (body), Playfair Display (display, dùng chọn lọc); bo góc 16–24px cho card lớn.
- Dùng token chung cho màu/spacing/typography; mọi component có trạng thái hover, focus, active, disabled, error.
- Có đủ trạng thái loading / empty / error / success.
- Accessibility: dùng được bằng bàn phím; input có label, lỗi gắn với trường; ảnh nội dung có alt; **không dùng màu làm dấu hiệu duy nhất**; tôn trọng `prefers-reduced-motion`.
- Kéo thả đổi thứ tự là Should Have và **phải có cách thay thế** cho cảm ứng/bàn phím.
- Animation: ngắn, hỗ trợ phản hồi thao tác; ưu tiên `transform`/`opacity`; hiệu ứng nặng (parallax, scroll reveal) chủ yếu ở Landing Page; không chạy hiệu ứng nặng liên tục ở Dashboard/Itinerary Planner.
- AI Assistant: hiển thị tóm tắt trước/sau, có nút xác nhận và hủy; báo rõ khi AI không làm được hoặc cần thêm thông tin.
- Budget: phân biệt rõ số liệu ước tính của AI và số liệu thực tế do người dùng nhập; biểu đồ có nhãn/chú giải.

## 9. Quy tắc dùng thư viện (SRS mục 19)

- Không cài nhiều thư viện cho cùng một loại animation. Motion là mặc định; GSAP chỉ thêm khi Motion không đáp ứng được.
- Component lấy từ repo/registry ngoài phải kiểm tra license, nguồn gốc, dependencies, accessibility, bảo mật trước khi đưa vào.
- **Không đoán URL GitHub**, không thay repo chính thức bằng fork/bản sao. Aceternity UI: chỉ dùng website/registry chính thức, không gắn GitHub repo chưa xác minh.
- React Leaflet chỉ hiển thị bản đồ; dữ liệu tile/geocoding/routing phụ thuộc nhà cung cấp (OPEN-007).
- Thư viện phải tương thích phiên bản React/Vite đang dùng và qua build/test.

## 10. Kiểm thử

- Mức kiểm thử: unit, integration, API, UI, security, performance, **AI evaluation** (relevance, feasibility, time/budget consistency, location validity, instruction following, data structure).
- Tình huống đặc biệt cần phủ: ngân sách quá thấp, chuyến 1 ngày, không chọn sở thích, ngày kết thúc < ngày bắt đầu, địa điểm không tồn tại/đóng cửa, hoạt động trùng giờ, AI trả thiếu trường, gửi lệnh liên tục, truy cập chuyến đi của người khác, AI/bản đồ không khả dụng.
- Lệnh build/test/lint: _phần `backend/` điền khi hoàn thiện_ — không tự bịa lệnh chưa tồn tại.
  - `frontend/`: `npm run dev` (dev server), `npm run build` (build production vào `dist/`), `npm run preview`. Chưa có script `lint` và chưa có test (`npm run lint`/`npm test` không tồn tại).
- Thư viện frontend đã cài (SRS mục 14, chỉ phần bắt buộc): React 19 + Vite 8, Tailwind CSS 4 (`@tailwindcss/vite`), shadcn/ui (CLI, `components.json`, `src/lib/utils.js`, `src/components/ui/`), Motion, Lucide React, Recharts, dnd-kit (`@dnd-kit/core`, `@dnd-kit/sortable`), React Leaflet (`leaflet`, `react-leaflet`, `@types/leaflet`). Magic UI, Aceternity UI và React Bits dùng qua registry shadcn trong `frontend/components.json` (`@magicui`, `@aceternity`, `@react-bits`) bằng `npx shadcn@latest add <registry>/<tên>`. 21st.dev là công cụ khám phá component, không phải dependency.
- Chưa cài GSAP, Lenis, Three.js, React Three Fiber: là tùy chọn, chỉ thêm khi có nhu cầu thực tế (SRS mục 19).

## 11. Definition of Done

- [ ] Đáp ứng acceptance criteria liên quan trong SRS.
- [ ] Có test và test/lint/build đều đã chạy (ghi rõ kết quả).
- [ ] Không có thay đổi ngoài phạm vi; diff đã được đọc lại.
- [ ] Không lộ secret; input được validate; quyền truy cập được kiểm tra.
- [ ] UI đã kiểm tra responsive + accessibility (nếu có đổi giao diện).
- [ ] Tài liệu (SRS/API/README) được cập nhật nếu hành vi hoặc contract đổi.
- [ ] Báo cáo cuối nêu rõ phần chưa kiểm chứng.

## 12. Superpowers (công cụ quy trình cho agent)

- Repo: https://github.com/obra/superpowers
- Bản đang dùng: **v7.0.2**, commit `22f0b46`, **cài đầy đủ repo** tại `docs/vendor/superpowers/` (236 file từ repo gốc, không có `.git`). Nguồn gốc và cách cập nhật: `docs/vendor/superpowers/PROVENANCE.md`.
- Đầu mỗi phiên: đọc `docs/vendor/superpowers/skills/using-superpowers/SKILL.md` và chọn skill theo bảng trong `docs/agent-workflow.md` mục 3.
- Là bộ skills/quy trình hỗ trợ agent làm việc có cấu trúc — **không phải dependency runtime**, không thêm vào `package.json` nếu không có nhu cầu kỹ thuật riêng.
- Khi môi trường (Antigravity/IDE) hỗ trợ plugin/skills tương thích, cài theo hướng dẫn chính thức trong repo. Không sao chép toàn bộ repo vào dự án; ghi rõ phiên bản/commit đã dùng khi cần tái lập môi trường.
- Chi tiết, hướng dẫn cài đặt và giới hạn quyền thực thi: `docs/agent-workflow.md`.

## 13. Quy ước Git & commit

> Các quy ước từ mục 13 đến 22 là **đề xuất mặc định**. Nếu dự án đã chốt khác thì theo quy ước của dự án và cập nhật lại file này.

- Nhánh: `main` (ổn định) ← `develop` (nếu dùng) ← nhánh tính năng. Đặt tên: `feature/<mã>-<mô-tả-ngắn>`, `fix/<mã>-<mô-tả>`, `docs/<mô-tả>`, `chore/<mô-tả>`. Ví dụ: `feature/fr-018-generate-itinerary`.
- Commit theo [Conventional Commits](https://www.conventionalcommits.org/): `feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `perf`, `build`, `ci`.
  - Ví dụ: `feat(itinerary): validate AI response schema before saving (FR-018)`
- Một commit = một thay đổi logic; không trộn refactor với tính năng.
- Tham chiếu mã yêu cầu SRS trong commit/PR khi có (FR-xxx, UC-xx, BR-xxx, AC-xxx).
- Agent **chỉ chuẩn bị** commit/PR, không tự `push`, không `force push`, không sửa lịch sử nhánh chung.
- Mô tả PR gồm: mục tiêu, yêu cầu SRS liên quan, thay đổi chính, cách kiểm thử, ảnh/GIF (nếu đổi UI), rủi ro, phần chưa kiểm chứng.
- Không commit: `.env`, secret, file build, `node_modules`, `target/`, dữ liệu cá nhân, dump DB thật.

## 14. Quy ước đặt tên

| Đối tượng | Quy ước | Ví dụ |
|---|---|---|
| Component React | `PascalCase`, mỗi component một file | `TripCard.tsx` |
| Hook | `useXxx` | `useItinerary.ts` |
| File/thư mục Frontend khác | `kebab-case` | `trip-api.ts` |
| Biến/hàm JS/TS | `camelCase` | `estimatedCost` |
| Hằng số | `UPPER_SNAKE_CASE` | `MAX_TRIP_DAYS` |
| Class/Interface Java | `PascalCase` | `TripService` |
| Package Java | chữ thường | `com.<org>.travelplanner.trip` |
| Bảng DB | `snake_case`, số ít hoặc số nhiều nhưng **thống nhất** | `trip`, `itinerary_day` |
| Cột DB | `snake_case` | `start_date`, `number_of_people` |
| Endpoint REST | `kebab-case`, danh từ số nhiều | `/api/trips/{id}/ai-chat` |
| Mã lỗi | `ERR-xxx` theo SRS mục 9 | `ERR-005` |

- Tên theo thuật ngữ của SRS (Trip, Itinerary, ItineraryDay, Activity, Expense, …); không tự đặt từ đồng nghĩa.
- Tên phải mô tả ý nghĩa; tránh viết tắt khó hiểu.

## 15. Quy ước code chung

- Ưu tiên code đơn giản, dễ đọc, dễ test; hàm ngắn, một trách nhiệm.
- Không để code chết, `console.log`, `System.out.println`, TODO không có người/ngày.
- Comment giải thích **vì sao**, không lặp lại **cái gì**. Chuỗi hiển thị cho người dùng không hard-code trong logic (xem mục 20).
- Không trùng lặp logic nghiệp vụ giữa Frontend và Backend: **Backend là nguồn quyết định**, Frontend chỉ validate để phản hồi nhanh.
- Xử lý lỗi tường minh; không nuốt exception, không `catch` rỗng.
- Không dùng `any` (TypeScript) hoặc `Object`/raw type (Java) khi có thể khai báo kiểu rõ ràng.
- Dùng công cụ format/lint của dự án (Prettier, ESLint, Checkstyle/Spotless…) khi đã cấu hình; không tự đổi cấu hình lint.

### Frontend (React + Vite + Tailwind)

- Function component + hooks; không dùng class component mới.
- Tách: `components/` (UI tái dùng), `features/` hoặc `pages/` (theo màn hình UI-xxx), `hooks/`, `services/` hoặc `api/` (gọi Backend), `lib/` (tiện ích), `types/`.
- Gọi API chỉ qua lớp `api/services`, không `fetch` rải rác trong component. Mọi request đều xử lý loading / error / empty.
- State: ưu tiên state cục bộ → context → thư viện quản lý state/server-state **chỉ khi cần** và đã thống nhất.
- Style bằng Tailwind theo token Design System; không hard-code mã màu/px lặp lại.
- Component từ shadcn/ui được copy vào mã nguồn → coi như code của dự án, chỉnh sửa có kiểm soát.
- Danh sách có `key` ổn định; tránh render lại không cần thiết ở màn Itinerary Planner.
- Không đặt secret trong biến `VITE_*` (biến này lộ ra trình duyệt).

### Backend (Spring Boot)

- Phân tầng: `controller` → `service` → `repository`; controller không chứa nghiệp vụ, không truy cập repository trực tiếp.
- **Dùng DTO** cho request/response; không trả Entity JPA ra API. Mapping DTO ↔ Entity ở lớp riêng.
- Validation bằng Bean Validation (`@Valid`, `@NotNull`, …) + kiểm tra nghiệp vụ ở service (BR-001…015).
- Xử lý lỗi tập trung bằng `@RestControllerAdvice`, trả cấu trúc lỗi thống nhất (xem mục 16).
- Giao dịch (`@Transactional`) ở tầng service; thao tác "áp dụng thay đổi lịch trình + lưu phiên bản" phải nằm trong **một** giao dịch.
- Kiểm tra quyền sở hữu tài nguyên ở service/security layer cho mọi truy cập `Trip` và dữ liệu con (NFR-006).
- Cấu hình bằng `application.yml` + biến môi trường; tách profile `dev` / `test` / `prod`.
- Tránh N+1 query; dùng phân trang cho danh sách; không `findAll()` không giới hạn trên bảng lớn.

## 16. Quy ước API chi tiết

- Tiền tố `/api`; tài nguyên là danh từ số nhiều; dùng đúng phương thức: `GET` đọc, `POST` tạo/hành động, `PUT` cập nhật toàn phần, `PATCH` cập nhật một phần, `DELETE` xóa.
- Mã trạng thái: `200` OK, `201` tạo mới, `204` không nội dung, `400` dữ liệu sai, `401` chưa xác thực, `403` không có quyền, `404` không tìm thấy, `409` xung đột (ví dụ trùng giờ), `422` vi phạm quy tắc nghiệp vụ, `429` vượt hạn mức, `5xx` lỗi hệ thống / dịch vụ ngoài.
- Cấu trúc lỗi thống nhất (đề xuất):

```json
{
  "code": "ERR-001",
  "message": "Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu",
  "details": [{ "field": "endDate", "issue": "BR-001" }],
  "traceId": "..."
}
```

- Phân trang: tham số `page`, `size`, `sort`; response gồm danh sách + tổng số phần tử/trang.
- Ngày: `yyyy-MM-dd`; thời điểm: ISO-8601 kèm múi giờ; **tiền tệ**: số tiền dạng số thập phân (không dùng `float`) kèm mã `currency` (ví dụ `VND`).
- Không đưa dữ liệu nhạy cảm (mật khẩu băm, token, API key) vào response hay log.
- Thay đổi API ảnh hưởng Frontend phải cập nhật tài liệu API và báo rõ trong báo cáo.

## 17. Quy ước cơ sở dữ liệu (MySQL + JPA)

- Mọi thay đổi schema thông qua **migration có phiên bản** (Flyway hoặc Liquibase nếu dự án chọn); không sửa tay DB, không sửa migration đã chạy.
- Migration phá hủy dữ liệu (`DROP`, `TRUNCATE`, đổi kiểu mất dữ liệu) **cần được cho phép rõ ràng** và có kế hoạch rollback.
- Khóa chính `BIGINT`; có `created_at`, `updated_at` ở các bảng chính; tiền dùng `DECIMAL(15,2)`.
- Khai báo khóa ngoại, `NOT NULL`, `UNIQUE` (ví dụ `user.email`) và index cho cột tra cứu thường xuyên (`user_id`, `trip_id`, …).
- Cân nhắc xóa mềm (`status`/`deleted_at`) cho dữ liệu người dùng; ghi rõ trong thiết kế nếu chọn.
- Lưu thời điểm ở UTC, hiển thị theo múi giờ chuyến đi (BR-013).
- Dữ liệu seed/test không chứa dữ liệu cá nhân thật.

## 18. Quy ước tích hợp AI

- **AI chỉ đề xuất, Backend quyết định.** Mọi đầu ra AI đi qua: parse → validate schema → kiểm tra nghiệp vụ (thời gian, ngân sách, địa điểm) → preview → người dùng xác nhận → lưu.
- Yêu cầu AI trả **JSON theo schema cố định**; schema được định nghĩa và versioning trong mã nguồn. Thiếu trường/sai kiểu → từ chối, ghi log, không lưu (ERR-006).
- Prompt lưu thành template có phiên bản (file riêng, không rải trong code); tách *system instruction*, *ngữ cảnh chuyến đi*, *yêu cầu người dùng*.
- Coi nội dung người dùng và dữ liệu từ bên thứ ba là **không tin cậy** (chống prompt injection): không để nội dung đó thay đổi quy tắc hệ thống, không cho AI gọi hành động ngoài danh sách cho phép.
- Chỉ gửi cho AI dữ liệu cần thiết; không gửi thông tin định danh cá nhân khi không cần (NFR-013).
- Đặt timeout, giới hạn số lần retry (có backoff), hạn mức theo người dùng, và ghi nhận mức sử dụng (FR-055).
- Chi phí/địa điểm do AI đưa ra được gắn nhãn **"ước tính"/"chưa xác minh"** cho tới khi có nguồn đáng tin (BR-011, BR-014).
- Lưu `AIConversation`/`AIMessage` và `ItineraryVersion` để truy vết mọi thay đổi (BR-009).
- Ghi log đủ để debug (id yêu cầu, thời gian, mã lỗi) nhưng **không log nội dung nhạy cảm hay API key**.
- Thay đổi prompt/model cần chạy lại bộ kiểm thử AI (mục 10) trước khi hợp nhất.

## 19. Quy ước kiểm thử

- Backend: JUnit 5 + Mockito cho unit; Spring Boot Test (và Testcontainers/DB test nếu dự án chọn) cho integration; kiểm thử API bằng Postman hoặc công cụ tương đương.
- Frontend: kiểm thử component/logic quan trọng (form Trip Builder, hiển thị cảnh báo, preview thay đổi AI); kiểm thử E2E cho luồng MVP (SRS mục 13.4) khi có công cụ.
- Đặt tên test mô tả hành vi: `shouldRejectTripWhenEndDateBeforeStartDate`.
- Mỗi quy tắc nghiệp vụ BR-xxx quan trọng có ít nhất một test; mỗi AC-xxx có kịch bản kiểm thử tương ứng.
- Test AI dùng **mock/fixture** cho nhà cung cấp AI và bản đồ; không gọi dịch vụ thật trong test tự động (tốn phí, không ổn định).
- Test phải độc lập, lặp lại được, không phụ thuộc thứ tự chạy hay dữ liệu thật.
- Test bảo mật bắt buộc: truy cập chuyến đi của tài khoản khác phải bị từ chối (AC-013); API không token trả 401.

## 20. Quy ước i18n, định dạng & hiển thị

- Hỗ trợ Tiếng Việt / Tiếng Anh: chuỗi giao diện đặt trong file ngôn ngữ, không hard-code trong component.
- Mặc định định dạng ngày `dd/MM/yyyy` (vi) và tiền `VND` có phân cách hàng nghìn; luôn hiển thị kèm đơn vị tiền tệ.
- Dùng API `Intl` của trình duyệt cho ngày, số, tiền; không tự ghép chuỗi.
- Thông báo lỗi dễ hiểu với người dùng, không lộ stack trace hay chi tiết kỹ thuật; vẫn kèm mã lỗi để hỗ trợ.
- Văn bản phải chịu được độ dài khác nhau giữa các ngôn ngữ (không cố định chiều rộng cứng).

## 21. Hiệu năng, log & vận hành

- Mục tiêu ban đầu: API thông thường phản hồi trong 2 giây (NFR-001); thao tác AI hiển thị trạng thái xử lý và có timeout (NFR-002).
- Frontend: lazy-load route/ảnh, tối ưu kích thước ảnh, tránh layout shift; tách bundle cho thư viện nặng (bản đồ, biểu đồ, 3D nếu có).
- Backend: log có cấp độ (`ERROR`, `WARN`, `INFO`, `DEBUG`), có `traceId`; ghi log lỗi và hoạt động quan trọng (NFR-014); **không log** mật khẩu, token, API key, nội dung cá nhân.
- Cấu hình theo môi trường qua biến môi trường; cung cấp `.env.example` (không chứa giá trị thật).
- Docker: image nhỏ gọn, không nhúng secret vào image; không chạy tiến trình bằng root khi tránh được.
- Có endpoint/health check cho môi trường triển khai khi đã chốt hạ tầng.

## 22. Quy ước tài liệu & phụ thuộc

- Thay đổi hành vi, API, schema hoặc cấu hình → cập nhật `docs/` và README trong cùng PR.
- Quyết định kỹ thuật quan trọng (chọn nhà cung cấp AI/bản đồ, chọn Flyway/Liquibase, …) ghi lại ngắn gọn (ADR hoặc mục trong `docs/`), nêu lý do và phương án đã loại.
- Thêm dependency mới chỉ khi cần thiết; trước khi thêm phải kiểm tra: license, mức độ bảo trì, kích thước, lỗ hổng đã biết, trùng chức năng với thư viện có sẵn. Ghim phiên bản; cập nhật lockfile.
- Không dùng phiên bản vừa phát hành trong vài ngày nếu chưa kiểm tra; ưu tiên bản ổn định.
- Link/repository ngoài chỉ ghi khi đã xác minh (xem mục 9).

## 23. Tuyệt đối không

- Commit/push/deploy, đổi secrets, chạy migration phá hủy dữ liệu khi chưa được phép.
- Đưa API key vào code Frontend hoặc repo.
- Tự áp dụng thay đổi lịch trình do AI đề xuất mà chưa có xác nhận người dùng.
- Tự đổi API contract, schema DB, kiến trúc hoặc dependency ngoài phạm vi task.
- Thêm tính năng ngoài MVP khi chưa được yêu cầu.

## Bản đồ (Stadia Maps + React Leaflet)
- Hiển thị: React Leaflet. Tile: Stadia Maps raster, style cấu hình qua VITE_MAP_STYLE (mặc định alidade_smooth).
- Tile Frontend dùng xác thực theo domain; KHÔNG đặt API key Stadia trong Frontend.
- Geocoding/routing gọi qua Backend; key Stadia (STADIA_API_KEY) chỉ ở biến môi trường Backend. ()
- Luôn giữ attribution (Stadia Maps, OpenMapTiles, OpenStreetMap) và import leaflet/dist/leaflet.css.
- Mọi bản đồ dùng chung component MapView; không tạo MapContainer rải rác.
- Gói Stadia Free chỉ cho mục đích phi thương mại; ghi chú nếu triển khai thương mại.