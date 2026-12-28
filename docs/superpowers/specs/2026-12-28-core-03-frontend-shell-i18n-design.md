# CORE-03: Frontend AppShell, Router, i18n & Tooling Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Frontend (`frontend/`)  
**References:**
- `DESIGN.md` (§5 Bố cục & khoảng cách, §8 Nên và không nên, §9 Responsive & khả năng tiếp cận)
- `AGENTS.md` (§8 UI/UX & Design System, §14–15 Quy ước đặt tên & code, §20 Quy ước i18n, định dạng & hiển thị)
- `docs/superpowers/specs/2026-12-28-core-02-security-jwt-design.md` (CORE-02 `api-client.ts`)

---

## 1. Intent & Why

Thiết lập bộ khung ứng dụng Frontend cho AI Travel Planner trước khi xây dựng các màn hình nghiệp vụ (`FR-001`…`FR-003`, Dashboard, Trip Builder, Itinerary Planner, AI Assistant, Budget Dashboard).

Hiện tại trong `frontend/`:
- [package.json](file:///c:/Users/PC/Desktop/traval/frontend/package.json) dùng React `19.3.1`, Vite `8.4.0`, TypeScript `7.1.2` (`strict: true`), Tailwind CSS 4, shadcn/ui (`new-york`), nhưng chưa có router, chưa có i18n và chưa có ESLint (`npm run lint` chưa tồn tại).
- [vite.config.js](file:///c:/Users/PC/Desktop/traval/frontend/vite.config.js) vẫn là file JavaScript.
- [App.tsx](file:///c:/Users/PC/Desktop/traval/frontend/src/App.tsx) đang là trang demo kỹ thuật đơn lẻ (hiển thị `ItineraryPlanner`, `BudgetChart`, `Marquee`…), chuỗi giao diện còn hard-code tiếng Việt.
- [api-client.ts](file:///c:/Users/PC/Desktop/traval/frontend/src/services/api-client.ts) (từ CORE-02) đã có `tokenStorage`, `registerUnauthorizedHandler` và sự kiện `auth:unauthorized`, nhưng chưa có `AuthContext` hay route guard để điều hướng khi hết phiên.

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Approach** | **Approach B — Tối giản & nhẹ cho React 19** *(User selected)* | Dùng `wouter` cho routing và hệ thống i18n Context + từ điển TypeScript tự quản, tránh dependency nặng. |
| **Router** | **`wouter`** *(Proposed call)* | Nhẹ (~2KB), tương thích React 19, hỗ trợ `<Switch>`, `<Route>`, `<Redirect>`, `useLocation`, `Link`. |
| **i18n** | **React Context + Typed TS Dictionaries (`vi.ts` / `en.ts`)** *(Proposed call)* | Kiểm tra đủ key dịch tại thời điểm biên dịch (`tsc --noEmit`), không cần runtime parser ngoài. |
| **Date & Currency Formatting** | **Native `Intl.DateTimeFormat` & `Intl.NumberFormat`** *(AGENTS.md §20)* | Định dạng ngày `dd/MM/yyyy` (mặc định `vi`) và tiền `VND` kèm đơn vị tiền tệ. |
| **Tooling** | **`vite.config.ts` + ESLint 9 Flat Config** *(User requested)* | Bổ sung `npm run lint` với `typescript-eslint`, `react-hooks`, `react-refresh`. |

---

## 3. Approaches Considered

1. **Approach A — Chuẩn hệ sinh thái (`react-router` v7 + `react-i18next` / `i18next`)**
   - *Ưu điểm:* Hỗ trợ nested routes/Outlet đầy đủ, pluralization/namespace mạnh khi dự án phình lớn.
   - *Đánh đổi:* Thêm nhiều dependency runtime và boilerplate cấu hình i18next.
2. **Approach B — Tối giản (`wouter` + i18n Context & Typed TS Dictionaries)** *(Selected)*
   - *Ưu điểm:* Tối thiểu dependency, bundle gọn, 100% type-safe cho key dịch qua TypeScript `strict`, dễ kiểm soát với React 19.
   - *Đánh đổi:* Tự quản lý hàm `t(key, params)` và pluralization đơn giản nếu sau này cần quy tắc phức tạp.

---

## 4. Non-Goals (Out of Scope)

- Triển khai form/API thật cho Login, Register (`FR-001`, `FR-002`), Dashboard, Trip Builder, AI Assistant hoặc Budget Dashboard.
- URL chứa prefix ngôn ngữ (`/vi/...`, `/en/...`) hoặc Server-Side Rendering (SSR).
- Dark mode toggle (dù `style.css` đã có token `.dark`, CORE-03 giữ giao diện mặc định Warm Cream `#F5F2E9`).

---

## 5. Architecture & Detailed Design

### 5.1. Tooling: `vite.config.ts` & ESLint

- **Chuyển `vite.config.js` → `vite.config.ts`:**
  - Giữ nguyên plugin `react()`, `tailwindcss()` và alias `@` trỏ về `./src` (dùng `import.meta.dirname`, `@types/node` đã có sẵn trong `devDependencies`).
  - Bổ sung `tsconfig.node.json` (hoặc cấu hình `tsconfig.json` `references`) để `npm run typecheck` (`tsc --noEmit`) kiểm tra cả `vite.config.ts` mà không làm bẩn `src/`.
- **ESLint 9 Flat Config (`frontend/eslint.config.js`):**
  - Cài `devDependencies`: `eslint`, `@eslint/js`, `typescript-eslint`, `eslint-plugin-react-hooks`, `eslint-plugin-react-refresh`, `globals`.
  - Bỏ qua `dist/`, `node_modules/`.
  - Áp dụng `js.configs.recommended`, `...tseslint.configs.recommended`, `react-hooks`, `react-refresh`.
  - Bật cảnh báo/lỗi phù hợp `AGENTS.md` §15 (cấm `any` tường minh `@typescript-eslint/no-explicit-any`, kiểm tra unused vars).
  - Thêm script `"lint": "eslint ."` vào `frontend/package.json`.

### 5.2. Hạ tầng i18n VI/EN & Formatter `Intl`

- **Cấu trúc thư mục `frontend/src/i18n/`:**
  - `types.ts`: định nghĩa `Locale = "vi" | "en"`, `TranslationParams = Record<string, string | number>`, và helper type `TranslationKey` (nested dot-notation hoặc flat-grouped key từ schema chuẩn).
  - `locales/vi.ts`: từ điển gốc Tiếng Việt (là nguồn chuẩn định nghĩa `TranslationSchema`).
  - `locales/en.ts`: từ điển Tiếng Anh có kiểu `TranslationSchema` — thiếu bất kỳ key nào sẽ báo lỗi TypeScript ngay khi `typecheck`.
  - `I18nContext.tsx`:
    - Lưu lựa chọn ngôn ngữ vào `localStorage` với key `travel_locale` (mặc định `"vi"` nếu chưa có hoặc giá trị không hợp lệ).
    - Đồng bộ `document.documentElement.lang = locale` mỗi khi đổi ngôn ngữ.
    - Cung cấp `useI18n()` trả về `{ locale, setLocale, t }`.
    - Hàm `t(key, params?)` hỗ trợ nội suy `{{var}}` (ví dụ `"Vượt ngân sách {{percent}}%"`).
- **Quy tắc chuỗi UI:**
  - Mọi thành phần thuộc `AppShell`, `PrivateRoute`, các trang placeholder, thông báo lỗi/trạng thái đều dùng `t(...)`, không hard-code chuỗi hiển thị.
  - Đảm bảo bố cục không cố định chiều rộng cứng để chịu được độ dài khác nhau giữa VI và EN (`AGENTS.md` §20).
- **Formatter `Intl` (`frontend/src/lib/formatters.ts`):**
  - `formatDate(value: Date | string | number, locale: Locale = "vi"): string`
    - Dùng `Intl.DateTimeFormat(locale === "vi" ? "vi-VN" : "en-GB", { day: "2-digit", month: "2-digit", year: "numeric" })` để đảm bảo định dạng `dd/MM/yyyy` nhất quán (theo `DESIGN.md` §9 & `AGENTS.md` §20).
    - Nếu đầu vào không hợp lệ (`isNaN(date.getTime())`), trả về `"—"` thay vì ném lỗi UI.
  - `formatCurrencyVND(amount: number, locale: Locale = "vi"): string`
    - Dùng `Intl.NumberFormat(locale === "vi" ? "vi-VN" : "en-US", { style: "currency", currency: "VND", maximumFractionDigits: 0 })` (luôn hiển thị kèm đơn vị tiền tệ và phân cách hàng nghìn).
    - Nếu `!Number.isFinite(amount)`, trả về `"—"`.
  - `formatNumber(value: number, locale: Locale = "vi"): string`
    - Dùng `Intl.NumberFormat` theo locale tương ứng.

### 5.3. Auth Context, Router & `PrivateRoute` Guard

- **`AuthContext` (`frontend/src/contexts/AuthContext.tsx`):**
  - Tích hợp trực tiếp với `tokenStorage` và `registerUnauthorizedHandler` trong [api-client.ts](file:///c:/Users/PC/Desktop/traval/frontend/src/services/api-client.ts).
  - State: `isAuthenticated` (khởi tạo từ `Boolean(tokenStorage.getAccessToken())`).
  - Actions: `setSession(accessToken, refreshToken)` (gọi `tokenStorage.setTokens` và set `isAuthenticated = true`) và `logout()` (gọi `tokenStorage.clearTokens` và set `isAuthenticated = false`).
  - Đăng ký `registerUnauthorizedHandler(() => setIsAuthenticated(false))` trong `useEffect` (và cleanup khi unmount) để tự động đưa người dùng về `/login` khi refresh token thất bại.
- **`PrivateRoute` (`frontend/src/components/routing/PrivateRoute.tsx`):**
  - Nếu `!isAuthenticated`: chuyển hướng về `/login` kèm query `?redirect=<currentPath>` (trừ trường hợp đã ở `/login`).
  - Nếu `isAuthenticated`: render nội dung route được bảo vệ.
- **Bản đồ Route (`frontend/src/App.tsx` hoặc `frontend/src/routes/AppRouter.tsx`):**
  - *Public routes (không bọc `AppShell`):*
    - `/` — Landing Page placeholder (có nút đi tới `/login`, `/dashboard`, `/demo`).
    - `/login`, `/register` — Placeholder màn hình xác thực.
    - `/demo` — Giữ nguyên trang demo kỹ thuật hiện tại (tách thành `src/pages/DemoPage.tsx`) để không mất công cụ kiểm tra thư viện UI.
  - *Protected routes (bọc `PrivateRoute` + `AppShell`):*
    - `/dashboard` — Dashboard placeholder.
    - `/explore` — Destination Discovery placeholder.
    - `/trips/new` — Trip Builder placeholder.
    - `/trips/:id` — Trip Detail placeholder.
    - `/trips/:id/itinerary` — Itinerary Planner placeholder (hoặc nhúng thử `ItineraryPlanner`).
    - `/trips/:id/budget` — Budget Dashboard placeholder.
    - `/trips/:id/ai` — AI Assistant placeholder.
    - `/profile` — Profile placeholder (có nút đổi ngôn ngữ & đăng xuất).
  - *Fallback:* Route `*` hiển thị trang NotFound (404) dùng `useI18n()`.

### 5.4. `AppShell` Responsive (`DESIGN.md` §5, §8, §9)

Component `frontend/src/components/layout/AppShell.tsx` bọc các màn hình nghiệp vụ sau đăng nhập:

- **Cấu trúc Responsive theo 3 breakpoint:**
  1. **Desktop (`lg` ≥ 1024px):**
     - Sidebar trái cố định chiều rộng (`w-64`), nền `bg-card`, viền phải `border-r border-border`.
     - Gồm: Brand header (`AI Travel Planner`), danh sách nav chính (Dashboard, Khám phá, Tạo chuyến đi, Hồ sơ), khu vực đáy gồm nút chuyển đổi ngôn ngữ (`VI` / `EN`) và nút Đăng xuất.
     - Vùng nội dung chính bên phải (`flex-1 min-w-0`), container tối đa `max-w-[1200px]` (`mx-auto px-6 py-6`).
  2. **Tablet (`md` 768px–1023px):**
     - Sidebar trái thu gọn thành thanh icon (`w-20`), ẩn chữ label (chỉ hiện icon + `aria-label` + tooltip/title khi hover/focus).
     - Không hiển thị thanh điều hướng đáy.
  3. **Mobile (`< 768px`, tối ưu cho ~390px):**
     - Ẩn sidebar trái.
     - Header trên cùng gọn nhẹ (`h-14`, sticky top): Brand + nút chuyển đổi `VI`/`EN` + nút Profile/Logout.
     - Thanh điều hướng đáy cố định (`fixed bottom-0 inset-x-0 z-40 border-t border-border bg-card/95 backdrop-blur md:hidden`): 4 mục điều hướng chính (`Dashboard`, `Khám phá`, `Tạo chuyến đi`, `Hồ sơ`).
     - Vùng `<main>` có `pb-24 md:pb-8` để nội dung không bị thanh đáy che khuất.
- **Accessibility & Design System:**
  - Link "Bỏ qua đến nội dung chính" (`sr-only focus:not-sr-only`) trỏ tới `#main-content`.
  - Dùng semantic HTML: `<aside>`, `<nav aria-label={t("nav.main")}>`, `<main id="main-content">`.
  - Link đang active gắn `aria-current="page"`, dùng màu `bg-primary text-primary-foreground` (hoặc `bg-secondary text-secondary-foreground` + icon rõ), **không chỉ dùng màu làm dấu hiệu duy nhất** (luôn có icon + chữ hoặc viền/trọng số chữ).
  - Mọi nút/link điều hướng đạt vùng chạm tối thiểu `min-h-[44px] min-w-[44px]` (`DESIGN.md` §9).
  - Focus ring rõ (`focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2`).
  - Tuân thủ `prefers-reduced-motion`: dùng `motion-reduce:transition-none` cho chuyển động thu gọn/hover.
  - Chỉ dùng token màu trong `src/style.css` (`bg-background`, `bg-card`, `text-foreground`, `border-border`, `bg-primary`, …), không hard-code mã màu.

---

## 6. What's Left to the Builder

- Tổ chức chi tiết key trong `vi.ts` / `en.ts` và thiết kế trực quan các trang placeholder (chỉ cần gọn gàng, đúng token, có nút điều hướng kiểm thử được).
- Cấu hình cụ thể các rule bổ sung trong `eslint.config.js` nếu gặp xung đột với các file shadcn/Magic UI/Aceternity đã cài sẵn trong `src/components/ui/` (có thể đặt override nhẹ cho `src/components/ui/**` nếu cần, nhưng không tắt kiểm tra ở code dự án).

---

## 7. Verification Plan

Sau khi triển khai, builder phải chạy và xác nhận:
1. `npm run typecheck` — qua không lỗi.
2. `npm run lint` — qua không lỗi.
3. `npm run build` — build production thành công ra `dist/`.
4. Kiểm tra giao diện thực tế trên trình duyệt (hoặc Playwright/DevTools):
   - Responsive tại `390px` (Mobile bottom nav), `768px` (Tablet collapsed rail), `1280px` (Desktop full sidebar).
   - Chuyển đổi `VI` ↔ `EN` cập nhật toàn bộ label, `html[lang]`, `formatDate` (`dd/MM/yyyy`) và `formatCurrencyVND`.
   - Truy cập `/dashboard` khi chưa có token bị redirect về `/login`; khi có token giả lập trong `localStorage` thì vào được `AppShell`.
   - Điều hướng bằng bàn phím (`Tab`, `Enter`) và chế độ `prefers-reduced-motion`.
