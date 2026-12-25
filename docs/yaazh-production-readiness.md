# YAAZH Production Readiness Report

Baseline: `feat/yaazh-polish-and-screenshots` @ `f3475cfed` (Phases 1–3 merged: PRs #9, #10, #11).
Application: `com.yaazh.calendar`, version 1.0.8 / versionCode 9 (unchanged in this work), Room DB v12.

## Phase 4 — Google Calendar sync audit
Architecture: two coexisting paths.
1. **CalendarProvider path** (`GoogleProviderSync`): reads the Android Calendar Provider for Google accounts, imports calendars into local `CalendarEntity` rows (composite IDs `provider|email|providerId`), sync delegated to Android's own Google sync adapter (`requestProviderSync`). Events created in YAAZH on those calendars write through the existing CalDAV/provider write path; deletions/edits follow existing Fossify behaviour.
2. **OAuth API path** (`google/` package, ~2,400 lines): Credential-Manager based sign-in, Google Calendar API v3 client, bidirectional mapper + sync engine with stable import IDs (`yaazh-g-<email>-<calendarId>-<eventId>`), incremental sync tokens, 401/410 handling (MockWebServer JVM tests). `GoogleSyncHook.filterCalDAVCalendars` excludes OAuth-managed calendars from the CalDAV list to avoid double representation; `GoogleHolidayCalendarClassifier` hides public-holiday calendars from display only.

Findings: mapper handles all-day (UTC↔local day-shift), timed zones, RRULE/EXDATE round-trips and reminder overrides correctly in tests, including a new non-UTC-default-timezone all-day drift test. No confirmed sync defect was found; no sync code changed. **Live-account behaviour is PENDING** (no Google account in CI/emulator): code-trace + mock-server verified only.

## Phase 5 — Tamil Panchangam accuracy audit
Engine: apparent sidereal Sun/Moon longitudes with **Lahiri (Chitrapaksha) ayanamsa** (IAU precession + nutation, `Ayanamsa.kt`), sunrise/sunset via NOAA/Meeus (zenith 90.833°) for the user-selected city/timezone, Tamil date anchored at sunrise. This is a Drik-style calculation; Thirukanitha (vakya) Panchangam can legitimately differ by small margins — differences from Thirukanitha sources are **not** defects.
Verified: full-year 2026 property sweep (all limbs in range, windows ordered, slot durations), Tamil-date continuity across the year, timezone-shift behaviour, leap-day and year-boundary cases, all-weekday octant table locked to the traditional mapping. **External reference-fixture comparison is PENDING** (no authoritative fixture in repo); accuracy is therefore classified NOT INDEPENDENTLY VERIFIED against external Panchangams, while internal mathematical correctness is test-verified.

## Phase 6 — Security & hardening
- Manifest: permissions minimal for a calendar app (`READ/WRITE_CALENDAR`, `POST_NOTIFICATIONS`, `USE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, `INTERNET`, contacts for attendees). No cleartext (targetSdk ≥ 28 default-deny; no `usesCleartextTraffic`). 36 exported components are predominantly Fossify-inherited activities/receivers required for intents/widgets/boot; notification/viratham receivers are `exported=false`.
- Secrets: none hardcoded in app source (grep-verified); Google web client ID is a public OAuth client identifier supplied via build property; auth tokens are held in memory only (`ConcurrentHashMap`, `GoogleAuthManager`) and never persisted or backed up. Signing secrets live only in the protected production environment.
- Backup: was implicit (`allowBackup=true`); now explicit rules (`data_extraction_rules.xml`, `full_backup_content.xml`) including database + shared preferences and excluding cache — same effective behaviour, documented. No credentials are stored in backed-up locations.
- Widget hardening: null-safe `goAsync()` completion in all four widget providers (same latent pattern fixed for receivers in Phase 3); Upcoming widget now fetches 50 candidates before per-widget category filtering (was 10; still bounded).
- No permission additions; no signing/app-ID changes.

## Verification (Phase 7)
CI on the final commit: Detekt, Lint, JVM unit tests (incl. new Google mapper and Panchangam sweep tests), Foss+GPlay debug/release builds, emulator screenshots, and connected instrumentation (28 tests: migrations, widgets, receivers, UI smoke, DAO, holiday management) — see PR for the run link and counts. Instrumentation host-binding test is honestly skipped (platform denies binding to instrumentation); all widget rendering evidence is inflation/provider-level, **not** launcher-hosted.

## Physical-device limitations
Pending on Vivo V50 (Android 16): widget hosting/resize/reboot on Funtouch launcher, exact-alarm delivery under battery optimization, Google live sync, notification timing. See the PR checklist for steps. No claim of Vivo compatibility is made from emulator evidence.

## Verdict
READY FOR USER ACCEPTANCE TESTING on the Vivo V50. Not claimed ready for public production release until the physical checklist passes.
