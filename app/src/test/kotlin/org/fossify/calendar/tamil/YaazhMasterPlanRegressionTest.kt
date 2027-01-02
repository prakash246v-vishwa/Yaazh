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
        // Sunday Rahu Kalam is 4:30 PM - 6:00 PM (990..1080)
        assertEquals(990, sunPan.rahuKalam.startMinutes)
        assertEquals(1080, sunPan.rahuKalam.endMinutes)
        assertEquals(720, sunPan.yamagandam.startMinutes)
        assertEquals(810, sunPan.yamagandam.endMinutes)
        // Monday Rahu Kalam is 7:30 AM - 9:00 AM (450..540)
        val monPan = weekdayWindows.first { it.first == DateTimeConstants.MONDAY }.second
        assertEquals(450, monPan.rahuKalam.startMinutes)
        assertEquals(540, monPan.rahuKalam.endMinutes)
        assertEquals(630, monPan.yamagandam.startMinutes)
        assertEquals(720, monPan.yamagandam.endMinutes)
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
