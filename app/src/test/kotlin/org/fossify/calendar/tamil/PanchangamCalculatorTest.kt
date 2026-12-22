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
        assertThat(info.rahuKalam.endMinutes - info.rahuKalam.startMinutes).isIn(80..100)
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
        // Friday 2026-12-25: Rahu is the 4th segment (~10:30 AM-12:00 PM), Yama is the 7th (~3:00-4:30 PM)
        val friday = PanchangamCalculator.computePanchangam(LocalDate(2026, 12, 25), chennai)
        assertThat(friday.rahuKalam.startMinutes).isIn(625..675)
        assertThat(friday.yamagandam.startMinutes).isIn(880..925)
        // Tuesday 2026-12-22: Rahu is the 7th segment (~3:00-4:30 PM), Yama is the 3rd (~9:00-10:30 AM)
        val tuesday = PanchangamCalculator.computePanchangam(LocalDate(2026, 12, 22), chennai)
        assertThat(tuesday.rahuKalam.startMinutes).isIn(875..925)
        assertThat(tuesday.yamagandam.startMinutes).isIn(535..585)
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
