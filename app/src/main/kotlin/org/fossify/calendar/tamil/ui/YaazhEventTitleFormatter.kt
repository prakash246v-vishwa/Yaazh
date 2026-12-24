package org.fossify.calendar.tamil.ui

import android.content.Context
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.models.Event
import org.joda.time.DateTime

/**
 * Single shared display-title formatter for personal events.
 * Structured events (non-blank [Event.yaazhEventType] with person names)
 * render with the actual person/couple names; legacy events and custom
 * titles are preserved exactly as entered.
 */
object YaazhEventTitleFormatter {

    fun displayTitle(context: Context, event: Event): String {
        val tamil = !YaazhLabels.isEnglishOnly(context)
        return displayTitle(event, tamil, event.startTS)
    }

    fun displayTitle(event: Event, isTamil: Boolean, occurrenceStartTS: Long = event.startTS): String {
        val type = event.yaazhEventType
        if (type.isBlank() || type == "custom") {
            return event.title
        }
        val person = event.personName.trim()
        val secondary = event.secondaryPersonName.trim()
        val names = listOf(person, secondary).filter { it.isNotEmpty() }.joinToString(" & ")
        return when (type) {
            "birthday" -> birthdayTitle(event, person, isTamil, occurrenceStartTS)
            "wedding_anniversary", "anniversary" -> anniversaryTitle(event, names, isTamil, occurrenceStartTS)
            "memorial" -> if (person.isEmpty()) {
                event.title
            } else if (isTamil) {
                "$person நினைவு நாள்"
            } else {
                "$person Memorial Day"
            }
            "wedding" -> if (names.isEmpty()) event.title else names
            "engagement" -> if (names.isEmpty()) event.title else names
            else -> event.title.ifBlank { names }
        }
    }

    private fun birthdayTitle(event: Event, person: String, isTamil: Boolean, startTS: Long): String {
        if (person.isEmpty()) return event.title
        val age = ageFor(event, startTS)
        return when {
            age != null && event.ageDisplayEnabled == 1 && isTamil -> "${tamilGenitive(person)} ${age}வது பிறந்தநாள்"
            age != null && event.ageDisplayEnabled == 1 -> "$person's ${ordinal(age)} Birthday"
            isTamil -> "$person பிறந்தநாள்"
            else -> "$person Birthday"
        }
    }

    private fun anniversaryTitle(event: Event, names: String, isTamil: Boolean, startTS: Long): String {
        if (names.isEmpty()) return event.title
        val age = ageFor(event, startTS)
        return when {
            age != null && event.ageDisplayEnabled == 1 && isTamil -> "$names ${age}வது திருமண நாள்"
            age != null && event.ageDisplayEnabled == 1 -> "$names ${ordinal(age)} Wedding Anniversary"
            isTamil -> "$names திருமண நாள்"
            else -> "$names Wedding Anniversary"
        }
    }

    private fun tamilGenitive(name: String): String {
        val independentVowels = setOf('அ', 'ஆ', 'இ', 'ஈ', 'உ', 'ஊ', 'எ', 'ஏ', 'ஐ', 'ஒ', 'ஓ', 'ஔ')
        val dependentVowelSigns = setOf('ா', 'ி', 'ீ', 'ு', 'ூ', 'ெ', 'ே', 'ை', 'ொ', 'ோ', 'ௌ')
        val lastChar = name.lastOrNull()
        return when {
            lastChar == '்' -> name.dropLast(1) + "இன்"
            lastChar != null && (lastChar in independentVowels || lastChar in dependentVowelSigns) -> name + "யின்"
            else -> name + "இன்"
        }
    }

    fun ageFor(event: Event, occurrenceStartTS: Long): Int? {
        if (event.originalYear <= 0) return null
        val occurrenceYear = DateTime(Formatter.getDateTimeFromTS(occurrenceStartTS).millis).year
        val age = occurrenceYear - event.originalYear
        return if (age >= 0) age else null
    }

    @Suppress("MagicNumber")
    fun ordinal(value: Int): String {
        val suffix = when {
            value % 100 in 11..13 -> "th"
            value % 10 == 1 -> "st"
            value % 10 == 2 -> "nd"
            value % 10 == 3 -> "rd"
            else -> "th"
        }
        return "$value$suffix"
    }
}
