package org.fossify.calendar.google

import com.google.common.truth.Truth.assertThat
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.fossify.calendar.helpers.FLAG_ALL_DAY
import org.fossify.calendar.helpers.REMINDER_NOTIFICATION
import org.fossify.calendar.helpers.WEEK
import org.joda.time.DateTime
import org.joda.time.DateTimeZone
import org.junit.After
import org.junit.Before
import org.junit.Test

class GoogleCalendarSyncTest {
    private lateinit var server: MockWebServer
    private lateinit var apiClient: GoogleCalendarApiClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val base = server.url("/calendar/v3").toString().removeSuffix("/")
        val revoke = server.url("/revoke").toString()
        apiClient = GoogleCalendarApiClient(baseUrl = base, revokeUrl = revoke)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `timed recurring event maps bidirectionally with reminders and exceptions`() {
        val zone = DateTimeZone.forID("Asia/Kolkata")
        val start = DateTime(2027, 1, 17, 18, 30, zone).millis / 1000L
        val end = DateTime(2027, 1, 17, 19, 30, zone).millis / 1000L
        val dto = GoogleEventDto(
            id = "evt_temple_1",
            status = "confirmed",
            etag = "\"etag-1\"",
            iCalUID = "uid-1@google.com",
            summary = "கோவில் தரிசனம்",
            location = "Madurai Temple",
            description = "Evening pooja",
            start = GoogleEventDateTime(
                dateTime = "2027-01-17T18:30:00+05:30",
                timeZone = "Asia/Kolkata"
            ),
            end = GoogleEventDateTime(
                dateTime = "2027-01-17T19:30:00+05:30",
                timeZone = "Asia/Kolkata"
            ),
            recurrence = listOf(
                "RRULE:FREQ=WEEKLY;INTERVAL=1",
                "EXDATE;TZID=Asia/Kolkata:20270124T183000"
            ),
            reminders = GoogleRemindersDto(
                useDefault = false,
                overrides = listOf(GoogleReminderOverrideDto("popup", 30))
            )
        )

        val local = GoogleCalendarMapper.toLocalEvent(
            dto = dto,
            accountEmail = "dev@gmail.com",
            googleCalendarId = "primary",
            localCalendarId = 42L
        )!!

        assertThat(local.title).isEqualTo("கோவில் தரிசனம்")
        assertThat(local.startTS).isEqualTo(start)
        assertThat(local.endTS).isEqualTo(end)
        assertThat(local.repeatInterval).isEqualTo(WEEK)
        assertThat(local.reminder1Minutes).isEqualTo(30)
        assertThat(local.reminder1Type).isEqualTo(REMINDER_NOTIFICATION)
        assertThat(local.repetitionExceptions).contains("20270124")
        assertThat(GoogleSyncConstants.isGoogleSource(local.source)).isTrue()

        val pushed = GoogleCalendarMapper.toGoogleEventDto(local, remoteId = "evt_temple_1")
        assertThat(pushed.summary).isEqualTo("கோவில் தரிசனம்")
        assertThat(pushed.recurrence?.any { it.startsWith("RRULE:FREQ=WEEKLY") }).isTrue()
        assertThat(pushed.recurrence?.any { it.contains("EXDATE") && it.contains("20270124") }).isTrue()
        assertThat(pushed.reminders?.overrides?.firstOrNull()?.minutes).isEqualTo(30)
    }

    @Test
    fun `all day Google event preserves calendar date without day drift`() {
        val dto = GoogleEventDto(
            id = "pongal_2027",
            summary = "Thai Pongal",
            start = GoogleEventDateTime(date = "2027-01-15"),
            end = GoogleEventDateTime(date = "2027-01-16")
        )
        val local = GoogleCalendarMapper.toLocalEvent(
            dto = dto,
            accountEmail = "dev@gmail.com",
            googleCalendarId = "primary",
            localCalendarId = 2L
        )!!

        assertThat(local.flags and FLAG_ALL_DAY).isEqualTo(FLAG_ALL_DAY)
        val pushed = GoogleCalendarMapper.toGoogleEventDto(local)
        assertThat(pushed.start?.date).isEqualTo("2027-01-15")
        assertThat(pushed.end?.date).isEqualTo("2027-01-16")
    }

    @Test
    fun `all day Google event preserves date in non UTC default timezone`() {
        val previousZone = DateTimeZone.getDefault()
        DateTimeZone.setDefault(DateTimeZone.forID("Asia/Kolkata"))
        try {
            val dto = GoogleEventDto(
                id = "pongal_2027_tz",
                summary = "Thai Pongal",
                start = GoogleEventDateTime(date = "2027-01-15"),
                end = GoogleEventDateTime(date = "2027-01-16")
            )
            val local = GoogleCalendarMapper.toLocalEvent(
                dto = dto,
                accountEmail = "dev@gmail.com",
                googleCalendarId = "primary",
                localCalendarId = 2L
            )!!
            assertThat(org.fossify.calendar.helpers.Formatter.getDayCodeFromTS(local.startTS))
                .isEqualTo("20270115")
            val pushed = GoogleCalendarMapper.toGoogleEventDto(local)
            assertThat(pushed.start?.date).isEqualTo("2027-01-15")
            assertThat(pushed.end?.date).isEqualTo("2027-01-16")
        } finally {
            DateTimeZone.setDefault(previousZone)
        }
    }

    @Test
    fun `exdate extraction handles DATE values and multiple dates`() {
        assertThat(
            GoogleMapperHelpers.extractExdates(
                listOf("EXDATE;VALUE=DATE:2027-01-24,2027-01-25")
            )
        ).containsExactly("20270124", "20270125").inOrder()
        assertThat(
            GoogleMapperHelpers.extractExdates(
                listOf(
                    "EXDATE;TZID=Asia/Kolkata:20270201T183000",
                    "RRULE:FREQ=WEEKLY;INTERVAL=1"
                )
            )
        ).containsExactly("20270201")
    }

    @Test
    fun `provider composite ids parse strictly`() {
        assertThat(GoogleProviderSync.isProviderComposite("provider|dev@gmail.com|42")).isTrue()
        assertThat(GoogleProviderSync.isProviderComposite("primary")).isFalse()
        assertThat(GoogleProviderSync.providerIdFromComposite("provider|dev@gmail.com|42")).isEqualTo(42)
        assertThat(GoogleProviderSync.providerIdFromComposite("provider|dev@gmail.com|notanumber")).isNull()
        assertThat(GoogleProviderSync.providerIdFromComposite("primary")).isNull()
        assertThat(GoogleProviderSync.providerIdFromComposite("provider|dev@gmail.com|")).isNull()
    }

    @Test
    fun `api client lists calendars handles incremental syncToken 410 and 401 auth expiry`() {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "items": [
                    { "id": "dev@gmail.com", "summary": "Personal", "primary": true, "accessRole": "owner" }
                  ]
                }
                """.trimIndent()
            )
        )
        val cals = apiClient.listCalendars("tok-1")
        assertThat(cals).hasSize(1)
        assertThat(cals.first().id).isEqualTo("dev@gmail.com")
        val calReq = server.takeRequest()
        assertThat(calReq.getHeader("Authorization")).isEqualTo("Bearer tok-1")

        server.enqueue(MockResponse().setResponseCode(410).setBody("Sync token expired"))
        var expiredEx: GoogleApiException? = null
        try {
            apiClient.listEvents("tok-1", "dev@gmail.com", syncToken = "stale-token")
        } catch (ex: GoogleApiException) {
            expiredEx = ex
        }
        assertThat(expiredEx?.isSyncTokenInvalid).isTrue()

        server.enqueue(MockResponse().setResponseCode(401).setBody("Invalid Credentials"))
        var authEx: GoogleApiException? = null
        try {
            apiClient.listEvents("bad-tok", "dev@gmail.com")
        } catch (ex: GoogleApiException) {
            authEx = ex
        }
        assertThat(authEx?.isAuthExpired).isTrue()
    }

    @Test
    fun `api client inserts patches deletes events and revokes token`() {
        server.enqueue(MockResponse().setBody("""{"id":"g-101","summary":"Abhishekam"}"""))
        val inserted = apiClient.insertEvent(
            "tok-2",
            "primary",
            GoogleEventDto(summary = "Abhishekam")
        )
        assertThat(inserted.id).isEqualTo("g-101")
        assertThat(server.takeRequest().method).isEqualTo("POST")

        server.enqueue(MockResponse().setBody("""{"id":"g-101","summary":"Updated"}"""))
        val patched = apiClient.patchEvent("tok-2", "primary", "g-101", GoogleEventDto(summary = "Updated"))
        assertThat(patched.summary).isEqualTo("Updated")
        assertThat(server.takeRequest().method).isEqualTo("PATCH")

        server.enqueue(MockResponse().setResponseCode(204))
        apiClient.deleteEvent("tok-2", "primary", "g-101")
        assertThat(server.takeRequest().method).isEqualTo("DELETE")

        server.enqueue(MockResponse().setResponseCode(200))
        assertThat(apiClient.revokeToken("tok-2")).isTrue()
    }

    @Test
    fun `deleteEvent tolerates 404 and 410 and per-account token cache isolates emails`() {
        server.enqueue(MockResponse().setResponseCode(404).setBody("Not Found"))
        apiClient.deleteEvent("tok-3", "primary", "already-deleted")
        server.enqueue(MockResponse().setResponseCode(410).setBody("Gone"))
        apiClient.deleteEvent("tok-3", "primary", "already-gone")

        GoogleAuthManager.cacheAccessToken("first@gmail.com", "token-first")
        GoogleAuthManager.cacheAccessToken("second@gmail.com", "token-second")
        assertThat(GoogleAuthManager.getCachedAccessToken("first@gmail.com")).isEqualTo("token-first")
        assertThat(GoogleAuthManager.getCachedAccessToken("second@gmail.com")).isEqualTo("token-second")

        GoogleAuthManager.cacheAccessToken("first@gmail.com", null)
        assertThat(GoogleAuthManager.getCachedAccessToken("first@gmail.com")).isNull()
        assertThat(GoogleAuthManager.getCachedAccessToken("second@gmail.com")).isEqualTo("token-second")
    }
}
