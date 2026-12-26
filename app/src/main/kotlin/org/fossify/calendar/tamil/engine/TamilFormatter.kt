package org.fossify.calendar.tamil.engine

import org.fossify.calendar.tamil.models.CityLocation
import org.fossify.calendar.tamil.models.TamilConstants
import org.fossify.calendar.tamil.models.TimeWindow
import org.joda.time.DateTime
import org.joda.time.DateTimeZone
import org.joda.time.LocalDate

object TamilFormatter {
    private const val MINUTES_PER_HOUR = 60
    private const val NOON_HOUR = 12
    private const val MAX_MINUTE_OF_DAY = 1439
    private const val MAX_SEARCH_DAYS = 370
    private const val GREG_MONTH_OFFSET = 3
    private const val LOOKBACK_DAYS = 5
    private const val DAYCODE_LEN = 8
    private const val YEAR_END = 4
    private const val MONTH_END = 6
    private const val MILLIS_PER_SECOND = 1000L

    fun parseDayCode(dayCode: String?): LocalDate? {
        if (dayCode == null || dayCode.length != DAYCODE_LEN) return null
        val year = dayCode.substring(0, YEAR_END).toIntOrNull()
        val month = dayCode.substring(YEAR_END, MONTH_END).toIntOrNull()
        val day = dayCode.substring(MONTH_END, DAYCODE_LEN).toIntOrNull()
        return if (year != null && month != null && day != null) {
            runCatching { LocalDate(year, month, day) }.getOrNull()
        } else {
            null
        }
    }

    fun formatMinutesOfDay(minutesFromMidnight: Int, use24Hour: Boolean): String {
        val total = minutesFromMidnight.coerceIn(0, MAX_MINUTE_OF_DAY)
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
        val dt = DateTime(epochSeconds * MILLIS_PER_SECOND, DateTimeZone.forID(timeZoneId))
        val pattern = if (use24Hour) "HH:mm" else "hh:mm a"
        return dt.toString(pattern)
    }

    /**
     * Converts a Tamil (gregorianAnchorYear, tamilMonthIndex 0..11, tamilDay 1..32) back to a Gregorian LocalDate.
     */
    fun tamilToGregorian(
        tamilMonthIndex: Int,
        tamilDay: Int,
        gregorianStartYearOfTamilYear: Int,
        city: CityLocation,
    ): LocalDate? {
        val approxGregMonth = ((tamilMonthIndex + GREG_MONTH_OFFSET) % TamilConstants.MONTHS_IN_YEAR) + 1
        val approxGregYear = if (approxGregMonth <= GREG_MONTH_OFFSET) {
            gregorianStartYearOfTamilYear + 1
        } else {
            gregorianStartYearOfTamilYear
        }
        val anchor = LocalDate(approxGregYear, approxGregMonth, 1).minusDays(LOOKBACK_DAYS)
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
