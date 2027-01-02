@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.engine

import org.fossify.calendar.tamil.models.BilingualText
import org.fossify.calendar.tamil.models.PanchangamInfo
import org.fossify.calendar.tamil.models.TamilConstants
import org.joda.time.LocalDate

/**
 * Offline daily Tamil wisdom & personal Rasi / Planetary Hora helper:
 * - Rotating classic Thirukkural couplets with simple Tamil & English meanings
 * - Personal Rasi Chandrashtamam alert & auspicious day guidance
 * - Traditional Planetary Hora (ஓரை) calculator anchored to weekday
 */
internal object TamilDailyWisdomEngine {
    data class KuralEntry(
        val number: Int,
        val chapterTa: String,
        val couplet: String,
        val meaningTa: String,
        val meaningEn: String,
    )

    data class HoraInfo(
        val nameTa: String,
        val nameEn: String,
        val isAuspicious: Boolean,
        val tipTa: String,
        val tipEn: String,
    )

    data class PersonalRasiStatus(
        val birthRasi: BilingualText,
        val isChandrashtamam: Boolean,
        val messageTa: String,
        val messageEn: String,
    )

    private val kurals = listOf(
        KuralEntry(
            number = 1,
            chapterTa = "கடவுள் வாழ்த்து",
            couplet = "அகர முதல எழுத்தெல்லாம் ஆதி\nபகவன் முதற்றே உலகு.",
            meaningTa = "எழுத்துக்களுக்கு எல்லாம் அகரம் போல, உலகிற்கு இறைவன் முதலானவன்.",
            meaningEn = "As 'A' is the first of all letters, the Eternal Creator is first in the world."
        ),
        KuralEntry(
            number = 391,
            chapterTa = "கல்வி",
            couplet = "கற்க கசடறக் கற்பவை கற்றபின்\nநிற்க அதற்குத் தக.",
            meaningTa = "கற்க வேண்டிய நல்ல நூல்களைக் குற்றமறக் கற்று, அதன் வழியில் நடக்க வேண்டும்.",
            meaningEn = "Learn thoroughly whatever you study, and live faithfully by what you learn."
        ),
        KuralEntry(
            number = 423,
            chapterTa = "அறிவுடைமை",
            couplet = "எப்பொருள் யார்யார்வாய்க் கேட்பினும் அப்பொருள்\nமெய்ப்பொருள் காண்ப தறிவு.",
            meaningTa = "எதை யார் சொன்னாலும், அதன் உண்மைத் தன்மையை ஆராய்ந்து அறிவதே அறிவு.",
            meaningEn = "True wisdom is discerning the underlying truth regardless of who speaks."
        ),
        KuralEntry(
            number = 611,
            chapterTa = "ஆள்வினையுடைமை",
            couplet = "அருமை உடைத்தென் றசாவாமை வேண்டும்\nபெருமை முயற்சி தரும்.",
            meaningTa = "செயல் கடினம் என்று மனம் தளராமல் முயன்றால் பெருமை தேடி வரும்.",
            meaningEn = "Never lose heart calling a task too hard; steady effort brings greatness."
        ),
        KuralEntry(
            number = 666,
            chapterTa = "வினைத்திட்பம்",
            couplet = "எண்ணிய எண்ணியாங்கு எய்துப எண்ணியார்\nதிண்ணியர் ஆகப் பெறின்.",
            meaningTa = "மன உறுதியுடன் செயல்பட்டால் நினைத்த காரியத்தை நினைத்தபடியே சாதிக்கலாம்.",
            meaningEn = "With firm resolve, people achieve their goals exactly as they envisioned."
        ),
        KuralEntry(
            number = 47,
            chapterTa = "இல்வாழ்க்கை",
            couplet = "அன்பும் அறனும் உடைத்தாயின் இல்வாழ்க்கை\nபண்பும் பயனும் அது.",
            meaningTa = "அன்பும் நல்லொழுக்கமும் நிறைந்தால் இல்லற வாழ்வின் பயன் முழுமையாகும்.",
            meaningEn = "A family life filled with love and kindness fulfills both grace and purpose."
        ),
        KuralEntry(
            number = 784,
            chapterTa = "நட்பு",
            couplet = "நகுதற் பொருட்டன்று நட்டல் மிகுதிக்கண்\nமேற்சென்று இடித்தற் பொருட்டு.",
            meaningTa = "நட்பு சிரித்துப் பேச மட்டும் அல்ல; தவறு செய்தால் அன்போடு திருத்துவதற்கே.",
            meaningEn = "Friendship is not just for laughter; true friends gently guide when we err."
        ),
        KuralEntry(
            number = 100,
            chapterTa = "இனியவை கூறல்",
            couplet = "இனிய உளவாக இன்னாத கூறல்\nகனிஇருப்பக் காய்கவர்ந் தற்று.",
            meaningTa = "இனிய சொற்கள் இருக்கும்போது கடுமையாகப் பேசுவது, கனி இருக்கக் காயைத் தின்பது போன்றது.",
            meaningEn = "Speaking harsh words when kind ones exist is like eating unripe fruit over ripe."
        ),
        KuralEntry(
            number = 467,
            chapterTa = "தெரிந்து செயல்வகை",
            couplet = "எண்ணித் துணிக கருமம் துணிந்தபின்\nஎண்ணுவம் என்பது இழுக்கு.",
            meaningTa = "நன்கு ஆலோசித்த பிறகே ஒரு செயலைத் தொடங்க வேண்டும்; தொடங்கிய பின் தயங்கக் கூடாது.",
            meaningEn = "Think carefully before you begin; hesitating afterward is a setback."
        ),
        KuralEntry(
            number = 619,
            chapterTa = "ஆள்வினையுடைமை",
            couplet = "தெய்வத்தான் ஆகா தெனினும் முயற்சிதன்\nமெய்வருத்தக் கூலி தரும்.",
            meaningTa = "விதி துணையாகா விட்டாலும், விடாமுயற்சி உழைப்புக்கு ஏற்ற பலனைக் கொடுக்கும்.",
            meaningEn = "Even when luck seems absent, tireless effort rewards honest labor."
        ),
        KuralEntry(
            number = 942,
            chapterTa = "மருந்து",
            couplet = "மருந்தென வேண்டாவாம் யாக்கைக்கு அருந்தியது\nஅற்றது போற்றி உணின்.",
            meaningTa = "முன்பு உண்ட உணவு செரித்த பின் அளவோடு உண்டால் மருந்தே தேவையில்லை.",
            meaningEn = "The body needs no medicine if you eat wisely only after digesting the last meal."
        ),
        KuralEntry(
            number = 1023,
            chapterTa = "குடிசெயல்வகை",
            couplet = "குடிசெய்வல் என்னும் ஒருவற்குத் தெய்வம்\nமடிதற்றுத் தான்முந் துறும்.",
            meaningTa = "குடும்பத்தை உயர்த்த முயலும் ஒருவருக்குத் தெய்வமும் தானே முன்வந்து உதவும்.",
            meaningEn = "Grace hastens to aid anyone striving sincerely to uplift their family."
        )
    )

    // Planetary Hora Chaldean sequence starting from Sun: Sun, Venus, Mercury, Moon, Saturn, Jupiter, Mars
    private val horaCycle = listOf(
        HoraInfo(
            "சூரிய ஓரை",
            "Sun Hora",
            true,
            "அதிகாரிகள் சந்திப்பு & திட்டமிடலுக்கு உகந்தது",
            "Good for planning & leadership tasks"
        ),
        HoraInfo(
            "சுக்கிர ஓரை",
            "Venus Hora",
            true,
            "சுப காரியம், ஆடை, ஆபரணம் & கலைக்கு மிக நல்லது",
            "Auspicious for auspicious starts, gifts & joy"
        ),
        HoraInfo(
            "புதன் ஓரை",
            "Mercury Hora",
            true,
            "கல்வி, கணக்கு, வியாபாரம் & ஒப்பந்தத்திற்கு சிறந்தது",
            "Best for study, accounts, trade & writing"
        ),
        HoraInfo(
            "சந்திர ஓரை",
            "Moon Hora",
            true,
            "பயணம், வீட்டு வேலை & மன அமைதிக்கு உகந்தது",
            "Good for family care, calm talks & travel"
        ),
        HoraInfo(
            "சனி ஓரை",
            "Saturn Hora",
            false,
            "புதிய சுப முயற்சி தவிர்க்கவும்; வழக்கமான வேலை தொடரலாம்",
            "Avoid big new starts; good for steady routine"
        ),
        HoraInfo(
            "குரு ஓரை",
            "Jupiter Hora",
            true,
            "மிகவும் சுபமான நேரம் — கல்வி, நிதி, சுப முயற்சிக்கு உத்தமம்",
            "Highly auspicious for finance, study & blessings"
        ),
        HoraInfo(
            "செவ்வாய் ஓரை",
            "Mars Hora",
            false,
            "பொறுமை அவசியம்; அவசர முடிவுகளைத் தவிர்க்கவும்",
            "Stay patient; avoid rushed decisions"
        )
    )

    // Weekday dayOfWeek (1=Mon..7=Sun) mapped to starting planetary lord in horaCycle
    private val weekdayHoraStartIdx = intArrayOf(3, 6, 2, 5, 1, 4, 0)

    fun kuralForDay(date: LocalDate, offset: Int = 0): KuralEntry {
        val seed = (date.year * 366 + date.dayOfYear + offset).mod(kurals.size)
        return kurals[seed]
    }

    fun kuralCount(): Int = kurals.size

    fun currentHora(dayOfWeek1To7: Int, minuteOfDay: Int): HoraInfo {
        val startIdx = weekdayHoraStartIdx[(dayOfWeek1To7 - 1).coerceIn(0, 6)]
        val hoursSinceSunrise = ((minuteOfDay - 360).coerceAtLeast(0)) / 60
        val idx = (startIdx + hoursSinceSunrise).mod(horaCycle.size)
        return horaCycle[idx]
    }

    fun evaluatePersonalRasi(
        birthRasiIdx: Int,
        panchangam: PanchangamInfo,
    ): PersonalRasiStatus? {
        if (birthRasiIdx !in TamilConstants.RASIS.indices) return null
        val rasi = TamilConstants.RASIS[birthRasiIdx]
        val isChandra = panchangam.chandrashtamamRasi == rasi
        return if (isChandra) {
            PersonalRasiStatus(
                birthRasi = rasi,
                isChandrashtamam = true,
                messageTa = "⚠️ இன்று ${rasi.ta} ராசிக்கு சந்திராஷ்டமம் — பெரிய முடிவுகளில் கவனமாக இருங்கள்.",
                messageEn = "⚠️ Chandrashtamam today for ${rasi.en} — take calm care in big decisions."
            )
        } else {
            PersonalRasiStatus(
                birthRasi = rasi,
                isChandrashtamam = false,
                messageTa = "✨ இன்று ${rasi.ta} ராசிக்கு இனிமையான நாள் (சந்திரன்: ${panchangam.moonRasi.ta}).",
                messageEn = "✨ Harmonious day for ${rasi.en} (Moon in ${panchangam.moonRasi.en})."
            )
        }
    }
}
