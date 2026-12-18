package org.fossify.calendar.tamil.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import org.fossify.calendar.R
import org.fossify.calendar.activities.SplashActivity
import org.fossify.commons.helpers.ensureBackgroundThread

class VirathamNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val key = intent.getStringExtra(VirathamAlarmScheduler.EXTRA_VIRATHAM_KEY) ?: return
        val title = intent.getStringExtra(VirathamAlarmScheduler.EXTRA_VIRATHAM_TITLE) ?: return
        val desc = intent.getStringExtra(VirathamAlarmScheduler.EXTRA_VIRATHAM_DESC) ?: ""

        if (key.isEmpty()) return

        showNotification(context, key, title, desc)
        val pendingResult = goAsync()
        ensureBackgroundThread {
            try {
                VirathamAlarmScheduler.rescheduleAll(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showNotification(context: Context, key: String, title: String, desc: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelName = context.getString(R.string.yaazh_viratham_reminder_channel)
        val channel = NotificationChannel(CHANNEL_ID, channelName, NotificationManager.IMPORTANCE_HIGH)
        manager.createNotificationChannel(channel)

        val openIntent = Intent(context, SplashActivity::class.java)
        val openPending = PendingIntent.getActivity(
            context,
            key.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_yaazh_harp_vector)
            .setContentTitle(title)
            .setContentText(desc)
            .setStyle(NotificationCompat.BigTextStyle().bigText(desc))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_BASE_ID + key.hashCode(), notification)
    }

    companion object {
        private const val CHANNEL_ID = "yaazh_viratham_reminders"
        private const val NOTIFICATION_BASE_ID = 900_000
    }
}
