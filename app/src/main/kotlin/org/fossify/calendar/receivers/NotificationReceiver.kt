package org.fossify.calendar.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import org.fossify.calendar.buddy.BuddyOverlayService
import org.fossify.calendar.buddy.BuddyStorage
import org.fossify.calendar.extensions.eventsDB
import org.fossify.calendar.tamil.ui.YaazhEventTitleFormatter
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.extensions.notifyEvent
import org.fossify.calendar.extensions.scheduleNextEventReminder
import org.fossify.calendar.extensions.updateListWidget
import org.fossify.calendar.helpers.EVENT_ID
import org.fossify.calendar.helpers.EVENT_OCCURRENCE_TS
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.REMINDER_NOTIFICATION
import org.fossify.commons.helpers.ensureBackgroundThread

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakelock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "simplecalendar:notificationreceiver")
        wakelock.acquire(3000)

        // Keep the process alive until the background handling finishes.
        val pendingResult = goAsync()
        ensureBackgroundThread {
            try {
                handleIntent(context, intent)
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private fun handleIntent(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EVENT_ID, -1L)
        if (id == -1L) {
            return
        }

        context.updateListWidget()
        val event = context.eventsDB.getEventOrTaskWithId(id) ?: return
        if (!org.fossify.calendar.tamil.ui.YaazhEventCustomAlerts.hasAnyAlerts(context, event)) {
            return
        }

        // Decide notification suppression from the fired occurrence, not the
        // parent event start or the current day, and always arm the next
        // reminder afterwards so one skipped occurrence cannot break the chain.
        val occurrenceTS = intent.getLongExtra(EVENT_OCCURRENCE_TS, event.startTS)
        val occurrenceCode = Formatter.getDayCodeFromTS(occurrenceTS)
        val skipNotification = event.isAttendeeInviteDeclined() ||
            event.repetitionExceptions.contains(occurrenceCode)
        if (!skipNotification) {
            context.notifyEvent(event)
            if (BuddyStorage.shouldAnnounceCalendarEvent(context, id) && Settings.canDrawOverlays(context)) {
                val title = YaazhEventTitleFormatter.displayTitle(context, event)
                val msg = YaazhLabels.pickCompact(
                    context,
                    "நிகழ்வு நேரம்: $title ✨",
                    "Reminder: $title ✨"
                )
                BuddyOverlayService.showReminder(context, "ev_$id", title, msg)
            }
        }
        context.scheduleNextEventReminder(event, false)
    }
}
