package org.fossify.calendar.tamil.engine

import org.fossify.calendar.tamil.astronomy.JulianDay
import org.fossify.calendar.tamil.astronomy.LunarCalculator
import org.fossify.calendar.tamil.astronomy.RiseSetCalculator
import org.fossify.calendar.tamil.astronomy.SolarCalculator
import org.fossify.calendar.tamil.models.BilingualText
import org.fossify.calendar.tamil.models.CityLocation
import org.fossify.calendar.tamil.models.PanchangamInfo
import org.fossify.calendar.tamil.models.PanchangamLimb
import org.fossify.calendar.tamil.models.TamilConstants
import org.fossify.calendar.tamil.models.TimeWindow
import org.joda.time.DateTimeZone
import org.joda.time.LocalDate
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Computes daily Thirukanitha Panchangam limbs anchored at local Sunrise.
 */
object PanchangamCalculator {
    private const val TITHI_DEG = 12.0
    private const val NAKSHATRA_DEG = 360.0 / 27.0
    private const val KARANAM_DEG = 6.0
    private const val RASI_DEG = 30.0
    private const val PADAMS_PER_NAKSHATRA = 4
    private const val CHANDRASHTAMAM_OFFSET = 7
    private const val OCTANTS_IN_DAYTIME = 8.0
    private const val POURNAMI_INDEX = 14
    private const val AMAVASAI_INDEX = 29
    private const val SHUKLA_COUNT = 15
    private const val KARANAM_SHAKUNI_IDX = 57
    private const val KARANAM_CHATUSHPADA_IDX = 58
    private const val KARANAM_NAGA_IDX = 59
    private const val MOVABLE_KARANAM_COUNT = 7
    private const val MAX_TRANSITION_WINDOW_DAYS = 1.5
    private const val MILLIS_PER_MIN = 60_000
    private const val NOON_HOUR = 12
    private const val GOWRI_EVENING_START_IDX = 2
    private const val GOWRI_EVENING_END_IDX = 3

    fun computePanchangam(date: LocalDate, city: CityLocation): PanchangamInfo {
        val tz = DateTimeZone.forID(city.timeZoneId)
        val middayMillis = date.toDateTimeAtStartOfDay(tz).plusHours(NOON_HOUR).millis
        val tzOffsetMinutes = tz.getOffset(middayMillis) / MILLIS_PER_MIN

        val riseSet = RiseSetCalculator.calculate(
            year = date.year,
            month = date.monthOfYear,
            day = date.dayOfMonth,
            latitudeDeg = city.latitude,
            longitudeDeg = city.longitude,
            timeZoneOffsetMinutes = tzOffsetMinutes
        )

        val sunriseJde = JulianDay.utToJde(JulianDay.fromEpochSeconds(riseSet.sunriseEpochSeconds))
        val sunSidereal = SolarCalculator.sunSiderealLongitudeDegrees(sunriseJde)
        val moonSidereal = LunarCalculator.moonSiderealLongitudeDegrees(sunriseJde)
        val phaseAngle = JulianDay.normalizeDegrees(moonSidereal - sunSidereal)
        val yogaAngle = JulianDay.normalizeDegrees(sunSidereal + moonSidereal)

        // 1. Tithi (0..29)
        val tithiIdx = floor(phaseAngle / TITHI_DEG).toInt().mod(TamilConstants.TITHIS_IN_MONTH)
        val tithiEndJde = LunarCalculator.findNextStepCrossingJde(sunriseJde, TITHI_DEG, MAX_TRANSITION_WINDOW_DAYS) {
            JulianDay.normalizeDegrees(
                LunarCalculator.moonSiderealLongitudeDegrees(it) - SolarCalculator.sunSiderealLongitudeDegrees(it)
            )
        }
        val tithiName = when (tithiIdx) {
            POURNAMI_INDEX -> TamilConstants.POURNAMI
            AMAVASAI_INDEX -> TamilConstants.AMAVASAI
            else -> TamilConstants.TITHI_NAMES[tithiIdx % SHUKLA_COUNT]
        }
        val paksha = if (tithiIdx < SHUKLA_COUNT) {
            TamilConstants.PAKSHA_VALARPIRAI
        } else {
            TamilConstants.PAKSHA_THEIPIRAI
        }

        // 2. Nakshatra (0..26) & Padam (1..4)
        val nakIdx = floor(moonSidereal / NAKSHATRA_DEG).toInt().mod(TamilConstants.NAKSHATRAS_IN_ZODIAC)
        val posInNak = moonSidereal - nakIdx * NAKSHATRA_DEG
        val padam = (floor(posInNak / (NAKSHATRA_DEG / PADAMS_PER_NAKSHATRA)).toInt() + 1)
            .coerceIn(1, PADAMS_PER_NAKSHATRA)
        val nakEndJde = LunarCalculator.findNextStepCrossingJde(
            sunriseJde,
            NAKSHATRA_DEG,
            MAX_TRANSITION_WINDOW_DAYS
        ) { LunarCalculator.moonSiderealLongitudeDegrees(it) }

        // 3. Yogam (0..26)
        val yogamIdx = floor(yogaAngle / NAKSHATRA_DEG).toInt().mod(TamilConstants.YOGAMS_COUNT)
        val yogamEndJde = LunarCalculator.findNextStepCrossingJde(
            sunriseJde,
            NAKSHATRA_DEG,
            MAX_TRANSITION_WINDOW_DAYS
        ) {
            JulianDay.normalizeDegrees(
                SolarCalculator.sunSiderealLongitudeDegrees(it) + LunarCalculator.moonSiderealLongitudeDegrees(it)
            )
        }

        // 4. Karanam (0..59 -> 11 named Karanams)
        val karanamIdx = floor(phaseAngle / KARANAM_DEG).toInt().mod(TamilConstants.KARANAMS_IN_MONTH)
        val karanamEndJde = LunarCalculator.findNextStepCrossingJde(
            sunriseJde,
            KARANAM_DEG,
            MAX_TRANSITION_WINDOW_DAYS
        ) {
            JulianDay.normalizeDegrees(
                LunarCalculator.moonSiderealLongitudeDegrees(it) - SolarCalculator.sunSiderealLongitudeDegrees(it)
            )
        }

        // 5. Rasis & Chandrashtamam
        val moonRasiIdx = floor(moonSidereal / RASI_DEG).toInt().mod(TamilConstants.MONTHS_IN_YEAR)
        val sunRasiIdx = floor(sunSidereal / RASI_DEG).toInt().mod(TamilConstants.MONTHS_IN_YEAR)
        // Moon in Rasi M is the 8th Rasi (Chandrashtamam) for birth Rasi (M - 7) mod 12
        val chandrashtamamRasiIdx = (moonRasiIdx - CHANDRASHTAMAM_OFFSET).mod(TamilConstants.MONTHS_IN_YEAR)

        // 6. Daytime segments anchored to sunrise -> sunset
        val weekdayIdx = date.dayOfWeek - 1
        val daytimeWindows = computeDaytimeWindows(
            weekdayIdx,
            riseSet.sunriseMinutesFromMidnight,
            riseSet.sunsetMinutesFromMidnight
        )
        val rahuWindow = daytimeWindows.rahuKalam
        val yamaWindow = daytimeWindows.yamagandam
        val kuligaiWindow = daytimeWindows.kuligai

        val nalla = TamilConstants.NALLA_NERAM_WINDOWS[weekdayIdx]
        val gowri = TamilConstants.GOWRI_NALLA_NERAM_WINDOWS[weekdayIdx]

        return PanchangamInfo(
            sunriseMinutes = riseSet.sunriseMinutesFromMidnight,
            sunsetMinutes = riseSet.sunsetMinutesFromMidnight,
            sunriseEpochSeconds = riseSet.sunriseEpochSeconds,
            sunsetEpochSeconds = riseSet.sunsetEpochSeconds,
            tithi = PanchangamLimb(tithiIdx, tithiName, jdeToEpochOrNull(tithiEndJde)),
            paksha = paksha,
            isPournami = tithiIdx == POURNAMI_INDEX,
            isAmavasai = tithiIdx == AMAVASAI_INDEX,
            nakshatra = PanchangamLimb(
                nakIdx,
                TamilConstants.NAKSHATRAS[nakIdx],
                jdeToEpochOrNull(nakEndJde)
            ),
            nakshatraPadam = padam,
            yogam = PanchangamLimb(yogamIdx, TamilConstants.YOGAMS[yogamIdx], jdeToEpochOrNull(yogamEndJde)),
            karanam = PanchangamLimb(
                karanamIdx,
                mapKaranamName(karanamIdx),
                jdeToEpochOrNull(karanamEndJde)
            ),
            moonRasi = TamilConstants.RASIS[moonRasiIdx],
            sunRasi = TamilConstants.RASIS[sunRasiIdx],
            chandrashtamamRasi = TamilConstants.RASIS[chandrashtamamRasiIdx],
            rahuKalam = rahuWindow,
            yamagandam = yamaWindow,
            kuligai = kuligaiWindow,
            nallaNeramMorning = TimeWindow(nalla[0], nalla[1]),
            nallaNeramEvening = TimeWindow(nalla[GOWRI_EVENING_START_IDX], nalla[GOWRI_EVENING_END_IDX]),
            gowriMorning = TimeWindow(gowri[0], gowri[1]),
            gowriEvening = TimeWindow(gowri[GOWRI_EVENING_START_IDX], gowri[GOWRI_EVENING_END_IDX]),
            shoolam = TamilConstants.SHOOLAM_BY_WEEKDAY[weekdayIdx]
        )
    }

    private fun jdeToEpochOrNull(jde: Double?): Long? {
        return jde?.let { JulianDay.toEpochSeconds(JulianDay.jdeToUt(it)) }
    }

    private fun mapKaranamName(index0To59: Int): BilingualText = when (index0To59) {
        0 -> TamilConstants.KARANAM_KIMSTUGHNA
        KARANAM_SHAKUNI_IDX -> TamilConstants.KARANAM_SHAKUNI
        KARANAM_CHATUSHPADA_IDX -> TamilConstants.KARANAM_CHATUSHPADA
        KARANAM_NAGA_IDX -> TamilConstants.KARANAM_NAGA
        else -> TamilConstants.KARANAM_MOVABLE[(index0To59 - 1) % MOVABLE_KARANAM_COUNT]
    }

    private const val HALF_HOUR_MINUTES = 30

    private fun floorWindowToHalfHour(window: TimeWindow): TimeWindow {
        fun floor(minutes: Int): Int = (minutes / HALF_HOUR_MINUTES) * HALF_HOUR_MINUTES
        return window.copy(
            startMinutes = floor(window.startMinutes),
            endMinutes = floor(window.endMinutes)
        )
    }

    private data class DaytimeWindows(
        val rahuKalam: TimeWindow,
        val yamagandam: TimeWindow,
        val kuligai: TimeWindow,
    )

    private fun computeDaytimeWindows(weekdayIdx: Int, sunriseMinutes: Int, sunsetMinutes: Int): DaytimeWindows {
        fun window(octant: Int): TimeWindow {
            return floorWindowToHalfHour(computeOctantWindow(sunriseMinutes, sunsetMinutes, octant))
        }
        return DaytimeWindows(
            rahuKalam = window(TamilConstants.RAHU_OCTANT[weekdayIdx]),
            yamagandam = window(TamilConstants.YAMAGANDAM_OCTANT[weekdayIdx]),
            kuligai = window(TamilConstants.KULIGAI_OCTANT[weekdayIdx])
        )
    }

    private fun computeOctantWindow(sunriseMin: Int, sunsetMin: Int, octant1Based: Int): TimeWindow {
        val dayLength = (sunsetMin - sunriseMin).coerceAtLeast(1)
        val slotDuration = dayLength / OCTANTS_IN_DAYTIME
        val start = sunriseMin + ((octant1Based - 1) * slotDuration).roundToInt()
        val end = sunriseMin + (octant1Based * slotDuration).roundToInt()
        return TimeWindow(start, end)
    }
}
