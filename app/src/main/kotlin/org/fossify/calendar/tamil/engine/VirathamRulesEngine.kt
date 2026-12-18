package org.fossify.calendar.tamil.engine

import org.fossify.calendar.tamil.astronomy.JulianDay
import org.fossify.calendar.tamil.astronomy.LunarCalculator
import org.fossify.calendar.tamil.astronomy.SolarCalculator
import org.fossify.calendar.tamil.models.BilingualText
import org.fossify.calendar.tamil.models.DayObservance
import org.fossify.calendar.tamil.models.ObservanceCategory
import org.fossify.calendar.tamil.models.PanchangamInfo
import org.fossify.calendar.tamil.models.TamilConstants
import org.fossify.calendar.tamil.models.TamilDate
import org.fossify.calendar.tamil.models.VirathamType
import kotlin.math.floor

/**
 * Deterministic Viratham & lunar/solar observance detector based on Thirukanitha Panchangam.
 */
object VirathamRulesEngine {
    private const val TITHI_DEG = 12.0
    private const val NAKSHATRA_DEG = 360.0 / 27.0
    private const val SHUKLA_CHATURTHI = 3
    private const val SHUKLA_SASHTI = 5
    private const val SHUKLA_ASHTAMI = 7
    private const val SHUKLA_NAVAMI = 8
    private const val SHUKLA_EKADASHI = 10
    private const val SHUKLA_TRAYODASHI = 12
    private const val POURNAMI = 14
    private const val KRISHNA_CHATURTHI = 18
    private const val KRISHNA_ASHTAMI = 22
    private const val KRISHNA_NAVAMI = 23
    private const val KRISHNA_EKADASHI = 25
    private const val KRISHNA_TRAYODASHI = 27
    private const val KRISHNA_CHATURDASHI = 28
    private const val AMAVASAI = 29

    private const val NAK_KRITHIGAI = 2
    private const val NAK_THIRUVONAM = 21

    private const val MONTH_CHITHIRAI = 0
    private const val MONTH_AADI = 3
    private const val MONTH_THAI = 9
    private const val MONTH_MAASI = 10
    private const val DAY_1 = 1
    private const val DAY_2 = 2
    private const val DAY_18 = 18

    private const val PRADOSHAM_HALF_WINDOW_SEC = 4500L
    private const val MOONRISE_APPROX_OFFSET_SEC = 7200L
    private const val SECONDS_PER_DAY = 86_400L

    fun detectObservances(tamilDate: TamilDate, panchangam: PanchangamInfo): List<DayObservance> {
        val list = ArrayList<DayObservance>()
        val tithiAtSunrise = panchangam.tithi.index
        val tithiAtPrevSunrise = tithiAtEpoch(panchangam.sunriseEpochSeconds - SECONDS_PER_DAY)
        val tithiAtNextSunrise = tithiAtEpoch(panchangam.sunriseEpochSeconds + SECONDS_PER_DAY)
        val nakAtSunrise = panchangam.nakshatra.index
        val nakAtPrevSunrise = nakshatraAtEpoch(panchangam.sunriseEpochSeconds - SECONDS_PER_DAY)

        addMoonPhaseObservances(panchangam, list)
        addLunarDayObservances(
            tithiAtPrevSunrise = tithiAtPrevSunrise,
            tithiAtSunrise = tithiAtSunrise,
            tithiAtNextSunrise = tithiAtNextSunrise,
            nakAtPrevSunrise = nakAtPrevSunrise,
            nakAtSunrise = nakAtSunrise,
            list = list
        )
        addEveningObservances(tamilDate, panchangam, list)
        addSolarObservances(tamilDate, list)

        return list.distinctBy { it.id }
    }

    private fun addMoonPhaseObservances(
        panchangam: PanchangamInfo,
        list: MutableList<DayObservance>,
    ) {
        val middayEpoch = (panchangam.sunriseEpochSeconds + panchangam.sunsetEpochSeconds) / 2L
        val isAmavasai = matchesSingleDayTithi(
            prevTithi = tithiAtEpoch(middayEpoch - SECONDS_PER_DAY),
            currTithi = tithiAtEpoch(middayEpoch),
            nextTithi = tithiAtEpoch(middayEpoch + SECONDS_PER_DAY),
            targetTithi = AMAVASAI
        )
        if (isAmavasai) {
            list.add(
                virathamObservance(
                    VirathamType.AMAVASAI,
                    "அமாவாசை விரதம் / முன்னோர் தர்ப்பணம்",
                    "New Moon observance"
                )
            )
        }

        val isPournami = matchesSingleDayTithi(
            prevTithi = tithiAtEpoch(panchangam.sunsetEpochSeconds - SECONDS_PER_DAY),
            currTithi = tithiAtEpoch(panchangam.sunsetEpochSeconds),
            nextTithi = tithiAtEpoch(panchangam.sunsetEpochSeconds + SECONDS_PER_DAY),
            targetTithi = POURNAMI
        )
        if (isPournami) {
            list.add(
                virathamObservance(
                    VirathamType.POURNAMI,
                    "பௌர்ணமி விரதம் / கிரிவலம்",
                    "Full Moon observance"
                )
            )
        }
    }

    private fun addLunarDayObservances(
        tithiAtPrevSunrise: Int,
        tithiAtSunrise: Int,
        tithiAtNextSunrise: Int,
        nakAtPrevSunrise: Int,
        nakAtSunrise: Int,
        list: MutableList<DayObservance>,
    ) {
        val isEkadashi = matchesSingleDayTithi(
            tithiAtPrevSunrise,
            tithiAtSunrise,
            tithiAtNextSunrise,
            SHUKLA_EKADASHI
        ) || matchesSingleDayTithi(
            tithiAtPrevSunrise,
            tithiAtSunrise,
            tithiAtNextSunrise,
            KRISHNA_EKADASHI
        )
        if (isEkadashi) {
            list.add(virathamObservance(VirathamType.EKADASHI, "ஏகாதசி விரதம்", "Fasting on 11th lunar day"))
        }
        if (matchesSingleDayTithi(tithiAtPrevSunrise, tithiAtSunrise, tithiAtNextSunrise, SHUKLA_SASHTI)) {
            list.add(virathamObservance(VirathamType.SASHTI, "சஷ்டி விரதம் (முருகன்)", "Murugan Sashti fasting"))
        }
        if (nakAtSunrise == NAK_KRITHIGAI && nakAtPrevSunrise != NAK_KRITHIGAI) {
            list.add(virathamObservance(VirathamType.KRITHIGAI, "கிருத்திகை நட்சத்திர விரதம்", "Krithigai star day"))
        }
        if (nakAtSunrise == NAK_THIRUVONAM && nakAtPrevSunrise != NAK_THIRUVONAM) {
            list.add(
                virathamObservance(
                    VirathamType.THIRUVONAM,
                    "திருவோண விரதம் (பெருமாள்)",
                    "Thiruvonam star day"
                )
            )
        }
        val isAshtami = matchesSingleDayTithi(
            tithiAtPrevSunrise,
            tithiAtSunrise,
            tithiAtNextSunrise,
            SHUKLA_ASHTAMI
        ) || matchesSingleDayTithi(
            tithiAtPrevSunrise,
            tithiAtSunrise,
            tithiAtNextSunrise,
            KRISHNA_ASHTAMI
        )
        if (isAshtami) {
            list.add(virathamObservance(VirathamType.ASHTAMI, "அஷ்டமி", "8th lunar day"))
        }
        val isNavami = matchesSingleDayTithi(
            tithiAtPrevSunrise,
            tithiAtSunrise,
            tithiAtNextSunrise,
            SHUKLA_NAVAMI
        ) || matchesSingleDayTithi(
            tithiAtPrevSunrise,
            tithiAtSunrise,
            tithiAtNextSunrise,
            KRISHNA_NAVAMI
        )
        if (isNavami) {
            list.add(virathamObservance(VirathamType.NAVAMI, "நவமி", "9th lunar day"))
        }
        if (matchesSingleDayTithi(tithiAtPrevSunrise, tithiAtSunrise, tithiAtNextSunrise, SHUKLA_CHATURTHI)) {
            list.add(virathamObservance(VirathamType.CHATURTHI, "சதுர்த்தி விரதம்", "Shukla Chaturthi"))
        }
    }

    private fun addEveningObservances(
        tamilDate: TamilDate,
        panchangam: PanchangamInfo,
        list: MutableList<DayObservance>,
    ) {
        val sunset = panchangam.sunsetEpochSeconds
        val tithiAtSunset = tithiAtEpoch(sunset)
        val tithiPreSunset = tithiAtEpoch(sunset - PRADOSHAM_HALF_WINDOW_SEC)
        val tithiAfterSunset = tithiAtEpoch(sunset + MOONRISE_APPROX_OFFSET_SEC)

        val prevSunset = sunset - SECONDS_PER_DAY
        val prevTithiAtSunset = tithiAtEpoch(prevSunset)
        val prevTithiPreSunset = tithiAtEpoch(prevSunset - PRADOSHAM_HALF_WINDOW_SEC)
        val prevTithiAfterSunset = tithiAtEpoch(prevSunset + MOONRISE_APPROX_OFFSET_SEC)

        val trayodashiSet = setOf(SHUKLA_TRAYODASHI, KRISHNA_TRAYODASHI)
        val pradoshamNow = tithiAtSunset in trayodashiSet || tithiPreSunset in trayodashiSet
        val pradoshamPrev = prevTithiAtSunset in trayodashiSet || prevTithiPreSunset in trayodashiSet
        if (pradoshamNow && !pradoshamPrev) {
            list.add(
                virathamObservance(
                    VirathamType.PRADOSHAM,
                    "மாலை பிரதோஷம் (சிவன் வழிபாடு)",
                    "Twilight Shiva worship"
                )
            )
        }

        val sankataharaNow = tithiAfterSunset == KRISHNA_CHATURTHI || tithiAtSunset == KRISHNA_CHATURTHI
        val sankataharaPrev = prevTithiAfterSunset == KRISHNA_CHATURTHI || prevTithiAtSunset == KRISHNA_CHATURTHI
        if (sankataharaNow && !sankataharaPrev) {
            list.add(
                virathamObservance(
                    VirathamType.SANKATAHARA_CHATURTHI,
                    "சங்கடஹர சதுர்த்தி (விநாயகர் விரதம்)",
                    "Evening Ganesha worship"
                )
            )
        }

        if (tithiAfterSunset == KRISHNA_CHATURDASHI && prevTithiAfterSunset != KRISHNA_CHATURDASHI) {
            val isMaha = tamilDate.monthIndex == MONTH_MAASI
            list.add(
                DayObservance(
                    id = if (isMaha) "maha_shivaratri" else "masa_shivaratri",
                    title = if (isMaha) {
                        BilingualText("மகா சிவராத்திரி", "Maha Shivaratri")
                    } else {
                        VirathamType.SHIVARATRI.title
                    },
                    description = BilingualText("இரவு சிவ வழிபாடு", "Night Shiva worship"),
                    category = if (isMaha) ObservanceCategory.FESTIVAL else ObservanceCategory.VIRATHAM,
                    virathamType = VirathamType.SHIVARATRI
                )
            )
        }
    }

    private fun addSolarObservances(tamilDate: TamilDate, list: MutableList<DayObservance>) {
        if (tamilDate.monthIndex == MONTH_CHITHIRAI && tamilDate.dayOfMonth == DAY_1) {
            list.add(
                DayObservance(
                    id = "tamil_puthandu",
                    title = BilingualText("தமிழ் புத்தாண்டு", "Tamil Puthandu"),
                    description = BilingualText(
                        "${tamilDate.tamilYear.ta} ஆண்டு பிறப்பு",
                        "Tamil New Year (${tamilDate.tamilYear.en})"
                    ),
                    category = ObservanceCategory.FESTIVAL,
                    isGovtHoliday = true
                )
            )
        }
        if (tamilDate.monthIndex == MONTH_THAI && tamilDate.dayOfMonth == DAY_1) {
            list.add(
                DayObservance(
                    id = "thai_pongal",
                    title = BilingualText("தைப் பொங்கல்", "Thai Pongal"),
                    description = BilingualText("உழவர் திருநாள்", "Tamil Harvest Festival"),
                    category = ObservanceCategory.FESTIVAL,
                    isGovtHoliday = true
                )
            )
        }
        if (tamilDate.monthIndex == MONTH_THAI && tamilDate.dayOfMonth == DAY_2) {
            list.add(
                DayObservance(
                    id = "mattupongal_thiruvalluvar",
                    title = BilingualText("திருவள்ளுவர் தினம் / மாட்டுப் பொங்கல்", "Thiruvalluvar Day / Mattu Pongal"),
                    description = BilingualText("பொங்கல் திருவிழா", "Pongal celebration"),
                    category = ObservanceCategory.FESTIVAL,
                    isGovtHoliday = true
                )
            )
        }
        if (tamilDate.monthIndex == MONTH_AADI && tamilDate.dayOfMonth == DAY_18) {
            list.add(
                DayObservance(
                    id = "aadi_perukku",
                    title = BilingualText("ஆடிப்பெருக்கு", "Aadi Perukku"),
                    description = BilingualText("ஆடி 18 நீர் வழிபாடு", "18th day of Aadi monsoon festival"),
                    category = ObservanceCategory.FESTIVAL
                )
            )
        }
    }

    private fun matchesSingleDayTithi(
        prevTithi: Int,
        currTithi: Int,
        nextTithi: Int,
        targetTithi: Int,
    ): Boolean {
        val prevTarget = (targetTithi - 1).mod(TamilConstants.TITHIS_IN_MONTH)
        val nextTarget = (targetTithi + 1).mod(TamilConstants.TITHIS_IN_MONTH)
        return (currTithi == targetTithi && prevTithi != targetTithi) ||
            (currTithi == prevTarget && nextTithi == nextTarget)
    }

    private fun tithiAtEpoch(epochSeconds: Long): Int {
        val jde = JulianDay.utToJde(JulianDay.fromEpochSeconds(epochSeconds))
        val phase = JulianDay.normalizeDegrees(
            LunarCalculator.moonSiderealLongitudeDegrees(jde) - SolarCalculator.sunSiderealLongitudeDegrees(jde)
        )
        return floor(phase / TITHI_DEG).toInt().mod(TamilConstants.TITHIS_IN_MONTH)
    }

    private fun nakshatraAtEpoch(epochSeconds: Long): Int {
        val jde = JulianDay.utToJde(JulianDay.fromEpochSeconds(epochSeconds))
        val moonSidereal = LunarCalculator.moonSiderealLongitudeDegrees(jde)
        return floor(moonSidereal / NAKSHATRA_DEG).toInt().mod(TamilConstants.NAKSHATRAS_IN_ZODIAC)
    }

    private fun virathamObservance(type: VirathamType, descTa: String, descEn: String) = DayObservance(
        id = "viratham_${type.key}",
        title = type.title,
        description = BilingualText(descTa, descEn),
        category = ObservanceCategory.VIRATHAM,
        virathamType = type
    )
}
