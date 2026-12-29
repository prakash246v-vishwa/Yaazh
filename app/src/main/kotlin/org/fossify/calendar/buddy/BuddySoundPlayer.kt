@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import org.fossify.commons.helpers.ensureBackgroundThread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure offline harmonic tone synthesizer for Temple Bell, Wind Chime, Water Drop, Wood Tap,
 * and metallic charm-to-charm collision clink sounds.
 */
internal object BuddySoundPlayer {
    private const val SAMPLE_RATE = 22050
    private var lastClinkMs = 0L

    fun play(context: Context, charmSound: CharmSound) {
        val global = BuddyStorage.globalSound(context)
        if (global == CharmSound.NONE.id) return
        val resolved = if (global == "auto") charmSound else CharmSound.fromId(global)
        if (resolved == CharmSound.NONE) return
        ensureBackgroundThread {
            runCatching { playSynthesized(resolved) }
        }
    }

    fun playCollisionClink(context: Context) {
        if (BuddyStorage.globalSound(context) == CharmSound.NONE.id) return
        val now = System.currentTimeMillis()
        if (now - lastClinkMs < 520L) return
        lastClinkMs = now
        ensureBackgroundThread {
            runCatching { playMetallicClink() }
        }
    }

    private fun playSynthesized(sound: CharmSound) {
        val durationSec = when (sound) {
            CharmSound.BELL -> 0.55
            CharmSound.CHIME -> 0.42
            CharmSound.WATER -> 0.22
            CharmSound.WOOD -> 0.14
            CharmSound.NONE -> return
        }
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val wave = when (sound) {
                CharmSound.BELL -> {
                    val env = exp(-t * 5.2)
                    (0.55 * sin(2 * PI * 880.0 * t) +
                        0.28 * sin(2 * PI * 1320.0 * t) +
                        0.17 * sin(2 * PI * 1760.0 * t)) * env
                }
                CharmSound.CHIME -> {
                    val env = exp(-t * 6.5)
                    (0.5 * sin(2 * PI * 1174.6 * t) + 0.5 * sin(2 * PI * 1567.9 * t)) * env
                }
                CharmSound.WATER -> {
                    val freq = 520.0 + 780.0 * (t / durationSec)
                    sin(2 * PI * freq * t) * exp(-t * 14.0)
                }
                CharmSound.WOOD -> {
                    val env = exp(-t * 28.0)
                    (0.7 * sin(2 * PI * 360.0 * t) + 0.3 * sin(2 * PI * 720.0 * t)) * env
                }
                CharmSound.NONE -> 0.0
            }
            samples[i] = (wave * Short.MAX_VALUE * 0.32).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        emitPcm(samples, count, (durationSec * 1000).toLong() + 40L)
    }

    private fun playMetallicClink() {
        val durationSec = 0.18
        val count = (SAMPLE_RATE * durationSec).toInt()
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 18.0)
            val wave = (0.52 * sin(2 * PI * 2120.0 * t) + 0.48 * sin(2 * PI * 3180.0 * t)) * env
            samples[i] = (wave * Short.MAX_VALUE * 0.24).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        emitPcm(samples, count, 220L)
    }

    private fun emitPcm(samples: ShortArray, count: Int, waitMs: Long) {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(count * 2)
            .build()
        track.write(samples, 0, count)
        track.play()
        Thread.sleep(waitMs)
        track.stop()
        track.release()
    }
}
