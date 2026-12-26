package org.fossify.calendar.helpers

import org.fossify.calendar.models.CalendarEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleHolidayCalendarClassifierTest {

    private fun calendar(id: Long?, displayName: String, accountName: String) = CalendarEntity(
        id = id,
        title = displayName,
        color = 0,
        caldavCalendarId = 1,
        caldavDisplayName = displayName,
        caldavEmail = accountName,
        type = OTHER_EVENT
    )

    @Test
    fun `google holiday group account is hidden`() {
        assertTrue(
            GoogleHolidayCalendarClassifier.isGooglePublicHolidayCalendar(
                displayName = "Holidays in India",
                accountName = "en.indian#holiday@group.v.calendar.google.com"
            )
        )
        assertTrue(
            GoogleHolidayCalendarClassifier.isGooglePublicHolidayCalendar(
                calendar(1, "Whatever", "en.gb#holiday@group.v.calendar.google.com")
            ).also { assertTrue(it) }
        )
    }

    @Test
    fun `google holidays-in display name on gmail account is hidden`() {
        assertTrue(
            GoogleHolidayCalendarClassifier.isGooglePublicHolidayCalendar(
                displayName = "Holidays in India",
                accountName = "user@gmail.com"
            )
        )
    }

    @Test
    fun `personal google calendars stay visible`() {
        assertFalse(
            GoogleHolidayCalendarClassifier.isGooglePublicHolidayCalendar(
                displayName = "Family",
                accountName = "user@gmail.com"
            )
        )
        assertFalse(
            GoogleHolidayCalendarClassifier.isGooglePublicHolidayCalendar(
                displayName = "Birthdays",
                accountName = "user@gmail.com"
            )
        )
        assertFalse(
            GoogleHolidayCalendarClassifier.isGooglePublicHolidayCalendar(
                displayName = "Work",
                accountName = "user@company.com"
            )
        )
    }

    @Test
    fun `holiday-sounding local calendar is kept`() {
        // No Google account signal: do not discard potentially user-owned data.
        assertFalse(
            GoogleHolidayCalendarClassifier.isGooglePublicHolidayCalendar(
                displayName = "Holidays in India",
                accountName = ""
            )
        )
        assertFalse(
            GoogleHolidayCalendarClassifier.isGooglePublicHolidayCalendar(
                displayName = "My Holidays",
                accountName = "user@gmail.com"
            )
        )
    }

    @Test
    fun `hiddenCalendarIds collects only holiday calendars`() {
        val calendars = listOf(
            calendar(10L, "Holidays in India", "en.indian#holiday@group.v.calendar.google.com"),
            calendar(11L, "Family", "user@gmail.com"),
            calendar(12L, "Holidays in India", "user@gmail.com"),
            calendar(null, "Holidays in India", "user@gmail.com")
        )
        assertEquals(setOf(10L, 12L), GoogleHolidayCalendarClassifier.hiddenCalendarIds(calendars))
    }
}
