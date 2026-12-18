package org.fossify.calendar.tamil.astronomy

import kotlin.math.abs
import kotlin.math.sin

/**
 * Meeus Ch. 47 lunar longitude series (truncated top 36 periodic terms + planetary/nutation terms).
 */
@Suppress("MagicNumber")
object LunarCalculator {
    // Columns: D, M, M', F, SigmaL coefficient (in 10^-6 degrees)
    private val LONGITUDE_TERMS = arrayOf(
        intArrayOf(0, 0, 1, 0, 6288774),
        intArrayOf(2, 0, -1, 0, 1274027),
        intArrayOf(2, 0, 0, 0, 658314),
        intArrayOf(0, 0, 2, 0, 213618),
        intArrayOf(0, 1, 0, 0, -185116),
        intArrayOf(0, 0, 0, 2, -114332),
        intArrayOf(2, 0, -2, 0, 58793),
        intArrayOf(2, -1, -1, 0, 57066),
        intArrayOf(2, 0, 1, 0, 53322),
        intArrayOf(2, -1, 0, 0, 45758),
        intArrayOf(0, 1, -1, 0, -40923),
        intArrayOf(1, 0, 0, 0, -34720),
        intArrayOf(0, 1, 1, 0, -30383),
        intArrayOf(2, 0, 0, -2, 15327),
        intArrayOf(0, 0, 1, 2, -12528),
        intArrayOf(0, 0, 1, -2, 10980),
        intArrayOf(4, 0, -1, 0, 10675),
        intArrayOf(0, 0, 3, 0, 10034),
        intArrayOf(4, 0, -2, 0, 8548),
        intArrayOf(2, 1, -1, 0, -7888),
        intArrayOf(2, 1, 0, 0, -6766),
        intArrayOf(1, 0, -1, 0, -5163),
        intArrayOf(1, 1, 0, 0, 4987),
        intArrayOf(2, -1, 1, 0, 4036),
        intArrayOf(2, 0, 2, 0, 3994),
        intArrayOf(4, 0, 0, 0, 3861),
        intArrayOf(2, 0, -3, 0, 3665),
        intArrayOf(0, 1, -2, 0, -2689),
        intArrayOf(2, 0, -1, 2, -2602),
        intArrayOf(2, -1, -2, 0, 2390),
        intArrayOf(1, 0, 1, 0, -2348),
        intArrayOf(2, -2, 0, 0, 2236),
        intArrayOf(0, 1, 2, 0, -2120),
        intArrayOf(0, 2, 0, 0, -2069),
        intArrayOf(2, -2, -1, 0, 2048),
        intArrayOf(2, 0, 1, -2, -1773)
    )

    fun moonApparentLongitudeDegrees(jde: Double): Double {
        val t = JulianDay.julianCenturiesJ2000(jde)
        val t2 = t * t
        val t3 = t2 * t
        val t4 = t3 * t

        val lPrime = JulianDay.normalizeDegrees(
            218.3164477 + 481267.88123421 * t - 0.0015786 * t2 + t3 / 538841.0 - t4 / 65194000.0
        )
        val d = JulianDay.normalizeDegrees(
            297.8501921 + 445267.1114034 * t - 0.0018819 * t2 + t3 / 545868.0 - t4 / 113065000.0
        )
        val m = JulianDay.normalizeDegrees(
            357.5291092 + 35999.0502909 * t - 0.0001536 * t2 + t3 / 24490000.0
        )
        val mPrime = JulianDay.normalizeDegrees(
            134.9633964 + 477198.8675055 * t + 0.0087414 * t2 + t3 / 69699.0 - t4 / 14712000.0
        )
        val f = JulianDay.normalizeDegrees(
            93.2720950 + 483202.0175233 * t - 0.0036539 * t2 - t3 / 3526000.0 + t4 / 863310000.0
        )

        val a1 = Math.toRadians(119.75 + 131.849 * t)
        val a2 = Math.toRadians(53.09 + 479264.290 * t)
        val e = 1.0 - 0.002516 * t - 0.0000074 * t2

        var sigmaL = 0.0
        for (term in LONGITUDE_TERMS) {
            val arg = Math.toRadians(term[0] * d + term[1] * m + term[2] * mPrime + term[3] * f)
            val mFactor = when (abs(term[1])) {
                1 -> e
                2 -> e * e
                else -> 1.0
            }
            sigmaL += term[4] * mFactor * sin(arg)
        }

        // Additive planetary & oblateness terms (10^-6 deg)
        sigmaL += 3958.0 * sin(a1) +
            1962.0 * sin(Math.toRadians(lPrime - f)) +
            318.0 * sin(a2)

        val trueLon = lPrime + sigmaL / 1_000_000.0
        // Nutation in longitude (primary terms)
        val omega = Math.toRadians(125.04452 - 1934.136261 * t)
        val ls = Math.toRadians(280.4665 + 36000.7698 * t)
        val deltaPsiDeg = (-17.20 * sin(omega) - 1.32 * sin(2.0 * ls)) / 3600.0

        return JulianDay.normalizeDegrees(trueLon + deltaPsiDeg)
    }

    fun moonSiderealLongitudeDegrees(jde: Double): Double {
        return JulianDay.normalizeDegrees(
            moonApparentLongitudeDegrees(jde) - Ayanamsa.lahiriDegrees(jde)
        )
    }

    /**
     * Finds the JDE within [startJde, startJde + maxDays] when [angleFn](jde) crosses
     * the next multiple of [stepDegrees] (forward), or returns null if no crossing in window.
     */
    fun findNextStepCrossingJde(
        startJde: Double,
        stepDegrees: Double,
        maxDays: Double = 1.5,
        angleFn: (Double) -> Double,
    ): Double? {
        val startVal = angleFn(startJde)
        val currentIndex = kotlin.math.floor(startVal / stepDegrees).toInt()
        val targetDeg = JulianDay.normalizeDegrees((currentIndex + 1) * stepDegrees)

        // Coarse scan in 30-minute steps
        val step = 1.0 / 48.0
        var prevJde = startJde
        var prevDiff = JulianDay.normalizeSignedDegrees(angleFn(prevJde) - targetDeg)
        var t = startJde + step
        var bracket: Pair<Double, Double>? = null

        while (t <= startJde + maxDays) {
            val curDiff = JulianDay.normalizeSignedDegrees(angleFn(t) - targetDeg)
            if (prevDiff <= 0.0 && curDiff >= 0.0 && abs(curDiff - prevDiff) < 90.0) {
                bracket = prevJde to t
                break
            }
            prevJde = t
            prevDiff = curDiff
            t += step
        }

        val (loInit, hiInit) = bracket ?: return null
        var lo = loInit
        var hi = hiInit
        for (i in 0 until 24) {
            val mid = 0.5 * (lo + hi)
            val midDiff = JulianDay.normalizeSignedDegrees(angleFn(mid) - targetDeg)
            if (midDiff >= 0.0) hi = mid else lo = mid
        }
        return 0.5 * (lo + hi)
    }
}
