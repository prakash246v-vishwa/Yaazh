package org.fossify.calendar.tamil.ui

import android.content.Context
import android.content.Intent
import org.fossify.calendar.extensions.config
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.models.TamilDayInfo
import org.joda.time.LocalDate

/**
 * Formats a clean bilingual YAAZH Panchangam summary card and opens the Android Share Sheet.
 */
internal object YaazhPanchangamShareHelper {
    fun shareDaySummary(
        context: Context,
        date: LocalDate,
        info: TamilDayInfo,
    ) {
        val mode = context.config.tamilLanguageMode
        val use24h = context.config.use24HourFormat
        val td = info.tamilDate
        val p = info.panchangam
        val gregMonth = YaazhLabels.gregorianMonth(context, date.monthOfYear)
        val tithi = YaazhThemeHelper.formatBilingual(context, p.tithi.name)
        val paksha = YaazhThemeHelper.formatBilingual(context, p.paksha)
        val nak = YaazhThemeHelper.formatBilingual(context, p.nakshatra.name)
        val nalla = "${TamilFormatter.formatWindow(p.nallaNeramMorning, use24h)}, " +
            TamilFormatter.formatWindow(p.nallaNeramEvening, use24h)
        val rahu = TamilFormatter.formatWindow(p.rahuKalam, use24h)
        val sunrise = TamilFormatter.formatMinutesOfDay(p.sunriseMinutes, use24h)
        val sunset = TamilFormatter.formatMinutesOfDay(p.sunsetMinutes, use24h)
        val specials = info.observances.joinToString(", ") { it.title.format(mode) }

        val text = buildString {
            appendLine("✦ யாழ் / YAAZH — ${YaazhLabels.pickCompact(context, "இன்றைய பஞ்சாங்கம்", "Daily Panchangam")}")
            appendLine("📅 $gregMonth ${date.dayOfMonth}, ${date.year} (${td.weekday.format(mode)})")
            appendLine("🪷 ${td.tamilYear.format(mode)} • ${td.month.format(mode)} ${td.dayOfMonth}")
            if (info.isSubhaMuhurtham) {
                appendLine("💍 ${YaazhLabels.pickCompact(context, "சுப முகூர்த்த தினம்", "Subha Muhurtham Day")}")
            }
            if (specials.isNotBlank()) {
                appendLine("🎉 $specials")
            }
            appendLine("🌙 ${YaazhLabels.pickCompact(context, "திதி", "Tithi")}: $paksha - $tithi")
            appendLine("⭐ ${YaazhLabels.pickCompact(context, "நட்சத்திரம்", "Nakshatra")}: $nak (P${p.nakshatraPadam})")
            appendLine("☀ $sunrise – $sunset")
            appendLine("✨ ${YaazhLabels.pickCompact(context, "நல்ல நேரம்", "Nalla Neram")}: $nalla")
            appendLine("⏳ ${YaazhLabels.pickCompact(context, "ராகு காலம்", "Rahu Kalam")}: $rahu")
        }.trim()

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooserTitle = YaazhLabels.pickCompact(context, "பஞ்சாங்கம் பகிர்க", "Share Panchangam")
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }
}
