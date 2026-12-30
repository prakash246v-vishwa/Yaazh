package org.fossify.calendar.buddy

import android.graphics.Bitmap

enum class HangMode(val id: Int, val nameTa: String, val nameEn: String) {
    SEPARATE_STRINGS(0, "தனித் தனி", "Separate"),
    JOINED_TOGETHER(1, "ஒன்றாக", "Joined"),
    CRADLE(2, "ஊஞ்சல்", "Cradle");

    companion object {
        fun fromId(id: Int): HangMode = entries.firstOrNull { it.id == id } ?: SEPARATE_STRINGS
    }
}

enum class ChainStyle(val id: String, val nameTa: String, val nameEn: String) {
    GOLD_CHAIN("gold_chain", "தங்கச் சங்கிலி", "Gold Chain"),
    SILVER_CHAIN("silver_chain", "வெள்ளிச் சங்கிலி", "Silver Chain"),
    ROSE_GOLD("rose_gold", "ரோஸ் கோல்ட்", "Rose Gold"),
    KALAVA_THREAD("kalava", "புனித கயிறு (மஞ்சள்-சிவப்பு)", "Kalava Thread"),
    BLACK_THREAD("black_thread", "கருப்பு கயிறு", "Black Cord"),
    EMERALD_SILK("emerald_silk", "மரகதப் பட்டு நூல்", "Emerald Silk"),
    RUDRAKSHA_MALA("rudraksha", "ருத்ராட்ச மணி மாலை", "Bead Mala"),
    PEARL_STRING("pearl", "முத்துச் சரம்", "Pearl String");

    companion object {
        fun fromId(id: String): ChainStyle = entries.firstOrNull { it.id == id } ?: GOLD_CHAIN
    }
}

enum class CharmTheme(val id: String, val nameTa: String, val nameEn: String) {
    ALL("all", "அனைத்தும்", "All"),
    USEFUL("useful", "பயனுள்ளவை (Clock/Date)", "Useful Tools"),
    FAITH("faith", "பக்தி & அருள்", "Faith"),
    PROTECTION("protection", "காப்பு & திருஷ்டி", "Protection"),
    LUCK("luck", "அதிர்ஷ்டம்", "Luck"),
    ZODIAC("zodiac", "ராசி & நட்சத்திரம்", "Rasi & Zodiac"),
    CUSTOM("custom", "என் உருவாக்கம்", "My Custom");

    companion object {
        fun fromId(id: String): CharmTheme = entries.firstOrNull { it.id == id } ?: ALL
    }
}

enum class CharmRitual(val id: String, val nameTa: String, val nameEn: String) {
    BELL_SWING("swing", "ஊஞ்சல் ஆட்டம்", "Bell Swing"),
    SPIN("spin", "சுழற்சி", "360° Spin"),
    PULSE_HALO("pulse", "ஒளி வட்டம்", "Pulse Halo"),
    SPARKLE_BURST("sparkle", "பொன் துகள்கள்", "Sparkle Burst"),
    SHAKE_GUARD("shake", "திருஷ்டி அசைவு", "Guard Shake");

    companion object {
        fun fromId(id: String): CharmRitual = entries.firstOrNull { it.id == id } ?: PULSE_HALO
    }
}

enum class CharmSound(val id: String, val nameTa: String, val nameEn: String) {
    BELL("bell", "கோவில் மணி", "Temple Bell"),
    CHIME("chime", "மெல்லிய ஒலி", "Wind Chime"),
    WATER("water", "நீர் துளி", "Water Drop"),
    WOOD("wood", "மரத் தட்டு", "Wood Tap"),
    NONE("none", "அமைதி", "Silent");

    companion object {
        fun fromId(id: String): CharmSound = entries.firstOrNull { it.id == id } ?: BELL
    }
}

enum class CharmFrameStyle(val id: String, val nameTa: String, val nameEn: String) {
    NONE_CUTOUT("cutout", "பின்னணி நீக்கம்", "Auto Cutout"),
    GOLD_MEDALLION("gold_coin", "தங்கப் பதக்கம்", "Gold Medallion"),
    LOTUS_FRAME("lotus", "தாமரை சட்டகம்", "Lotus Frame"),
    HEART_LOCKET("heart", "இதயப் பதக்கம்", "Heart Locket"),
    STAR_COIN("star", "நட்சத்திரப் பதக்கம்", "Star Locket");

    companion object {
        fun fromId(id: String): CharmFrameStyle = entries.firstOrNull { it.id == id } ?: GOLD_MEDALLION
    }
}

enum class CharmFunctionKind(val id: String) {
    NONE("none"),
    CLOCK_ANALOG("clock_analog"),
    CLOCK_DIGITAL("clock_digital"),
    TAMIL_DATE("tamil_date"),
    FOCUS_TIMER("focus_timer");

    companion object {
        fun fromId(id: String): CharmFunctionKind = entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class BuddyEntrySide(val id: Int, val nameTa: String, val nameEn: String) {
    LEFT(0, "இடது பக்கம்", "Left Edge"),
    RIGHT(1, "வலது பக்கம்", "Right Edge"),
    ALTERNATE(2, "மாறி மாறி", "Alternating");

    companion object {
        fun fromId(id: Int): BuddyEntrySide = entries.firstOrNull { it.id == id } ?: LEFT
    }
}

enum class BuddyMotionStyle(val id: String, val nameTa: String, val nameEn: String) {
    PEACOCK_FLY("peacock_fly", "மயிலில் பறந்து வருவது", "Peacock / Wing Fly"),
    AQUA_FLOAT("aqua_float", "நீர்க்குமிழி மிதப்பு", "Aqua Float"),
    WALK_HOP("walk_hop", "நடந்து வருவது", "Cheerful Walk"),
    EDGE_PEEK("edge_peek", "ஓரத்தில் எட்டிப் பார்ப்பது", "Edge Peek");

    companion object {
        fun fromId(id: String): BuddyMotionStyle = entries.firstOrNull { it.id == id } ?: WALK_HOP
    }
}

enum class BuddyAuraStyle(val id: String, val nameTa: String, val nameEn: String) {
    PEACOCK_FEATHERS("peacock", "மயில் இறகு துளிகள்", "Peacock Sparkles"),
    WATER_BUBBLES("bubbles", "நீர் குமிழிகள்", "Water Bubbles"),
    GOLDEN_STARS("stars", "தங்க நட்சத்திரங்கள்", "Golden Stars"),
    LOTUS_PETALS("petals", "மலர் இதழ்கள்", "Lotus Petals"),
    NONE("none", "இல்லை", "None");

    companion object {
        fun fromId(id: String): BuddyAuraStyle = entries.firstOrNull { it.id == id } ?: GOLDEN_STARS
    }
}

enum class BuddyGenderRig(val id: String, val nameTa: String, val nameEn: String) {
    GIRL("girl", "பெண் நளினம் (Girl)", "Girl Graceful Rig"),
    BOY("boy", "ஆண் நடை (Boy)", "Boy Confident Rig"),
    FLY("fly", "வானில் பறப்பு (Fly)", "Celestial Wing Rig");

    companion object {
        fun fromId(id: String): BuddyGenderRig = entries.firstOrNull { it.id == id } ?: BOY
    }
}

enum class BuddyCustomSkinKind(val id: String, val nameTa: String, val nameEn: String) {
    AUTO_RIG_APOSE("apose_rig", "1 AI A-Pose Auto-Rig ✨", "Front A-Pose Auto-Rig ✨"),
    AUTO_SHEET_2X2("sheet2x2", "2×2 AI Sprite Sheet ✨", "2×2 AI Sprite Sheet"),
    DUAL_SIDE_FRONT("dual_view", "2-பக்க Skin Sheet", "Dual-View (Side + Front)"),
    FACE_SWAP_ROBOT("face_swap", "Selfie முகம் + உடை Robot", "Selfie Face + Dress Robot"),
    VIDEO_FRAMES_24FPS("video_frames", "MP4 / GIF 24fps Video", "MP4 / GIF 24fps Video"),
    SINGLE_PHOTO("single", "ஒற்றைப் படம் (Single)", "Single Photo"),
    PRO_MULTI_POSE("pro4", "4 தனி படங்கள் (Pro)", "Pro Multi-Pose (4)");

    companion object {
        fun fromId(id: String): BuddyCustomSkinKind = entries.firstOrNull { it.id == id } ?: SINGLE_PHOTO
    }
}

data class BuddyRigParts(
    val head: Bitmap? = null,
    val torso: Bitmap? = null,
    val leftArm: Bitmap? = null,
    val rightArm: Bitmap? = null,
    val leftLeg: Bitmap? = null,
    val rightLeg: Bitmap? = null,
)

enum class BuddyState {
    IDLE,
    MOVE_IN,
    REMINDER_ANNOUNCE,
    HAPPY_CELEBRATE,
    MOVE_OUT,
    NIGHT_SLEEP,
    TAP_REACT,
}

data class BuddyOutfit(
    val id: String,
    val nameTa: String,
    val nameEn: String,
    val drawableRes: Int = 0,
    val flyDrawableRes: Int = 0,
    val colorTint: Int = 0,
    val spriteSheetRes: Int = 0,
    val mirrorWalk2: Boolean = true,
    val isGrid3x2: Boolean = false,
    val flipTopCol3: Boolean = false,
)

data class BuddyStageFrames(
    val walk1: Bitmap? = null,
    val walk2: Bitmap? = null,
    val stand: Bitmap? = null,
    val happy: Bitmap? = null,
    val offerProp: Bitmap? = null,
    val walkFrames: List<Bitmap> = emptyList(),
    val faceCutout: Bitmap? = null,
    val sequenceFrames: List<Bitmap> = emptyList(),
    val rigParts: BuddyRigParts? = null,
)

data class CharmItem(
    val id: String,
    val nameTa: String,
    val nameEn: String,
    val theme: CharmTheme,
    val drawableRes: Int = 0,
    val customImageFile: String = "",
    val frameStyle: CharmFrameStyle = CharmFrameStyle.NONE_CUTOUT,
    val functionKind: CharmFunctionKind = CharmFunctionKind.NONE,
    val rasiIndex: Int = -1,
    val rasiSymbol: String = "",
    val ritual: CharmRitual = CharmRitual.PULSE_HALO,
    val sound: CharmSound = CharmSound.BELL,
    val quoteTa: String = "",
    val quoteEn: String = "",
    val storyTa: String = "",
    val storyEn: String = "",
    val accentColor: Int = 0xFFD4A23E.toInt(),
    val isCustom: Boolean = false,
)

data class BuddyProfile(
    val id: String,
    val nameTa: String,
    val nameEn: String,
    val taglineTa: String,
    val taglineEn: String,
    val drawableRes: Int = 0,
    val flyDrawableRes: Int = 0,
    val standDrawableRes: Int = 0,
    val customIdleFile: String = "",
    val customMoveFile: String = "",
    val customWalk2File: String = "",
    val customHappyFile: String = "",
    val isSpriteSheet2x2: Boolean = false,
    val mirrorWalk2: Boolean = true,
    val genderRig: BuddyGenderRig = BuddyGenderRig.BOY,
    val skinKind: BuddyCustomSkinKind = BuddyCustomSkinKind.SINGLE_PHOTO,
    val customVideoFramesDir: String = "",
    val faceOutfitId: String = "a_chudidar",
    val faceDressColor: Int = 0,
    val headScalePercent: Int = 100,
    val hostBuddyId: String = "aqua_girl",
    val faceOffsetYPct: Int = 0,
    val outfits: List<BuddyOutfit> = emptyList(),
    val frameStyle: CharmFrameStyle = CharmFrameStyle.NONE_CUTOUT,
    val motionStyle: BuddyMotionStyle = BuddyMotionStyle.WALK_HOP,
    val auraStyle: BuddyAuraStyle = BuddyAuraStyle.GOLDEN_STARS,
    val accentColor: Int = 0xFF0F5132.toInt(),
    val defaultGreetTa: String = "",
    val defaultGreetEn: String = "",
    val happyReplyTa: String = "",
    val happyReplyEn: String = "",
    val isCustom: Boolean = false,
)

data class BuddyReminderItem(
    val id: String,
    val titleTa: String,
    val titleEn: String,
    val messageTa: String,
    val messageEn: String,
    val hour: Int,
    val minute: Int,
    val repeatIntervalMinutes: Int = 0,
    val enabled: Boolean = true,
    val buddyId: String = "",
    val isPreset: Boolean = false,
    val emoji: String = "🔔",
    val completedCount: Int = 0,
)
