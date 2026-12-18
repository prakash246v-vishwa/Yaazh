package org.fossify.calendar.tamil.models

data class BilingualText(
    val ta: String,
    val en: String,
) {
    fun format(mode: Int): String = when (mode) {
        1 -> ta
        2 -> en
        else -> "$ta ($en)"
    }
}

@Suppress("MagicNumber")
object TamilConstants {
    const val DAYS_IN_WEEK = 7
    const val MONTHS_IN_YEAR = 12
    const val TITHIS_IN_MONTH = 30
    const val NAKSHATRAS_IN_ZODIAC = 27
    const val YOGAMS_COUNT = 27
    const val KARANAMS_IN_MONTH = 60
    const val CYCLE_YEARS = 60
    const val BASE_PRABHAVA_GREGORIAN_YEAR = 1987

    val TAMIL_MONTHS = listOf(
        BilingualText("சித்திரை", "Chithirai"),
        BilingualText("வைகாசி", "Vaikasi"),
        BilingualText("ஆனி", "Aani"),
        BilingualText("ஆடி", "Aadi"),
        BilingualText("ஆவணி", "Avani"),
        BilingualText("புரட்டாசி", "Purattasi"),
        BilingualText("ஐப்பசி", "Aippasi"),
        BilingualText("கார்த்திகை", "Karthigai"),
        BilingualText("மார்கழி", "Margazhi"),
        BilingualText("தை", "Thai"),
        BilingualText("மாசி", "Maasi"),
        BilingualText("பங்குனி", "Panguni")
    )

    val TAMIL_MONTH_GREGORIAN_SPANS = listOf(
        "Apr - May", "May - Jun", "Jun - Jul", "Jul - Aug",
        "Aug - Sep", "Sep - Oct", "Oct - Nov", "Nov - Dec",
        "Dec - Jan", "Jan - Feb", "Feb - Mar", "Mar - Apr"
    )

    // Indexed 0 = Monday .. 6 = Sunday (matching Joda DateTimeConstants.MONDAY=1 .. SUNDAY=7 minus 1)
    val TAMIL_WEEKDAYS = listOf(
        BilingualText("திங்கட்கிழமை", "Monday"),
        BilingualText("செவ்வாய்க்கிழமை", "Tuesday"),
        BilingualText("புதன்கிழமை", "Wednesday"),
        BilingualText("வியாழக்கிழமை", "Thursday"),
        BilingualText("வெள்ளிக்கிழமை", "Friday"),
        BilingualText("சனிக்கிழமை", "Saturday"),
        BilingualText("ஞாயிற்றுக்கிழமை", "Sunday")
    )

    val TAMIL_WEEKDAYS_SHORT = listOf(
        BilingualText("தி", "Mon"),
        BilingualText("செ", "Tue"),
        BilingualText("பு", "Wed"),
        BilingualText("வி", "Thu"),
        BilingualText("வெ", "Fri"),
        BilingualText("ச", "Sat"),
        BilingualText("ஞா", "Sun")
    )

    val TAMIL_YEARS = listOf(
        BilingualText("பிரபவ", "Prabhava"),
        BilingualText("விபவ", "Vibhava"),
        BilingualText("சுக்ல", "Sukla"),
        BilingualText("பிரமோதூத", "Pramodoota"),
        BilingualText("பிரஜோற்பத்தி", "Prajothpatti"),
        BilingualText("ஆங்கீரச", "Aangirasa"),
        BilingualText("ஸ்ரீமுக", "Srimukha"),
        BilingualText("பவ", "Bhava"),
        BilingualText("யுவ", "Yuva"),
        BilingualText("தாது", "Dhatu"),
        BilingualText("ஈஸ்வர", "Eswara"),
        BilingualText("வெகுதான்ய", "Bahudhanya"),
        BilingualText("பிரமாதி", "Pramathi"),
        BilingualText("விக்ரம", "Vikrama"),
        BilingualText("விஷு", "Vishu"),
        BilingualText("சித்ரபானு", "Chitrabhanu"),
        BilingualText("சுபானு", "Subhanu"),
        BilingualText("தாரண", "Tharana"),
        BilingualText("பார்த்திப", "Parthiba"),
        BilingualText("விய", "Viya"),
        BilingualText("சர்வஜித்", "Sarvajith"),
        BilingualText("சர்வதாரி", "Sarvadhari"),
        BilingualText("விரோதி", "Virodhi"),
        BilingualText("விக்ருதி", "Vikruthi"),
        BilingualText("கர", "Kara"),
        BilingualText("நந்தன", "Nandana"),
        BilingualText("விஜய", "Vijaya"),
        BilingualText("ஜய", "Jaya"),
        BilingualText("மன்மத", "Manmatha"),
        BilingualText("துன்முகி", "Durmukhi"),
        BilingualText("ஹேவிளம்பி", "Hevilambi"),
        BilingualText("விளம்பி", "Vilambi"),
        BilingualText("விகாரி", "Vikari"),
        BilingualText("சார்வரி", "Sarvari"),
        BilingualText("பிலவ", "Plava"),
        BilingualText("சுபகிருது", "Subhakrith"),
        BilingualText("சோபகிருது", "Sobhakrith"),
        BilingualText("குரோதி", "Krodhi"),
        BilingualText("விசுவாவசு", "Visuvavasu"),
        BilingualText("பராபவ", "Parabhava"),
        BilingualText("பிலவங்க", "Plavanga"),
        BilingualText("கீலக", "Keelaka"),
        BilingualText("சௌமிய", "Saumya"),
        BilingualText("சாதாரண", "Sadharana"),
        BilingualText("விரோதிகிருது", "Virodhikrith"),
        BilingualText("பரிதாபி", "Paridhabi"),
        BilingualText("பிரமாதீச", "Pramadheesa"),
        BilingualText("ஆனந்த", "Ananda"),
        BilingualText("ராட்சச", "Rakshasa"),
        BilingualText("நள", "Nala"),
        BilingualText("பிங்கள", "Pingala"),
        BilingualText("காளயுக்தி", "Kalayukthi"),
        BilingualText("சித்தார்த்தி", "Siddharthi"),
        BilingualText("ரௌத்திரி", "Raudhri"),
        BilingualText("துன்மதி", "Durmathi"),
        BilingualText("துந்துபி", "Dundhubi"),
        BilingualText("ருத்ரோத்காரி", "Rudhrodhgari"),
        BilingualText("ரக்தாட்சி", "Raktakshi"),
        BilingualText("குரோதன", "Krodhana"),
        BilingualText("அக்ஷய", "Akshaya")
    )

    val TITHI_NAMES = listOf(
        BilingualText("பிரதமை", "Prathamai"),
        BilingualText("துவிதியை", "Dwitiyai"),
        BilingualText("திருதியை", "Tritiyai"),
        BilingualText("சதுர்த்தி", "Chaturthi"),
        BilingualText("பஞ்சமி", "Panchami"),
        BilingualText("சஷ்டி", "Sashti"),
        BilingualText("சப்தமி", "Saptami"),
        BilingualText("அஷ்டமி", "Ashtami"),
        BilingualText("நவமி", "Navami"),
        BilingualText("தசமி", "Dasami"),
        BilingualText("ஏகாதசி", "Ekadashi"),
        BilingualText("துவாதசி", "Dwadashi"),
        BilingualText("திரயோதசி", "Trayodashi"),
        BilingualText("சதுர்தசி", "Chaturdashi")
    )

    val POURNAMI = BilingualText("பௌர்ணமி", "Pournami")
    val AMAVASAI = BilingualText("அமாவாசை", "Amavasai")
    val PAKSHA_VALARPIRAI = BilingualText("வளர்பிறை", "Valarpirai (Shukla)")
    val PAKSHA_THEIPIRAI = BilingualText("தேய்பிறை", "Theipirai (Krishna)")

    val NAKSHATRAS = listOf(
        BilingualText("அசுவினி", "Ashwini"),
        BilingualText("பரணி", "Bharani"),
        BilingualText("கார்த்திகை", "Krithigai"),
        BilingualText("ரோகிணி", "Rohini"),
        BilingualText("மிருகசீரிஷம்", "Mrigashirsham"),
        BilingualText("திருவாதிரை", "Thiruvadirai"),
        BilingualText("புனர்பூசம்", "Punarpoosam"),
        BilingualText("பூசம்", "Poosam"),
        BilingualText("ஆயில்யம்", "Ayilyam"),
        BilingualText("மகம்", "Magam"),
        BilingualText("பூரம்", "Pooram"),
        BilingualText("உத்திரம்", "Uthiram"),
        BilingualText("ஹஸ்தம்", "Hastham"),
        BilingualText("சித்திரை", "Chithirai"),
        BilingualText("சுவாதி", "Swathi"),
        BilingualText("விசாகம்", "Visagam"),
        BilingualText("அனுஷம்", "Anusham"),
        BilingualText("கேட்டை", "Kettai"),
        BilingualText("மூலம்", "Moolam"),
        BilingualText("பூராடம்", "Pooradam"),
        BilingualText("உத்திராடம்", "Uthiradam"),
        BilingualText("திருவோணம்", "Thiruvonam"),
        BilingualText("அவிட்டம்", "Avittam"),
        BilingualText("சதயம்", "Sadayam"),
        BilingualText("பூரட்டாதி", "Poorattadhi"),
        BilingualText("உத்திரட்டாதி", "Uthirattadhi"),
        BilingualText("ரேவதி", "Revathi")
    )

    val YOGAMS = listOf(
        BilingualText("விஷ்கம்பம்", "Vishkambham"),
        BilingualText("பிரீதி", "Preethi"),
        BilingualText("ஆயுஷ்மான்", "Ayushman"),
        BilingualText("சௌபாக்கியம்", "Saubhagyam"),
        BilingualText("சோபனம்", "Sobhanam"),
        BilingualText("அதிகண்டம்", "Athigandam"),
        BilingualText("சுகர்மம்", "Sukarmam"),
        BilingualText("திருதி", "Dhrithi"),
        BilingualText("சூலம்", "Shoolam"),
        BilingualText("கண்டம்", "Gandam"),
        BilingualText("விருத்தி", "Vriddhi"),
        BilingualText("துருவம்", "Dhruvam"),
        BilingualText("வியாகாதம்", "Vyaghatham"),
        BilingualText("ஹர்ஷணம்", "Harshanam"),
        BilingualText("வஜ்ரம்", "Vajram"),
        BilingualText("சித்தி", "Siddhi"),
        BilingualText("வியதீபாதம்", "Vyatipatam"),
        BilingualText("வாரியான்", "Variyan"),
        BilingualText("பரிகம்", "Parigham"),
        BilingualText("சிவம்", "Sivam"),
        BilingualText("சித்தம்", "Siddham"),
        BilingualText("சாத்தியம்", "Sadhyam"),
        BilingualText("சுபம்", "Subham"),
        BilingualText("சுப்ரம்", "Subram"),
        BilingualText("பிரம்மா", "Brahma"),
        BilingualText("மாஹேந்திரம்", "Mahendram"),
        BilingualText("வைதிருதி", "Vaidhriti")
    )

    val KARANAM_MOVABLE = listOf(
        BilingualText("பவம்", "Bava"),
        BilingualText("பாலவம்", "Balava"),
        BilingualText("கௌலவம்", "Kaulava"),
        BilingualText("தைதுலம்", "Taitila"),
        BilingualText("கரசை", "Garaja"),
        BilingualText("வணிசை", "Vanija"),
        BilingualText("பத்திரை (விஷ்டி)", "Vishti")
    )

    val KARANAM_KIMSTUGHNA = BilingualText("கிம்ஸ்துக்னம்", "Kimstughna")
    val KARANAM_SHAKUNI = BilingualText("சகுனி", "Shakuni")
    val KARANAM_CHATUSHPADA = BilingualText("சதுஷ்பாதம்", "Chatushpada")
    val KARANAM_NAGA = BilingualText("நாகவம்", "Naga")

    val RASIS = listOf(
        BilingualText("மேஷம்", "Mesham"),
        BilingualText("ரிஷபம்", "Rishabam"),
        BilingualText("மிதுனம்", "Mithunam"),
        BilingualText("கடகம்", "Kadagam"),
        BilingualText("சிம்மம்", "Simmam"),
        BilingualText("கன்னி", "Kanni"),
        BilingualText("துலாம்", "Thulam"),
        BilingualText("விருச்சிகம்", "Viruchigam"),
        BilingualText("தனுசு", "Dhanusu"),
        BilingualText("மகரம்", "Magaram"),
        BilingualText("கும்பம்", "Kumbam"),
        BilingualText("மீனம்", "Meenam")
    )

    // Indexed 0 = Monday .. 6 = Sunday
    val SHOOLAM_BY_WEEKDAY = listOf(
        BilingualText("கிழக்கு (பரிகாரம்: தயிர்)", "East (Remedy: Curd)"),
        BilingualText("வடக்கு (பரிகாரம்: பால்)", "North (Remedy: Milk)"),
        BilingualText("வடக்கு (பரிகாரம்: பால்)", "North (Remedy: Milk)"),
        BilingualText("தெற்கு (பரிகாரம்: தைலம்)", "South (Remedy: Oil)"),
        BilingualText("மேற்கு (பரிகாரம்: வெல்லம்)", "West (Remedy: Jaggery)"),
        BilingualText("கிழக்கு (பரிகாரம்: தயிர்)", "East (Remedy: Curd)"),
        BilingualText("மேற்கு (பரிகாரம்: வெல்லம்)", "West (Remedy: Jaggery)")
    )

    // 1-based octant of daytime (sunrise -> sunset split into 8 equal parts)
    // Indexed 0 = Monday .. 6 = Sunday
    val RAHU_OCTANT = intArrayOf(2, 7, 5, 6, 4, 3, 8)
    val YAMAGANDAM_OCTANT = intArrayOf(4, 3, 2, 1, 7, 6, 5)
    val KULIGAI_OCTANT = intArrayOf(6, 5, 4, 3, 2, 1, 7)

    // Traditional Tamil Nalla Neram windows (minutes from midnight: morningStart, morningEnd, eveningStart, eveningEnd)
    // Indexed 0 = Monday .. 6 = Sunday
    val NALLA_NERAM_WINDOWS = arrayOf(
        intArrayOf(375, 435, 975, 1035), // Mon: 6:15-7:15 AM, 4:15-5:15 PM
        intArrayOf(465, 525, 975, 1035), // Tue: 7:45-8:45 AM, 4:15-5:15 PM
        intArrayOf(555, 615, 975, 1035), // Wed: 9:15-10:15 AM, 4:15-5:15 PM
        intArrayOf(645, 705, 975, 1035), // Thu: 10:45-11:45 AM, 4:15-5:15 PM
        intArrayOf(555, 615, 975, 1035), // Fri: 9:15-10:15 AM, 4:15-5:15 PM
        intArrayOf(465, 525, 975, 1035), // Sat: 7:45-8:45 AM, 4:15-5:15 PM
        intArrayOf(465, 525, 915, 975)   // Sun: 7:45-8:45 AM, 3:15-4:15 PM
    )

    // Traditional Gowri Nalla Neram windows (minutes from midnight: morningStart, morningEnd, eveningStart, eveningEnd)
    // Indexed 0 = Monday .. 6 = Sunday
    val GOWRI_NALLA_NERAM_WINDOWS = arrayOf(
        intArrayOf(555, 615, 1095, 1155), // Mon: 9:15-10:15 AM, 6:15-7:15 PM
        intArrayOf(645, 705, 1155, 1215), // Tue: 10:45-11:45 AM, 7:15-8:15 PM
        intArrayOf(645, 705, 1095, 1155), // Wed: 10:45-11:45 AM, 6:15-7:15 PM
        intArrayOf(375, 435, 1155, 1215), // Thu: 6:15-7:15 AM, 7:15-8:15 PM
        intArrayOf(465, 525, 1095, 1155), // Fri: 7:45-8:45 AM, 6:15-7:15 PM
        intArrayOf(645, 705, 1035, 1095), // Sat: 10:45-11:45 AM, 5:15-6:15 PM
        intArrayOf(645, 705, 1095, 1155)  // Sun: 10:45-11:45 AM, 6:15-7:15 PM
    )
}
