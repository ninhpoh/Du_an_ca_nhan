# CORE-03: Frontend AppShell, Router, i18n & Tooling Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the Frontend foundation for AI Travel Planner: `vite.config.ts` + ESLint 9 (`npm run lint`), VI/EN i18n Context with typed dictionaries and `Intl` formatters (`dd/MM/yyyy`, `VND`), `wouter` routing with `AuthContext` + `PrivateRoute` guard, and the responsive `AppShell` (Desktop sidebar, Tablet collapsed icon rail, Mobile bottom navigation).

**Architecture:** `vite.config.ts` and `eslint.config.js` establish strict TypeScript and lint checks across `src/` and Vite config. `I18nProvider` manages `"vi" | "en"` state in `localStorage` (`travel_locale`), syncs `html[lang]`, and enforces compile-time key parity between `vi.ts` and `en.ts`. `AuthProvider` integrates with `tokenStorage` and `registerUnauthorizedHandler` from `src/services/api-client.ts`, while `wouter` routes public pages (`/`, `/login`, `/register`, `/demo`) separately from `PrivateRoute` + `AppShell` protected pages.

**Tech Stack:** React 19.3.1, TypeScript 7.1.2, Vite 8.4.0, Tailwind CSS 4, `wouter`, Lucide React, ESLint 9 (`typescript-eslint`, `eslint-plugin-react-hooks`, `eslint-plugin-react-refresh`), native `Intl`.

**Spec:** [2026-12-28-core-03-frontend-shell-i18n-design.md](file:///c:/Users/PC/Desktop/traval/docs/superpowers/specs/2026-12-28-core-03-frontend-shell-i18n-design.md)

## Global Constraints

- Only install `wouter` (runtime) and ESLint 9 dev packages (`eslint`, `@eslint/js`, `typescript-eslint`, `eslint-plugin-react-hooks`, `eslint-plugin-react-refresh`, `globals`); do not install `react-router`, `i18next`, or `axios`.
- Use Design System tokens from `frontend/src/style.css` (`bg-background`, `bg-card`, `text-foreground`, `border-border`, `bg-primary`, `bg-secondary`, `ring-ring`) — never hard-code hex colors in components.
- Zero hard-coded UI strings in `AppShell`, `PrivateRoute`, or placeholder pages; all visible text and `aria-label`s must come from `useI18n()`.
- Minimum touch target `min-h-[44px] min-w-[44px]` on all navigation links/buttons; never use color alone to indicate active/error state; respect `prefers-reduced-motion` (`motion-reduce:transition-none`).
- Never log tokens or sensitive data; `AuthContext` must integrate with `api-client.ts` (`tokenStorage` + `registerUnauthorizedHandler`).

## Review Focus

- **Invalid or missing `localStorage` locale:** `I18nProvider` must safely fall back to `"vi"` if `travel_locale` is missing, tampered (e.g. `"fr"`), or if `localStorage` throws in restricted environments (verified in Task 2).
- **Invalid dates / non-finite currency amounts:** `formatDate` and `formatCurrencyVND` must return `"—"` instead of `"Invalid Date"`, `"NaN"`, or throwing RangeError (verified in Task 2).
- **401 Unauthorized mid-session:** When `api-client.ts` invokes `registerUnauthorizedHandler`, `AuthContext` clears state and `PrivateRoute` redirects to `/login?redirect=...` without an infinite redirect loop (verified in Task 3).
- **Mobile bottom nav overlapping content & Tablet/Desktop breakpoints:** `<main>` must have `pb-24 md:pb-8` on mobile (`< 768px`), collapsed `w-20` rail on tablet (`768px–1023px`), and full `w-64` sidebar on desktop (`≥ 1024px`) (verified in Task 4).
- **Existing `src/components/ui/` lint compatibility:** ESLint must pass cleanly across `frontend/` without disabling type/hook checks for project source files (verified in Task 1).

---

### Task 1: Tooling — `vite.config.ts`, `tsconfig.node.json` & ESLint 9

**Files:**
- Delete: `frontend/vite.config.js`
- Create: `frontend/vite.config.ts`
- Create: `frontend/tsconfig.node.json`
- Create: `frontend/eslint.config.js`
- Modify: `frontend/package.json`

**Interfaces:**
- Produces:
  - `npm run typecheck`: `tsc --noEmit && tsc -p tsconfig.node.json --noEmit`
  - `npm run lint`: `eslint .`
  - `npm run build`: `vite build`

- [ ] **Step 1: Install ESLint 9 and TypeScript/React plugins**

Run in `frontend/`:
```powershell
npm install -D eslint @eslint/js typescript-eslint eslint-plugin-react-hooks eslint-plugin-react-refresh globals
```

- [ ] **Step 2: Migrate `frontend/vite.config.js` to `frontend/vite.config.ts` and add `frontend/tsconfig.node.json`**

Create `frontend/vite.config.ts` preserving `react()`, `tailwindcss()`, and `@` alias (`path.resolve(import.meta.dirname, "./src")`), then delete `frontend/vite.config.js`.

Create `frontend/tsconfig.node.json`:
```json
{
  "compilerOptions": {
    "target": "ES2022",
    "lib": ["ES2023"],
    "module": "ESNext",
    "skipLibCheck": true,
    "moduleResolution": "bundler",
    "allowImportingTsExtensions": true,
    "isolatedModules": true,
    "moduleDetection": "force",
    "noEmit": true,
    "strict": true
  },
  "include": ["vite.config.ts"]
}
```

- [ ] **Step 3: Create `frontend/eslint.config.js` and update `frontend/package.json` scripts**

In `frontend/eslint.config.js`, configure ESLint 9 flat config:
- Ignore `dist` and `node_modules`.
- Apply `js.configs.recommended`, `...tseslint.configs.recommended`, `reactHooks.configs.flat.recommended` (or `reactHooks.configs.recommended` matching installed plugin version), and `reactRefresh.configs.vite`.
- Enforce `@typescript-eslint/no-explicit-any: "error"` and `@typescript-eslint/no-unused-vars: ["error", { "argsIgnorePattern": "^_" }]`.
- If any generated third-party file in `src/components/ui/**` triggers `react-refresh/only-export-components`, scope a targeted override only for `src/components/ui/**/*.{ts,tsx}`.

In `frontend/package.json`:
- Update `"typecheck": "tsc --noEmit && tsc -p tsconfig.node.json --noEmit"`
- Add `"lint": "eslint ."`

- [ ] **Step 4: Verify tooling commands pass**

Run in `frontend/`:
```powershell
npm run typecheck; if ($?) { npm run lint }; if ($?) { npm run build }
```
Expected: All three commands exit with code 0.

- [ ] **Step 5: Commit**

```powershell
git add frontend/package.json frontend/package-lock.json frontend/vite.config.ts frontend/tsconfig.node.json frontend/eslint.config.js
git rm frontend/vite.config.js
git commit -m "chore(frontend): migrate vite.config to TypeScript and add ESLint 9"
```

---

### Task 2: i18n Infrastructure (`vi.ts`, `en.ts`, `I18nContext`) & `Intl` Formatters

**Files:**
- Create: `frontend/src/i18n/types.ts`
- Create: `frontend/src/i18n/locales/vi.ts`
- Create: `frontend/src/i18n/locales/en.ts`
- Create: `frontend/src/i18n/I18nContext.tsx`
- Create: `frontend/src/lib/formatters.ts`

**Interfaces:**
- Produces:
  - `Locale` (`"vi" | "en"`) and `TranslationKey` in `frontend/src/i18n/types.ts`
  - `I18nProvider({ children }: { children: ReactNode })` and `useI18n(): { locale: Locale; setLocale: (next: Locale) => void; t: (key: TranslationKey, params?: Record<string, string | number>) => string }` in `frontend/src/i18n/I18nContext.tsx`
  - `formatDate(value: Date | string | number, locale?: Locale): string` in `frontend/src/lib/formatters.ts`
  - `formatCurrencyVND(amount: number, locale?: Locale): string` in `frontend/src/lib/formatters.ts`
  - `formatNumber(value: number, locale?: Locale): string` in `frontend/src/lib/formatters.ts`

- [ ] **Step 1: Define translation schema & VI/EN dictionaries**

Create `frontend/src/i18n/locales/vi.ts` exporting `vi` (`as const` or structured object) covering namespaces:
- `common`: `appName`, `skipToContent`, `loading`, `error`, `retry`, `save`, `cancel`, `logout`, `language`, `switchToEn`, `switchToVi`, `backHome`
- `nav`: `mainLabel`, `mobileLabel`, `dashboard`, `explore`, `newTrip`, `profile`, `demo`
- `auth`: `loginTitle`, `loginSubtitle`, `registerTitle`, `demoLoginButton`, `sessionExpired`, `logoutSuccess`
- `pages`: `landingTitle`, `landingSubtitle`, `goToDashboard`, `goToLogin`, `goToDemo`, `dashboardTitle`, `dashboardSubtitle`, `exploreTitle`, `newTripTitle`, `tripDetailTitle`, `itineraryTitle`, `budgetTitle`, `aiTitle`, `profileTitle`, `notFoundTitle`, `notFoundDescription`
- `sample`: `sampleDateLabel`, `sampleBudgetLabel`, `budgetOverWarning` (`"Vượt ngân sách {{percent}}%"`)

Create `frontend/src/i18n/types.ts` deriving `TranslationSchema` from `typeof vi` (with string leaves) and `TranslationKey` as dot-joined keys (e.g. `"nav.dashboard"`).

Create `frontend/src/i18n/locales/en.ts` typed as `const en: TranslationSchema = { ... }` with complete English translations. Missing keys must fail `tsc --noEmit`.

- [ ] **Step 2: Implement `I18nProvider` and `useI18n` in `frontend/src/i18n/I18nContext.tsx`**

- Read initial locale from `localStorage.getItem("travel_locale")` inside a `try/catch`; fall back to `"vi"` if missing or not `"vi" | "en"`.
- Persist changes to `localStorage` and update `document.documentElement.lang = locale` in `useEffect`.
- Implement `t(key, params)` to resolve nested keys from `dictionaries[locale]` (falling back to `vi` if ever undefined) and replace `{{param}}` placeholders.
- Throw a clear error if `useI18n()` is called outside `<I18nProvider>`.

- [ ] **Step 3: Implement `Intl` formatters in `frontend/src/lib/formatters.ts`**

- `formatDate(value: Date | string | number, locale: Locale = "vi"): string`:
  - Parse `Date`, return `"—"` if `Number.isNaN(date.getTime())`.
  - Use `new Intl.DateTimeFormat(locale === "vi" ? "vi-VN" : "en-GB", { day: "2-digit", month: "2-digit", year: "numeric" }).format(date)` so `dd/MM/yyyy` is produced consistently.
- `formatCurrencyVND(amount: number, locale: Locale = "vi"): string`:
  - Return `"—"` if `!Number.isFinite(amount)`.
  - Use `new Intl.NumberFormat(locale === "vi" ? "vi-VN" : "en-US", { style: "currency", currency: "VND", maximumFractionDigits: 0 }).format(amount)`.
- `formatNumber(value: number, locale: Locale = "vi"): string`:
  - Return `"—"` if `!Number.isFinite(value)`.
  - Use `new Intl.NumberFormat(locale === "vi" ? "vi-VN" : "en-US").format(value)`.

- [ ] **Step 4: Verify typecheck, lint, and formatter edge cases**

Run in `frontend/`:
```powershell
npm run typecheck; if ($?) { npm run lint }
```
Expected: 0 errors. Verify `formatDate("invalid")` and `formatCurrencyVND(NaN)` return `"—"` without throwing.

- [ ] **Step 5: Commit**

```powershell
git add frontend/src/i18n/ frontend/src/lib/formatters.ts
git commit -m "feat(frontend): add VI/EN i18n context and Intl formatters"
```

---

### Task 3: `AuthContext`, `wouter` Router & `PrivateRoute` Guard

**Files:**
- Modify: `frontend/package.json` (install `wouter`)
- Create: `frontend/src/contexts/AuthContext.tsx`
- Create: `frontend/src/components/routing/PrivateRoute.tsx`
- Create: `frontend/src/pages/DemoPage.tsx` (moved from current `frontend/src/App.tsx`)
- Create: `frontend/src/pages/PlaceholderPages.tsx`
- Modify: `frontend/src/App.tsx`
- Modify: `frontend/src/main.tsx`

**Interfaces:**
- Consumes:
  - `tokenStorage`, `registerUnauthorizedHandler` from `frontend/src/services/api-client.ts`
  - `I18nProvider`, `useI18n` from `frontend/src/i18n/I18nContext.tsx`
  - `formatDate`, `formatCurrencyVND` from `frontend/src/lib/formatters.ts`
- Produces:
  - `AuthProvider({ children }: { children: ReactNode })` and `useAuth(): { isAuthenticated: boolean; setSession: (accessToken: string, refreshToken: string) => void; logout: () => void }`
  - `PrivateRoute({ children }: { children: ReactNode })`

- [ ] **Step 1: Install `wouter`**

Run in `frontend/`:
```powershell
npm install wouter
```

- [ ] **Step 2: Implement `AuthContext` in `frontend/src/contexts/AuthContext.tsx`**

- Initialize `isAuthenticated` from `Boolean(tokenStorage.getAccessToken())`.
- `setSession(accessToken, refreshToken)`: calls `tokenStorage.setTokens(accessToken, refreshToken)` and sets `isAuthenticated = true`.
- `logout()`: calls `tokenStorage.clearTokens()` and sets `isAuthenticated = false`.
- Subscribe to `registerUnauthorizedHandler(() => setIsAuthenticated(false))` in `useEffect` and return the unsubscribe function on cleanup.

- [ ] **Step 3: Implement `PrivateRoute` in `frontend/src/components/routing/PrivateRoute.tsx`**

- Use `useAuth()` and `useLocation()` from `wouter`.
- If `!isAuthenticated`, render `<Redirect to={`/login?redirect=${encodeURIComponent(location)}`} />` (avoiding double-encoding if already on `/login`).
- If `isAuthenticated`, render `<>{children}</>`.

- [ ] **Step 4: Extract `DemoPage.tsx` and create `PlaceholderPages.tsx`**

- Move the existing technical demo from `frontend/src/App.tsx` into `frontend/src/pages/DemoPage.tsx` (fix any ESLint issues if present).
- Create `frontend/src/pages/PlaceholderPages.tsx` with clean, token-styled placeholder views using `useI18n()`:
  - `LandingPage`: links to `/dashboard`, `/login`, `/demo`.
  - `LoginPage`: includes a dev/demo sign-in button that calls `setSession("demo-access", "demo-refresh")` and redirects to the `?redirect=` target (or `/dashboard`) so routing can be tested end-to-end before `FR-001` is built.
  - `RegisterPage`: placeholder with link to `/login`.
  - `DashboardPage`: displays sample KPI cards using `formatDate(new Date(), locale)` and `formatCurrencyVND(15000000, locale)` with `tabular-nums`.
  - `ExplorePage`, `NewTripPage`, `TripDetailPage`, `ItineraryPage`, `BudgetPage`, `AiAssistantPage`, `ProfilePage` (with language toggle + logout), and `NotFoundPage`.

- [ ] **Step 5: Wire `I18nProvider`, `AuthProvider`, and `wouter` `<Switch>` in `App.tsx`**

Update `frontend/src/App.tsx` to wrap routes in `<I18nProvider>` and `<AuthProvider>`, defining public routes (`/`, `/login`, `/register`, `/demo`), protected routes (`/dashboard`, `/explore`, `/trips/new`, `/trips/:id`, `/trips/:id/itinerary`, `/trips/:id/budget`, `/trips/:id/ai`, `/profile`), and fallback `*` (`NotFoundPage`). (Protected routes will be wrapped in `AppShell` in Task 4).

- [ ] **Step 6: Verify typecheck, lint, and build**

Run in `frontend/`:
```powershell
npm run typecheck; if ($?) { npm run lint }; if ($?) { npm run build }
```
Expected: All three commands exit with code 0.

- [ ] **Step 7: Commit**

```powershell
git add frontend/package.json frontend/package-lock.json frontend/src/contexts/AuthContext.tsx frontend/src/components/routing/PrivateRoute.tsx frontend/src/pages/DemoPage.tsx frontend/src/pages/PlaceholderPages.tsx frontend/src/App.tsx
git commit -m "feat(frontend): add wouter routing, AuthContext and PrivateRoute guard"
```

---

### Task 4: Responsive `AppShell` & Full Verification

**Files:**
- Create: `frontend/src/components/layout/AppShell.tsx`
- Modify: `frontend/src/App.tsx` (wrap protected routes with `PrivateRoute` + `AppShell`)

**Interfaces:**
- Consumes:
  - `useI18n` from `frontend/src/i18n/I18nContext.tsx`
  - `useAuth` from `frontend/src/contexts/AuthContext.tsx`
  - `Link`, `useLocation` from `wouter`
- Produces:
  - `AppShell({ children }: { children: ReactNode })`

- [ ] **Step 1: Implement `AppShell` in `frontend/src/components/layout/AppShell.tsx`**

Implement responsive layout per `DESIGN.md` §5, §8, §9:
- **Skip link:** `<a href="#main-content" className="sr-only focus:not-sr-only ...">{t("common.skipToContent")}</a>`.
- **Desktop (`lg:` ≥ 1024px) & Tablet (`md:` 768px–1023px) Left Sidebar (`<aside>`):**
  - `hidden md:flex md:flex-col md:w-20 lg:w-64 shrink-0 border-r border-border bg-card`
  - Brand header with Lucide `Plane` icon; text hidden on tablet (`md:hidden lg:inline`).
  - `<nav aria-label={t("nav.mainLabel")}>` with 4 primary items (`Dashboard`, `Explore`, `New Trip`, `Profile`) + `Demo` link.
  - Active item sets `aria-current="page"` and uses `bg-primary text-primary-foreground font-medium` (icon + label on desktop, icon + `aria-label` + `title` on tablet).
  - Footer with `VI` / `EN` language switcher button (`min-h-[44px]`) and `Logout` button (`min-h-[44px]`).
- **Mobile (`< 768px`) Top Header & Bottom Nav:**
  - Top sticky header (`md:hidden sticky top-0 z-30 flex h-14 items-center justify-between border-b border-border bg-card/95 px-4 backdrop-blur`): brand + `VI`/`EN` toggle + logout button (`min-h-[44px] min-w-[44px]`).
  - Fixed bottom navigation (`md:hidden fixed inset-x-0 bottom-0 z-40 border-t border-border bg-card/95 backdrop-blur`): `<nav aria-label={t("nav.mobileLabel")}>` with 4 core items (`Dashboard`, `Explore`, `New Trip`, `Profile`), each `min-h-[44px]`, `aria-current="page"` on active.
- **Main Content Area:**
  - `<main id="main-content" className="flex-1 min-w-0 bg-background pb-24 md:pb-8">` containing `<div className="mx-auto max-w-[1200px] px-4 py-6 sm:px-6">{children}</div>`.
- **Motion & Focus:**
  - `focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2` on all interactive elements.
  - `transition-colors motion-reduce:transition-none`.

- [ ] **Step 2: Wrap protected routes with `PrivateRoute` + `AppShell` in `frontend/src/App.tsx`**

Create a small helper `ProtectedAppRoute` in `App.tsx` (or `PrivateRoute`) that wraps `<PrivateRoute><AppShell>{children}</AppShell></PrivateRoute>` so all protected routes share the shell cleanly without duplicating JSX.

- [ ] **Step 3: Run full static verification**

Run in `frontend/`:
```powershell
npm run typecheck; if ($?) { npm run lint }; if ($?) { npm run build }
```
Expected: All three pass with 0 errors and 0 warnings.

- [ ] **Step 4: Runtime & responsive browser verification**

Start `npm run dev` and verify in browser:
1. Visiting `/dashboard` without token redirects to `/login?redirect=%2Fdashboard`.
2. Clicking demo login sets token and enters `/dashboard` inside `AppShell`.
3. Switching `VI` ↔ `EN` updates all labels, `html[lang]`, `dd/MM/yyyy` date, and `VND` currency.
4. Check responsive layouts at `1280px` (full sidebar), `768px` (collapsed icon rail), and `390px` (top header + bottom nav, no horizontal overflow).
5. Verify `Tab` keyboard navigation and `prefers-reduced-motion`.

- [ ] **Step 5: Commit**

```powershell
git add frontend/src/components/layout/AppShell.tsx frontend/src/App.tsx
git commit -m "feat(frontend): add responsive AppShell and wire protected routes"
```
