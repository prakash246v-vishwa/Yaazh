package org.fossify.calendar.helpers

import org.fossify.calendar.models.CalendarEntity

/**
 * Identifies Google *public holiday* calendars so their events can be hidden from
 * YAAZH displays (item 20). Display-only: nothing is deleted, and user-owned
 * Google calendars (personal events, birthdays, meetings) are never matched.
 *
 * Classification is deliberately conservative — a calendar is hidden only when
 * there is a strong signal:
 *  1. The account/calendar id contains Google's holiday group id
 *     ("holiday@group.v.calendar.google.com"), or
 *  2. The display name is a Google-style holiday calendar name
 *     ("Holidays in ...", "... holiday calendar") on a Google account.
 *
 * If neither signal is present the calendar is kept visible rather than risk
 * hiding user data.
 */
object GoogleHolidayCalendarClassifier {

    private val HOLIDAY_GROUP_MARKERS = listOf(
        "holiday@group.v.calendar.google.com",
        "#holiday@"
    )

    private val HOLIDAY_NAME_PATTERNS = listOf(
        Regex("(?i)^holidays?\\s+in\\s+.+"),
        Regex("(?i)holiday calendar\\s*$"),
        Regex("(?i)^regional holidays?\\b")
    )

    fun isGooglePublicHolidayCalendar(calendar: CalendarEntity): Boolean {
        return isGooglePublicHolidayCalendar(
            displayName = calendar.caldavDisplayName.ifEmpty { calendar.title },
            accountName = calendar.caldavEmail
        )
    }

    fun isGooglePublicHolidayCalendar(displayName: String, accountName: String): Boolean {
        val email = accountName.trim().lowercase()
        if (HOLIDAY_GROUP_MARKERS.any { email.contains(it) }) {
            return true
        }
        val isGoogleAccount = email.contains("google") || email.contains("@gmail")
        if (!isGoogleAccount) {
            return false
        }
        val name = displayName.trim()
        return HOLIDAY_NAME_PATTERNS.any { it.containsMatchIn(name) }
    }

    /** Local calendar ids whose events must be hidden from YAAZH displays. */
    fun hiddenCalendarIds(calendars: List<CalendarEntity>): Set<Long> {
        return calendars.filter { isGooglePublicHolidayCalendar(it) }
            .mapNotNull { it.id }
            .toSet()
    }
}
