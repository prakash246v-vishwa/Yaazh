package org.fossify.calendar.tamil

import com.google.common.truth.Truth.assertThat
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.engine.PanchangamCalculator
import org.joda.time.LocalDate
import org.junit.Test

class PanchangamCalculatorTest {
    private val chennai = CityRepository.DEFAULT_CHENNAI

    @Test
    fun `sunrise sunset and daytime segments are within valid Chennai bounds`() {
        val info = PanchangamCalculator.computePanchangam(LocalDate(2026, 4, 14), chennai)
        // Chennai sunrise in April ~ 5:45-6:10 AM (345..370 min), sunset ~ 6:15-6:35 PM (1095..1115 min)
        assertThat(info.sunriseMinutes).isIn(330..390)
        assertThat(info.sunsetMinutes).isIn(1080..1140)
        assertThat(info.rahuKalam.startMinutes).isAtLeast(info.sunriseMinutes)
        assertThat(info.rahuKalam.endMinutes).isAtMost(info.sunsetMinutes)
        assertThat(info.yamagandam.startMinutes).isAtLeast(info.sunriseMinutes)
        assertThat(info.kuligai.startMinutes).isAtLeast(info.sunriseMinutes)
        val aprilSlot = (info.sunsetMinutes - info.sunriseMinutes) / 8
        assertThat(info.rahuKalam.endMinutes - info.rahuKalam.startMinutes)
            .isWithin(1).of(aprilSlot)
    }

    @Test
    fun `known 2026 lunar festival Panchangam limbs match expected Tithi and Nakshatra`() {
        // 2026-02-01 Thaipusam -> Poosam (index 7) / Pournami (index 14)
        val thaipusam = PanchangamCalculator.computePanchangam(LocalDate(2026, 2, 1), chennai)
        assertThat(thaipusam.tithi.name.en).isEqualTo("Pournami")
        assertThat(thaipusam.isPournami).isTrue()
        assertThat(thaipusam.nakshatra.name.en).isEqualTo("Poosam")

        // 2026-11-08 Deepavali -> Krishna Chaturdashi (index 28) at sunrise
        val deepavali = PanchangamCalculator.computePanchangam(LocalDate(2026, 11, 8), chennai)
        assertThat(deepavali.tithi.index).isEqualTo(28)
        assertThat(deepavali.tithi.name.en).isEqualTo("Chaturdashi")

        // 2026-11-24 Karthigai Deepam -> Krithigai / Pournami
        val karthigai = PanchangamCalculator.computePanchangam(LocalDate(2026, 11, 24), chennai)
        assertThat(karthigai.isPournami).isTrue()
        assertThat(karthigai.nakshatra.name.en).isEqualTo("Krithigai")
    }

    @Test
    fun `rahu and yamagandam follow Tamil weekday octant mapping`() {
        // Friday 2026-12-25: Rahu is the 4th segment, Yama is the 7th segment.
        // Unfloored boundaries relative to the actual sunrise/sunset of the day.
        val friday = PanchangamCalculator.computePanchangam(LocalDate(2026, 12, 25), chennai)
        val fridaySlot = (friday.sunsetMinutes - friday.sunriseMinutes) / 8.0
        assertThat(friday.rahuKalam.startMinutes)
            .isWithin(2).of(friday.sunriseMinutes + (3 * fridaySlot).toInt())
        assertThat(friday.yamagandam.startMinutes)
            .isWithin(2).of(friday.sunriseMinutes + (6 * fridaySlot).toInt())
        // Tuesday 2026-12-22: Rahu is the 7th segment, Yama is the 3rd segment.
        val tuesday = PanchangamCalculator.computePanchangam(LocalDate(2026, 12, 22), chennai)
        val tuesdaySlot = (tuesday.sunsetMinutes - tuesday.sunriseMinutes) / 8.0
        assertThat(tuesday.rahuKalam.startMinutes)
            .isWithin(2).of(tuesday.sunriseMinutes + (6 * tuesdaySlot).toInt())
        assertThat(tuesday.yamagandam.startMinutes)
            .isWithin(2).of(tuesday.sunriseMinutes + (2 * tuesdaySlot).toInt())
    }

    @Test
    fun `daytime windows match spec octant table for all seven weekdays`() {
        // Spec table (1-based): weekday -> Rahu, Yamagandam, Kuligai octants.
        // 2026-12-21 (Mon) .. 2026-12-27 (Sun) covers every weekday.
        val expected = listOf(
            Triple(2, 4, 6), // Monday
            Triple(7, 3, 5), // Tuesday
            Triple(5, 2, 4), // Wednesday
            Triple(6, 1, 3), // Thursday
            Triple(4, 7, 2), // Friday
            Triple(3, 6, 1), // Saturday
            Triple(8, 5, 7) // Sunday
        )
        expected.forEachIndexed { index, (rahuOct, yamaOct, kuligaiOct) ->
            val date = LocalDate(2026, 12, 21 + index)
            val info = PanchangamCalculator.computePanchangam(date, chennai)
            val slot = (info.sunsetMinutes - info.sunriseMinutes) / 8.0
            fun expectedStart(octant: Int) = info.sunriseMinutes + ((octant - 1) * slot).toInt()
            assertThat(info.rahuKalam.startMinutes).isWithin(2).of(expectedStart(rahuOct))
            assertThat(info.yamagandam.startMinutes).isWithin(2).of(expectedStart(yamaOct))
            assertThat(info.kuligai.startMinutes).isWithin(2).of(expectedStart(kuligaiOct))
            // Full segment duration (no flooring shrinkage): within a minute of one slot.
            assertThat(info.rahuKalam.endMinutes - info.rahuKalam.startMinutes)
                .isWithin(1).of(slot.toInt())
            assertThat(info.yamagandam.endMinutes - info.yamagandam.startMinutes)
                .isWithin(1).of(slot.toInt())
            assertThat(info.kuligai.endMinutes - info.kuligai.startMinutes)
                .isWithin(1).of(slot.toInt())
        }
    }

    @Test
    fun `daytime windows handle leap day and year boundaries`() {
        listOf(
            LocalDate(2028, 2, 29),
            LocalDate(2026, 12, 31),
            LocalDate(2027, 1, 1)
        ).forEach { date ->
            val info = PanchangamCalculator.computePanchangam(date, chennai)
            assertThat(info.rahuKalam.startMinutes).isAtLeast(info.sunriseMinutes)
            assertThat(info.rahuKalam.endMinutes).isAtMost(info.sunsetMinutes)
            assertThat(info.yamagandam.startMinutes).isAtLeast(info.sunriseMinutes)
            assertThat(info.yamagandam.endMinutes).isAtMost(info.sunsetMinutes)
            assertThat(info.kuligai.startMinutes).isAtLeast(info.sunriseMinutes)
            assertThat(info.kuligai.endMinutes).isAtMost(info.sunsetMinutes)
        }
    }

    @Test
    fun `full year sweep keeps every limb in range and daytime windows ordered`() {
        var date = LocalDate(2026, 1, 1)
        val end = LocalDate(2026, 12, 31)
        while (!date.isAfter(end)) {
            val info = PanchangamCalculator.computePanchangam(date, chennai)
            assertThat(info.tithi.index).isIn(0..29)
            assertThat(info.nakshatra.index).isIn(0..26)
            assertThat(info.yogam.index).isIn(0..26)
            assertThat(info.karanam.index).isIn(0..59)
            assertThat(info.sunriseMinutes).isLessThan(info.sunsetMinutes)
            val slot = (info.sunsetMinutes - info.sunriseMinutes) / 8
            listOf(info.rahuKalam, info.yamagandam, info.kuligai).forEach { window ->
                assertThat(window.startMinutes).isAtLeast(info.sunriseMinutes)
                assertThat(window.endMinutes).isAtMost(info.sunsetMinutes)
                assertThat(window.endMinutes - window.startMinutes).isWithin(1).of(slot)
            }
            date = date.plusDays(1)
        }
    }

    @Test
    fun `tamil date advances by exactly one day across a full year`() {
        var date = LocalDate(2026, 1, 1)
        var previous = org.fossify.calendar.tamil.engine.TamilDateCalculator.computeTamilDate(date, chennai)
        assertThat(previous.monthIndex).isIn(0..11)
        assertThat(previous.dayOfMonth).isAtLeast(1)
        repeat(364) {
            date = date.plusDays(1)
            val current = org.fossify.calendar.tamil.engine.TamilDateCalculator.computeTamilDate(date, chennai)
            val sameMonthNextDay = current.monthIndex == previous.monthIndex &&
                current.dayOfMonth == previous.dayOfMonth + 1
            val monthRollover = current.dayOfMonth == 1 &&
                current.monthIndex == (previous.monthIndex + 1) % 12
            assertThat(sameMonthNextDay || monthRollover).isTrue()
            previous = current
        }
    }

    @Test
    fun `different timezone location shifts sunrise and windows accordingly`() {
        val auckland = org.fossify.calendar.tamil.models.CityLocation(
            id = "auckland-test",
            nameTa = "Auckland",
            nameEn = "Auckland",
            region = "NZ",
            latitude = -36.8485,
            longitude = 174.7633,
            timeZoneId = "Pacific/Auckland"
        )
        val date = LocalDate(2026, 6, 15)
        val chennaiInfo = PanchangamCalculator.computePanchangam(date, chennai)
        val aucklandInfo = PanchangamCalculator.computePanchangam(date, auckland)
        assertThat(aucklandInfo.sunriseMinutes).isNotEqualTo(chennaiInfo.sunriseMinutes)
        assertThat(aucklandInfo.rahuKalam.startMinutes).isAtLeast(aucklandInfo.sunriseMinutes)
        assertThat(aucklandInfo.rahuKalam.endMinutes).isAtMost(aucklandInfo.sunsetMinutes)
        assertThat(aucklandInfo.yamagandam.startMinutes).isAtLeast(aucklandInfo.sunriseMinutes)
        assertThat(aucklandInfo.kuligai.endMinutes).isAtMost(aucklandInfo.sunsetMinutes)
    }

    @Test
    fun `limb transition end timestamps occur after sunrise`() {
        val info = PanchangamCalculator.computePanchangam(LocalDate(2027, 1, 17), chennai)
        assertThat(info.nakshatraPadam).isIn(1..4)
        info.tithi.endEpochSeconds?.let { assertThat(it).isGreaterThan(info.sunriseEpochSeconds) }
        info.nakshatra.endEpochSeconds?.let { assertThat(it).isGreaterThan(info.sunriseEpochSeconds) }
        info.yogam.endEpochSeconds?.let { assertThat(it).isGreaterThan(info.sunriseEpochSeconds) }
    }
}
