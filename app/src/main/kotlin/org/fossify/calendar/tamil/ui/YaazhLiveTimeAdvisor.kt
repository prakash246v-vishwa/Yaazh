@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.ui

import android.content.Context
import org.fossify.calendar.extensions.config
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.models.PanchangamInfo
import org.fossify.calendar.tamil.models.TimeWindow
import java.util.Calendar

/**
 * Pure offline advisor determining whether the current local time falls inside
 * Nalla Neram, Gowri Nalla Neram, Rahu Kalam, Yamagandam, Kuligai, or the active Hora,
 * along with the next upcoming auspicious Nalla Neram window.
 */
internal object YaazhLiveTimeAdvisor {
    enum class StatusKind {
        AUSPICIOUS,
        CAUTION,
        NEUTRAL,
    }

    data class LiveAdvice(
        val kind: StatusKind,
        val headline: String,
        val detail: String,
        val compactChip: String,
    )

    private data class WindowSpec(
        val window: TimeWindow,
        val kind: StatusKind,
        val headTa: String,
        val headEn: String,
        val chipTa: String,
        val chipEn: String,
    )

    private val CHALDEAN_ORDER = listOf(
        Pair("சூரிய ஓரை", "Sun Hora") to false,
        Pair("சுக்கிர ஓரை", "Venus Hora") to true,
        Pair("புதன் ஓரை", "Mercury Hora") to true,
        Pair("சந்திர ஓரை", "Moon Hora") to true,
        Pair("சனி ஓரை", "Saturn Hora") to false,
        Pair("குரு ஓரை", "Jupiter Hora") to true,
        Pair("செவ்வாய் ஓரை", "Mars Hora") to false
    )

    private val DAY_LORD_INDEX = mapOf(
        Calendar.SUNDAY to 0,
        Calendar.MONDAY to 3,
        Calendar.TUESDAY to 6,
        Calendar.WEDNESDAY to 2,
        Calendar.THURSDAY to 5,
        Calendar.FRIDAY to 1,
        Calendar.SATURDAY to 4
    )

    fun evaluate(
        context: Context,
        panchangam: PanchangamInfo,
        minuteOfDay: Int = currentMinuteOfDay(),
        calendarDayOfWeek: Int = Calendar.getInstance().get(Calendar.DAY_OF_WEEK),
    ): LiveAdvice {
        return evaluateRaw(
            isTamilPrimary = context.config.tamilLanguageMode != 1,
            panchangam = panchangam,
            minuteOfDay = minuteOfDay,
            calendarDayOfWeek = calendarDayOfWeek,
            use24h = context.config.use24HourFormat
        )
    }

    fun evaluateRaw(
        isTamilPrimary: Boolean,
        panchangam: PanchangamInfo,
        minuteOfDay: Int,
        calendarDayOfWeek: Int,
        use24h: Boolean,
    ): LiveAdvice {
        fun pick(ta: String, en: String): String = if (isTamilPrimary) ta else en
        val horaLabel = currentHoraLabel(isTamilPrimary, panchangam.sunriseMinutes, minuteOfDay, calendarDayOfWeek)
        val nextGoodStr = nextGoodWindow(panchangam, minuteOfDay)?.let { TamilFormatter.formatWindow(it, use24h) }
        val activeSpec = windowSpecs(panchangam).firstOrNull { inWindow(it.window, minuteOfDay) }
        if (activeSpec != null) {
            return formatActiveWindow(activeSpec, isTamilPrimary, minuteOfDay, horaLabel, nextGoodStr)
        }
        val (namePair, isSubhaHora) = horaEntry(panchangam.sunriseMinutes, minuteOfDay, calendarDayOfWeek)
        val horaName = pick(namePair.first, namePair.second)
        val subhaTag = if (isSubhaHora) {
            pick("சுப ஓரை", "Auspicious Hora")
        } else {
            pick("சாதாரண ஓரை", "Planetary Hora")
        }
        return LiveAdvice(
            kind = if (isSubhaHora) StatusKind.AUSPICIOUS else StatusKind.NEUTRAL,
            headline = "$horaName • $subhaTag",
            detail = nextGoodStr?.let { "${pick("அடுத்த நல்ல நேரம்", "Next Nalla Neram")}: $it" } ?: horaName,
            compactChip = if (isSubhaHora) "✦ $horaName" else horaName
        )
    }

    private fun formatActiveWindow(
        spec: WindowSpec,
        isTamilPrimary: Boolean,
        minuteOfDay: Int,
        horaLabel: String,
        nextGoodStr: String?,
    ): LiveAdvice {
        val mins = (spec.window.endMinutes - minuteOfDay).coerceAtLeast(1)
        val left = if (isTamilPrimary) "இன்னும் $mins நிமி." else "${mins}m left"
        val detail = if (spec.kind == StatusKind.CAUTION) {
            buildString {
                append(left)
                if (nextGoodStr != null) {
                    val label = if (isTamilPrimary) "அடுத்த நல்ல நேரம்" else "Next Good"
                    append(" • $label: $nextGoodStr")
                }
            }
        } else {
            "$left • $horaLabel"
        }
        return LiveAdvice(
            kind = spec.kind,
            headline = if (isTamilPrimary) spec.headTa else spec.headEn,
            detail = detail,
            compactChip = if (isTamilPrimary) spec.chipTa else spec.chipEn
        )
    }

    private fun windowSpecs(p: PanchangamInfo): List<WindowSpec> = listOf(
        WindowSpec(
            p.rahuKalam, StatusKind.CAUTION,
            "ராகு காலம் நடப்பில்", "Rahu Kalam Active", "⚠ ராகு காலம்", "⚠ Rahu Active"
        ),
        WindowSpec(
            p.yamagandam, StatusKind.CAUTION,
            "எமகண்டம் நடப்பில்", "Yamagandam Active", "⚠ எமகண்டம்", "⚠ Yamagandam"
        ),
        WindowSpec(
            p.nallaNeramMorning, StatusKind.AUSPICIOUS,
            "நல்ல நேரம் நடப்பில் ✨", "Nalla Neram Active ✨", "✦ நல்ல நேரம்", "✦ Nalla Neram"
        ),
        WindowSpec(
            p.nallaNeramEvening, StatusKind.AUSPICIOUS,
            "மாலை நல்ல நேரம் ✨", "Evening Nalla Neram ✨", "✦ நல்ல நேரம்", "✦ Nalla Neram"
        ),
        WindowSpec(
            p.gowriMorning, StatusKind.AUSPICIOUS,
            "கௌரி நல்ல நேரம் ✨", "Gowri Nalla Neram ✨", "✦ கௌரி நேரம்", "✦ Gowri Good"
        ),
        WindowSpec(
            p.gowriEvening, StatusKind.AUSPICIOUS,
            "மாலை கௌரி நல்ல நேரம் ✨", "Evening Gowri Active ✨", "✦ கௌரி நேரம்", "✦ Gowri Good"
        ),
        WindowSpec(
            p.kuligai, StatusKind.NEUTRAL,
            "குளிகை நேரம்", "Kuligai Time", "● குளிகை", "● Kuligai"
        )
    )

    private fun currentMinuteOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    private fun inWindow(window: TimeWindow, minuteOfDay: Int): Boolean {
        return minuteOfDay in window.startMinutes until window.endMinutes
    }

    private fun nextGoodWindow(panchangam: PanchangamInfo, minuteOfDay: Int): TimeWindow? {
        return listOf(
            panchangam.nallaNeramMorning,
            panchangam.gowriMorning,
            panchangam.nallaNeramEvening,
            panchangam.gowriEvening
        ).filter { it.startMinutes > minuteOfDay }.minByOrNull { it.startMinutes }
    }

    private fun horaEntry(
        sunriseMinutes: Int,
        minuteOfDay: Int,
        calendarDayOfWeek: Int,
    ): Pair<Pair<String, String>, Boolean> {
        val minsSinceSunrise = (minuteOfDay - sunriseMinutes).let { if (it < 0) it + 1440 else it }
        val horaIndex = (minsSinceSunrise / 60).coerceIn(0, 23)
        val startLord = DAY_LORD_INDEX[calendarDayOfWeek] ?: 0
        return CHALDEAN_ORDER[(startLord + horaIndex) % CHALDEAN_ORDER.size]
    }

    private fun currentHoraLabel(
        isTamilPrimary: Boolean,
        sunriseMinutes: Int,
        minuteOfDay: Int,
        calendarDayOfWeek: Int,
    ): String {
        val (namePair, _) = horaEntry(sunriseMinutes, minuteOfDay, calendarDayOfWeek)
        return if (isTamilPrimary) namePair.first else namePair.second
    }
}
