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
    private const val LOOKAHEAD_DAYS = 45
    private const val MAX_HOUR = 23
    private const val MAX_MINUTE = 59

    fun rescheduleAll(context: Context) {
        val db = YaazhDatabase.getInstance(context)
        val enabledConfigs = db.virathamReminderDao().getEnabled()
        val allTypes = VirathamType.entries

        allTypes.forEachIndexed { idx, _ ->
            val pending = buildPendingIntent(context, VIRATHAM_ALARM_BASE_REQUEST_CODE + idx, "", "", "")
            context.getAlarmManager().cancel(pending)
        }

        if (enabledConfigs.isEmpty()) return

        val city = CityRepository.getSelectedCity(context)
        val tz = DateTimeZone.forID(city.timeZoneId)
        val nowMillis = System.currentTimeMillis()
        val today = LocalDate.now(tz)

        for (configItem in enabledConfigs) {
            val typeIndex = allTypes.indexOfFirst { it.key == configItem.typeKey }
            if (typeIndex >= 0) {
                scheduleNextForConfig(context, configItem, typeIndex, today, city, tz, nowMillis)
            }
        }
    }

    private fun scheduleNextForConfig(
        context: Context,
        configItem: VirathamReminderEntity,
        typeIndex: Int,
        today: LocalDate,
        city: CityLocation,
        tz: DateTimeZone,
        nowMillis: Long,
    ) {
        for (offset in 0..LOOKAHEAD_DAYS) {
            val candidate = today.plusDays(offset)
            val td = TamilDateCalculator.computeTamilDate(candidate, city)
            val pan = PanchangamCalculator.computePanchangam(candidate, city)
            val matches = VirathamRulesEngine.detectObservances(td, pan)
                .firstOrNull { it.virathamType?.key == configItem.typeKey } ?: continue

            val notifyDay = if (configItem.eveReminder && offset > 0) candidate.minusDays(1) else candidate
            val triggerMillis = notifyDay.toDateTimeAtStartOfDay(tz)
                .withHourOfDay(configItem.hour.coerceIn(0, MAX_HOUR))
                .withMinuteOfHour(configItem.minute.coerceIn(0, MAX_MINUTE))
                .millis
            if (triggerMillis > nowMillis) {
                val title = "${matches.title.ta} (${matches.title.en})"
                val desc = "${td.month.ta} ${td.dayOfMonth} • ${matches.description.ta}"
                val pending = buildPendingIntent(
                    context = context,
                    requestCode = VIRATHAM_ALARM_BASE_REQUEST_CODE + typeIndex,
                    key = configItem.typeKey,
                    title = title,
                    desc = desc
                )
                context.setExactAlarm(triggerMillis, pending)
                return
            }
        }
    }

    private fun buildPendingIntent(
        context: Context,
        requestCode: Int,
        key: String,
        title: String,
        desc: String,
    ): PendingIntent {
        val intent = Intent(context, VirathamNotificationReceiver::class.java).apply {
            putExtra(EXTRA_VIRATHAM_KEY, key)
            putExtra(EXTRA_VIRATHAM_TITLE, title)
            putExtra(EXTRA_VIRATHAM_DESC, desc)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
