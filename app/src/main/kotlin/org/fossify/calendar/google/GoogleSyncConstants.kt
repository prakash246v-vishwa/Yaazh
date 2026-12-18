package org.fossify.calendar.google

object GoogleSyncConstants {
    const val SCOPE_CALENDAR_EVENTS = "https://www.googleapis.com/auth/calendar.events"
    const val SCOPE_CALENDAR_LIST_READONLY = "https://www.googleapis.com/auth/calendar.calendarlist.readonly"
    const val CALENDAR_API_BASE_URL = "https://www.googleapis.com/calendar/v3"
    const val OAUTH_REVOKE_URL = "https://oauth2.googleapis.com/revoke"
    const val GOOGLE_ACCOUNT_TYPE = "com.google"

    const val SYNC_STATUS_SYNCED = "SYNCED"
    const val SYNC_STATUS_DIRTY_UPSERT = "DIRTY_UPSERT"
    const val SYNC_STATUS_DIRTY_DELETE = "DIRTY_DELETE"
    const val SYNC_STATUS_CONFLICT = "CONFLICT"

    const val GOOGLE_SOURCE_PREFIX = "yaazh-google-"
    const val WORK_NAME_GOOGLE_SYNC = "yaazh_google_calendar_sync"
    const val WORK_NAME_GOOGLE_PERIODIC = "yaazh_google_calendar_periodic_sync"

    val REQUIRED_SCOPES = listOf(
        SCOPE_CALENDAR_LIST_READONLY,
        SCOPE_CALENDAR_EVENTS
    )

    fun sourceTag(googleCalendarId: String): String = "$GOOGLE_SOURCE_PREFIX$googleCalendarId"

    fun isGoogleSource(source: String): Boolean = source.startsWith(GOOGLE_SOURCE_PREFIX)

    fun importId(accountEmail: String, googleCalendarId: String, googleEventId: String): String {
        return "yaazh-g-$accountEmail-$googleCalendarId-$googleEventId"
    }
}
