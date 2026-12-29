package org.fossify.calendar.tamil.ui

import android.content.Context
import org.fossify.calendar.extensions.config
import org.fossify.calendar.helpers.SETTINGS_LANG_EASY_HYBRID
import org.fossify.calendar.helpers.SETTINGS_LANG_ENGLISH
import org.fossify.calendar.helpers.SETTINGS_LANG_PURE_TAMIL
import org.fossify.calendar.helpers.TAMIL_LANG_BILINGUAL
import org.fossify.calendar.helpers.TAMIL_LANG_ENGLISH_ONLY
import org.fossify.calendar.tamil.models.BilingualText

internal object YaazhLabels {
    private const val MINUTES_PER_HOUR = 60
    private const val MINUTES_PER_DAY = 1440
    private const val HOURS_12 = 12
    private const val MAX_HOUR_23 = 23
    private const val MAX_MINUTE_59 = 59
    private val GREGORIAN_MONTHS_TA = arrayOf(
        "ஜனவரி", "பெப்ரவரி", "மார்ச்", "ஏப்ரல்", "மே", "ஜூன்",
        "ஜூலை", "ஆகஸ்ட்", "செப்டம்பர்", "அக்டோபர்", "நவம்பர்", "டிசம்பர்"
    )

    private val GREGORIAN_MONTHS_EN = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val WEEKDAYS_SHORT_TA = arrayOf("ஞா", "தி", "செ", "பு", "வி", "வெ", "ச")
    private val WEEKDAYS_SHORT_EN = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    fun pick(context: Context, ta: String, en: String): String {
        return BilingualText(ta, en).format(context.config.tamilLanguageMode)
    }

    fun pickCompact(context: Context, ta: String, en: String): String {
        return when (context.config.tamilLanguageMode) {
            TAMIL_LANG_ENGLISH_ONLY -> en
            TAMIL_LANG_BILINGUAL -> "$ta / $en"
            else -> ta
        }
    }

    /**
     * Settings, technical menus & Studio labels default to Easy Hybrid (familiar English + Tamil)
     * even when Calendar content is pure Tamil, while allowing Pure Tamil or English overrides.
     */
    fun pickSettings(context: Context, ta: String, en: String): String {
        return when (context.config.settingsLangStyle) {
            SETTINGS_LANG_PURE_TAMIL -> ta
            SETTINGS_LANG_ENGLISH -> en
            SETTINGS_LANG_EASY_HYBRID -> if (ta == en) en else "$en • $ta"
            else -> if (ta == en) en else "$en • $ta"
        }
    }

    fun gregorianMonth(context: Context, month1To12: Int): String {
        val idx = (month1To12 - 1).coerceIn(0, GREGORIAN_MONTHS_TA.lastIndex)
        return when (context.config.tamilLanguageMode) {
            TAMIL_LANG_ENGLISH_ONLY -> GREGORIAN_MONTHS_EN[idx]
            TAMIL_LANG_BILINGUAL -> "${GREGORIAN_MONTHS_TA[idx]} (${GREGORIAN_MONTHS_EN[idx]})"
            else -> GREGORIAN_MONTHS_TA[idx]
        }
    }

    fun tamilWeekdayShort(sun0ToSat6: Int): String {
        return WEEKDAYS_SHORT_TA[sun0ToSat6.coerceIn(0, WEEKDAYS_SHORT_TA.lastIndex)]
    }

    fun weekdayShort(context: Context, sun0ToSat6: Int): String {
        val idx = sun0ToSat6.coerceIn(0, WEEKDAYS_SHORT_TA.lastIndex)
        return if (isEnglishOnly(context)) WEEKDAYS_SHORT_EN[idx] else WEEKDAYS_SHORT_TA[idx]
    }

    fun isEnglishOnly(context: Context): Boolean = context.config.tamilLanguageMode == TAMIL_LANG_ENGLISH_ONLY

    fun countdownLabel(context: Context, daysLeft: Int): String = when {
        daysLeft <= 0 -> pickCompact(context, "இன்று", "Today")
        daysLeft == 1 -> pickCompact(context, "நாளை", "Tomorrow")
        daysLeft == 2 -> pickCompact(context, "நாளை மறுநாள்", "Day after tomorrow")
        else -> pickCompact(context, "இன்னும் $daysLeft நாட்கள்", "$daysLeft days left")
    }

    fun reminderBefore(context: Context, minutes: Int): String {
        if (minutes == -1) return pick(context, "நினைவூட்டல் இல்லை", "No reminder")
        if (minutes < -1) return formatExactClockAlert(context, minutes)
        if (minutes == 0) return pick(context, "நிகழ்வு நேரத்தில்", "At event time")
        val ta: String
        val en: String
        when {
            minutes % MINUTES_PER_DAY == 0 -> {
                val days = minutes / MINUTES_PER_DAY
                ta = if (days == 1) "1 நாள் முன்" else "$days நாட்கள் முன்"
                en = if (days == 1) "1 day before" else "$days days before"
            }

            minutes % MINUTES_PER_HOUR == 0 -> {
                val hours = minutes / MINUTES_PER_HOUR
                ta = if (hours == 1) "1 மணி நேரத்திற்கு முன்" else "$hours மணி நேரங்களுக்கு முன்"
                en = if (hours == 1) "1 hour before" else "$hours hours before"
            }

            minutes < MINUTES_PER_HOUR -> {
                ta = "$minutes நிமிடங்களுக்கு முன்"
                en = "$minutes minutes before"
            }

            else -> {
                val hours = minutes / MINUTES_PER_HOUR
                val mins = minutes % MINUTES_PER_HOUR
                ta = "$hours மணி $mins நிமிடம் முன்"
                en = "$hours hr $mins min before"
            }
        }
        return pick(context, ta, en)
    }

    private fun formatExactClockAlert(context: Context, minutes: Int): String {
        val absMin = kotlin.math.abs(minutes)
        val hr24 = (absMin / MINUTES_PER_HOUR).coerceIn(0, MAX_HOUR_23)
        val mn = (absMin % MINUTES_PER_HOUR).coerceIn(0, MAX_MINUTE_59)
        val amPm = if (hr24 < HOURS_12) "AM" else "PM"
        val hrMod = hr24 % HOURS_12
        val hr12 = if (hrMod == 0) HOURS_12 else hrMod
        val clock = "%d:%02d %s".format(hr12, mn, amPm)
        return pick(context, "⏰ $clock-க்கு நினைவூட்டல்", "⏰ Alert at $clock")
    }
}
