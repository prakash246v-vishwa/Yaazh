package org.fossify.calendar.tamil.astronomy

import kotlin.math.sin

/**
 * Lahiri (Chitrapaksha) Ayanamsa using IAU precession + primary nutation in longitude.
 */
@Suppress("MagicNumber")
object Ayanamsa {
    private const val LAHIRI_AT_J2000_DEG = 23.8570923

    fun lahiriDegrees(jde: Double): Double {
        val t = JulianDay.julianCenturiesJ2000(jde)
        val precessionDeg = (5028.796195 * t + 1.11113 * t * t) / 3600.0
        val omega = Math.toRadians(125.04452 - 1934.136261 * t)
        val ls = Math.toRadians(280.4665 + 36000.7698 * t)
        val lm = Math.toRadians(218.3165 + 481267.8813 * t)
        val deltaPsiArcsec = -17.20 * sin(omega) -
            1.32 * sin(2.0 * ls) -
            0.23 * sin(2.0 * lm) +
            0.21 * sin(2.0 * omega)
        return LAHIRI_AT_J2000_DEG + precessionDeg + deltaPsiArcsec / 3600.0
    }
}
