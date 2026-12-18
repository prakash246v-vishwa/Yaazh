# Google Cloud Console & OAuth 2.0 Setup Guide for யாழ் – YAAZH

YAAZH uses official Android Google Identity (`androidx.credentials` + `GetSignInWithGoogleOption`) and Google Play Services OAuth (`Identity.getAuthorizationClient`) together with Google Calendar REST API v3. **No Google client IDs or secrets are hardcoded in this repository.**

## 1. Create or Select a Google Cloud Project
1. Open [Google Cloud Console](https://console.cloud.google.com/).
2. Create a project (e.g., `yaazh-tamil-calendar`) or select an existing project.
3. Navigate to **APIs & Services → Library**, search for **Google Calendar API**, and click **Enable**.

## 2. Configure the OAuth Consent Screen
1. Go to **Google Auth Platform → Branding / Audience**:
   - **App name**: `யாழ் – YAAZH`
   - **User support email**: Your developer support email
   - **User type**: **External** (unless internal Workspace only)
   - **Privacy Policy & Terms links**: Point to your public repo/site policy matching `YaazhPrivacyActivity`
2. Go to **Data Access (Scopes)** and add **minimum necessary scopes**:
   - `https://www.googleapis.com/auth/calendar.calendarlist.readonly` (read calendar list)
   - `https://www.googleapis.com/auth/calendar.events` (bidirectional event CRUD & exceptions)
3. While in **Testing** publishing status, add test Google accounts under **Audience → Test users**.
4. Before shipping broadly in **Production** status, submit Google's **Sensitive/Restricted Scope Verification** for the Google Calendar scopes above.

## 3. Create OAuth 2.0 Client IDs
Create three OAuth clients under **Clients → Create Client**:

1. **Android Client (Debug builds)**
   - **Application type**: Android
   - **Package name**: `com.yaazh.calendar.debug`
   - **SHA-1 certificate fingerprint**: Obtain from your debug keystore:
     ```bash
     keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
     ```

2. **Android Client (Release builds)**
   - **Application type**: Android
   - **Package name**: `com.yaazh.calendar`
   - **SHA-1 certificate fingerprint**: Your release upload keystore SHA-1 (and Play App Signing SHA-1 if distributing via Google Play).

3. **Web Application Client (for Credential Manager `serverClientId`)**
   - **Application type**: Web application
   - Copy the generated **Client ID** (`xxxxxxxxxxxx-xxxxxxxxxxxxxxxx.apps.googleusercontent.com`).
   - **Never commit secrets.** Inject it at build time via one of:
     - Local `~/.gradle/gradle.properties` or un-tracked `local.properties`/CLI flag:
       `-PYAAZH_GOOGLE_WEB_CLIENT_ID=<your-web-client-id>`
     - CI / GitHub Actions environment variable / Repository Secret:
       `YAAZH_GOOGLE_WEB_CLIENT_ID`

## 4. Source of Truth & Duplicate Prevention
- **Local Calendars** (`LOCAL_CALENDAR_ID`, `caldavCalendarId == 0`): stored exclusively in `events.db` and never uploaded to Google.
- **In-App OAuth Google Accounts**: managed via `GoogleAuthManager` + `GoogleSyncManager` (`yaazh_tamil.db` sync state + `events.db` local cache). When a Google email connects via OAuth, matching `com.google` entries in Android Calendar Provider (`CalDAVHelper`) are automatically excluded to prevent duplicate events.
- **Third-Party CalDAV** (Nextcloud, DAVx5, Fastmail, etc.): continues working natively via `CalDAVHelper`.
