package org.fossify.calendar.tamil.engine

import org.fossify.calendar.tamil.models.CityLocation
import org.fossify.calendar.tamil.models.TimeWindow
import org.joda.time.DateTime
import org.joda.time.DateTimeZone
import org.joda.time.LocalDate

object TamilFormatter {
    private const val MINUTES_PER_HOUR = 60
    private const val NOON_HOUR = 12
    private const val MAX_SEARCH_DAYS = 370

    fun formatMinutesOfDay(minutesFromMidnight: Int, use24Hour: Boolean): String {
        val total = minutesFromMidnight.coerceIn(0, 1439)
        val h24 = total / MINUTES_PER_HOUR
        val m = total % MINUTES_PER_HOUR
        return if (use24Hour) {
            "%02d:%02d".format(h24, m)
        } else {
            val amPm = if (h24 < NOON_HOUR) "AM" else "PM"
            val h12 = when {
                h24 == 0 -> NOON_HOUR
                h24 > NOON_HOUR -> h24 - NOON_HOUR
                else -> h24
            }
            "%02d:%02d %s".format(h12, m, amPm)
        }
    }

    fun formatWindow(window: TimeWindow, use24Hour: Boolean): String {
        return "${formatMinutesOfDay(window.startMinutes, use24Hour)} - " +
            formatMinutesOfDay(window.endMinutes, use24Hour)
    }

    fun formatEpochTime(epochSeconds: Long?, timeZoneId: String, use24Hour: Boolean): String {
        if (epochSeconds == null) return "—"
        val dt = DateTime(epochSeconds * 1000L, DateTimeZone.forID(timeZoneId))
        val pattern = if (use24Hour) "HH:mm" else "hh:mm a"
        return dt.toString(pattern)
    }

    /**
     * Converts a Tamil (gregorianAnchorYear, tamilMonthIndex 0..11, tamilDay 1..32) back to a Gregorian LocalDate.
     * Starts scanning near the approximate Sankranti date in that Tamil year and finds the exact civil day.
     */
    fun tamilToGregorian(
        tamilMonthIndex: Int,
        tamilDay: Int,
        gregorianStartYearOfTamilYear: Int,
        city: CityLocation,
    ): LocalDate? {
        // Approximate Gregorian month for Chithirai (0) = April (4), Thai (9) = Jan (next year), etc.
        val approxGregMonth = ((tamilMonthIndex + 3) % 12) + 1
        val approxGregYear = if (approxGregMonth <= 3) {
            gregorianStartYearOfTamilYear + 1
        } else {
            gregorianStartYearOfTamilYear
        }
        val anchor = LocalDate(approxGregYear, approxGregMonth, 1).minusDays(5)
        for (offset in 0..MAX_SEARCH_DAYS) {
            val candidate = anchor.plusDays(offset)
            val td = TamilDateCalculator.computeTamilDate(candidate, city)
            if (td.monthIndex == tamilMonthIndex && td.dayOfMonth == tamilDay) {
                return candidate
            }
        }
        return null
    }
}
