package org.fossify.calendar.tamil.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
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
        val toneId = intent.getStringExtra(VirathamAlarmScheduler.EXTRA_VIRATHAM_TONE).orEmpty()
        val notes = intent.getStringExtra(VirathamAlarmScheduler.EXTRA_VIRATHAM_NOTES).orEmpty()

        if (key.isEmpty()) return

        showNotification(context, key, title, desc, toneId, notes)
        val pendingResult = goAsync()
        ensureBackgroundThread {
            try {
                VirathamAlarmScheduler.rescheduleAll(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showNotification(
        context: Context,
        key: String,
        title: String,
        desc: String,
        toneId: String,
        notes: String,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelName = context.getString(R.string.yaazh_viratham_reminder_channel)
        val channelId = NotificationTones.channelIdFor(toneId)
        val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH)
        val soundUri = NotificationTones.soundUri(context, toneId)
        if (soundUri != null) {
            val usage = if (NotificationTones.normalize(toneId) == NotificationTones.TONE_ALARM) {
                AudioAttributes.USAGE_ALARM
            } else {
                AudioAttributes.USAGE_NOTIFICATION
            }
            channel.setSound(
                soundUri,
                AudioAttributes.Builder().setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            )
        } else {
            channel.setSound(null, null)
        }
        NotificationTones.vibrationPattern(toneId)?.let { channel.vibrationPattern = it }
        channel.enableVibration(NotificationTones.vibrationPattern(toneId) != null)
        manager.createNotificationChannel(channel)

        val openIntent = Intent(context, SplashActivity::class.java)
        val openPending = PendingIntent.getActivity(
            context,
            key.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = if (notes.isNotBlank()) "$desc\n$notes" else desc
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_yaazh_harp_vector)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openPending)
            .setAutoCancel(true)
        if (soundUri != null) {
            builder.setSound(soundUri)
        }
        NotificationTones.vibrationPattern(toneId)?.let { builder.setVibrate(it) }

        manager.notify(NOTIFICATION_BASE_ID + key.hashCode(), builder.build())
    }

    companion object {
        private const val NOTIFICATION_BASE_ID = 900_000
    }
}
