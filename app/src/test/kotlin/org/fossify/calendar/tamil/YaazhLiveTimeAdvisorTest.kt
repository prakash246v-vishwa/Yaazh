package org.fossify.calendar.tamil

import org.fossify.calendar.tamil.models.BilingualText
import org.fossify.calendar.tamil.models.PanchangamInfo
import org.fossify.calendar.tamil.models.PanchangamLimb
import org.fossify.calendar.tamil.models.TimeWindow
import org.fossify.calendar.tamil.ui.YaazhLiveTimeAdvisor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * Verifies real-time Rahu Kalam / Nalla Neram / Hora classification & countdown math.
 */
class YaazhLiveTimeAdvisorTest {
    private val samplePanchangam = PanchangamInfo(
        sunriseMinutes = 390, // 06:30 AM
        sunsetMinutes = 1071, // 05:51 PM
        sunriseEpochSeconds = 0L,
        sunsetEpochSeconds = 0L,
        tithi = PanchangamLimb(5, BilingualText("பஞ்சமி", "Panchami"), null),
        paksha = BilingualText("தேய்பிறை", "Krishna"),
        isPournami = false,
        isAmavasai = false,
        nakshatra = PanchangamLimb(10, BilingualText("மகம்", "Magam"), null),
        nakshatraPadam = 3,
        yogam = PanchangamLimb(2, BilingualText("பிரீதி", "Preethi"), null),
        karanam = PanchangamLimb(1, BilingualText("தைதுலம்", "Taitila"), null),
        moonRasi = BilingualText("சிம்மம்", "Simmam"),
        sunRasi = BilingualText("தனுசு", "Dhanusu"),
        chandrashtamamRasi = BilingualText("மகரம்", "Magaram"),
        rahuKalam = TimeWindow(475, 560), // 07:55 AM - 09:20 AM
        yamagandam = TimeWindow(645, 731), // 10:45 AM - 12:11 PM
        kuligai = TimeWindow(816, 901), // 01:36 PM - 03:01 PM
        nallaNeramMorning = TimeWindow(375, 435), // 06:15 AM - 07:15 AM
        nallaNeramEvening = TimeWindow(975, 1035), // 04:15 PM - 05:15 PM
        gowriMorning = TimeWindow(555, 615), // 09:15 AM - 10:15 AM
        gowriEvening = TimeWindow(1095, 1155), // 06:15 PM - 07:15 PM
        shoolam = BilingualText("கிழக்கு", "East")
    )

    @Test
    fun `detects active Rahu Kalam and predicts next Nalla or Gowri window`() {
        val advice = YaazhLiveTimeAdvisor.evaluateRaw(
            isTamilPrimary = true,
            panchangam = samplePanchangam,
            minuteOfDay = 490, // 08:10 AM
            calendarDayOfWeek = Calendar.MONDAY,
            use24h = false
        )
        assertEquals(YaazhLiveTimeAdvisor.StatusKind.CAUTION, advice.kind)
        assertTrue(advice.headline.contains("ராகு காலம்"))
        assertTrue(advice.detail.contains("70 நிமி."))
    }

    @Test
    fun `detects active Nalla Neram as auspicious`() {
        val advice = YaazhLiveTimeAdvisor.evaluateRaw(
            isTamilPrimary = false,
            panchangam = samplePanchangam,
            minuteOfDay = 400, // 06:40 AM
            calendarDayOfWeek = Calendar.MONDAY,
            use24h = false
        )
        assertEquals(YaazhLiveTimeAdvisor.StatusKind.AUSPICIOUS, advice.kind)
        assertTrue(advice.headline.contains("Nalla Neram"))
        assertTrue(advice.detail.contains("35m left"))
    }
}
