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

    private val CHALDEAN_ORDER = listOf(
        Pair("சூரிய ஓரை", "Sun Hora") to false,
        Pair("சுக்கிர ஓரை", "Venus Hora") to true,
        Pair("புதன் ஓரை", "Mercury Hora") to true,
        Pair("சந்திர ஓரை", "Moon Hora") to true,
        Pair("சனி ஓரை", "Saturn Hora") to false,
        Pair("குரு ஓரை", "Jupiter Hora") to true,
        Pair("செவ்வாய் ஓரை", "Mars Hora") to false
    )

    // Mapping Calendar.SUNDAY(1)..Calendar.SATURDAY(7) to starting ruler index in CHALDEAN_ORDER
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
        val use24h = context.config.use24HourFormat
        return evaluateRaw(
            isTamilPrimary = context.config.tamilLanguageMode != 1,
            panchangam = panchangam,
            minuteOfDay = minuteOfDay,
            calendarDayOfWeek = calendarDayOfWeek,
            use24h = use24h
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
        fun remainingText(window: TimeWindow): String {
            val mins = (window.endMinutes - minuteOfDay).coerceAtLeast(1)
            return pick("இன்னும் $mins நிமி.", "${mins}m left")
        }

        val horaLabel = currentHoraLabel(isTamilPrimary, panchangam.sunriseMinutes, minuteOfDay, calendarDayOfWeek)
        val nextGood = nextGoodWindow(panchangam, minuteOfDay)
        val nextGoodStr = nextGood?.let { TamilFormatter.formatWindow(it, use24h) }

        return when {
            inWindow(panchangam.rahuKalam, minuteOfDay) -> LiveAdvice(
                kind = StatusKind.CAUTION,
                headline = pick("ராகு காலம் நடப்பில்", "Rahu Kalam Active"),
                detail = buildString {
                    append(remainingText(panchangam.rahuKalam))
                    if (nextGoodStr != null) append(" • ${pick("அடுத்த நல்ல நேரம்", "Next Good")}: $nextGoodStr")
                },
                compactChip = pick("⚠ ராகு காலம்", "⚠ Rahu Active")
            )
            inWindow(panchangam.yamagandam, minuteOfDay) -> LiveAdvice(
                kind = StatusKind.CAUTION,
                headline = pick("எமகண்டம் நடப்பில்", "Yamagandam Active"),
                detail = buildString {
                    append(remainingText(panchangam.yamagandam))
                    if (nextGoodStr != null) append(" • ${pick("அடுத்த நல்ல நேரம்", "Next Good")}: $nextGoodStr")
                },
                compactChip = pick("⚠ எமகண்டம்", "⚠ Yamagandam")
            )
            inWindow(panchangam.nallaNeramMorning, minuteOfDay) -> LiveAdvice(
                kind = StatusKind.AUSPICIOUS,
                headline = pick("நல்ல நேரம் நடப்பில் ✨", "Nalla Neram Active ✨"),
                detail = "${remainingText(panchangam.nallaNeramMorning)} • $horaLabel",
                compactChip = pick("✦ நல்ல நேரம்", "✦ Nalla Neram")
            )
            inWindow(panchangam.nallaNeramEvening, minuteOfDay) -> LiveAdvice(
                kind = StatusKind.AUSPICIOUS,
                headline = pick("மாலை நல்ல நேரம் ✨", "Evening Nalla Neram ✨"),
                detail = "${remainingText(panchangam.nallaNeramEvening)} • $horaLabel",
                compactChip = pick("✦ நல்ல நேரம்", "✦ Nalla Neram")
            )
            inWindow(panchangam.gowriMorning, minuteOfDay) -> LiveAdvice(
                kind = StatusKind.AUSPICIOUS,
                headline = pick("கௌரி நல்ல நேரம் ✨", "Gowri Nalla Neram ✨"),
                detail = "${remainingText(panchangam.gowriMorning)} • $horaLabel",
                compactChip = pick("✦ கௌரி நேரம்", "✦ Gowri Good")
            )
            inWindow(panchangam.gowriEvening, minuteOfDay) -> LiveAdvice(
                kind = StatusKind.AUSPICIOUS,
                headline = pick("மாலை கௌரி நல்ல நேரம் ✨", "Evening Gowri Active ✨"),
                detail = "${remainingText(panchangam.gowriEvening)} • $horaLabel",
                compactChip = pick("✦ கௌரி நேரம்", "✦ Gowri Good")
            )
            inWindow(panchangam.kuligai, minuteOfDay) -> LiveAdvice(
                kind = StatusKind.NEUTRAL,
                headline = pick("குளிகை நேரம்", "Kuligai Time"),
                detail = "${remainingText(panchangam.kuligai)} • $horaLabel",
                compactChip = pick("● குளிகை", "● Kuligai")
            )
            else -> {
                val (namePair, isSubhaHora) = horaEntry(panchangam.sunriseMinutes, minuteOfDay, calendarDayOfWeek)
                val horaName = pick(namePair.first, namePair.second)
                val kind = if (isSubhaHora) StatusKind.AUSPICIOUS else StatusKind.NEUTRAL
                val subhaTag = if (isSubhaHora) {
                    pick("சுப ஓரை", "Auspicious Hora")
                } else {
                    pick("சாதாரண ஓரை", "Planetary Hora")
                }
                LiveAdvice(
                    kind = kind,
                    headline = "$horaName • $subhaTag",
                    detail = if (nextGoodStr != null) {
                        "${pick("அடுத்த நல்ல நேரம்", "Next Nalla Neram")}: $nextGoodStr"
                    } else {
                        horaName
                    },
                    compactChip = if (isSubhaHora) "✦ $horaName" else horaName
                )
            }
        }
    }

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
