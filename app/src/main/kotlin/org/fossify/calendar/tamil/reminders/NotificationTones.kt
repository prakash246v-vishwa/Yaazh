package org.fossify.calendar.tamil.reminders

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri

/**
 * Real notification-tone choices for Viratham reminders. IDs are persisted in
 * Room, so they must stay stable across app updates.
 */
object NotificationTones {
    const val TONE_DEFAULT = "default"
    const val TONE_SILENT = "silent"
    const val TONE_VIBRATE_ONLY = "vibrate_only"
    const val TONE_ALARM = "alarm"

    val TONE_IDS = listOf(TONE_DEFAULT, TONE_SILENT, TONE_VIBRATE_ONLY, TONE_ALARM)

    fun normalize(toneId: String?): String = if (toneId in TONE_IDS) toneId!! else TONE_DEFAULT

    fun soundUri(context: Context, toneId: String): Uri? {
        return when (normalize(toneId)) {
            TONE_SILENT, TONE_VIBRATE_ONLY -> null
            TONE_ALARM -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
    }

    fun vibrationPattern(toneId: String): LongArray? {
        return when (normalize(toneId)) {
            TONE_VIBRATE_ONLY -> longArrayOf(0L, 350L, 200L, 350L)
            TONE_SILENT -> null
            else -> longArrayOf(0L, 180L, 120L, 180L)
        }
    }

    fun channelIdFor(toneId: String): String = "yaazh_viratham_${normalize(toneId)}"
}
