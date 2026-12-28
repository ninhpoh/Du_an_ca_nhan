# UI-001: Landing Page Design

**Date:** 2026-12-28  
**Status:** Draft (Pending User Approval)  
**Scope:** Frontend (`frontend/`)  
**References:**
- `docs/srs/AI_Travel_Planner_SRS_v1.3.md` (§18.2 `UI-001`, §18.3.1 Landing Page)
- `AGENTS.md` (§8 UI/UX & Design System, §20 i18n)
- `frontend/src/style.css` (Design System tokens)

---

## 1. Intent & Why

Replace the temporary `/` Landing Page placeholder with the editorial `UI-001` Landing Page: introducing AI Travel Planner's value proposition, 3-step workflow, Bento Grid feature highlights, featured destinations, and FAQ, with a prominent CTA to start planning (`/trips/new` or `/register`).

---

## 2. Decisions Locked In

| Decision | Choice | Notes |
|---|---|---|
| **Visual Style** | **Modern Editorial + Bento Grid** | Warm Cream `#F5F2E9`, Deep Forest `#173F35`, Sage `#D7E7D8`, Terracotta Accent `#E99A62` (`AGENTS.md` §8). |
| **Typography** | **Selective `Playfair Display` on hero display title + `Plus Jakarta Sans` / `Inter`** | `Playfair Display` used selectively for editorial hero headline only. |
| **Motion** | **Motion (`motion/react`) with `useReducedMotion()`** | Short `transform`/`opacity` reveals on Landing Page; disabled when `prefers-reduced-motion` is active. |
| **Responsive Breakpoints** | **390px (Mobile), 768px (Tablet), 1280px (Desktop)** | Zero horizontal overflow, `min-h-[44px]` touch targets, accessible keyboard navigation. |

---

## 3. Non-Goals (Out of Scope)

- Fetching live destinations from Backend API (Landing Page uses curated static/i18n showcase data so `/` loads instantly without auth).
- Adding GSAP, Lenis, or Three.js (`AGENTS.md` §2 & §9).

---

## 4. Architecture & Detailed Design

### 4.1. Sections (`frontend/src/pages/LandingPage.tsx`)

1. **Top Navigation Bar:** Brand mark, VI/EN language switcher (`useI18n()`), Login (`/login`), and primary CTA (`/trips/new`).
2. **Hero Section:** Editorial `Playfair Display` headline, concise subtitle, primary CTA ("Lập kế hoạch ngay" / "Start Planning"), secondary CTA ("Xem demo" / "View Demo"), and `hero.png` travel visual with WCAG AA contrast overlay/card.
3. **3-Step Workflow:** (1) Nhập thông tin chuyến đi → (2) AI tạo lịch trình theo ngày → (3) Tùy chỉnh & theo dõi ngân sách.
4. **Bento Grid Features:** Itinerary Timeline + Interactive Map, AI Assistant with Preview/Confirm, Budget Estimation vs Actuals.
5. **Featured Destinations:** Responsive card grid (`1 col` @ 390px, `2 col` @ 768px, `3 col` @ 1280px) with `alt` text on all images.
6. **FAQ Accordion:** Native accessible `<button aria-expanded>` disclosure items + Footer.

### 4.2. Router Integration (`frontend/src/App.tsx`)

- Route `/` renders `<LandingPage />` outside `AppShell` (public route).
- All visible text, `aria-label`s, and image `alt` attributes come from `useI18n()` (`vi.ts` & `en.ts`).
