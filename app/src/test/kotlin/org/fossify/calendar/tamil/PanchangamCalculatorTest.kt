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
        assertThat(info.rahuKalam.startMinutes).isAtLeast(360)
        assertThat(info.rahuKalam.endMinutes).isAtMost(1080)
        assertThat(info.yamagandam.startMinutes).isAtLeast(360)
        assertThat(info.kuligai.startMinutes).isAtLeast(360)
        assertThat(info.rahuKalam.endMinutes - info.rahuKalam.startMinutes).isEqualTo(90)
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
        // Friday 2026-12-25: Rahu is 10:30 AM - 12:00 PM (630..720), Yama is 3:00 PM - 4:30 PM (900..990).
        val friday = PanchangamCalculator.computePanchangam(LocalDate(2026, 12, 25), chennai)
        assertThat(friday.rahuKalam.startMinutes).isEqualTo(630)
        assertThat(friday.rahuKalam.endMinutes).isEqualTo(720)
        assertThat(friday.yamagandam.startMinutes).isEqualTo(900)
        assertThat(friday.yamagandam.endMinutes).isEqualTo(990)
        // Tuesday 2026-12-22: Rahu is 3:00 PM - 4:30 PM (900..990), Yama is 9:00 AM - 10:30 AM (540..630).
        val tuesday = PanchangamCalculator.computePanchangam(LocalDate(2026, 12, 22), chennai)
        assertThat(tuesday.rahuKalam.startMinutes).isEqualTo(900)
        assertThat(tuesday.rahuKalam.endMinutes).isEqualTo(990)
        assertThat(tuesday.yamagandam.startMinutes).isEqualTo(540)
        assertThat(tuesday.yamagandam.endMinutes).isEqualTo(630)
    }

    @Test
    fun `daytime windows match spec octant table for all seven weekdays`() {
        // Standard Tamil calendar 6:00 AM - 6:00 PM (90-min octants): weekday -> Rahu, Yamagandam, Kuligai.
        // 2026-12-21 (Mon) .. 2026-12-27 (Sun) covers every weekday.
        val expected = listOf(
            Triple(2, 4, 6), // Monday:    Rahu 7:30-9:00, Yama 10:30-12:00, Kuligai 1:30-3:00
            Triple(7, 3, 5), // Tuesday:   Rahu 3:00-4:30, Yama 9:00-10:30,  Kuligai 12:00-1:30
            Triple(5, 2, 4), // Wednesday: Rahu 12:00-1:30, Yama 7:30-9:00,  Kuligai 10:30-12:00
            Triple(6, 1, 3), // Thursday:  Rahu 1:30-3:00, Yama 6:00-7:30,   Kuligai 9:00-10:30
            Triple(4, 7, 2), // Friday:    Rahu 10:30-12:00, Yama 3:00-4:30, Kuligai 7:30-9:00
            Triple(3, 6, 1), // Saturday:  Rahu 9:00-10:30, Yama 1:30-3:00,  Kuligai 6:00-7:30
            Triple(8, 5, 7)  // Sunday:    Rahu 4:30-6:00, Yama 12:00-1:30, Kuligai 3:00-4:30
        )
        expected.forEachIndexed { index, (rahuOct, yamaOct, kuligaiOct) ->
            val date = LocalDate(2026, 12, 21 + index)
            val info = PanchangamCalculator.computePanchangam(date, chennai)
            fun expectedStart(octant: Int) = 360 + (octant - 1) * 90
            assertThat(info.rahuKalam.startMinutes).isEqualTo(expectedStart(rahuOct))
            assertThat(info.rahuKalam.endMinutes).isEqualTo(expectedStart(rahuOct) + 90)
            assertThat(info.yamagandam.startMinutes).isEqualTo(expectedStart(yamaOct))
            assertThat(info.yamagandam.endMinutes).isEqualTo(expectedStart(yamaOct) + 90)
            assertThat(info.kuligai.startMinutes).isEqualTo(expectedStart(kuligaiOct))
            assertThat(info.kuligai.endMinutes).isEqualTo(expectedStart(kuligaiOct) + 90)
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
            assertThat(info.rahuKalam.startMinutes).isAtLeast(360)
            assertThat(info.rahuKalam.endMinutes).isAtMost(1080)
            assertThat(info.yamagandam.startMinutes).isAtLeast(360)
            assertThat(info.yamagandam.endMinutes).isAtMost(1080)
            assertThat(info.kuligai.startMinutes).isAtLeast(360)
            assertThat(info.kuligai.endMinutes).isAtMost(1080)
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
            listOf(info.rahuKalam, info.yamagandam, info.kuligai).forEach { window ->
                assertThat(window.startMinutes).isAtLeast(360)
                assertThat(window.endMinutes).isAtMost(1080)
                assertThat(window.endMinutes - window.startMinutes).isEqualTo(90)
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
        assertThat(aucklandInfo.rahuKalam.startMinutes).isEqualTo(chennaiInfo.rahuKalam.startMinutes)
        assertThat(aucklandInfo.yamagandam.startMinutes).isEqualTo(chennaiInfo.yamagandam.startMinutes)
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
