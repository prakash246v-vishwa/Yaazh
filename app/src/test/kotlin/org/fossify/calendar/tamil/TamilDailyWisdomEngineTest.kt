package org.fossify.calendar.tamil

import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.engine.PanchangamCalculator
import org.fossify.calendar.tamil.engine.TamilDailyWisdomEngine
import org.fossify.calendar.tamil.models.TamilConstants
import org.joda.time.DateTimeConstants
import org.joda.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TamilDailyWisdomEngineTest {
    private val chennai = CityRepository.DEFAULT_CHENNAI

    @Test
    fun `kural rotates cleanly and wraps around offset`() {
        val day = LocalDate(2027, 1, 2)
        val k1 = TamilDailyWisdomEngine.kuralForDay(day, 0)
        val k2 = TamilDailyWisdomEngine.kuralForDay(day, 1)
        val wrap = TamilDailyWisdomEngine.kuralForDay(day, TamilDailyWisdomEngine.kuralCount())
        assertNotEquals(k1.number, k2.number)
        assertEquals(k1, wrap)
        assertTrue(k1.couplet.isNotBlank())
        assertTrue(k1.meaningTa.isNotBlank())
        assertTrue(k1.meaningEn.isNotBlank())
    }

    @Test
    fun `personal rasi flags exact Chandrashtamam match and stays calm otherwise`() {
        val pan = PanchangamCalculator.computePanchangam(LocalDate(2027, 1, 2), chennai)
        val chandraIdx = TamilConstants.RASIS.indexOf(pan.chandrashtamamRasi)
        val safeIdx = (chandraIdx + 1) % TamilConstants.RASIS.size

        assertNull(TamilDailyWisdomEngine.evaluatePersonalRasi(-1, pan))
        val chandraStatus = TamilDailyWisdomEngine.evaluatePersonalRasi(chandraIdx, pan)!!
        assertTrue(chandraStatus.isChandrashtamam)
        assertTrue(chandraStatus.messageTa.contains("சந்திராஷ்டமம்"))

        val safeStatus = TamilDailyWisdomEngine.evaluatePersonalRasi(safeIdx, pan)!!
        assertFalse(safeStatus.isChandrashtamam)
    }

    @Test
    fun `planetary hora returns valid Tamil and English label across sunrise hours`() {
        val sunMorning = TamilDailyWisdomEngine.currentHora(DateTimeConstants.SUNDAY, 370)
        assertEquals("Sun Hora", sunMorning.nameEn)
        assertTrue(sunMorning.isAuspicious)

        val satMorning = TamilDailyWisdomEngine.currentHora(DateTimeConstants.SATURDAY, 370)
        assertEquals("Saturn Hora", satMorning.nameEn)
        assertFalse(satMorning.isAuspicious)
    }
}
