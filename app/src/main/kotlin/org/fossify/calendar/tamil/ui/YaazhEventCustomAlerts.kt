package org.fossify.calendar.tamil.ui

import android.content.Context
import org.fossify.calendar.extensions.scheduleNextEventReminder
import org.fossify.calendar.helpers.REMINDER_NOTIFICATION
import org.fossify.calendar.models.Event
import org.fossify.calendar.models.Reminder
import org.json.JSONArray

/**
 * Stores unlimited exact (Date, Time) custom reminder offsets (seconds relative to event startTS)
 * per calendar event, complementing Fossify's 3-slot reminder fields without breaking Room or CalDAV.
 */
internal object YaazhEventCustomAlerts {
    private const val PREFS_NAME = "yaazh_custom_event_alerts"
    private const val KEY_BY_ID_PREFIX = "ev_id_"
    private const val KEY_BY_IMPORT_PREFIX = "ev_imp_"
    private const val SECONDS_PER_MINUTE = 60L
    private const val STOCK_REMINDER_SLOTS = 3

    fun getAlertOffsetsSec(context: Context, event: Event): List<Long> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = event.id?.let { prefs.getString(KEY_BY_ID_PREFIX + it, null) }
            ?: event.importId?.takeIf { it.isNotBlank() }?.let { prefs.getString(KEY_BY_IMPORT_PREFIX + it, null) }
        if (raw != null) {
            return parseOffsets(raw)
        }
        return legacyOffsetsFromEvent(event)
    }

    fun saveAlerts(context: Context, eventId: Long?, importId: String?, offsetsSec: List<Long>) {
        val cleaned = offsetsSec.distinct().sorted()
        val arr = JSONArray()
        cleaned.forEach { arr.put(it) }
        val json = arr.toString()
        val ed = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (eventId != null && eventId > 0L) {
            ed.putString(KEY_BY_ID_PREFIX + eventId, json)
        }
        if (!importId.isNullOrBlank()) {
            ed.putString(KEY_BY_IMPORT_PREFIX + importId, json)
        }
        ed.apply()
    }

    fun deleteAlerts(context: Context, eventId: Long?, importId: String?) {
        val ed = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (eventId != null && eventId > 0L) {
            ed.remove(KEY_BY_ID_PREFIX + eventId)
        }
        if (!importId.isNullOrBlank()) {
            ed.remove(KEY_BY_IMPORT_PREFIX + importId)
        }
        ed.apply()
    }

    fun hasAnyAlerts(context: Context, event: Event): Boolean {
        return getAlertOffsetsSec(context, event).isNotEmpty() ||
            event.getReminders().any { it.type == REMINDER_NOTIFICATION }
    }

    /**
     * All fire delays as signed offsets in seconds AFTER occurrence startTS.
     * Note: Stock Fossify `Reminder.minutes` is "minutes BEFORE startTS", so we negate non-negative values;
     * negative `minutes < -1` encodes "minutes AFTER midnight of all-day event start".
     */
    fun combinedOffsetsAfterStartSec(context: Context, event: Event): List<Long> {
        val saved = getAlertOffsetsSec(context, event)
        if (saved.isNotEmpty()) return saved
        return legacyOffsetsFromEvent(event)
    }

    private fun legacyOffsetsFromEvent(event: Event): List<Long> {
        return event.getReminders()
            .filter { it.type == REMINDER_NOTIFICATION }
            .map { rem ->
                if (rem.minutes < -1) {
                    kotlin.math.abs(rem.minutes.toLong()) * SECONDS_PER_MINUTE
                } else {
                    -(rem.minutes.toLong() * SECONDS_PER_MINUTE)
                }
            }
            .distinct()
            .sorted()
    }

    private fun parseOffsets(json: String): List<Long> {
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    add(arr.getLong(i))
                }
            }.distinct().sorted()
        }.getOrDefault(emptyList())
    }

    /** Populate stock Reminder objects for the first 3 alerts when compatible, preserving CalDAV sync. */
    fun toStockReminders(offsetsAfterStartSec: List<Long>): List<Reminder> {
        return offsetsAfterStartSec.take(STOCK_REMINDER_SLOTS).map { offsetSec ->
            val mins = if (offsetSec <= 0L) {
                (-offsetSec / SECONDS_PER_MINUTE).toInt().coerceAtLeast(0)
            } else {
                -((offsetSec / SECONDS_PER_MINUTE).toInt().coerceAtLeast(2))
            }
            Reminder(mins, REMINDER_NOTIFICATION)
        }
    }

    fun reschedule(context: Context, event: Event) {
        context.scheduleNextEventReminder(event, showToasts = false)
    }
}
