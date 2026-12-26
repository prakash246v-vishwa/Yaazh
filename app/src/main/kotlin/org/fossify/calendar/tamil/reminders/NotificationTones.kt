package org.fossify.calendar.tamil.reminders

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

    private const val VIBRATE_ONLY_PAUSE_MS = 200L
    private const val VIBRATE_ONLY_PULSE_MS = 350L
    private const val DEFAULT_VIBRATE_PAUSE_MS = 120L
    private const val DEFAULT_VIBRATE_PULSE_MS = 180L
    private const val VIBRATION_START_DELAY_MS = 0L

    fun normalize(toneId: String?): String = if (toneId in TONE_IDS) toneId!! else TONE_DEFAULT

    fun soundUri(toneId: String): Uri? {
        return when (normalize(toneId)) {
            TONE_SILENT, TONE_VIBRATE_ONLY -> null
            TONE_ALARM -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
    }

    fun vibrationPattern(toneId: String): LongArray? {
        return when (normalize(toneId)) {
            TONE_VIBRATE_ONLY -> longArrayOf(
                VIBRATION_START_DELAY_MS, VIBRATE_ONLY_PULSE_MS,
                VIBRATE_ONLY_PAUSE_MS, VIBRATE_ONLY_PULSE_MS
            )
            TONE_SILENT -> null
            else -> longArrayOf(
                VIBRATION_START_DELAY_MS, DEFAULT_VIBRATE_PULSE_MS,
                DEFAULT_VIBRATE_PAUSE_MS, DEFAULT_VIBRATE_PULSE_MS
            )
        }
    }

    fun channelIdFor(toneId: String): String = "yaazh_viratham_${normalize(toneId)}"
}
