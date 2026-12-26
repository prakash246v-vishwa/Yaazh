package org.fossify.calendar.tamil.astronomy

import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

data class SunriseSunset(
    val sunriseMinutesFromMidnight: Int,
    val sunsetMinutesFromMidnight: Int,
    val sunriseEpochSeconds: Long,
    val sunsetEpochSeconds: Long,
)

/**
 * NOAA / Meeus solar sunrise & sunset calculator using atmospheric refraction (90.833 deg zenith).
 */
@Suppress("MagicNumber")
object RiseSetCalculator {
    private const val ZENITH_DEG = 90.833
    private const val DEFAULT_SUNRISE_MIN = 360
    private const val DEFAULT_SUNSET_MIN = 1080
    private const val MINUTES_IN_DAY = 1440

    fun calculate(
        year: Int,
        month: Int,
        day: Int,
        latitudeDeg: Double,
        longitudeDeg: Double,
        timeZoneOffsetMinutes: Int,
    ): SunriseSunset {
        val tzHours = timeZoneOffsetMinutes / 60.0
        val jdNoonUt = JulianDay.toJulianDay(year, month, day, 12.0 - tzHours)
        val jdeNoon = JulianDay.utToJde(jdNoonUt)

        val t = JulianDay.julianCenturiesJ2000(jdeNoon)
        val l0 = JulianDay.normalizeDegrees(280.46646 + t * (36000.76983 + t * 0.0003032))
        val m = JulianDay.normalizeDegrees(357.52911 + t * (35999.05029 - 0.0001537 * t))
        val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)
        val eps = Math.toRadians(SolarCalculator.meanObliquityDegrees(jdeNoon))
        val y = tan(eps / 2.0) * tan(eps / 2.0)
        val l0Rad = Math.toRadians(l0)
        val mRad = Math.toRadians(m)

        val eqTimeMinutes = 4.0 * Math.toDegrees(
            y * sin(2.0 * l0Rad) -
                2.0 * e * sin(mRad) +
                4.0 * e * y * sin(mRad) * cos(2.0 * l0Rad) -
                0.5 * y * y * sin(4.0 * l0Rad) -
                1.25 * e * e * sin(2.0 * mRad)
        )

        val declRad = SolarCalculator.sunDeclinationRadians(jdeNoon)
        val latRad = Math.toRadians(latitudeDeg)
        val cosH0 = (cos(Math.toRadians(ZENITH_DEG)) / (cos(latRad) * cos(declRad))) -
            tan(latRad) * tan(declRad)

        val (sunriseMin, sunsetMin) = if (cosH0 < -1.0 || cosH0 > 1.0) {
            // Polar fallback
            DEFAULT_SUNRISE_MIN to DEFAULT_SUNSET_MIN
        } else {
            val hourAngleDeg = Math.toDegrees(acos(cosH0))
            val solarNoonMin = 720.0 - 4.0 * longitudeDeg - eqTimeMinutes + timeZoneOffsetMinutes
            val rise = (solarNoonMin - 4.0 * hourAngleDeg).roundToInt().coerceIn(0, MINUTES_IN_DAY - 1)
            val set = (solarNoonMin + 4.0 * hourAngleDeg).roundToInt().coerceIn(0, MINUTES_IN_DAY - 1)
            rise to set
        }

        val jdMidnightUt = JulianDay.toJulianDay(year, month, day, -tzHours)
        val midnightEpoch = JulianDay.toEpochSeconds(jdMidnightUt)
        val sunriseEpoch = midnightEpoch + floor(sunriseMin * 60.0).toLong()
        val sunsetEpoch = midnightEpoch + floor(sunsetMin * 60.0).toLong()

        return SunriseSunset(
            sunriseMinutesFromMidnight = sunriseMin,
            sunsetMinutesFromMidnight = sunsetMin,
            sunriseEpochSeconds = sunriseEpoch,
            sunsetEpochSeconds = sunsetEpoch
        )
    }
}
