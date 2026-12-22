package org.fossify.calendar.tamil.reminders

import org.fossify.calendar.tamil.data.VirathamOccurrenceEntity
import org.fossify.calendar.tamil.data.VirathamReminderEntity
import org.joda.time.LocalDate

/**
 * Pure occurrence-resolution logic shared by the alarm scheduler, the
 * Festivals & Viratham screen and the Reminders screen.
 *
 * Effective-enabled rule: a per-occurrence override (when present) always wins;
 * otherwise the type-level master ("All") switch decides.
 */
object VirathamOccurrencePlanner {
    const val LOOKAHEAD_DAYS = 400

    fun dateCode(date: LocalDate): String = "%04d%02d%02d".format(date.year, date.monthOfYear, date.dayOfMonth)

    fun overrideKey(typeKey: String, dateCode: String): String = "$typeKey|$dateCode"

    fun effectiveEnabled(configEnabled: Boolean, overrideEnabled: Boolean?): Boolean {
        return overrideEnabled ?: configEnabled
    }

    fun isEnabledForDate(
        config: VirathamReminderEntity?,
        overridesByKey: Map<String, VirathamOccurrenceEntity>,
        date: LocalDate,
    ): Boolean {
        if (config == null) return false
        val override = overridesByKey[overrideKey(config.typeKey, dateCode(date))]
        return effectiveEnabled(config.enabled, override?.enabled)
    }

    fun resolveToneId(
        config: VirathamReminderEntity?,
        overridesByKey: Map<String, VirathamOccurrenceEntity>,
        date: LocalDate,
    ): String {
        val overrideTone = overridesByKey[overrideKey(config?.typeKey.orEmpty(), dateCode(date))]?.toneId
        return overrideTone?.takeIf { it.isNotBlank() } ?: config?.toneId?.takeIf { it.isNotBlank() } ?: "default"
    }

    fun resolveNotes(
        config: VirathamReminderEntity?,
        overridesByKey: Map<String, VirathamOccurrenceEntity>,
        date: LocalDate,
    ): String {
        val overrideNotes = overridesByKey[overrideKey(config?.typeKey.orEmpty(), dateCode(date))]?.notes
        return overrideNotes?.takeIf { it.isNotBlank() } ?: config?.notes.orEmpty()
    }

    /**
     * Returns the first candidate date (ascending) that is effectively enabled
     * and not before [fromDate]. Candidates must already be sorted ascending.
     */
    fun nextEnabledDate(
        config: VirathamReminderEntity,
        overridesByKey: Map<String, VirathamOccurrenceEntity>,
        candidateDates: List<LocalDate>,
        fromDate: LocalDate,
    ): LocalDate? {
        return candidateDates.firstOrNull { candidate ->
            !candidate.isBefore(fromDate) && isEnabledForDate(config, overridesByKey, candidate)
        }
    }

    fun enabledCount(
        config: VirathamReminderEntity,
        overridesByKey: Map<String, VirathamOccurrenceEntity>,
        candidateDates: List<LocalDate>,
    ): Int {
        return candidateDates.count { isEnabledForDate(config, overridesByKey, it) }
    }
}
