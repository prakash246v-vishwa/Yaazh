package org.fossify.calendar.tamil.reminders

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import org.fossify.calendar.extensions.getAlarmManager
import org.fossify.calendar.extensions.setExactAlarm
import org.fossify.calendar.helpers.VIRATHAM_ALARM_BASE_REQUEST_CODE
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.VirathamReminderEntity
import org.fossify.calendar.tamil.data.YaazhDatabase
import org.fossify.calendar.tamil.engine.PanchangamCalculator
import org.fossify.calendar.tamil.engine.TamilDateCalculator
import org.fossify.calendar.tamil.engine.VirathamRulesEngine
import org.fossify.calendar.tamil.models.CityLocation
import org.fossify.calendar.tamil.models.VirathamType
import org.joda.time.DateTimeZone
import org.joda.time.LocalDate

object VirathamAlarmScheduler {
    const val EXTRA_VIRATHAM_KEY = "extra_viratham_key"
    const val EXTRA_VIRATHAM_TITLE = "extra_viratham_title"
    const val EXTRA_VIRATHAM_DESC = "extra_viratham_desc"
    const val EXTRA_VIRATHAM_DATE_CODE = "extra_viratham_date_code"
    const val EXTRA_VIRATHAM_TONE = "extra_viratham_tone"
    const val EXTRA_VIRATHAM_NOTES = "extra_viratham_notes"
    private const val LOOKAHEAD_DAYS = 400
    private const val MAX_HOUR = 23
    private const val MAX_MINUTE = 59

    fun rescheduleAll(context: Context) {
        val db = YaazhDatabase.getInstance(context)
        val allConfigs = db.virathamReminderDao().getAll()
        VirathamType.entries.forEachIndexed { idx, _ ->
            val pending = buildPendingIntent(context, VIRATHAM_ALARM_BASE_REQUEST_CODE + idx, "", "", "", "", "", "")
            context.getAlarmManager().cancel(pending)
        }
        if (allConfigs.isEmpty()) return
        val configsByKey = allConfigs.associateBy { it.typeKey }
        val overridesByKey = db.virathamOccurrenceDao().getAll()
            .associateBy { VirathamOccurrencePlanner.overrideKey(it.typeKey, it.dateCode) }
        if (!hasAnythingEnabled(configsByKey, overridesByKey)) return
        val city = CityRepository.getSelectedCity(context)
        val tz = DateTimeZone.forID(city.timeZoneId)
        val nowMillis = System.currentTimeMillis()
        val today = LocalDate.now(tz)
        val scheduledTypes = HashSet<String>()
        for (offset in 0..LOOKAHEAD_DAYS) {
            if (scheduledTypes.size >= configsByKey.size) break
            scheduleDay(
                context = context,
                candidate = today.plusDays(offset),
                city = city,
                tz = tz,
                nowMillis = nowMillis,
                configsByKey = configsByKey,
                overridesByKey = overridesByKey,
                scheduledTypes = scheduledTypes
            )
        }
    }

    private fun hasAnythingEnabled(
        configsByKey: Map<String, VirathamReminderEntity>,
        overridesByKey: Map<String, org.fossify.calendar.tamil.data.VirathamOccurrenceEntity>,
    ): Boolean {
        val anyMasterOn = configsByKey.values.any { it.enabled }
        val anyOverrideOn = overridesByKey.values.any { it.enabled }
        return anyMasterOn || anyOverrideOn
    }

    private fun scheduleDay(
        context: Context,
        candidate: LocalDate,
        city: CityLocation,
        tz: DateTimeZone,
        nowMillis: Long,
        configsByKey: Map<String, VirathamReminderEntity>,
        overridesByKey: Map<String, org.fossify.calendar.tamil.data.VirathamOccurrenceEntity>,
        scheduledTypes: MutableSet<String>,
    ) {
        val td = TamilDateCalculator.computeTamilDate(candidate, city)
        val pan = PanchangamCalculator.computePanchangam(candidate, city)
        VirathamRulesEngine.detectObservances(td, pan)
            .filter { it.virathamType != null }
            .forEach { match ->
                scheduleMatch(
                    context, candidate, match, td, tz, nowMillis, configsByKey, overridesByKey, scheduledTypes
                )
            }
    }

    private fun scheduleMatch(
        context: Context,
        candidate: LocalDate,
        match: org.fossify.calendar.tamil.models.DayObservance,
        td: org.fossify.calendar.tamil.models.TamilDate,
        tz: DateTimeZone,
        nowMillis: Long,
        configsByKey: Map<String, VirathamReminderEntity>,
        overridesByKey: Map<String, org.fossify.calendar.tamil.data.VirathamOccurrenceEntity>,
        scheduledTypes: MutableSet<String>,
    ) {
        val typeKey = match.virathamType?.key ?: return
        if (typeKey in scheduledTypes) return
        val config = configsByKey[typeKey] ?: return
        if (!VirathamOccurrencePlanner.isEnabledForDate(config, overridesByKey, candidate)) return
        val scheduled = scheduleForOccurrence(
            context, config, candidate, match.title.ta, match.title.en, td, tz, nowMillis
        )
        if (scheduled) scheduledTypes.add(typeKey)
    }

    private fun scheduleForOccurrence(
        context: Context,
        configItem: VirathamReminderEntity,
        candidate: LocalDate,
        titleTa: String,
        titleEn: String,
        td: org.fossify.calendar.tamil.models.TamilDate,
        tz: DateTimeZone,
        nowMillis: Long,
    ): Boolean {
        val db = YaazhDatabase.getInstance(context)
        val overridesByKey = db.virathamOccurrenceDao().getByType(configItem.typeKey)
            .associateBy { VirathamOccurrencePlanner.overrideKey(it.typeKey, it.dateCode) }
        val toneId = VirathamOccurrencePlanner.resolveToneId(configItem, overridesByKey, candidate)
        val notes = VirathamOccurrencePlanner.resolveNotes(configItem, overridesByKey, candidate)
        val isToday = candidate.isEqual(LocalDate.now(tz))
        val notifyDay = if (configItem.eveReminder && !isToday) candidate.minusDays(1) else candidate
        val triggerMillis = notifyDay.toDateTimeAtStartOfDay(tz)
            .withHourOfDay(configItem.hour.coerceIn(0, MAX_HOUR))
            .withMinuteOfHour(configItem.minute.coerceIn(0, MAX_MINUTE))
            .millis
        if (triggerMillis <= nowMillis) return false
        val typeIndex = VirathamType.entries.indexOfFirst { it.key == configItem.typeKey }
        if (typeIndex < 0) return false
        val title = "$titleTa ($titleEn)"
        val desc = "${td.month.ta} ${td.dayOfMonth} • ${td.weekday.ta}"
        val pending = buildPendingIntent(
            context = context,
            requestCode = VIRATHAM_ALARM_BASE_REQUEST_CODE + typeIndex,
            key = configItem.typeKey,
            title = title,
            desc = desc,
            dateCode = VirathamOccurrencePlanner.dateCode(candidate),
            toneId = toneId,
            notes = notes
        )
        context.setExactAlarm(triggerMillis, pending)
        return true
    }

    private fun buildPendingIntent(
        context: Context,
        requestCode: Int,
        key: String,
        title: String,
        desc: String,
        dateCode: String,
        toneId: String,
        notes: String,
    ): PendingIntent {
        val intent = Intent(context, VirathamNotificationReceiver::class.java).apply {
            putExtra(EXTRA_VIRATHAM_KEY, key)
            putExtra(EXTRA_VIRATHAM_TITLE, title)
            putExtra(EXTRA_VIRATHAM_DESC, desc)
            putExtra(EXTRA_VIRATHAM_DATE_CODE, dateCode)
            putExtra(EXTRA_VIRATHAM_TONE, toneId)
            putExtra(EXTRA_VIRATHAM_NOTES, notes)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
