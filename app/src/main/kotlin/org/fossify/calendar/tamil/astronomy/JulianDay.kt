package org.fossify.calendar.tamil.astronomy

import kotlin.math.floor

@Suppress("MagicNumber")
object JulianDay {
    const val J2000 = 2451545.0
    const val DAYS_PER_CENTURY = 36525.0
    const val SECONDS_PER_DAY = 86400.0
    private const val UNIX_EPOCH_JD = 2440587.5

    fun toJulianDay(year: Int, month: Int, day: Int, utHours: Double = 0.0): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + a / 4
        return floor(365.25 * (y + 4716)) +
            floor(30.6001 * (m + 1)) +
            day +
            utHours / 24.0 +
            b -
            1524.5
    }

    fun fromEpochSeconds(epochSeconds: Long): Double {
        return UNIX_EPOCH_JD + epochSeconds.toDouble() / SECONDS_PER_DAY
    }

    fun toEpochSeconds(jdUt: Double): Long {
        return kotlin.math.round((jdUt - UNIX_EPOCH_JD) * SECONDS_PER_DAY).toLong()
    }

    fun julianCenturiesJ2000(jde: Double): Double = (jde - J2000) / DAYS_PER_CENTURY

    /**
     * Espenak & Meeus polynomial Delta-T (TT - UT) in seconds for 1900..2150.
     */
    fun deltaTSeconds(year: Int, month: Int = 6): Double {
        val y = year + (month - 0.5) / 12.0
        return when {
            y in 1986.0..2005.0 -> {
                val t = y - 2000.0
                63.86 + 0.3345 * t - 0.060374 * t * t + 0.0017275 * t * t * t +
                    0.000651814 * t * t * t * t + 0.00002373599 * t * t * t * t * t
            }

            y > 2005.0 && y <= 2050.0 -> {
                val t = y - 2000.0
                62.92 + 0.32217 * t + 0.005589 * t * t
            }

            y > 2050.0 && y <= 2150.0 -> {
                val u = (y - 1820.0) / 100.0
                -20.0 + 32.0 * u * u - 0.5628 * (2150.0 - y)
            }

            else -> {
                val u = (y - 1820.0) / 100.0
                -20.0 + 32.0 * u * u
            }
        }
    }

    fun utToJde(jdUt: Double): Double {
        val approxYear = (2000.0 + (jdUt - J2000) / 365.25).toInt()
        return jdUt + deltaTSeconds(approxYear) / SECONDS_PER_DAY
    }

    fun jdeToUt(jde: Double): Double {
        val approxYear = (2000.0 + (jde - J2000) / 365.25).toInt()
        return jde - deltaTSeconds(approxYear) / SECONDS_PER_DAY
    }

    fun normalizeDegrees(deg: Double): Double {
        val res = deg % 360.0
        return if (res < 0.0) res + 360.0 else res
    }

    fun normalizeSignedDegrees(deg: Double): Double {
        var res = normalizeDegrees(deg)
        if (res > 180.0) res -= 360.0
        return res
    }
}
