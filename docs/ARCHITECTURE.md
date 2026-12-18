# YAAZH (யாழ்) Architecture & Technical Reference

## 1. Dual-Layer Architecture & Package Separation
- **Application ID**: `com.yaazh.calendar` (`com.yaazh.calendar.debug` for debug)
- **Kotlin Namespace**: `org.fossify.calendar` (preserved intentionally for Room schema continuity, manifest component resolution, and upstream Fossify Calendar maintainability)
- **Fossify Core (`org.fossify.calendar.*`)**: Handles personal events, tasks, recurrence, CalDAV/Google Calendar sync (`CalDAVHelper`), ICS import/export (`IcsImporter` / `IcsExporter`), automatic backups, search, and event alarms.
- **YAAZH Tamil & Google Domain (`org.fossify.calendar.*`)**:
  - `astronomy/`: `JulianDay`, `Ayanamsa` (Lahiri / Chitrapaksha), `SolarCalculator` (Meeus Ch. 25), `LunarCalculator` (Meeus Ch. 47), `RiseSetCalculator` (NOAA/Meeus refraction).
  - `engine/`: `TamilDateCalculator` (Sankranti + Tamil Nadu sunset rule), `PanchangamCalculator`, `VirathamRulesEngine`, `TamilDayCache`, `TamilFormatter`.
  - `data/`: `YaazhDatabase` (`yaazh_tamil.db` v2 with `MIGRATION_1_2`), `CityRepository`, `TamilPackRepository`, `PackUpdateManager`.
  - `google/`: `GoogleAuthManager` (Credential Manager + Play Services `AuthorizationClient`), `GoogleCalendarApiClient` (REST v3), `GoogleCalendarMapper`, `GoogleSyncManager`, `GoogleSyncWorker`, `GoogleSyncHook`, `GoogleSyncActivity`.
  - `reminders/`: `VirathamAlarmScheduler` & `VirathamNotificationReceiver` using request codes `>= 1,000,000`.
  - `ui/`: `YaazhWelcomeActivity`, `PanchangamFragment`, `FestivalsVirathamFragment`, `ReminderManagerFragment`, `YaazhMoreFragment`, `YaazhCustomizationActivity`, `DateConverterActivity`, `YaazhAboutActivity`, `YaazhPrivacyActivity`, `CityPickerDialog`, `YaazhThemeHelper`.

## 2. Database Isolation Strategy
- `events.db` (`EventsDatabase`, version 11) is **unchanged**—no migrations altered and no Panchangam/Viratham rows injected automatically.
- `yaazh_tamil.db` (`YaazhDatabase`, version 2) stores bundled/updated festival entries, Muhurtham dates, Viratham reminder preferences, reminder snooze/completed states, pack checksum state, and Google OAuth account/calendar/event-link metadata.
- **Duplicate Prevention**: Connecting a Google account via in-app OAuth suppresses matching `com.google` Calendar Provider mirrors in `CalDAVHelper` and adopts any legacy local Google CalDAV mirror cleanly into direct Calendar API v3 ownership without touching `LOCAL_CALENDAR_ID` or third-party CalDAV providers. See [GOOGLE_CLOUD_SETUP.md](GOOGLE_CLOUD_SETUP.md).

## 3. Astronomical Accuracy & Known Limitations
- **Method**: Thirukanitha (Drik) using Meeus Ch. 25/47 truncated solar & lunar series with Lahiri Ayanamsa (`23.8570923°` at J2000.0 + precession + primary nutation) and Espenak-Meeus $\Delta T$.
- **Verified**: JVM unit tests validate 2024–2028 *Thai 1* (Pongal) and *Chithirai 1* (Puthandu) Sankranti sunset boundaries, full-year month lengths, reverse conversion, and key 2026 lunar observances (*Thaipusam*, *Deepavali*, *Karthigai Deepam*).
- **Known Limitations**:
  - Truncated Meeus lunar series achieves ~10–20 arcsecond accuracy (typically within ±1–2 minutes on Tithi/Nakshatra end times; edge transitions within ~1 minute of sunrise/sunset should be cross-checked against printed regional *Vakya* almanacs if a user follows *Vakya* rather than *Thirukanitha*).
  - Bundled `festivals_core.json` and `muhurtham.json` cover 2026–2028 explicitly; rule-based Viratham & solar festivals work across 1900–2100.
  - Instrumentation tests (`connectedFossDebugAndroidTest`) require an Android emulator/device and are not run in headless Ubuntu CI without an AVD.

## 4. CI / Build Process
GitHub Actions workflow [`.github/workflows/yaazh-ci.yml`](../.github/workflows/yaazh-ci.yml) builds and tests on every push using JDK 21 (targeting JVM 17) and Android SDK 36:
1. `./gradlew detekt --no-daemon`
2. `./gradlew lintFossDebug --no-daemon`
3. `./gradlew testFossDebugUnitTest testGplayDebugUnitTest --no-daemon`
4. `./gradlew assembleFossDebug assembleGplayDebug --no-daemon`
5. `./gradlew assembleFossRelease bundleGplayRelease --no-daemon`
