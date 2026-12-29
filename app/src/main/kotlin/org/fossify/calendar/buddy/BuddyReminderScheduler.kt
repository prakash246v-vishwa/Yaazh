@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

internal object BuddyReminderScheduler {
    const val EXTRA_REMINDER_ID = "extra_buddy_reminder_id"
    const val EXTRA_TITLE = "extra_buddy_title"
    const val EXTRA_MESSAGE = "extra_buddy_message"
    private const val BASE_REQUEST_CODE = 2_400_000

    fun rescheduleAll(ctx: Context) {
        val mgr = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val reminders = BuddyStorage.allReminders(ctx)
        reminders.forEachIndexed { idx, item ->
            val pi = pendingIntentFor(ctx, BASE_REQUEST_CODE + idx, item)
            mgr.cancel(pi)
            if (item.enabled) {
                val triggerAt = nextTriggerMillis(item)
                scheduleAt(mgr, triggerAt, pi)
            }
        }
    }

    fun scheduleSnooze(ctx: Context, reminderId: String?, title: String, message: String, minutes: Int = 15) {
        val mgr = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(ctx, BuddyReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminderId.orEmpty())
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
        }
        val pi = PendingIntent.getBroadcast(
            ctx,
            BASE_REQUEST_CODE + 999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAt(mgr, System.currentTimeMillis() + minutes * 60_000L, pi)
    }

    private fun nextTriggerMillis(item: BuddyReminderItem): Long {
        val now = Calendar.getInstance()
        if (item.repeatIntervalMinutes > 0) {
            return now.timeInMillis + item.repeatIntervalMinutes * 60_000L
        }
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, item.hour.coerceIn(0, 23))
            set(Calendar.MINUTE, item.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }

    private fun scheduleAt(mgr: AlarmManager, triggerAtMillis: Long, pi: PendingIntent) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) mgr.canScheduleExactAlarms() else true
        if (canExact) {
            mgr.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            mgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun pendingIntentFor(ctx: Context, reqCode: Int, item: BuddyReminderItem): PendingIntent {
        val intent = Intent(ctx, BuddyReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, item.id)
            putExtra(EXTRA_TITLE, item.titleTa)
            putExtra(EXTRA_MESSAGE, item.messageTa)
        }
        return PendingIntent.getBroadcast(
            ctx,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
