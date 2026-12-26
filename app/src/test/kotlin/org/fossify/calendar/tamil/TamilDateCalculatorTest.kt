package org.fossify.calendar.tamil

import com.google.common.truth.Truth.assertThat
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.engine.TamilDateCalculator
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.models.CityLocation
import org.joda.time.LocalDate
import org.junit.Test

class TamilDateCalculatorTest {
    private val chennai = CityRepository.DEFAULT_CHENNAI
    private val toronto = CityLocation(
        id = "toronto",
        nameTa = "டொராண்டோ",
        nameEn = "Toronto",
        region = "Canada",
        latitude = 43.6532,
        longitude = -79.3832,
        timeZoneId = "America/Toronto"
    )

    @Test
    fun `verified Thai 1 Pongal dates 2024 to 2028 match Thirukanitha sunset rule in Chennai`() {
        val expectedThai1 = listOf(
            LocalDate(2024, 1, 15),
            LocalDate(2025, 1, 14),
            LocalDate(2026, 1, 14),
            LocalDate(2027, 1, 15),
            LocalDate(2028, 1, 15)
        )
        for (date in expectedThai1) {
            val prev = TamilDateCalculator.computeTamilDate(date.minusDays(1), chennai)
            val curr = TamilDateCalculator.computeTamilDate(date, chennai)
            assertThat(prev.month.en).isEqualTo("Margazhi")
            assertThat(curr.month.en).isEqualTo("Thai")
            assertThat(curr.dayOfMonth).isEqualTo(1)
        }
    }

    @Test
    fun `verified Chithirai 1 Tamil Puthandu and 60 year cycle 2024 to 2028`() {
        val expectedPuthandu = listOf(
            LocalDate(2024, 4, 14) to "Krodhi",
            LocalDate(2025, 4, 14) to "Visuvavasu",
            LocalDate(2026, 4, 14) to "Parabhava",
            LocalDate(2027, 4, 14) to "Plavanga",
            LocalDate(2028, 4, 14) to "Keelaka"
        )
        for ((date, expectedYearEn) in expectedPuthandu) {
            val prev = TamilDateCalculator.computeTamilDate(date.minusDays(1), chennai)
            val curr = TamilDateCalculator.computeTamilDate(date, chennai)
            assertThat(prev.month.en).isEqualTo("Panguni")
            assertThat(curr.month.en).isEqualTo("Chithirai")
            assertThat(curr.dayOfMonth).isEqualTo(1)
            assertThat(curr.tamilYear.en).isEqualTo(expectedYearEn)
        }
    }

    @Test
    fun `all days in 2026 progress sequentially with valid Tamil month lengths`() {
        var current = LocalDate(2026, 1, 1)
        val end = LocalDate(2026, 12, 31)
        var prev = TamilDateCalculator.computeTamilDate(current, chennai)
        current = current.plusDays(1)
        while (!current.isAfter(end)) {
            val next = TamilDateCalculator.computeTamilDate(current, chennai)
            if (next.monthIndex == prev.monthIndex) {
                assertThat(next.dayOfMonth).isEqualTo(prev.dayOfMonth + 1)
                assertThat(next.dayOfMonth).isAtMost(32)
            } else {
                assertThat(next.monthIndex).isEqualTo((prev.monthIndex + 1) % 12)
                assertThat(next.dayOfMonth).isEqualTo(1)
                assertThat(prev.dayOfMonth).isAtLeast(29)
            }
            prev = next
            current = current.plusDays(1)
        }
    }

    @Test
    fun `reverse Tamil to Gregorian converter round-trips across all 12 months`() {
        for (monthIdx in 0..11) {
            val greg = TamilFormatter.tamilToGregorian(monthIdx, 10, 2026, chennai)
            assertThat(greg).isNotNull()
            val roundTrip = TamilDateCalculator.computeTamilDate(greg!!, chennai)
            assertThat(roundTrip.monthIndex).isEqualTo(monthIdx)
            assertThat(roundTrip.dayOfMonth).isEqualTo(10)
        }
    }

    @Test
    fun `diaspora timezone adjusts Sankranti sunset boundary accurately`() {
        // 2026-01-14 Makara Sankranti is ~15:00 IST (~04:30 AM EST on Jan 14 in Toronto -> before sunset too)
        // 2027-01-14 Makara Sankranti is ~21:09 IST (~10:39 AM EST on Jan 14 in Toronto -> BEFORE sunset in Toronto!)
        val jan14Toronto = TamilDateCalculator.computeTamilDate(LocalDate(2027, 1, 14), toronto)
        val jan14Chennai = TamilDateCalculator.computeTamilDate(LocalDate(2027, 1, 14), chennai)
        assertThat(jan14Chennai.month.en).isEqualTo("Margazhi")
        assertThat(jan14Toronto.month.en).isEqualTo("Thai")
        assertThat(jan14Toronto.dayOfMonth).isEqualTo(1)
    }
}
