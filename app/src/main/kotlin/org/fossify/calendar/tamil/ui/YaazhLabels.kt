package org.fossify.calendar.tamil.ui

import android.content.Context
import org.fossify.calendar.extensions.config
import org.fossify.calendar.helpers.TAMIL_LANG_BILINGUAL
import org.fossify.calendar.helpers.TAMIL_LANG_ENGLISH_ONLY
import org.fossify.calendar.tamil.models.BilingualText

internal object YaazhLabels {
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
}
