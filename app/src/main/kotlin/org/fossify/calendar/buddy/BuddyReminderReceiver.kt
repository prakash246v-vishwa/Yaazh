package org.fossify.calendar.buddy

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.fossify.calendar.R
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.LocalDate

class BuddyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_COMPLETE -> {
                val id = intent.getStringExtra(BuddyReminderScheduler.EXTRA_REMINDER_ID).orEmpty()
                markCompleted(context, id)
                return
            }
            ACTION_SNOOZE -> {
                val id = intent.getStringExtra(BuddyReminderScheduler.EXTRA_REMINDER_ID)
                val title = intent.getStringExtra(BuddyReminderScheduler.EXTRA_TITLE).orEmpty()
                val msg = intent.getStringExtra(BuddyReminderScheduler.EXTRA_MESSAGE).orEmpty()
                BuddyReminderScheduler.scheduleSnooze(context, id, title, msg)
                dismissNotification(context, id.hashCode())
                return
            }
        }

        val reminderId = intent.getStringExtra(BuddyReminderScheduler.EXTRA_REMINDER_ID).orEmpty()
        val matched = BuddyStorage.allReminders(context).firstOrNull { it.id == reminderId }
        val title = matched?.let {
            YaazhLabels.pickCompact(context, it.titleTa, it.titleEn)
        } ?: intent.getStringExtra(BuddyReminderScheduler.EXTRA_TITLE).orEmpty()
            .ifBlank { YaazhLabels.pickCompact(context, "நினைவூட்டல்", "Buddy Reminder") }
        val message = matched?.let {
            YaazhLabels.pickCompact(context, it.messageTa, it.messageEn)
        } ?: intent.getStringExtra(BuddyReminderScheduler.EXTRA_MESSAGE).orEmpty()
            .ifBlank { BuddyStorage.activeBuddy(context).defaultGreetTa }

        postBuddyNotification(context, reminderId, title, message)
        if (BuddyStorage.isOverlayBuddyEnabled(context) && Settings.canDrawOverlays(context)) {
            BuddyOverlayService.showReminder(context, reminderId, title, message)
        }
        ensureBackgroundThread { BuddyReminderScheduler.rescheduleAll(context) }
    }

    private fun markCompleted(ctx: Context, id: String) {
        val list = BuddyStorage.allReminders(ctx).map { item ->
            if (item.id == id) item.copy(completedCount = item.completedCount + 1) else item
        }
        BuddyStorage.saveReminders(ctx, list)
        val today = LocalDate.now().toString("yyyyMMdd")
        BuddyStorage.recordHabitCompletion(ctx, today)
        dismissNotification(ctx, id.hashCode())
    }

    private fun dismissNotification(ctx: Context, notifId: Int) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(notifId)
    }

    private fun postBuddyNotification(ctx: Context, id: String, title: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                ctx,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            YaazhLabels.pickCompact(ctx, "யாழ் பட்டி நினைவூட்டல்கள்", "YAAZH Pocket Buddy"),
            NotificationManager.IMPORTANCE_HIGH
        )
        nm.createNotificationChannel(channel)

        val openPi = PendingIntent.getActivity(
            ctx,
            id.hashCode(),
            Intent(ctx, PocketBuddyActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val donePi = PendingIntent.getBroadcast(
            ctx,
            id.hashCode() + 1,
            Intent(ctx, BuddyReminderReceiver::class.java).apply {
                action = ACTION_COMPLETE
                putExtra(BuddyReminderScheduler.EXTRA_REMINDER_ID, id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snoozePi = PendingIntent.getBroadcast(
            ctx,
            id.hashCode() + 2,
            Intent(ctx, BuddyReminderReceiver::class.java).apply {
                action = ACTION_SNOOZE
                putExtra(BuddyReminderScheduler.EXTRA_REMINDER_ID, id)
                putExtra(BuddyReminderScheduler.EXTRA_TITLE, title)
                putExtra(BuddyReminderScheduler.EXTRA_MESSAGE, message)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_yaazh_charm_studio)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(openPi)
            .setAutoCancel(true)
            .addAction(0, YaazhLabels.pickCompact(ctx, "முடிஞ்சது ✓", "Done"), donePi)
            .addAction(0, YaazhLabels.pickCompact(ctx, "பிறகு", "Snooze"), snoozePi)
            .build()
        nm.notify(id.hashCode(), notification)
    }

    companion object {
        const val ACTION_COMPLETE = "org.fossify.calendar.buddy.ACTION_COMPLETE"
        const val ACTION_SNOOZE = "org.fossify.calendar.buddy.ACTION_SNOOZE"
        private const val CHANNEL_ID = "yaazh_buddy_reminders"
    }
}
