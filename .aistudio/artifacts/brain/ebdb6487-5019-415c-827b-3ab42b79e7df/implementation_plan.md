# VELORA 2.0.3 — Mutual Fund NAV Sync Repair & Splash Experience Refinement

Corrective in-place release (`applicationId = com.aistudio.velora.kxwzfq`, `versionCode = 12`, `versionName = "2.0.3"`, Room DB `version = 9`) repairing mutual fund NAV synchronization (`DATA LAMA`) via deterministic multi-provider arbitration and expandable diagnostics, while refining the cold-launch splash experience within actual Android startup-window constraints.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> Confirmed Phase 1 product preferences remain locked alongside mandatory technical corrections A–F:
> - **Fund Detail Diagnostics**: Concise sync summary plus an **expandable per-provider breakdown** showing attempted endpoints, HTTP status, NAV, valuation date, source, and selection/rejection reason.
> - **Ceremonial Splash Duration**: **Full 1.5s ceremonial reveal** preserving the geometric V emblem, golden orbital arc reveal, and `VELORA` display typography while background initialization runs concurrently.
> - **Authoritative App Theme**: **Always match VELORA's saved app theme** as quickly as Android's startup lifecycle permits, eliminating all post-launch white/black flashes.
> - **OS Pre-Process Limitation (`[!WARNING]`)**: Before `Application.onCreate()` executes, Android's `system_server` renders frame 0 of the starting window from static XML theme qualifiers—meaning pre-launch OS flash cannot be 100% prevented on Android 7.0–11 (API 24–30) or on the very first launch after upgrading from 2.0.2 if OS dark mode differs from VELORA's saved theme. No impossible zero-frame-0 guarantee is claimed for those OS cases.
> - **In-Place Upgrade & Signing Safety**: Preserves `applicationId`, `namespace`, release/debug signing configs, and Room `version = 9` with zero destructive migrations. Because on-device 2.0.2 APK extraction via ADB is unavailable here, live device certificate parity will remain explicitly marked `UNVERIFIED` unless verified externally.

---

## 1. Overview & Core Concept

- **What It Deliverers**:
  1. **Order-Independent Multi-Provider NAV Arbitration**: Eliminates premature `DATA LAMA` failures where one lagging primary/bulk endpoint prevents fresher verified endpoints (or Custom URL feeds) from being evaluated, while preserving 6-tier source ranking, >0.05% conflict guards, stale-date rejection, and future-date bounds.
  2. **Honest Provider Verification & Sanitized Diagnostics**: Probes exact identifiers (`slug=RD832`, `bibit=RD832`, `bareksa=3035`, `kontan=15396`) during execution to distinguish live verified endpoints from `UNVERIFIED` paths, surfacing safe, sanitized attempt logs outside Room v9.
  3. **Lifecycle-Accurate Splash & Theme Parity**: Synchronizes Android window backgrounds, `UiModeManager` night mode (API 31+), edge-to-edge system bars, and Compose's initial frame to VELORA's saved `AppTheme` as early as Android permits, preventing secondary flashes while maintaining a 1.5s once-per-cold-start intro.
- **Root Causes Identified**:
  - *NAV Short-Circuiting*: Single-fund sync currently halts on the first bulk match or first HTTP 200 endpoint yielding any quote; if stale relative to `valuationDateMillis`, it exits with `STALE_DATA` without testing remaining eligible sources.
  - *Blind Timestamp Truncation*: ISO-8601 date parsing truncates strings to 19 characters under `Asia/Jakarta`, dropping trailing `Z` or explicit `+00:00` / `+07:00` offsets and risking accidental valuation-day shifts.
  - *Startup Flash Layers*: The post-splash activity theme omits explicit `android:windowBackground` definitions (and dark night qualifier overrides), `enableEdgeToEdge()` relies on raw defaults, initial theme flows start lazily via `WhileSubscribed`, and heavy DB seeding delays UI mounting before starting the animated splash timer.

---

## 2. User Experience & Visual Design

### A. Mutual Fund Sync & Expandable Provider Breakdown
- **Sync Action & Summary Card**: Tapping **Sync NAV** keeps the clean primary status badge (`TERSINKRON` / `DATA LAMA` / `KONFLIK SUMBER`), valuation date, sync timestamp, provenance tag, and one-line status message.
- **Expandable Breakdown Drawer**: Below the summary sits a 48dp minimum touch-target toggle (*Provider Breakdown (N)*) expanding smoothly via `AnimatedVisibility`:
  - Each attempted endpoint displays: verified provider label & identifier type (e.g., `Reksadana ID • RD832`), HTTP code (or `UNVERIFIED` / `NETWORK_ERROR`), parsed NAV (`Rp1.507,21`), valuation date (`20 Nov 2026`), source tier tag, and exact arbitration outcome (*Selected: newest valid valuation date*, *Skipped: older than winning/stored date*, *Rejected: >0.05% divergence conflict*, or *Not verified / HTTP 404*).
  - **Safety Guarantee**: No raw secrets, API keys, authorization tokens, or URL query strings ever render or persist in diagnostic rows.

### B. Theme-Locked 1.5s Ceremonial Splash Experience
- **Brand Identity & Tokens Preserved**:
  - Geometric `V` emblem silhouette, metallic golden circular orbital arc reveal, counter-rotating cyan accent arc, `VELORA` serif/display wordmark (`VeloraDisplayFontFamily`, 32sp bold, 7sp tracking), and tagline remain visually faithful.
  - Dark posture uses `ObsidianBg`, `VeloraGoldChampagne`, `VeloraGoldLight`, `ElectricCyan`; Light posture uses `PlatinumBg`, `CardSurfaceLight`, `VeloraGoldDark`, `VeloraGold`, `ElectricCyanDeep`.
- **Android Startup-Window & SplashScreen Lifecycle Realism (Correction A)**:
  - **System Starting Window Boundary**: On cold process launch, `WindowManager` inside `system_server` creates the system splash window *before* `Application.onCreate()` or `MainActivity` executes, using static manifest theme resources (`Theme.Velora.Splash`). Calling `SharedPreferences` or framework APIs inside `Application.onCreate()` cannot rewrite that already-drawn pre-process frame 0 on **Android 7.0–11 (API 24–30)**, or on the **very first launch** after installing/upgrading onto **Android 12+ (API 31+)** whenever OS system dark mode differs from VELORA's saved `AppTheme`.
  - **Best Achievable Multi-Layer Parity**:
    1. **Android 12+ Persistent App Night Mode (`UiModeManager.setApplicationNightMode`)**: Applied on startup and every Settings theme toggle so `system_server` persists VELORA's chosen night mode across *all subsequent cold launches*, aligning even OS frame 0 on API 31+ when OS dark mode disagrees.
    2. **Explicit Post-Splash Window Backgrounds**: Both Light (`PlatinumBg`) and Dark (`ObsidianBg`) variants of `Theme.MyApplication` declare `android:windowBackground` and matching system bar colors so handoff from `postSplashScreenTheme` never paints default white.
    3. **Zero Post-Launch Flash**: A tiny synchronous theme mirror (synced alongside DataStore `setTheme`) seeds `MainActivity.onCreate()` *before* `setContent()`—setting `window.setBackgroundDrawable`, `enableEdgeToEdge(SystemBarStyle.dark / light)`, and an eagerly initialized `StateFlow<AppTheme>`—ensuring zero white or black flashes once application code starts.
- **Ceremonial 1.5s Sequence & Lifecycle Guards**:
  - `SplashScreen.setKeepOnScreenCondition` gates solely on fast preference/PIN snapshot readiness (not blocking DB seed loops).
  - Heavy startup tasks (default seeding check, logo reconciliation, stale directory checks) run concurrently during the 1.5s golden reveal.
  - `Skip` (48dp+ pill target) invokes completion immediately; Reduce Motion (`ANIMATOR_DURATION_SCALE == 0`) settles statically and exits cleanly; `_hasPlayedIntro` plays once per cold process launch and never replays on orientation changes or `onStop`/`onStart` background resume.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1 — Order-Independent Collective Candidate Arbitration (Correction B)**
  - *Chosen Approach*: Evaluate every verified, eligible provider adapter and endpoint for the fund rather than stopping on the first parseable quote. Collect all valid candidates, run each through `NavResolutionPolicy`, filter to compliant `Apply` candidates, and elect a deterministic winner:
    1. Strictly **newest** normalized `valuationDateMillis`.
    2. Tie-break by existing **6-tier priority**: `MANUAL (6) > CSV_IMPORT (5) > CUSTOM_URL (4) > DAILY_PROVIDER (3) > BAREKSA_MONTHLY (2) > TRANSACTION (1)`.
    3. Verify same-date candidates in the winning tier do not diverge by **>0.05%** (`SOURCE_CONFLICT` if inconsistent).
    4. Final deterministic tie-breaker by canonical normalized provider/origin key so endpoint arrival order *never* changes results.
  - *UNKNOWN_LEGACY_PROVIDER Boundary*: `UNKNOWN_LEGACY_PROVIDER` (rank 0) remains strictly a classification for legacy unverified stored holdings (rejecting silent same-date overwrites with `SOURCE_CONFLICT`), never elevated into an active 7th priority tier.
  - *Stale & Future-Date Invariance*: If all evaluated providers are older than `storedDay` (except initial `TRANSACTION` T-1 settlement) or violate future-date bounds (`> today + 1 day`), stored NAV is preserved (`STALE_DATA` / `PARSE_ERROR`) with full breakdown telemetry.

- **Decision 2 — Endpoint Verification Discipline & Offset-Aware Date Parsing (Corrections C & D)**
  - *Endpoint Verification Posture*: Only documented Reksadana ID endpoints (`/csv/funds.csv`, `/api/funds.json`, `/api/funds/{id}.json`, `/csv/nav/{id}.csv`) are treated as baseline paths until verified live. Sibling dataset/mirror paths (`bibit`, `kontan`, `bareksa`, `makmur` CSVs and JSON variants) are marked **`UNVERIFIED`** until live probing with `slug=RD832`, `bibit=RD832`, `bareksa=3035`, `kontan=15396` records their actual HTTP status, NAV, valuation date, and `source`. Any path returning consistent failure/404 in live probing is disabled or explicitly flagged `UNVERIFIED`—never assumed working.
  - *Offset-Aware Date Parsing*: Separate pure date strings (`yyyy-MM-dd`, `yyyy/MM/dd`, `dd-MM-yyyy`, `dd/MM/yyyy` -> direct `Asia/Jakarta` calendar midnight, preserving provider NAV date semantics) from timestamps carrying explicit offsets (`Z`, `+00:00`, `+07:00`, fractional seconds -> parsed as exact instant, then projected to `Asia/Jakarta` day 00:00), vs naive local timestamps (interpreted in `Asia/Jakarta`). Eliminates `.take(19)` truncation bugs.

- **Decision 3 — Sanitized, Bounded Diagnostics Outside Room v9 (Correction E)**
  - *Chosen Approach*: Keep Room database strictly at **version 9** (zero entity/table/migration changes). Store `List<ProviderAttemptDiagnostic>` in a bounded LRU/capped snapshot cache (max ~25 funds cached, <= 15 attempts per fund, 7-day expiry, wiped on holding delete) separated from Room.
  - *Credential & URL Redaction*: Strip query parameters and userinfo from any logged/persisted endpoint identifiers, exclude headers/API keys/tokens completely, and store only scheme+host+path pattern or provider origin label.

---

## 4. Technical Architecture, Data Integrity & Verification Strategy

### Architecture — Deterministic Candidate Collector & Arbitrator

```
┌────────────────────────────────────────────────────────────────────────────┐
│ MutualFundProviderRegistry / MarketSyncService                             │
│ Single-Fund or Batch Sync ──▶ Builds Identifier Set (ISIN / Encoded V1 IDs)│
└──────────────────────────────────────┬─────────────────────────────────────┘
                                       ▼
┌────────────────────────────────────────────────────────────────────────────┐
│ Exhaustive Candidate Collector (Eligible & Verified Endpoints Only)        │
│ • Evaluates Bulk Match + Verified Per-Fund JSON/CSV + Additional Adapters  │
│ • Parses NAV + Offset-Aware Valuation Date (date-only vs Z/+00:00/+07:00)  │
│ • Records Sanitized ProviderAttemptDiagnostic (host/path, HTTP, NAV, date) │
│ • Unverified/Unreachable Paths Labeled UNVERIFIED (Never Silent Mock)      │
└──────────────────────────────────────┬─────────────────────────────────────┘
                                       ▼
┌────────────────────────────────────────────────────────────────────────────┐
│ Order-Independent Arbitrator                                               │
│ 1. Validate Basics (>0 NAV, >=1990, <= T+1 Jakarta) & Policy Eligibility   │
│ 2. Detect Same-Date Cross-Provider Conflict (>0.05% divergence in top tier)│
│ 3. Sort Apply Candidates: MAX(valuationDay) -> MAX(tierRank 1..6) -> KEY   │
│    * UNKNOWN_LEGACY_PROVIDER (rank 0) excluded from active promotion *     │
│ 4. If no Apply candidate survives: select prioritized Reject status + full │
│    diagnostic list (SOURCE_CONFLICT > INVALID_MAPPING > STALE_DATA > ERR)  │
└──────────────────────────────────────┬─────────────────────────────────────┘
                                       ▼
┌──────────────────────────────────────┬─────────────────────────────────────┐
│ Room v9 MutualFundHoldingEntity      │ Bounded Diagnostic Store (Non-Room) │
│ • Applies NAV only on Apply winner   │ • Capped <=25 funds / <=15 attempts  │
│ • Retains stored NAV on STALE_DATA   │ • Sanitized, zero keys/query params │
└──────────────────────────────────────┴─────────────────────────────────────┘
```

### Android Startup-Window & Theme Parity Architecture

```
Process Cold Launch
  │
  ├─[OS Level - Before Application Code]─────────────────────────────────────┐
  │ • system_server paints Theme.Velora.Splash from static values/values-night │
  │   * API 31+: follows persisted UiModeManager app night mode once set     │
  │   * API 24-30 & very first launch: follows OS night mode (documented OS  │
  │     limitation; cannot be altered dynamically before process creation)   │
  └──────────────────────────────────────────────────────────────────┬───────┘
                                                                     ▼
  ├─[App Process Start - Synchronous Mirror Ready]───────────────────────────┐
  │ • Reads synchronous saved-theme mirror (no main-thread DataStore block)  │
  │ • Applies UiModeManager.setApplicationNightMode (API 31+)                │
  │ • SplashScreen wait exits immediately once prefs/PIN snapshot resolves   │
  │ • MainActivity pre-setContent: windowBackground + SystemBarStyle synced  │
  └──────────────────────────────────────────────────────────────────┬───────┘
                                                                     ▼
  ├─[Compose Root - Zero Additional Flash]───────────────────────────────────┐
  │ • Eager StateFlow<AppTheme> drives IntroScreen / LockScreen / Dashboard  │
  │ • Full 1.5s reveal runs concurrently with DB seed & directory checks     │
  │ • Skip / Reduce Motion / Once-per-cold-start guard respected cleanly     │
  └──────────────────────────────────────────────────────────────────────────┘
```

### Planned Live Probe Matrix (`slug=RD832`, `bibit=RD832`, `bareksa=3035`, `kontan=15396`)

| Target Identifier | Endpoint Path Class | Current Status Before Execution | Execution Probe Outputs to Record |
| :--- | :--- | :--- | :--- |
| `RD832` (Master) | Documented directory & JSON/CSV endpoints | Partially verified (CSV/JSON baseline) | Actual HTTP status, NAV, date, `source` |
| `RD832` (Bibit) | Sub-provider dataset JSON/CSV paths | **UNVERIFIED** | HTTP status, NAV, date, `source` (or remain `UNVERIFIED` / disabled) |
| `3035` (Bareksa) | Sub-provider dataset CSV path | **UNVERIFIED** | HTTP status, NAV, date, `source` (or remain `UNVERIFIED` / disabled) |
| `15396` (Kontan) | Sub-provider dataset CSV path | **UNVERIFIED** | HTTP status, NAV, date, `source` (or remain `UNVERIFIED` / disabled) |

### Verification & Testing Strategy (Correction F)
1. **Deterministic Arbitration & Parsing Suite** (`gradle :app:testDebugUnitTest`):
   - *Response-Order Invariance*: Execute sync against reversed and permuted adapter/endpoint lists; assert identical selected NAV, provenance tier, and diagnostic verdict.
   - *Stale-Primary Fallback*: Primary JSON/bulk returns older quote (`STALE_DATA`) while another eligible provider returns a newer compliant NAV -> assert newer NAV wins and older attempt logs as rejected candidate.
   - *All-Stale Preservation*: All providers older than stored valuation date -> assert stored NAV retained, status = `STALE_DATA`, and full attempt breakdown populated.
   - *Same-Date Conflict Protection*: Two equal-tier providers diverging >0.05% on same date, or provider vs stored NAV diverging >0.05% -> assert `SOURCE_CONFLICT` preserves existing NAV.
   - *Legacy Provider Tier Guard*: Assert `UNKNOWN_LEGACY_PROVIDER` (rank 0) never overrides or competes as a 7th active tier and preserves same-date legacy protection.
   - *Date Parsing Matrix*: Test date-only (`2026-11-22`), UTC (`2026-11-22T18:00:00Z`), offset `+00:00` (`2026-11-22T18:00:00+00:00`), offset `+07:00` (`2026-11-23T01:00:00+07:00`), and naive timestamps without unintended day shifts.
   - *Diagnostic Redaction & Bounds*: Verify query parameters (`?apiKey=...`) and credentials are stripped and bounded cache enforces max size limits.
2. **Splash & Startup Lifecycle Suite (Robolectric + Compose)**:
   - Assert cold-launch activity lifecycle with inverted system dark mode vs saved Light/Dark mirror updates `window` background drawable, system bar styling, `UiModeManager` night mode call (on API 31+ shadow), and Compose `LocalVeloraDarkTheme` consistently after startup begins.
   - Assert `Skip` completes immediately, `reducedMotionOverride = true` settles without running 1.5s tweens, config recreation / `onStop` -> `onStart` never replays splash, and 1.5s reveal completes concurrently without artificial extra stall.
3. **Explicit Live Endpoint Probe** (`-Dvelora.liveTests=true`):
   - Execute updated `VeloraLiveEndpointIntegrationTest` against `RD832`, `3035`, and `15396`; capture exact HTTP codes, NAVs, dates, and `source` values in test output and verification summary; label any non-200 or unprobed path `UNVERIFIED`.
4. **Release & In-Place Upgrade Checklist**:
   - Confirm `applicationId = "com.aistudio.velora.kxwzfq"`, `namespace = "com.example"`, `versionCode = 12`, `versionName = "2.0.3"`, Room DB `version = 9`.
   - Build debug APK cleanly and inspect signing SHA-256 fingerprint (`apksigner` / `keytool`), explicitly reporting installed 2.0.2 device APK parity as `UNVERIFIED` where direct device APK extraction is unavailable.
