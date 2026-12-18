package org.fossify.calendar.tamil.models

data class CityLocation(
    val id: String,
    val nameTa: String,
    val nameEn: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
)

data class TamilDate(
    val tamilYearIndex: Int,
    val tamilYear: BilingualText,
    val monthIndex: Int,
    val month: BilingualText,
    val dayOfMonth: Int,
    val weekdayIndex: Int,
    val weekday: BilingualText,
    val weekdayShort: BilingualText,
)

data class TimeWindow(
    val startMinutes: Int,
    val endMinutes: Int,
)

data class PanchangamLimb(
    val index: Int,
    val name: BilingualText,
    val endEpochSeconds: Long?,
)

data class PanchangamInfo(
    val sunriseMinutes: Int,
    val sunsetMinutes: Int,
    val sunriseEpochSeconds: Long,
    val sunsetEpochSeconds: Long,
    val tithi: PanchangamLimb,
    val paksha: BilingualText,
    val isPournami: Boolean,
    val isAmavasai: Boolean,
    val nakshatra: PanchangamLimb,
    val nakshatraPadam: Int,
    val yogam: PanchangamLimb,
    val karanam: PanchangamLimb,
    val moonRasi: BilingualText,
    val sunRasi: BilingualText,
    val chandrashtamamRasi: BilingualText,
    val rahuKalam: TimeWindow,
    val yamagandam: TimeWindow,
    val kuligai: TimeWindow,
    val nallaNeramMorning: TimeWindow,
    val nallaNeramEvening: TimeWindow,
    val gowriMorning: TimeWindow,
    val gowriEvening: TimeWindow,
    val shoolam: BilingualText,
)

enum class ObservanceCategory {
    FESTIVAL,
    VIRATHAM,
    GOVT_HOLIDAY,
    MUHURTHAM,
}

enum class VirathamType(
    val key: String,
    val title: BilingualText,
    val badgeSymbol: String,
) {
    AMAVASAI("amavasai", BilingualText("அமாவாசை", "Amavasai"), "●"),
    POURNAMI("pournami", BilingualText("பௌர்ணமி", "Pournami"), "○"),
    EKADASHI("ekadashi", BilingualText("ஏகாதசி", "Ekadashi"), "✦"),
    PRADOSHAM("pradosham", BilingualText("பிரதோஷம்", "Pradosham"), "◈"),
    SANKATAHARA_CHATURTHI(
        "sankatahara_chaturthi",
        BilingualText("சங்கடஹர சதுர்த்தி", "Sankatahara Chaturthi"),
        "❖"
    ),
    CHATURTHI("chaturthi", BilingualText("சதுர்த்தி", "Chaturthi"), "◇"),
    SASHTI("sashti", BilingualText("சஷ்டி", "Sashti"), "❋"),
    KRITHIGAI("krithigai", BilingualText("கிருத்திகை", "Krithigai"), "✶"),
    THIRUVONAM("thiruvonam", BilingualText("திருவோணம்", "Thiruvonam"), "✧"),
    SHIVARATRI("shivaratri", BilingualText("மாத சிவராத்திரி", "Masa Shivaratri"), "☾"),
    ASHTAMI("ashtami", BilingualText("அஷ்டமி", "Ashtami"), "⑧"),
    NAVAMI("navami", BilingualText("நவமி", "Navami"), "⑨"),
}

data class DayObservance(
    val id: String,
    val title: BilingualText,
    val description: BilingualText,
    val category: ObservanceCategory,
    val virathamType: VirathamType? = null,
    val isGovtHoliday: Boolean = false,
)

data class TamilDayInfo(
    val dayCode: String,
    val gregorianYear: Int,
    val gregorianMonth: Int,
    val gregorianDay: Int,
    val tamilDate: TamilDate,
    val panchangam: PanchangamInfo,
    val observances: List<DayObservance>,
    val isSubhaMuhurtham: Boolean,
    val muhurthamNote: String = "",
)
