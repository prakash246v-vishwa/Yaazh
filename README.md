# யாழ் – YAAZH Tamil Calendar

**யாழ் – YAAZH** is an offline-first, open-source (GPL-3.0) Tamil Calendar, Thirukanitha Panchangam, Festival/Viratham tracker, and personal schedule planner built on [Fossify Calendar](https://github.com/FossifyOrg/Calendar).

- **Application ID**: `com.yaazh.calendar` (debug builds: `com.yaazh.calendar.debug`)
- **Upstream Base**: Fossify Calendar (`1.12.2`), retaining `org.fossify.calendar` Kotlin namespace compatibility
- **Design System**: Emerald Green, Antique Gold, and Warm Cream Heritage palette with the ancient Tamil Yaazh crest (`design/yaazh-logo.png`, `design/yaazh-master-ui.png`)

## Key Features

- **Full Fossify Calendar Parity**: Monthly, Monthly-Daily, Weekly, Daily, Yearly, and Event List views; Tasks; Recurrence rules; Exact reminders; ICS import/export; Automatic daily backups; Search; Home screen widgets.
- **Google Calendar OAuth Sync & CalDAV**:
  - Official in-app Google OAuth 2.0 (`CredentialManager` + `AuthorizationClient` + Google Calendar API v3) with multi-account support, per-calendar enable/disable toggles, incremental sync tokens, bidirectional CRUD/recurrence exceptions, token revocation, and zero password storage.
  - Third-party CalDAV support (DAVx5, Nextcloud, etc.) preserved with automatic duplicate suppression for OAuth-connected Google accounts.
  - See [docs/GOOGLE_CLOUD_SETUP.md](docs/GOOGLE_CLOUD_SETUP.md) for Google Cloud Console OAuth client IDs and `YAAZH_GOOGLE_WEB_CLIENT_ID` build setup.
- **Offline Thirukanitha (Drik) Tamil Calendar**:
  - Sankranti sunset-rule Tamil Solar Dates (60-year cycle *Prabhava–Akshaya*, *Chithirai–Panguni*)
  - Sunrise-anchored **Tithi**, **Nakshatra** (+ *Padam*), **Yogam**, **Karanam**, **Rasi**, **Chandrashtamam**
  - **Sunrise / Sunset**, **Rahu Kalam**, **Yamagandam**, **Kuligai**, **Nalla Neram**, **Gowri Nalla Neram**, and **Shoolam**
  - 23+ offline Tamil Nadu & global Tamil diaspora city locations
- **Festivals, Viratham & Subha Muhurtham**:
  - Rule-based Viratham detection (*Amavasai*, *Pournami*, *Ekadashi*, *Pradosham*, *Sankatahara Chaturthi*, *Sashti*, *Krithigai*, *Thiruvonam*, *Maha Shivaratri*) + curated 2026–2028 festival & Muhurtham packs
  - Dedicated Viratham reminder scheduler isolated from personal calendar sync
  - One-tap *"Add to Calendar"* action when you want a festival copied into your personal calendar
- **Optional Online Pack Updates**: Opt-in HTTPS JSON pack update check with SHA-256 verification; core calendar and Panchangam never require internet access.

## Architecture & Build

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for full architecture, database isolation (`events.db` v11 vs `yaazh_tamil.db` v1), CI build instructions, and known limitations.

### Build Commands (JDK 17/21 + Android SDK 36)

```bash
./gradlew detekt
./gradlew lintFossDebug
./gradlew testFossDebugUnitTest testGplayDebugUnitTest
./gradlew assembleFossDebug assembleGplayDebug
./gradlew assembleFossRelease bundleGplayRelease
```

## License & Attribution

Licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE).
Based on [Fossify Calendar](https://github.com/FossifyOrg/Calendar) and `org.fossify:commons`.
