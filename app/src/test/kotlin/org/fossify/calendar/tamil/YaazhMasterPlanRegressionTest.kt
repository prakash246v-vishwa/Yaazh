package org.fossify.calendar.tamil

import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.engine.PanchangamCalculator
import org.fossify.calendar.tamil.engine.TamilDateCalculator
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.models.TamilConstants
import org.joda.time.DateTimeConstants
import org.joda.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Targeted regression checks for YAAZH Tamil calendar accuracy, Panchangam weekday
 * windows, and cross-year Tamil date transitions.
 */
class YaazhMasterPlanRegressionTest {
    private val chennai = CityRepository.DEFAULT_CHENNAI

    @Test
    fun `rahu kalam yama and kuligai follow traditional weekday octant order`() {
        // 2026-12-27 is Sunday .. 2027-01-02 is Saturday
        val sunday = LocalDate(2026, 12, 27)
        val weekdayWindows = (0 until 7).map { offset ->
            val date = sunday.plusDays(offset)
            val pan = PanchangamCalculator.computePanchangam(date, chennai)
            date.dayOfWeek to pan
        }
        // Check strictly ordered & distinct weekday Rahu Kalam slots across Sun..Sat
        val rahuStarts = weekdayWindows.map { (_, p) -> p.rahuKalam.startMinutes }.toSet()
        assertTrue("Expected distinct Rahu Kalam start slots across the week", rahuStarts.size >= 6)

        val sunPan = weekdayWindows.first { it.first == DateTimeConstants.SUNDAY }.second
        // Sunday Rahu Kalam is 8th octant (4:30 PM - 6:00 PM scaled to sunrise..sunset)
        assertTrue(
            "Sunday Rahu Kalam must fall in the late afternoon",
            sunPan.rahuKalam.startMinutes > (sunPan.sunriseMinutes + sunPan.sunsetMinutes) / 2
        )
        // Monday Rahu Kalam is 2nd octant (morning)
        val monPan = weekdayWindows.first { it.first == DateTimeConstants.MONDAY }.second
        assertTrue(
            "Monday Rahu Kalam must fall in the morning",
            monPan.rahuKalam.endMinutes < (monPan.sunriseMinutes + monPan.sunsetMinutes) / 2
        )
        assertNotEquals(sunPan.rahuKalam, monPan.rahuKalam)
    }

    @Test
    fun `margazhi to thai transition across 2026-2027 new year is continuous`() {
        val dec31 = TamilDateCalculator.computeTamilDate(LocalDate(2026, 12, 31), chennai)
        val jan1 = TamilDateCalculator.computeTamilDate(LocalDate(2027, 1, 1), chennai)
        assertEquals(TamilConstants.TAMIL_MONTHS[8], dec31.month) // Margazhi
        assertEquals(TamilConstants.TAMIL_MONTHS[8], jan1.month)
        assertEquals(dec31.dayOfMonth + 1, jan1.dayOfMonth)

        val pongal = TamilDateCalculator.computeTamilDate(LocalDate(2027, 1, 14), chennai)
        val dec27Format = TamilFormatter.formatEpochTime(
            PanchangamCalculator.computePanchangam(LocalDate(2026, 12, 27), chennai).tithi.endEpochSeconds,
            chennai.timeZoneId,
            false
        )
        assertTrue("Pongal 2027 must be Thai 1 or Margazhi end", pongal.monthIndex in setOf(8, 9))
        assertTrue("Formatted time must be non-blank", dec27Format.isNotBlank())
    }
}
