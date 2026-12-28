# UI-001: Landing Page Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the Modern Editorial `UI-001` Landing Page at `/` with selective `Playfair Display` typography, Bento Grid features, 3-step workflow, featured destinations, FAQ accordion, VI/EN i18n, Motion animations respecting `prefers-reduced-motion`, and responsive layout (`390px` / `768px` / `1280px`).

**Architecture:** `LandingPage.tsx` composes modular sections (`LandingHeader`, `HeroSection`, `WorkflowSection`, `BentoFeaturesSection`, `DestinationsSection`, `FaqSection`) wired to `useI18n()` and `wouter` `<Link>`. Motion reveals wrap `useReducedMotion()` and animate only `transform`/`opacity`.

**Tech Stack:** React 19, TypeScript, Tailwind CSS 4, `wouter`, `motion/react`, Lucide React, `useI18n()`.

**Spec:** [2026-12-28-ui-001-landing-page-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-ui-001-landing-page-design.md)

## Global Constraints

- Use Design System tokens from `frontend/src/style.css`; never hard-code hex colors or install GSAP/Lenis/Three.js.
- All copy, buttons, FAQ items, and image `alt` texts must use `useI18n()` (`vi.ts` & `en.ts`).
- Every interactive control must have `min-h-[44px]`, visible `:focus-visible` ring, and keyboard support.
- Respect `prefers-reduced-motion` via `useReducedMotion()` and `motion-reduce:transition-none`.

## Review Focus

- **Responsive layout (`390px` / `768px` / `1280px`):** Zero horizontal scroll (`overflow-x-hidden` not masking clipped elements), readable text sizes, and stacked mobile CTAs (verified in Task 3).
- **Contrast & Accessibility:** Hero text over/beside `hero.png` maintains WCAG AA contrast; FAQ uses semantic `<button aria-expanded>` (verified in Task 2 & Task 3).
- **Reduced motion:** When `useReducedMotion()` is `true`, Motion `initial`/`whileInView` transitions collapse to instant opacity (verified in Task 2).

---

### Task 1: Landing Page i18n Dictionary (`vi.ts` & `en.ts`)

**Files:**
- Modify: `frontend/src/i18n/locales/vi.ts`
- Modify: `frontend/src/i18n/locales/en.ts`

- [ ] **Step 1: Add `landing.*` keys (nav, hero, workflow, bento, destinations, faq, footer) to `vi.ts` and `en.ts`**
- [ ] **Step 2: Run `npm run typecheck` to verify compile-time key parity between `vi.ts` and `en.ts`**.

---

### Task 2: `LandingPage.tsx` Sections & Motion Integration

**Files:**
- Create: `frontend/src/pages/LandingPage.tsx`
- Create: `frontend/src/components/landing/FaqAccordion.tsx`
- Modify: `frontend/src/App.tsx` (or `AppRouter.tsx` — replace `/` placeholder with `<LandingPage />`)

- [ ] **Step 1: Build `FaqAccordion.tsx`** with keyboard-accessible `<button aria-expanded aria-controls>`.
- [ ] **Step 2: Build `LandingPage.tsx`** with Hero (`font-serif` / `Playfair Display` selective display title, `hero.png`, primary CTA), 3-step workflow, Bento Grid, Featured Destinations, FAQ, and VI/EN toggle.
- [ ] **Step 3: Wire `LandingPage` to `/` route in `App.tsx`**.

---

### Task 3: Verification (`typecheck`, `lint`, `build`, Responsive & A11y Check)

**Files:**
- Verify: `frontend/src/pages/LandingPage.tsx`

- [ ] **Step 1: Run `npm run typecheck; if ($?) { npm run lint }; if ($?) { npm run build }`** (in `frontend/`).
- [ ] **Step 2: Verify responsive layout at `390px`, `768px`, `1280px`, keyboard Tab navigation, `prefers-reduced-motion`, and zero console errors**.
