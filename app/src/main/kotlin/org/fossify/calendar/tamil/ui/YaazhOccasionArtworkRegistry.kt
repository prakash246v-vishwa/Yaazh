package org.fossify.calendar.tamil.ui

import androidx.annotation.DrawableRes
import org.fossify.calendar.R
import org.fossify.calendar.tamil.models.DayObservance
import org.fossify.calendar.tamil.models.ObservanceCategory
import org.fossify.calendar.tamil.models.VirathamType

enum class OccasionScope {
    FESTIVAL,
    VIRATHAM,
    GOVT_HOLIDAY,
    MUHURTHAM,
    FALLBACK,
}

data class OccasionArtwork(
    val occasionId: String,
    val scope: OccasionScope,
    @DrawableRes val illustrationRes: Int,
    @DrawableRes val tileIconRes: Int,
    val labelTa: String,
    val labelEn: String,
)

/**
 * Centralized artwork registry mapping every YAAZH festival, viratham, Muhurtham,
 * Indian holiday, and fallback category to its own dedicated VectorDrawable assets.
 */
object YaazhOccasionArtworkRegistry {
    const val FALLBACK_FESTIVAL_ID = "fallback_festival"
    const val FALLBACK_VIRATHAM_ID = "fallback_viratham"
    const val FALLBACK_HOLIDAY_ID = "fallback_holiday"

    fun allRegisteredOccasions(): List<OccasionArtwork> = OccasionArtworkData.ENTRIES

    fun byId(occasionId: String): OccasionArtwork? = OccasionArtworkData.BY_ID[occasionId]

    fun resolve(observance: DayObservance): OccasionArtwork {
        val fromViratham = observance.virathamType?.let { vType ->
            if (observance.id == "maha_shivaratri") {
                OccasionArtworkData.BY_ID.getValue("maha_shivaratri")
            } else {
                resolveVirathamType(vType.key)
            }
        }
        return fromViratham
            ?: OccasionArtworkData.resolveByRawId(observance.id)
            ?: OccasionArtworkData.resolveByText("${observance.title.en} ${observance.title.ta}")
            ?: fallbackForCategory(observance.category, observance.isGovtHoliday)
    }

    fun resolveVirathamType(typeKey: String): OccasionArtwork? {
        val normalized = when (typeKey.lowercase()) {
            "shivaratri", "masa_shivaratri", "viratham_masa_shivaratri" -> "viratham_masa_shivaratri"
            else -> "viratham_${typeKey.lowercase().removePrefix("viratham_")}"
        }
        return OccasionArtworkData.BY_ID[normalized] ?: OccasionArtworkData.resolveByRawId(typeKey)
    }

    fun resolveMuhurtham(isPreferred: Boolean): OccasionArtwork {
        val key = if (isPreferred) "muhurtham_valarpirai" else "muhurtham_theipirai"
        return OccasionArtworkData.BY_ID.getValue(key)
    }

    fun resolveForEventOrNull(title: String, importId: String = ""): OccasionArtwork? {
        val fromId = if (importId.isNotBlank()) OccasionArtworkData.resolveByRawId(importId) else null
        return fromId ?: OccasionArtworkData.resolveByText(title)
    }

    fun resolveForDisplayRow(
        rawId: String,
        title: String,
        category: ObservanceCategory,
        isGovtHoliday: Boolean = false,
        isPreferredMuhurtham: Boolean = true,
    ): OccasionArtwork {
        val fromRow = if (category == ObservanceCategory.MUHURTHAM) {
            resolveMuhurtham(isPreferredMuhurtham)
        } else {
            val byId = if (rawId.isNotBlank()) OccasionArtworkData.resolveByRawId(rawId) else null
            byId ?: OccasionArtworkData.resolveByText(title)
        }
        return fromRow ?: fallbackForCategory(category, isGovtHoliday)
    }

    fun fallbackForCategory(category: ObservanceCategory, isGovtHoliday: Boolean = false): OccasionArtwork {
        val fallbackId = when {
            category == ObservanceCategory.VIRATHAM -> FALLBACK_VIRATHAM_ID
            category == ObservanceCategory.MUHURTHAM -> "muhurtham_valarpirai"
            category == ObservanceCategory.GOVT_HOLIDAY || isGovtHoliday -> FALLBACK_HOLIDAY_ID
            else -> FALLBACK_FESTIVAL_ID
        }
        return OccasionArtworkData.BY_ID.getValue(fallbackId)
    }

    fun canonicalKeyForDeduplication(observance: DayObservance): String {
        return resolve(observance).occasionId
    }
}

private object OccasionArtworkData {
    fun resolveByRawId(rawId: String): OccasionArtwork? {
        val stripped = rawId.trim().lowercase().replace(Regex("^\\d{4}_"), "")
        val aliased = ID_ALIASES[stripped] ?: stripped
        return BY_ID[aliased]
    }

    fun resolveByText(text: String): OccasionArtwork? {
        val lower = text.trim().lowercase()
        if (lower.isEmpty()) return null
        val matchedId = KEYWORD_RULES.firstOrNull { (keywords, _) ->
            keywords.any { lower.contains(it) }
        }?.second
        return matchedId?.let { BY_ID[it] }
    }

    private fun item(
        id: String,
        scope: OccasionScope,
        @DrawableRes illRes: Int,
        @DrawableRes tileRes: Int,
        ta: String,
        en: String,
    ) = OccasionArtwork(id, scope, illRes, tileRes, ta, en)

    val ENTRIES: List<OccasionArtwork> = listOf(
        // New Year & Pongal Cycle
        item(
            "english_new_year", OccasionScope.GOVT_HOLIDAY,
            R.drawable.ic_occ_english_new_year, R.drawable.ic_tile_english_new_year,
            "ஆங்கிலப் புத்தாண்டு", "New Year's Day"
        ),
        item(
            "tamil_puthandu", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_tamil_puthandu, R.drawable.ic_tile_tamil_puthandu,
            "தமிழ் புத்தாண்டு", "Tamil Puthandu"
        ),
        item(
            "bhogi", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_bhogi, R.drawable.ic_tile_bhogi,
            "போகிப் பண்டிகை", "Bhogi"
        ),
        item(
            "thai_pongal", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_thai_pongal, R.drawable.ic_tile_thai_pongal,
            "தைப் பொங்கல்", "Thai Pongal"
        ),
        item(
            "mattu_pongal", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_mattu_pongal, R.drawable.ic_tile_mattu_pongal,
            "மாட்டுப் பொங்கல்", "Mattu Pongal"
        ),
        item(
            "thiruvalluvar_day", OccasionScope.GOVT_HOLIDAY,
            R.drawable.ic_occ_thiruvalluvar_day, R.drawable.ic_tile_thiruvalluvar_day,
            "திருவள்ளுவர் தினம்", "Thiruvalluvar Day"
        ),
        item(
            "kaanum_pongal", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_kaanum_pongal, R.drawable.ic_tile_kaanum_pongal,
            "காணும் பொங்கல் / உழவர் திருநாள்", "Kaanum Pongal / Uzhavar Thirunal"
        ),
        item(
            "regional_harvest_new_year", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_regional_harvest_new_year, R.drawable.ic_tile_regional_harvest_new_year,
            "மகர சங்கராந்தி / அறுவடைத் திருநாள்", "Makar Sankranti / Regional Harvest"
        ),

        // Tamil & Hindu Festivals
        item(
            "thaipusam", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_thaipusam, R.drawable.ic_tile_thaipusam,
            "தைப்பூசம்", "Thaipusam"
        ),
        item(
            "maha_shivaratri", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_maha_shivaratri, R.drawable.ic_tile_maha_shivaratri,
            "மகா சிவராத்திரி", "Maha Shivaratri"
        ),
        item(
            "panguni_uthiram", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_panguni_uthiram, R.drawable.ic_tile_panguni_uthiram,
            "பங்குனி உத்திரம்", "Panguni Uthiram"
        ),
        item(
            "chitra_pournami", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_chitra_pournami, R.drawable.ic_tile_chitra_pournami,
            "சித்ரா பௌர்ணமி", "Chitra Pournami"
        ),
        item(
            "vaikasi_visakam", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_vaikasi_visakam, R.drawable.ic_tile_vaikasi_visakam,
            "வைகாசி விசாகம்", "Vaikasi Visakam"
        ),
        item(
            "aadi_perukku", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_aadi_perukku, R.drawable.ic_tile_aadi_perukku,
            "ஆடிப்பெருக்கு", "Aadi Perukku"
        ),
        item(
            "avani_avittam", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_avani_avittam, R.drawable.ic_tile_avani_avittam,
            "ஆவணி அவிட்டம்", "Avani Avittam"
        ),
        item(
            "krishna_jayanthi", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_krishna_jayanthi, R.drawable.ic_tile_krishna_jayanthi,
            "கிருஷ்ண ஜெயந்தி", "Krishna Jayanthi"
        ),
        item(
            "vinayagar_chaturthi", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_vinayagar_chaturthi, R.drawable.ic_tile_vinayagar_chaturthi,
            "விநாயகர் சதுர்த்தி", "Vinayagar Chaturthi"
        ),
        item(
            "navaratri", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_navaratri, R.drawable.ic_tile_navaratri,
            "நவராத்திரி கொலு", "Navaratri Golu"
        ),
        item(
            "saraswati_pooja", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_saraswati_pooja, R.drawable.ic_tile_saraswati_pooja,
            "சரஸ்வதி பூஜை", "Saraswati Pooja"
        ),
        item(
            "ayudha_pooja", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_ayudha_pooja, R.drawable.ic_tile_ayudha_pooja,
            "ஆயுத பூஜை", "Ayudha Pooja"
        ),
        item(
            "vijayadashami", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_vijayadashami, R.drawable.ic_tile_vijayadashami,
            "விஜயதசமி", "Vijayadashami"
        ),
        item(
            "deepavali", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_deepavali, R.drawable.ic_tile_deepavali,
            "தீபாவளி", "Deepavali"
        ),
        item(
            "skanda_sashti", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_skanda_sashti, R.drawable.ic_tile_skanda_sashti,
            "கந்த சஷ்டி", "Skanda Sashti"
        ),
        item(
            "karthigai_deepam", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_karthigai_deepam, R.drawable.ic_tile_karthigai_deepam,
            "திருக்கார்த்திகை தீபம்", "Karthigai Deepam"
        ),
        item(
            "vaikunta_ekadashi", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_vaikunta_ekadashi, R.drawable.ic_tile_vaikunta_ekadashi,
            "வைகுண்ட ஏகாதசி", "Vaikunta Ekadashi"
        ),
        item(
            "hanuman_jayanti", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_hanuman_jayanti, R.drawable.ic_tile_hanuman_jayanti,
            "அனுமன் ஜெயந்தி", "Hanuman Jayanti"
        ),
        item(
            "ugadi", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_ugadi, R.drawable.ic_tile_ugadi,
            "யுகாதி", "Ugadi"
        ),
        item(
            "holi", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_holi, R.drawable.ic_tile_holi,
            "ஹோலி", "Holi"
        ),
        item(
            "onam", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_onam, R.drawable.ic_tile_onam,
            "ஓணம்", "Onam"
        ),
        item(
            "ram_navami", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_ram_navami, R.drawable.ic_tile_ram_navami,
            "ஸ்ரீ ராம நவமி", "Ram Navami"
        ),
        item(
            "vasant_panchami", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_vasant_panchami, R.drawable.ic_tile_vasant_panchami,
            "வசந்த பஞ்சமி", "Vasant Panchami"
        ),
        item(
            "rath_yatra", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_rath_yatra, R.drawable.ic_tile_rath_yatra,
            "ரத யாத்திரை", "Rath Yatra"
        ),
        item(
            "raksha_bandhan", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_raksha_bandhan, R.drawable.ic_tile_raksha_bandhan,
            "ரக்ஷா பந்தன்", "Raksha Bandhan"
        ),
        item(
            "karwa_chouth", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_karwa_chouth, R.drawable.ic_tile_karwa_chouth,
            "கர்வா சௌத்", "Karwa Chouth"
        ),
        item(
            "govardhan_puja", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_govardhan_puja, R.drawable.ic_tile_govardhan_puja,
            "கோவர்த்தன பூஜை", "Govardhan Puja"
        ),
        item(
            "bhai_duj", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_bhai_duj, R.drawable.ic_tile_bhai_duj,
            "பாய் தூஜ்", "Bhai Duj"
        ),
        item(
            "chhath_puja", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_chhath_puja, R.drawable.ic_tile_chhath_puja,
            "சத் பூஜை", "Chhath Puja"
        ),
        item(
            "guru_purnima", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_guru_purnima, R.drawable.ic_tile_guru_purnima,
            "குரு பூர்ணிமா", "Guru Purnima"
        ),
        item(
            "buddha_purnima", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_buddha_purnima, R.drawable.ic_tile_buddha_purnima,
            "புத்த பூர்ணிமா", "Buddha Purnima"
        ),
        item(
            "mahavir_jayanti", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_mahavir_jayanti, R.drawable.ic_tile_mahavir_jayanti,
            "மகாவீர் ஜெயந்தி", "Mahavir Jayanti"
        ),
        item(
            "guru_nanak_jayanti", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_guru_nanak_jayanti, R.drawable.ic_tile_guru_nanak_jayanti,
            "குரு நானக் ஜெயந்தி", "Guru Nanak Jayanti"
        ),
        item(
            "sikh_gurpurab", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_sikh_gurpurab, R.drawable.ic_tile_sikh_gurpurab,
            "சீக்கிய குருபூரப்", "Sikh Gurpurab"
        ),

        // Christian, Islamic & Parsi Festivals
        item(
            "christmas", OccasionScope.GOVT_HOLIDAY,
            R.drawable.ic_occ_christmas, R.drawable.ic_tile_christmas,
            "கிறிஸ்துமஸ்", "Christmas"
        ),
        item(
            "good_friday", OccasionScope.GOVT_HOLIDAY,
            R.drawable.ic_occ_good_friday, R.drawable.ic_tile_good_friday,
            "புனித வெள்ளி", "Good Friday"
        ),
        item(
            "easter", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_easter, R.drawable.ic_tile_easter,
            "ஈஸ்டர் திருநாள்", "Easter Sunday"
        ),
        item(
            "ramzan", OccasionScope.GOVT_HOLIDAY,
            R.drawable.ic_occ_ramzan, R.drawable.ic_tile_ramzan,
            "ரம்ஜான் (ஈத் உல் பித்ர்)", "Ramzan (Id-ul-Fitr)"
        ),
        item(
            "bakrid", OccasionScope.GOVT_HOLIDAY,
            R.drawable.ic_occ_bakrid, R.drawable.ic_tile_bakrid,
            "பக்ரீத் (ஈத் உல் அஸா)", "Bakrid (Id-ul-Zuha)"
        ),
        item(
            "muharram", OccasionScope.GOVT_HOLIDAY,
            R.drawable.ic_occ_muharram, R.drawable.ic_tile_muharram,
            "மொஹரம்", "Muharram"
        ),
        item(
            "milad_un_nabi", OccasionScope.GOVT_HOLIDAY,
            R.drawable.ic_occ_milad_un_nabi, R.drawable.ic_tile_milad_un_nabi,
            "மிலாது நபி", "Milad-un-Nabi"
        ),
        item(
            "jumat_ul_vida", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_jumat_ul_vida, R.drawable.ic_tile_jumat_ul_vida,
            "ஜுமாத் உல் விதா", "Jamat-Ul-Vida"
        ),
        item(
            "hazarat_ali", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_hazarat_ali, R.drawable.ic_tile_hazarat_ali,
            "ஹசரத் அலி பிறந்தநாள்", "Hazarat Ali's Birthday"
        ),
        item(
            "parsi_navroz", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_parsi_navroz, R.drawable.ic_tile_parsi_navroz,
            "பார்சி புத்தாண்டு (நவ்ரோஸ்)", "Parsi New Year / Navroz"
        ),

        // 12 Monthly Virathams & Sacred Lunar Observances
        item(
            "viratham_pournami", OccasionScope.VIRATHAM,
            R.drawable.ic_occ_viratham_pournami, R.drawable.ic_tile_viratham_pournami,
            VirathamType.POURNAMI.title.ta, VirathamType.POURNAMI.title.en
        ),
        item(
            "viratham_amavasai", OccasionScope.VIRATHAM,
            R.drawable.ic_occ_viratham_amavasai, R.drawable.ic_tile_viratham_amavasai,
            VirathamType.AMAVASAI.title.ta, VirathamType.AMAVASAI.title.en
        ),
        item(
            "viratham_ekadashi", OccasionScope.VIRATHAM,
            R.drawable.ic_occ_viratham_ekadashi, R.drawable.ic_tile_viratham_ekadashi,
            VirathamType.EKADASHI.title.ta, VirathamType.EKADASHI.title.en
        ),
        item(
            "viratham_pradosham", OccasionScope.VIRATHAM,
            R.drawable.ic_occ_viratham_pradosham, R.drawable.ic_tile_viratham_pradosham,
            VirathamType.PRADOSHAM.title.ta, VirathamType.PRADOSHAM.title.en
        ),
        item(
            "viratham_sankatahara_chaturthi", OccasionScope.VIRATHAM,
            R.drawable.ic_occ_viratham_sankatahara_chaturthi,
            R.drawable.ic_tile_viratham_sankatahara_chaturthi,
            VirathamType.SANKATAHARA_CHATURTHI.title.ta, VirathamType.SANKATAHARA_CHATURTHI.title.en
        ),
        item(
            "viratham_chaturthi", OccasionScope.VIRATHAM,
            R.drawable.ic_occ_viratham_chaturthi, R.drawable.ic_tile_viratham_chaturthi,
            VirathamType.CHATURTHI.title.ta, VirathamType.CHATURTHI.title.en
        ),
        item(
            "viratham_sashti", OccasionScope.VIRATHAM,
            R.drawable.ic_occ_viratham_sashti, R.drawable.ic_tile_viratham_sashti,
            VirathamType.SASHTI.title.ta, VirathamType.SASHTI.title.en
        ),
        item(
            "viratham_krithigai", OccasionScope.VIRATHAM,
            R.drawable.ic_occ_viratham_krithigai, R.drawable.ic_tile_viratham_krithigai,
            VirathamType.KRITHIGAI.title.ta, VirathamType.KRITHIGAI.title.en
        ),
        item(
            "viratham_thiruvonam", OccasionScope.VIRATHAM,
            R.drawable.ic_occ_viratham_thiruvonam, R.drawable.ic_tile_viratham_thiruvonam,
            VirathamType.THIRUVONAM.title.ta, VirathamType.THIRUVONAM.title.en
        ),
        item(
            "viratham_masa_shivaratri", OccasionScope.VIRATHAM,
            R.drawable.ic_occ_viratham_masa_shivaratri, R.drawable.ic_tile_viratham_masa_shivaratri,
            VirathamType.SHIVARATRI.title.ta, VirathamType.SHIVARATRI.title.en
        ),
        item(
            "viratham_ashtami", OccasionScope.VIRATHAM,
            R.drawable.ic_occ_viratham_ashtami, R.drawable.ic_tile_viratham_ashtami,
            VirathamType.ASHTAMI.title.ta, VirathamType.ASHTAMI.title.en
        ),
        item(
            "viratham_navami", OccasionScope.VIRATHAM,
            R.drawable.ic_occ_viratham_navami, R.drawable.ic_tile_viratham_navami,
            VirathamType.NAVAMI.title.ta, VirathamType.NAVAMI.title.en
        ),

        // National, Cultural & International Observances
        item(
            "republic_day", OccasionScope.GOVT_HOLIDAY,
            R.drawable.ic_occ_republic_day, R.drawable.ic_tile_republic_day,
            "குடியரசு தினம்", "Republic Day"
        ),
        item(
            "independence_day", OccasionScope.GOVT_HOLIDAY,
            R.drawable.ic_occ_independence_day, R.drawable.ic_tile_independence_day,
            "சுதந்திர தினம்", "Independence Day"
        ),
        item(
            "gandhi_jayanti", OccasionScope.GOVT_HOLIDAY,
            R.drawable.ic_occ_gandhi_jayanti, R.drawable.ic_tile_gandhi_jayanti,
            "காந்தி ஜெயந்தி", "Gandhi Jayanti"
        ),
        item(
            "may_day", OccasionScope.GOVT_HOLIDAY,
            R.drawable.ic_occ_may_day, R.drawable.ic_tile_may_day,
            "தொழிலாளர் தினம்", "May Day"
        ),
        item(
            "jayanti_social_leader", OccasionScope.GOVT_HOLIDAY,
            R.drawable.ic_occ_jayanti_social_leader, R.drawable.ic_tile_jayanti_social_leader,
            "தேசியத் தலைவர் பிறந்தநாள்", "National Leader Jayanti"
        ),
        item(
            "saint_poet_jayanti", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_saint_poet_jayanti, R.drawable.ic_tile_saint_poet_jayanti,
            "புலவர் / ஞானி ஜெயந்தி", "Saint & Poet Jayanti"
        ),
        item(
            "yoga_day", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_yoga_day, R.drawable.ic_tile_yoga_day,
            "சர்வதேச யோகா தினம்", "International Yoga Day"
        ),
        item(
            "womens_day", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_womens_day, R.drawable.ic_tile_womens_day,
            "சர்வதேச மகளிர் தினம்", "International Women's Day"
        ),
        item(
            "teachers_day", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_teachers_day, R.drawable.ic_tile_teachers_day,
            "ஆசிரியர் தினம்", "Teachers' Day"
        ),
        item(
            "childrens_day", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_childrens_day, R.drawable.ic_tile_childrens_day,
            "குழந்தைகள் தினம்", "Children's Day"
        ),
        item(
            "mothers_day", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_mothers_day, R.drawable.ic_tile_mothers_day,
            "அன்னையர் தினம்", "Mother's Day"
        ),
        item(
            "fathers_day", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_fathers_day, R.drawable.ic_tile_fathers_day,
            "தந்தையர் தினம்", "Father's Day"
        ),
        item(
            "valentines_day", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_valentines_day, R.drawable.ic_tile_valentines_day,
            "காதலர் தினம்", "Valentine's Day"
        ),
        item(
            "friendship_day", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_friendship_day, R.drawable.ic_tile_friendship_day,
            "நண்பர்கள் தினம்", "Friendship Day"
        ),
        item(
            "mens_day", OccasionScope.FESTIVAL,
            R.drawable.ic_occ_mens_day, R.drawable.ic_tile_mens_day,
            "சர்வதேச ஆடவர் தினம்", "International Men's Day"
        ),

        // Muhurtham & Category-Specific Neutral Fallbacks
        item(
            "muhurtham_valarpirai", OccasionScope.MUHURTHAM,
            R.drawable.ic_occ_muhurtham_valarpirai, R.drawable.ic_tile_muhurtham_valarpirai,
            "வளர்பிறை சுப முகூர்த்தம்", "Valarpirai Subha Muhurtham"
        ),
        item(
            "muhurtham_theipirai", OccasionScope.MUHURTHAM,
            R.drawable.ic_occ_muhurtham_theipirai, R.drawable.ic_tile_muhurtham_theipirai,
            "தேய்பிறை முகூர்த்தம்", "Theipirai Muhurtham"
        ),
        item(
            YaazhOccasionArtworkRegistry.FALLBACK_FESTIVAL_ID, OccasionScope.FALLBACK,
            R.drawable.ic_occ_fallback_festival, R.drawable.ic_tile_fallback_festival,
            "பண்டிகை / சிறப்பு நாள்", "Festival / Special Day"
        ),
        item(
            YaazhOccasionArtworkRegistry.FALLBACK_VIRATHAM_ID, OccasionScope.FALLBACK,
            R.drawable.ic_occ_fallback_viratham, R.drawable.ic_tile_fallback_viratham,
            "விரத நாள்", "Viratham Observance"
        ),
        item(
            YaazhOccasionArtworkRegistry.FALLBACK_HOLIDAY_ID, OccasionScope.FALLBACK,
            R.drawable.ic_occ_fallback_holiday, R.drawable.ic_tile_fallback_holiday,
            "பொது விடுமுறை", "Public Holiday"
        ),
    )

    val BY_ID: Map<String, OccasionArtwork> = ENTRIES.associateBy { it.occasionId }

    val ID_ALIASES: Map<String, String> = mapOf(
        "newyear" to "english_new_year",
        "pongal" to "thai_pongal",
        "mattupongal_thiruvalluvar" to "mattu_pongal",
        "thiruvalluvar" to "thiruvalluvar_day",
        "uzhavar" to "kaanum_pongal",
        "republic" to "republic_day",
        "puthandu" to "tamil_puthandu",
        "mayday" to "may_day",
        "independence" to "independence_day",
        "vinayagar" to "vinayagar_chaturthi",
        "gandhi" to "gandhi_jayanti",
        "guru_nanak" to "guru_nanak_jayanti",
        "vaikunta_ekadashi_dec" to "vaikunta_ekadashi",
        "masa_shivaratri" to "viratham_masa_shivaratri",
    )

    // Ordered from highest specificity to lowest so compound names never collide.
    val KEYWORD_RULES: List<Pair<List<String>, String>> = listOf(
        listOf("sankatahara", "சங்கடஹர") to "viratham_sankatahara_chaturthi",
        listOf("vinayagar", "vinayak", "ganesh", "விநாயகர்") to "vinayagar_chaturthi",
        listOf("karaka chathurthi", "karaka chaturthi", "karwa chouth", "karva chauth") to "karwa_chouth",
        listOf("chaturthi", "சதுர்த்தி") to "viratham_chaturthi",
        listOf("vaikunta", "வைகுண்ட") to "vaikunta_ekadashi",
        listOf("ekadashi", "ஏகாதசி") to "viratham_ekadashi",
        listOf("maha shivaratri", "maha shivratri", "மகா சிவராத்திரி") to "maha_shivaratri",
        listOf("shivaratri", "shivratri", "சிவராத்திரி") to "viratham_masa_shivaratri",
        listOf("chitra pournami", "சித்ரா பௌர்ணமி") to "chitra_pournami",
        listOf("guru purnima") to "guru_purnima",
        listOf("buddha purnima", "budha purnima", "vesak", "புத்த பூர்ணிமா") to "buddha_purnima",
        listOf("pournami", "பௌர்ணமி") to "viratham_pournami",
        listOf("amavasai", "அமாவாசை") to "viratham_amavasai",
        listOf("pradosham", "பிரதோஷம்") to "viratham_pradosham",
        listOf("skanda sashti", "soorasamharam", "கந்த சஷ்டி") to "skanda_sashti",
        listOf("chhat puja", "chhath puja", "surya sashthi", "surya shashthi") to "chhath_puja",
        listOf("sashti", "shashthi", "சஷ்டி") to "viratham_sashti",
        listOf("krithigai", "கிருத்திகை") to "viratham_krithigai",
        listOf("krishna jayanthi", "janmashtami", "கிருஷ்ண ஜெயந்தி") to "krishna_jayanthi",
        listOf("ayudha pooja", "mahashtami", "ஆயுத பூஜை") to "ayudha_pooja",
        listOf("saraswati pooja", "saraswati puja", "mahanavmi", "mahanavami", "durga puja", "சரஸ்வதி பூஜை") to
            "saraswati_pooja",
        listOf("vasant panchami", "vasant panchmi", "basant panchami", "sri panchami") to "vasant_panchami",
        listOf("navaratri", "navratri", "navratra", "saptami", "நவராத்திரி") to "navaratri",
        listOf("vijayadashami", "dussehra", "dusshera", "விஜயதசமி") to "vijayadashami",
        listOf("ashtami", "அஷ்டமி") to "viratham_ashtami",
        listOf("ram navami", "ஸ்ரீ ராம நவமி") to "ram_navami",
        listOf("navami", "நவமி") to "viratham_navami",
        listOf("mattu pongal", "மாட்டுப் பொங்கல்") to "mattu_pongal",
        listOf("kaanum pongal", "uzhavar thirunal", "காணும் பொங்கல்", "உழவர் திருநாள்") to "kaanum_pongal",
        listOf("bhogi", "போகி") to "bhogi",
        listOf("thai pongal", "pongal", "தைப் பொங்கல்") to "thai_pongal",
        listOf("thiruvalluvar", "திருவள்ளுவர்") to "thiruvalluvar_day",
        listOf("onam", "thiru onam", "ஓணம்") to "onam",
        listOf("thiruvonam", "திருவோணம்") to "viratham_thiruvonam",
        listOf("makar sankranti", "bihu", "vaisakhadi", "losoong") to "regional_harvest_new_year",
        listOf("tamil puthandu", "tamil new year", "vaisakhi", "meshadi", "தமிழ் புத்தாண்டு") to "tamil_puthandu",
        listOf("parsi new year", "navroz", "nauraj") to "parsi_navroz",
        listOf("ugadi", "gudi padwa", "gudi padava", "chaitra sukl", "chaitra sukh", "nutan varsh", "யுகாதி") to
            "ugadi",
        listOf("new year", "புத்தாண்டு") to "english_new_year",
        listOf("thaipusam", "தைப்பூசம்") to "thaipusam",
        listOf("panguni uthiram", "பங்குனி உத்திரம்") to "panguni_uthiram",
        listOf("vaikasi visakam", "வைகாசி விசாகம்") to "vaikasi_visakam",
        listOf("aadi perukku", "aadiperukku", "ஆடிப்பெருக்கு") to "aadi_perukku",
        listOf("avani avittam", "ஆவணி அவிட்டம்") to "avani_avittam",
        listOf("karthigai deepam", "திருக்கார்த்திகை தீபம்") to "karthigai_deepam",
        listOf("deepavali", "diwali", "naraka chaturdasi", "lakshmi puja", "தீபாவளி") to "deepavali",
        listOf("govardhan") to "govardhan_puja",
        listOf("bhai duj") to "bhai_duj",
        listOf("holi", "dolyatra", "ஹோலி") to "holi",
        listOf("raksha bandhan", "ரக்ஷா பந்தன்") to "raksha_bandhan",
        listOf("rath yatra") to "rath_yatra",
        listOf("hanuman", "அனுமன்") to "hanuman_jayanti",
        listOf("mahavir", "மகாவீர்") to "mahavir_jayanti",
        listOf("guru nanak", "குரு நானக்") to "guru_nanak_jayanti",
        listOf("guru gobind", "guru tegh") to "sikh_gurpurab",
        listOf("ambedkar", "netaji", "shiva ji", "shivaji", "martyrdom day") to "jayanti_social_leader",
        listOf("tagore", "rabindranath", "valmiki", "dayanand", "ravi das", "ravidas") to "saint_poet_jayanti",
        listOf("gandhi", "காந்தி") to "gandhi_jayanti",
        listOf("republic", "குடியரசு") to "republic_day",
        listOf("independence", "சுதந்திர") to "independence_day",
        listOf("may day", "labour day", "தொழிலாளர்") to "may_day",
        listOf("christmas", "கிறிஸ்துமஸ்") to "christmas",
        listOf("good friday", "புனித வெள்ளி") to "good_friday",
        listOf("easter", "ஈஸ்டர்") to "easter",
        listOf("id-ul-fitr", "eid-ul-fitr", "ramzan", "ramadan", "ரம்ஜான்") to "ramzan",
        listOf("id-ul-zuha", "eid ul-adha", "bakrid", "பக்ரீத்") to "bakrid",
        listOf("muharram", "மொஹரம்") to "muharram",
        listOf("milad", "மிலாது") to "milad_un_nabi",
        listOf("jamat-ul-vida", "jamat ul-vida") to "jumat_ul_vida",
        listOf("hazarat ali") to "hazarat_ali",
        listOf("yoga day") to "yoga_day",
        listOf("women") to "womens_day",
        listOf("teacher") to "teachers_day",
        listOf("children") to "childrens_day",
        listOf("mother") to "mothers_day",
        listOf("father") to "fathers_day",
        listOf("valentine") to "valentines_day",
        listOf("friendship") to "friendship_day",
        listOf("men's day") to "mens_day",
        listOf("valarpirai", "வளர்பிறை") to "muhurtham_valarpirai",
        listOf("theipirai", "தேய்பிறை") to "muhurtham_theipirai",
    )
}
