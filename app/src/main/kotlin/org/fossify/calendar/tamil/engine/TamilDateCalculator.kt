package org.fossify.calendar.tamil.engine

import org.fossify.calendar.tamil.astronomy.JulianDay
import org.fossify.calendar.tamil.astronomy.RiseSetCalculator
import org.fossify.calendar.tamil.astronomy.SolarCalculator
import org.fossify.calendar.tamil.models.CityLocation
import org.fossify.calendar.tamil.models.TamilConstants
import org.fossify.calendar.tamil.models.TamilDate
import org.joda.time.DateTimeZone
import org.joda.time.LocalDate
import kotlin.math.floor

/**
 * Thirukanitha (Drik) Tamil Solar Calendar converter using exact Sankranti ingress
 * and the Tamil Nadu sunset boundary rule.
 */
object TamilDateCalculator {
    private const val DEGREES_PER_SIGN = 30.0
    private const val AVG_DAYS_PER_SIGN = 30.4375
    private const val CHITHIRAI_MONTH_INDEX = 0
    private const val MAASI_OR_LATER_GREGORIAN_THRESHOLD = 4
    private const val CHITHIRAI_APPROX_GREGORIAN_DAY = 14
    private const val NOON_HOUR = 12
    private const val MILLIS_PER_MIN = 60_000
    private const val MILLIS_PER_SEC = 1000L

    fun computeTamilDate(date: LocalDate, city: CityLocation): TamilDate {
        val tz = DateTimeZone.forID(city.timeZoneId)
        val middayMillis = date.toDateTimeAtStartOfDay(tz).plusHours(NOON_HOUR).millis
        val tzOffsetMinutes = tz.getOffset(middayMillis) / MILLIS_PER_MIN

        val riseSet = RiseSetCalculator.calculate(
            year = date.year,
            month = date.monthOfYear,
            day = date.dayOfMonth,
            latitudeDeg = city.latitude,
            longitudeDeg = city.longitude,
            timeZoneOffsetMinutes = tzOffsetMinutes
        )

        val sunsetJde = JulianDay.utToJde(JulianDay.fromEpochSeconds(riseSet.sunsetEpochSeconds))
        val sunSiderealAtSunset = SolarCalculator.sunSiderealLongitudeDegrees(sunsetJde)

        // Active Tamil month at sunset determines the civil day's Tamil month under the Sunset Rule
        val activeMonthIndex = floor(sunSiderealAtSunset / DEGREES_PER_SIGN).toInt()
            .mod(TamilConstants.MONTHS_IN_YEAR)
        val targetIngressDeg = activeMonthIndex * DEGREES_PER_SIGN

        // Estimate ingress JDE (~1 day per degree behind current longitude)
        val degreesIntoMonth = sunSiderealAtSunset - targetIngressDeg
        val approxIngressJde = sunsetJde - degreesIntoMonth * (AVG_DAYS_PER_SIGN / DEGREES_PER_SIGN)
        val ingressJde = SolarCalculator.findSolarIngressJde(approxIngressJde, targetIngressDeg)
        val ingressEpochSec = JulianDay.toEpochSeconds(JulianDay.jdeToUt(ingressJde))

        // Find civil date containing ingressEpochSec in city's timezone
        val ingressLocalDate = org.joda.time.DateTime(ingressEpochSec * MILLIS_PER_SEC, tz).toLocalDate()
        val ingressDayOffsetMin = tz.getOffset(ingressEpochSec * MILLIS_PER_SEC) / MILLIS_PER_MIN
        val ingressDayRiseSet = RiseSetCalculator.calculate(
            year = ingressLocalDate.year,
            month = ingressLocalDate.monthOfYear,
            day = ingressLocalDate.dayOfMonth,
            latitudeDeg = city.latitude,
            longitudeDeg = city.longitude,
            timeZoneOffsetMinutes = ingressDayOffsetMin
        )

        // Tamil Sunset Rule: if Sankranti occurs before sunset, that civil day is Day 1;
        // otherwise Day 1 begins on the following day.
        val monthStartDate = if (ingressEpochSec <= ingressDayRiseSet.sunsetEpochSeconds) {
            ingressLocalDate
        } else {
            ingressLocalDate.plusDays(1)
        }

        val dayOfMonth = org.joda.time.Days.daysBetween(monthStartDate, date).days + 1

        // Tamil 60-year cycle advances on Chithirai 1 (mid-April)
        val tamilGregorianStartYear = when {
            activeMonthIndex == CHITHIRAI_MONTH_INDEX -> date.year
            date.monthOfYear < MAASI_OR_LATER_GREGORIAN_THRESHOLD -> date.year - 1
            date.monthOfYear == MAASI_OR_LATER_GREGORIAN_THRESHOLD &&
                activeMonthIndex > CHITHIRAI_MONTH_INDEX -> date.year - 1
            date.monthOfYear == MAASI_OR_LATER_GREGORIAN_THRESHOLD &&
                date.dayOfMonth < CHITHIRAI_APPROX_GREGORIAN_DAY -> date.year - 1
            else -> date.year
        }

        val tamilYearIndex = (tamilGregorianStartYear - TamilConstants.BASE_PRABHAVA_GREGORIAN_YEAR)
            .mod(TamilConstants.CYCLE_YEARS)
        val weekdayIndex = date.dayOfWeek - 1

        return TamilDate(
            tamilYearIndex = tamilYearIndex,
            tamilYear = TamilConstants.TAMIL_YEARS[tamilYearIndex],
            monthIndex = activeMonthIndex,
            month = TamilConstants.TAMIL_MONTHS[activeMonthIndex],
            dayOfMonth = dayOfMonth.coerceAtLeast(1),
            weekdayIndex = weekdayIndex,
            weekday = TamilConstants.TAMIL_WEEKDAYS[weekdayIndex],
            weekdayShort = TamilConstants.TAMIL_WEEKDAYS_SHORT[weekdayIndex]
        )
    }
}
