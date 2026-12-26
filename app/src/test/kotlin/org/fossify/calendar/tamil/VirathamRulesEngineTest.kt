package org.fossify.calendar.tamil

import com.google.common.truth.Truth.assertThat
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.engine.PanchangamCalculator
import org.fossify.calendar.tamil.engine.TamilDateCalculator
import org.fossify.calendar.tamil.engine.VirathamRulesEngine
import org.fossify.calendar.tamil.models.VirathamType
import org.joda.time.LocalDate
import org.junit.Test

class VirathamRulesEngineTest {
    private val chennai = CityRepository.DEFAULT_CHENNAI

    @Test
    fun `annual 2026 Viratham counts match lunar cycle cadence`() {
        var amavasaiCount = 0
        var pournamiCount = 0
        var ekadashiCount = 0
        var pradoshamCount = 0
        var sashtiCount = 0

        var date = LocalDate(2026, 1, 1)
        val end = LocalDate(2026, 12, 31)
        while (!date.isAfter(end)) {
            val td = TamilDateCalculator.computeTamilDate(date, chennai)
            val p = PanchangamCalculator.computePanchangam(date, chennai)
            val obs = VirathamRulesEngine.detectObservances(td, p)
            if (obs.any { it.virathamType == VirathamType.AMAVASAI }) amavasaiCount++
            if (obs.any { it.virathamType == VirathamType.POURNAMI }) pournamiCount++
            if (obs.any { it.virathamType == VirathamType.EKADASHI }) ekadashiCount++
            if (obs.any { it.virathamType == VirathamType.PRADOSHAM }) pradoshamCount++
            if (obs.any { it.virathamType == VirathamType.SASHTI }) sashtiCount++
            date = date.plusDays(1)
        }

        assertThat(amavasaiCount).isIn(12..14)
        assertThat(pournamiCount).isIn(12..14)
        assertThat(ekadashiCount).isIn(23..26)
        assertThat(pradoshamCount).isIn(23..26)
        assertThat(sashtiCount).isIn(11..14)
    }

    @Test
    fun `solar fixed festivals detected on expected Tamil days`() {
        val pongalDate = LocalDate(2027, 1, 15)
        val td = TamilDateCalculator.computeTamilDate(pongalDate, chennai)
        val p = PanchangamCalculator.computePanchangam(pongalDate, chennai)
        val obs = VirathamRulesEngine.detectObservances(td, p)
        assertThat(obs.any { it.id == "thai_pongal" }).isTrue()
    }
}
