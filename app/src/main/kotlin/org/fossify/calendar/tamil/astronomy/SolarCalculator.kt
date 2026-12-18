package org.fossify.calendar.tamil.astronomy

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/**
 * Meeus Ch. 25 solar position & iterative Sankranti (solar ingress) solver.
 */
@Suppress("MagicNumber")
object SolarCalculator {
    private const val MEAN_SOLAR_MOTION_DEG_PER_DAY = 0.98564736
    private const val CONVERGENCE_DEG = 1e-7
    private const val MAX_SOLVER_ITERATIONS = 30

    fun sunApparentLongitudeDegrees(jde: Double): Double {
        val t = JulianDay.julianCenturiesJ2000(jde)
        val l0 = JulianDay.normalizeDegrees(280.46646 + 36000.76983 * t + 0.0003032 * t * t)
        val m = JulianDay.normalizeDegrees(357.52911 + 35999.05029 * t - 0.0001537 * t * t)
        val mRad = Math.toRadians(m)
        val eqCenter = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(mRad) +
            (0.019993 - 0.000101 * t) * sin(2.0 * mRad) +
            0.000289 * sin(3.0 * mRad)
        val trueLon = l0 + eqCenter
        val omega = Math.toRadians(125.04 - 1934.136 * t)
        val apparentLon = trueLon - 0.00569 - 0.00478 * sin(omega)
        return JulianDay.normalizeDegrees(apparentLon)
    }

    fun sunSiderealLongitudeDegrees(jde: Double): Double {
        val apparent = sunApparentLongitudeDegrees(jde)
        return JulianDay.normalizeDegrees(apparent - Ayanamsa.lahiriDegrees(jde))
    }

    fun meanObliquityDegrees(jde: Double): Double {
        val t = JulianDay.julianCenturiesJ2000(jde)
        val seconds = 21.448 - t * (46.8150 + t * (0.00059 - t * 0.001813))
        val omega = Math.toRadians(125.04 - 1934.136 * t)
        return 23.0 + (26.0 + seconds / 60.0) / 60.0 + 0.00256 * cos(omega)
    }

    fun sunDeclinationRadians(jde: Double): Double {
        val lambda = Math.toRadians(sunApparentLongitudeDegrees(jde))
        val epsilon = Math.toRadians(meanObliquityDegrees(jde))
        return asin(sin(epsilon) * sin(lambda))
    }

    /**
     * Finds the JDE when the Sun's sidereal longitude equals [targetSiderealDegrees]
     * starting from [approxJde].
     */
    fun findSolarIngressJde(approxJde: Double, targetSiderealDegrees: Double): Double {
        var jde = approxJde
        var iteration = 0
        var converged = false
        while (iteration < MAX_SOLVER_ITERATIONS && !converged) {
            val current = sunSiderealLongitudeDegrees(jde)
            val diff = JulianDay.normalizeSignedDegrees(current - targetSiderealDegrees)
            jde -= diff / MEAN_SOLAR_MOTION_DEG_PER_DAY
            if (abs(diff) < CONVERGENCE_DEG) {
                converged = true
            }
            iteration++
        }
        return jde
    }
}
