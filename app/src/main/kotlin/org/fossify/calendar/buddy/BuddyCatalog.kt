@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import org.fossify.calendar.R

internal object BuddyCatalog {
    val dressColorOptions: List<Triple<String, String, Int>> = listOf(
        Triple("இயல்பு", "Original", 0),
        Triple("மரகதப் பச்சை", "Royal Emerald", 0xFF0F766E.toInt()),
        Triple("நீல ரத்தினம்", "Sapphire Blue", 0xFF0284C7.toInt()),
        Triple("மாணிக்கச் சிவப்பு", "Ruby Crimson", 0xFFB91C1C.toInt()),
        Triple("பொன் மஞ்சள்", "Antique Gold", 0xFFD4A23E.toInt()),
        Triple("ஊதா மலர்", "Royal Violet", 0xFF7E22CE.toInt()),
        Triple("ரோஸ் இளஞ்சிவப்பு", "Rose Blush", 0xFFDB2777.toInt()),
        Triple("தூய பட்டு", "Ivory Silk", 0xFFD97706.toInt())
    )

    val builtInBuddies: List<BuddyProfile> = listOf(
        BuddyProfile(
            id = "murugar",
            nameTa = "பால முருகன் (மயில்)",
            nameEn = "Murugar on Peacock",
            taglineTa = "மயிலில் பறந்து வந்து, கீழே இறங்கி வேலுடன் அருளி நினைவூட்டுவார்",
            taglineEn = "Flies in on Peacock, lands beside it & speaks holding the Vel",
            drawableRes = R.drawable.buddy_art_murugar_stand,
            flyDrawableRes = R.drawable.buddy_art_murugar,
            standDrawableRes = R.drawable.buddy_art_murugar_stand,
            outfits = listOf(
                BuddyOutfit(
                    "m_emerald", "மரகத மயில்", "Emerald Pattu",
                    R.drawable.buddy_art_murugar_stand, R.drawable.buddy_art_murugar
                ),
                BuddyOutfit(
                    "m_crimson", "செந்தூர் சிவப்பு", "Thiruchendur Red",
                    R.drawable.buddy_art_murugar_stand, R.drawable.buddy_art_murugar, 0xFFB91C1C.toInt()
                ),
                BuddyOutfit(
                    "m_gold", "பழனி பொன்னாடை", "Palani Golden Silk",
                    R.drawable.buddy_art_murugar_stand, R.drawable.buddy_art_murugar, 0xFFD97706.toInt()
                ),
                BuddyOutfit(
                    "m_sapphire", "மருதமலை நீலம்", "Sapphire Silk",
                    R.drawable.buddy_art_murugar_stand, R.drawable.buddy_art_murugar, 0xFF1D4ED8.toInt()
                )
            ),
            motionStyle = BuddyMotionStyle.PEACOCK_FLY,
            auraStyle = BuddyAuraStyle.PEACOCK_FEATHERS,
            genderRig = BuddyGenderRig.FLY,
            accentColor = 0xFFD4A23E.toInt(),
            defaultGreetTa = "வெற்றிவேல் முருகா! இன்றைய நேரத்தை நலமாக்குவோம் Buddy!",
            defaultGreetEn = "May clarity and strength guide your day, Buddy!",
            happyReplyTa = "அருமை! என் மனம் மகிழ்கிறது Buddy. நலம் பெருகட்டும் ✨",
            happyReplyEn = "Well done! Blessings and joy upon your day ✨"
        ),
        BuddyProfile(
            id = "aqua_girl",
            nameTa = "அக்வா தோழி (Aqua)",
            nameEn = "Aqua Girl",
            taglineTa = "தண்ணீர் பாட்டிலுடன் நடந்து வந்து அன்பாக நினைவூட்டும் இளம் தோழி",
            taglineEn = "Graceful young companion bringing props like a water bottle",
            drawableRes = R.drawable.buddy_art_aqua_girl,
            flyDrawableRes = R.drawable.buddy_art_aqua_girl,
            standDrawableRes = R.drawable.buddy_art_aqua_girl,
            outfits = listOf(
                BuddyOutfit(
                    id = "a_chudidar", nameTa = "மரகத சுடிதார் (3D Walk)", nameEn = "Emerald Chudidar",
                    spriteSheetRes = R.drawable.buddy_sheet_aqua_chudidar, mirrorWalk2 = true
                ),
                BuddyOutfit(
                    id = "a_lehenga", nameTa = "பட்டு லெஹெங்கா (Langa Voni)", nameEn = "Festive Lehenga",
                    spriteSheetRes = R.drawable.buddy_sheet_aqua_lehenga, mirrorWalk2 = true
                ),
                BuddyOutfit(
                    id = "a_pattu", nameTa = "தமிழ் பட்டுப் புடவை", nameEn = "Tamil Pattu Saree",
                    spriteSheetRes = R.drawable.buddy_sheet_aqua_saree, mirrorWalk2 = false
                ),
                BuddyOutfit(
                    id = "a_casual", nameTa = "அக்வா மாடர்ன் ஜாக்கெட்", nameEn = "Aqua Modern Chic",
                    drawableRes = R.drawable.buddy_art_aqua_girl, flyDrawableRes = R.drawable.buddy_art_aqua_girl
                )
            ),
            motionStyle = BuddyMotionStyle.AQUA_FLOAT,
            auraStyle = BuddyAuraStyle.WATER_BUBBLES,
            genderRig = BuddyGenderRig.GIRL,
            accentColor = 0xFF00A8C6.toInt(),
            defaultGreetTa = "ஹாய் Buddy! கொஞ்சம் தண்ணீர் குடித்து ஃபிரெஷ் ஆகலாமா 💧",
            defaultGreetEn = "Hey! Let's stay hydrated and refreshed today 💧",
            happyReplyTa = "சூப்பர் Buddy! உன் உடலும் மனசும் புத்துணர்ச்சி அடையும் 💙",
            happyReplyEn = "Yay! So proud of you, Buddy 💙"
        ),
        BuddyProfile(
            id = "kavin",
            nameTa = "கவின் (Buddy)",
            nameEn = "Kavin",
            taglineTa = "படிப்பு, உடற்பயிற்சி & அன்றாட இலக்குகளுக்கு உற்சாக நண்பன்",
            taglineEn = "Friendly young partner for study, workout & daily goals",
            drawableRes = R.drawable.buddy_art_kavin,
            flyDrawableRes = R.drawable.buddy_art_kavin,
            standDrawableRes = R.drawable.buddy_art_kavin,
            outfits = listOf(
                BuddyOutfit(
                    id = "k_veshti", nameTa = "வேஷ்டி & பட்டு சட்டை", nameEn = "Tamil Veshti & Shirt",
                    spriteSheetRes = R.drawable.buddy_sheet_kavin_veshti, mirrorWalk2 = true
                ),
                BuddyOutfit(
                    id = "k_tshirt", nameTa = "டி-ஷர்ட் & ஜீன்ஸ்", nameEn = "Casual T-Shirt & Jeans",
                    spriteSheetRes = R.drawable.buddy_sheet_kavin_tshirt, mirrorWalk2 = true
                ),
                BuddyOutfit(
                    id = "k_formals", nameTa = "அலுவலக ஃபார்மல்ஸ்", nameEn = "Office Formals",
                    spriteSheetRes = R.drawable.buddy_sheet_kavin_formals, mirrorWalk2 = true
                ),
                BuddyOutfit(
                    id = "k_varsity", nameTa = "மரகத ஜாக்கெட்", nameEn = "Emerald Varsity",
                    drawableRes = R.drawable.buddy_art_kavin, flyDrawableRes = R.drawable.buddy_art_kavin
                )
            ),
            motionStyle = BuddyMotionStyle.WALK_HOP,
            auraStyle = BuddyAuraStyle.GOLDEN_STARS,
            genderRig = BuddyGenderRig.BOY,
            accentColor = 0xFF0F5132.toInt(),
            defaultGreetTa = "வாங்க Buddy! இன்றைய இலக்கை உற்சாகமா முடிப்போம் 💪",
            defaultGreetEn = "Let's crush today's goals step by step 💪",
            happyReplyTa = "செம! இப்படியே தொடர்ந்து கலக்குங்க Buddy 🌟",
            happyReplyEn = "Awesome momentum! Keep shining, Buddy 🌟"
        )
    )

    private val usefulToolCharms: List<CharmItem> = listOf(
        CharmItem(
            id = "clock_analog",
            nameTa = "அன்டிக் பொன் கடிகாரம்",
            nameEn = "Antique Pocket Watch",
            theme = CharmTheme.USEFUL,
            functionKind = CharmFunctionKind.CLOCK_ANALOG,
            ritual = CharmRitual.PULSE_HALO,
            sound = CharmSound.CHIME,
            quoteTa = "ஒவ்வொரு நொடியும் பொன்னானது ⌚",
            quoteEn = "Every ticking minute stays right with you ⌚",
            storyTa = "திரை மேல் எப்போதும் ஓடும் பாரம்பரிய அன்டிக் பொன் கடிகாரப் பதக்கம்.",
            storyEn = "Antique brass pocket watch with filigree rim and Breguet hands.",
            accentColor = 0xFFD4A23E.toInt()
        ),
        CharmItem(
            id = "clock_digital",
            nameTa = "அன்டிக் டிஜிட்டல்",
            nameEn = "Antique Chronometer",
            theme = CharmTheme.USEFUL,
            functionKind = CharmFunctionKind.CLOCK_DIGITAL,
            ritual = CharmRitual.SPARKLE_BURST,
            sound = CharmSound.WATER,
            quoteTa = "தெளிவான நேரமே வெற்றியின் அடிப்படை.",
            quoteEn = "Clear time, calm mind.",
            storyTa = "மரகதக் கல் கண்ணாடி & பழமைத் தங்கச் சட்டத்தில் நேரடி மணி காட்டும் பதக்கம்.",
            storyEn = "Antique carved brass emerald chronometer displaying live digital time.",
            accentColor = 0xFF0F766E.toInt()
        ),
        CharmItem(
            id = "tamil_date_coin",
            nameTa = "சோழர் தமிழ் தேதி",
            nameEn = "Chola Tamil Coin",
            theme = CharmTheme.USEFUL,
            functionKind = CharmFunctionKind.TAMIL_DATE,
            ritual = CharmRitual.SPIN,
            sound = CharmSound.BELL,
            quoteTa = "இன்றைய தமிழ் நாளும் திதியும் உன்னோடு 📅",
            quoteEn = "Today's living Tamil date hanging beside you 📅",
            storyTa = "சோழர் பாணித் தங்கத் தாமரை நாணயத்தில் இன்றைய தமிழ் தேதி & மாதம்.",
            storyEn = "Chola temple gold medallion showing today's live Tamil calendar date.",
            accentColor = 0xFF0F5132.toInt()
        ),
        CharmItem(
            id = "focus_timer",
            nameTa = "அன்டிக் ஸ்டாப்வாட்ச்",
            nameEn = "Antique Stopwatch 25m",
            theme = CharmTheme.USEFUL,
            functionKind = CharmFunctionKind.FOCUS_TIMER,
            ritual = CharmRitual.BELL_SWING,
            sound = CharmSound.BELL,
            quoteTa = "தட்டினால் 25 நிமிட Focus டைமர் தொடங்கும் ⏳",
            quoteEn = "Tap to start or pause a 25-minute antique stopwatch sprint ⏳",
            storyTa = "1920s பித்தளை ஸ்டாப்வாட்ச் வடிவில் ஓடும் 25 நிமிட கவன டைமர்.",
            storyEn = "Vintage 1920s brass stopwatch pendant with 25-minute focus sweep.",
            accentColor = 0xFFC62828.toInt()
        )
    )

    private val coreCharms: List<CharmItem> = listOf(
        CharmItem(
            id = "yaazh_lotus",
            nameTa = "யாழ் தாமரை காப்பு",
            nameEn = "Yaazh Lotus Amulet",
            theme = CharmTheme.FAITH,
            drawableRes = R.drawable.charm_art_yaazh_lotus,
            ritual = CharmRitual.PULSE_HALO,
            sound = CharmSound.CHIME,
            quoteTa = "பண்டைய யாழின் இசையும் தாமரை அமைதியும் என்னோடு.",
            quoteEn = "Ancient Yaazh harmony and serene protection stay with me.",
            storyTa = "தொன்மையான தமிழ் யாழும், மரகதத் தாமரை & நீலக் காப்பு வளையமும் இணைந்த யாழ் சிறப்பு பதக்கம்.",
            storyEn = "YAAZH signature emerald lotus medallion enshrining the ancient Tamil Yaazh harp.",
            accentColor = 0xFF0F766E.toInt()
        ),
        CharmItem(
            id = "vel_lotus",
            nameTa = "தங்க வேல் & மயில்",
            nameEn = "Golden Vel Pendant",
            theme = CharmTheme.FAITH,
            drawableRes = R.drawable.charm_art_vel_lotus,
            ritual = CharmRitual.SPARKLE_BURST,
            sound = CharmSound.BELL,
            quoteTa = "கூர்மையான தெளிவும் துணிவும் என் வழி.",
            quoteEn = "Clarity, courage and victory guide my steps.",
            storyTa = "இரு மயில்களும் தாமரை வளைவும் சூழ ஒளிரும் வெற்றிவேல் பதக்கம்.",
            storyEn = "Sacred golden Vel framed by twin emerald peacocks and temple lotus arch.",
            accentColor = 0xFFD4A23E.toInt()
        ),
        CharmItem(
            id = "ganesha",
            nameTa = "விநாயகர் பதக்கம்",
            nameEn = "Ganesha Gold Coin",
            theme = CharmTheme.FAITH,
            drawableRes = R.drawable.charm_art_ganesha,
            ritual = CharmRitual.PULSE_HALO,
            sound = CharmSound.BELL,
            quoteTa = "முன்னிருக்கும் பாதை தடையின்றி மலரட்டும்.",
            quoteEn = "May every beginning ahead be clear and blessed.",
            storyTa = "புதிய முயற்சிகள் தடையின்றி வெற்றி பெற வழிபடும் தாமரை மேல் அமர்ந்த விநாயகர்.",
            storyEn = "Ganesha seated on lotus—blessing new pages, journeys, and beginnings.",
            accentColor = 0xFFC9972C.toInt()
        ),
        CharmItem(
            id = "temple_bell",
            nameTa = "கோவில் மணி",
            nameEn = "Temple Bell (Ghanta)",
            theme = CharmTheme.FAITH,
            drawableRes = R.drawable.charm_art_temple_bell,
            ritual = CharmRitual.BELL_SWING,
            sound = CharmSound.BELL,
            quoteTa = "தெளிந்த மனதுடன் இன்றைய நாளைத் தொடங்குகிறேன்.",
            quoteEn = "I begin this moment with a calm, clear mind.",
            storyTa = "தட்டினால் மங்கள மணியோசையுடன் ஆடி மனதை ஒருநிலைப்படுத்தும் பித்தளை மணி.",
            storyEn = "Traditional embossed temple bell—tap to ring and center your breath.",
            accentColor = 0xFFD4A23E.toInt()
        ),
        CharmItem(
            id = "navaratna",
            nameTa = "நவரத்தின நட்சத்திரம்",
            nameEn = "Navaratna Star",
            theme = CharmTheme.LUCK,
            drawableRes = R.drawable.charm_art_navaratna,
            ritual = CharmRitual.SPIN,
            sound = CharmSound.CHIME,
            quoteTa = "ஒன்பது கிரக ஒளியும் என் நாளுக்குத் துணை நிற்கும்.",
            quoteEn = "Radiant balance and good fortune surround today.",
            storyTa = "நடுவில் மாணிக்கமும் சுற்றி எட்டு ரத்தினங்களும் பதிந்த தென்னிந்திய நவரத்தினப் பதக்கம்.",
            storyEn = "Nine sacred gemstones set in South Indian filigree for balance and luck.",
            accentColor = 0xFFC62828.toInt()
        ),
        CharmItem(
            id = "nazar",
            nameTa = "நீலக் கண் காப்பு (Nazar)",
            nameEn = "Crystal Nazar",
            theme = CharmTheme.PROTECTION,
            drawableRes = R.drawable.charm_art_nazar,
            ritual = CharmRitual.PULSE_HALO,
            sound = CharmSound.WATER,
            quoteTa = "எதிர்மறை எண்ணங்கள் என்னைத் தொடாமல் கடக்கட்டும்.",
            quoteEn = "Let negativity pass harmlessly by.",
            storyTa = "தங்க வேலைப்பாடு சூழ்ந்த நீலப் படிகக் கண் காப்பு.",
            storyEn = "Crystal blue protective eye amulet framed in antique gold.",
            accentColor = 0xFF1E88E5.toInt()
        ),
        CharmItem(
            id = "drishti",
            nameTa = "திருஷ்டி பொம்மை",
            nameEn = "Drishti Guardian",
            theme = CharmTheme.PROTECTION,
            drawableRes = R.drawable.charm_vec_drishti,
            ritual = CharmRitual.SHAKE_GUARD,
            sound = CharmSound.WOOD,
            quoteTa = "கவலையோ கண்ணேறோ இன்றி நம்பிக்கையுடன் நடக்கிறேன்.",
            quoteEn = "I walk into today steady and unbothered.",
            storyTa = "கண்ணேறு கழித்து இல்லத்தையும் மனதையும் காக்கும் தமிழ் பாரம்பரிய திருஷ்டி பொம்மை.",
            storyEn = "South Indian guardian charm hung to ward off unwanted glances.",
            accentColor = 0xFFE53935.toInt()
        ),
        CharmItem(
            id = "nimbu",
            nameTa = "எலுமிச்சை - மிளகாய்",
            nameEn = "Nimbu-Mirchi Bell",
            theme = CharmTheme.PROTECTION,
            drawableRes = R.drawable.charm_vec_nimbu,
            ritual = CharmRitual.BELL_SWING,
            sound = CharmSound.BELL,
            quoteTa = "நேற்றைய சோர்வை வாசலிலேயே விட்டுவிடுகிறேன்.",
            quoteEn = "Leaving yesterday's heaviness at the threshold.",
            storyTa = "சிறு மணியுடன் மங்களப் பாதுகாப்பு தரும் எலுமிச்சை-மிளகாய் தொங்கல்.",
            storyEn = "Traditional citrus & green chilli threshold charm with a tiny brass bell.",
            accentColor = 0xFF43A047.toInt()
        ),
        CharmItem(
            id = "lotus_om",
            nameTa = "தாமரை ஓம்",
            nameEn = "Sacred Lotus Om",
            theme = CharmTheme.FAITH,
            drawableRes = R.drawable.charm_vec_lotus_om,
            ritual = CharmRitual.PULSE_HALO,
            sound = CharmSound.CHIME,
            quoteTa = "அமைதியான மூச்சுடன் எல்லாம் நலமாய் நடக்கும்.",
            quoteEn = "Everything unfolds calmly with one peaceful breath.",
            storyTa = "செந்தாமரை நடுவே மங்கள ஓம் எழுத்துடன் கூடிய தியானப் பதக்கம்.",
            storyEn = "Blossoming pink lotus with golden sacred Om for mindful calm.",
            accentColor = 0xFFD81B60.toInt()
        ),
        CharmItem(
            id = "lucky_heart",
            nameTa = "மங்கள இதயம்",
            nameEn = "Ruby Heart",
            theme = CharmTheme.LUCK,
            drawableRes = R.drawable.charm_vec_heart,
            ritual = CharmRitual.SPARKLE_BURST,
            sound = CharmSound.CHIME,
            quoteTa = "அன்பும் நன்றியுணர்வும் என் பலம்.",
            quoteEn = "Warmth, gratitude, and quiet joy travel with me.",
            storyTa = "தங்க விளிம்பு கொண்ட மாணிக்க இதயப் பதக்கம்.",
            storyEn = "Ruby enamel heart edged in warm gold.",
            accentColor = 0xFFD81B60.toInt()
        ),
        CharmItem(
            id = "wishing_star",
            nameTa = "அதிர்ஷ்ட நட்சத்திரம்",
            nameEn = "Wishing Star",
            theme = CharmTheme.LUCK,
            drawableRes = R.drawable.charm_vec_star,
            ritual = CharmRitual.SPIN,
            sound = CharmSound.CHIME,
            quoteTa = "என் நல்ல எண்ணங்கள் எல்லாம் நனவாகட்டும்.",
            quoteEn = "Good wishes gently align on my path.",
            storyTa = "மரகத மையக்கல் பதித்த தங்க நட்சத்திரப் பதக்கம்.",
            storyEn = "Golden five-point lucky star inlaid with emerald.",
            accentColor = 0xFFC9972C.toInt()
        )
    )

    private val rasiNames: List<Triple<String, String, String>> = listOf(
        Triple("மேஷம்", "Aries", "♈"),
        Triple("ரிஷபம்", "Taurus", "♉"),
        Triple("மிதுனம்", "Gemini", "♊"),
        Triple("கடகம்", "Cancer", "♋"),
        Triple("சிம்மம்", "Leo", "♌"),
        Triple("கன்னி", "Virgo", "♍"),
        Triple("துலாம்", "Libra", "♎"),
        Triple("விருச்சிகம்", "Scorpio", "♏"),
        Triple("தனுசு", "Sagittarius", "♐"),
        Triple("மகரம்", "Capricorn", "♑"),
        Triple("கும்பம்", "Aquarius", "♒"),
        Triple("மீனம்", "Pisces", "♓")
    )

    val zodiacCharms: List<CharmItem> = rasiNames.mapIndexed { idx, (ta, en, sym) ->
        CharmItem(
            id = "rasi_$idx",
            nameTa = "$ta ராசி நாணயம்",
            nameEn = "$en Coin",
            theme = CharmTheme.ZODIAC,
            rasiIndex = idx,
            rasiSymbol = sym,
            ritual = CharmRitual.SPIN,
            sound = CharmSound.CHIME,
            quoteTa = "$ta ராசியின் நல்வழி இன்றும் உன்னோடு ✨",
            quoteEn = "The steady light of $en guides your road today ✨",
            storyTa = "$ta ராசிக்கான பொன் நாணயப் பதக்கம்.",
            storyEn = "Antique gold zodiac medallion crafted for $en ($ta).",
            accentColor = 0xFFD4A23E.toInt()
        )
    }

    val builtInCharms: List<CharmItem> = usefulToolCharms + coreCharms + zodiacCharms

    val defaultHabits: List<BuddyReminderItem> = listOf(
        BuddyReminderItem(
            id = "habit_water",
            titleTa = "தண்ணீர் குடி",
            titleEn = "Drink Water",
            messageTa = "ஹாய் Buddy! ஒரு கிளாஸ் தண்ணீர் குடிக்க நேரம் ஆச்சு 💧",
            messageEn = "Hey! It's time to drink a glass of fresh water 💧",
            hour = 10,
            minute = 0,
            repeatIntervalMinutes = 120,
            enabled = true,
            isPreset = true,
            emoji = "💧"
        ),
        BuddyReminderItem(
            id = "habit_wakeup",
            titleTa = "காலை எழுந்திரு",
            titleEn = "Wake Up",
            messageTa = "இனிய காலை வணக்கம் Buddy! புத்துணர்ச்சியுடன் நாளைத் தொடங்கலாம் ☀️",
            messageEn = "Good morning, Buddy! Time to rise and shine ☀️",
            hour = 6,
            minute = 30,
            enabled = false,
            isPreset = true,
            emoji = "☀️"
        ),
        BuddyReminderItem(
            id = "habit_study",
            titleTa = "படிப்பு / கற்றல் நேரம்",
            titleEn = "Study Time",
            messageTa = "ஒரு 25 நிமிடம் கவனமா படிக்கலாமா Buddy 📚",
            messageEn = "Focus mode! Let's enjoy a steady study session 📚",
            hour = 18,
            minute = 0,
            enabled = false,
            isPreset = true,
            emoji = "📚"
        ),
        BuddyReminderItem(
            id = "habit_exercise",
            titleTa = "உடற்பயிற்சி",
            titleEn = "Exercise",
            messageTa = "உடலுக்குச் சின்ன stretch / நடைப்பயிற்சி செய்யலாமா Buddy 💪",
            messageEn = "Time to move your body & stretch! 💪",
            hour = 7,
            minute = 15,
            enabled = false,
            isPreset = true,
            emoji = "💪"
        ),
        BuddyReminderItem(
            id = "habit_break",
            titleTa = "சிறு ஓய்வு",
            titleEn = "Take a Break",
            messageTa = "கொஞ்ச நேரம் எழுந்து நின்னு ஆழ்ந்த மூச்சு விடுங்க Buddy 🧘",
            messageEn = "Pause for a quick stretch and deep breath 🧘",
            hour = 15,
            minute = 30,
            enabled = false,
            isPreset = true,
            emoji = "🧘"
        ),
        BuddyReminderItem(
            id = "habit_eye_rest",
            titleTa = "கண் ஓய்வு",
            titleEn = "Eye Rest",
            messageTa = "20 வினாடிகள் திரைக்கு வெளியே தூரத்தைப் பாருங்க Buddy 👀",
            messageEn = "Give your eyes a gentle 20-second screen break 👀",
            hour = 11,
            minute = 30,
            repeatIntervalMinutes = 180,
            enabled = false,
            isPreset = true,
            emoji = "👀"
        ),
        BuddyReminderItem(
            id = "habit_sleep",
            titleTa = "தூங்கும் நேரம்",
            titleEn = "Sleep Time",
            messageTa = "இன்று நிறைய செஞ்சாச்சு Buddy! அமைதியா தூங்குங்க. சுப இரவு 🌙",
            messageEn = "You have done enough today, Buddy. Sleep well 🌙",
            hour = 22,
            minute = 30,
            enabled = false,
            isPreset = true,
            emoji = "🌙"
        )
    )
}
