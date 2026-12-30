@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persists every YAAZH Charm & Buddy Studio preference, custom charm/buddy creation,
 * smart habit schedules, Panchangam alert toggles, and streak progress.
 */
@Suppress("TooManyFunctions")
internal object BuddyStorage {
    private const val PREFS = "yaazh_pocket_buddy_prefs"
    private const val KEY_OVERLAY_CHARMS = "overlay_charms"
    private const val KEY_OVERLAY_BUDDY = "overlay_buddy"
    private const val KEY_HANG_MODE = "hang_mode"
    private const val KEY_CHAIN_STYLE = "chain_style"
    private const val KEY_ACTIVE_CHARMS = "active_charms"
    private const val KEY_ACTIVE_BUDDY = "active_buddy"
    private const val KEY_CHARM_SIZE = "charm_size_pct"
    private const val KEY_CHAIN_LEN = "chain_len_pct"
    private const val KEY_CHARM_ALPHA = "charm_alpha_pct"
    private const val KEY_GYRO_SWAY = "gyro_sway"
    private const val KEY_SOUND_OVERRIDE = "sound_override"
    private const val KEY_CHARMS_LOCKED = "charms_locked"
    private const val KEY_CHARMS_X_NORM = "charms_x_norm"
    private const val KEY_BUDDY_SIZE = "buddy_size_pct"
    private const val KEY_BUDDY_ALPHA = "buddy_alpha_pct"
    private const val KEY_BUDDY_ENTRY_SIDE = "buddy_entry_side"
    private const val KEY_BUDDY_OUTFIT_PREFIX = "buddy_outfit_"
    private const val KEY_BUDDY_DRESS_COLOR_PREFIX = "buddy_dress_color_"
    private const val KEY_BUDDY_SPEED = "buddy_speed"
    private const val KEY_BUDDY_SPEED_PCT = "buddy_speed_pct"
    private const val KEY_BUBBLE_STYLE = "bubble_style"
    private const val KEY_BUDDY_PEEK_ONLY = "buddy_peek_only"
    private const val KEY_CHARMS_TOUCH_THROUGH = "charms_touch_through"
    private const val KEY_CALENDAR_BUDDY_ALL = "calendar_buddy_all"
    private const val KEY_CALENDAR_BUDDY_EVENT_IDS = "calendar_buddy_event_ids"
    private const val KEY_FOCUS_TIMER_END_MS = "focus_timer_end_ms"
    private const val KEY_PANCH_BRIEF = "panch_brief"
    private const val KEY_RAHU_ALERT = "rahu_alert"
    private const val KEY_NALLA_SPARKLE = "nalla_sparkle"
    private const val KEY_NIGHT_CHECKIN = "night_checkin"
    private const val KEY_QUICK_GLANCE = "quick_panch_glance"
    private const val KEY_RASI_INDEX = "rasi_index"
    private const val KEY_SHOW_HOME_SHORTCUT = "show_home_shortcut"
    private const val KEY_STREAK = "habit_streak"
    private const val KEY_STREAK_DAY = "habit_streak_day"
    private const val KEY_CUSTOM_CHARMS = "custom_charms_json"
    private const val KEY_CUSTOM_BUDDIES = "custom_buddies_json"
    private const val KEY_REMINDERS = "buddy_reminders_json"

    private const val MAX_ACTIVE_CHARMS = 4
    private const val DEFAULT_X_NORM = 0.72f

    private fun p(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isOverlayCharmsEnabled(ctx: Context): Boolean = p(ctx).getBoolean(KEY_OVERLAY_CHARMS, false)
    fun setOverlayCharmsEnabled(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean(KEY_OVERLAY_CHARMS, on).apply()

    fun isOverlayBuddyEnabled(ctx: Context): Boolean = p(ctx).getBoolean(KEY_OVERLAY_BUDDY, true)
    fun setOverlayBuddyEnabled(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean(KEY_OVERLAY_BUDDY, on).apply()

    fun hangMode(ctx: Context): HangMode = HangMode.fromId(p(ctx).getInt(KEY_HANG_MODE, 0))
    fun setHangMode(ctx: Context, mode: HangMode) = p(ctx).edit().putInt(KEY_HANG_MODE, mode.id).apply()

    fun chainStyle(ctx: Context): ChainStyle =
        ChainStyle.fromId(p(ctx).getString(KEY_CHAIN_STYLE, ChainStyle.GOLD_CHAIN.id).orEmpty())

    fun setChainStyle(ctx: Context, style: ChainStyle) =
        p(ctx).edit().putString(KEY_CHAIN_STYLE, style.id).apply()

    fun activeCharmIds(ctx: Context): List<String> {
        val raw = p(ctx).getString(KEY_ACTIVE_CHARMS, "yaazh_lotus,vel_lotus,temple_bell").orEmpty()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(MAX_ACTIVE_CHARMS)
    }

    fun setActiveCharmIds(ctx: Context, ids: List<String>) {
        p(ctx).edit().putString(KEY_ACTIVE_CHARMS, ids.distinct().take(MAX_ACTIVE_CHARMS).joinToString(",")).apply()
    }

    fun activeBuddyId(ctx: Context): String = p(ctx).getString(KEY_ACTIVE_BUDDY, "murugar") ?: "murugar"
    fun setActiveBuddyId(ctx: Context, id: String) = p(ctx).edit().putString(KEY_ACTIVE_BUDDY, id).apply()

    fun charmSizePercent(ctx: Context): Int = p(ctx).getInt(KEY_CHARM_SIZE, 100).coerceIn(60, 150)
    fun setCharmSizePercent(ctx: Context, pct: Int) =
        p(ctx).edit().putInt(KEY_CHARM_SIZE, pct.coerceIn(60, 150)).apply()

    fun chainLengthPercent(ctx: Context): Int = p(ctx).getInt(KEY_CHAIN_LEN, 100).coerceIn(40, 180)
    fun setChainLengthPercent(ctx: Context, pct: Int) =
        p(ctx).edit().putInt(KEY_CHAIN_LEN, pct.coerceIn(40, 180)).apply()

    fun charmOpacityPercent(ctx: Context): Int = p(ctx).getInt(KEY_CHARM_ALPHA, 100).coerceIn(20, 100)
    fun setCharmOpacityPercent(ctx: Context, pct: Int) =
        p(ctx).edit().putInt(KEY_CHARM_ALPHA, pct.coerceIn(20, 100)).apply()

    fun isGyroSwayEnabled(ctx: Context): Boolean = p(ctx).getBoolean(KEY_GYRO_SWAY, true)
    fun setGyroSwayEnabled(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean(KEY_GYRO_SWAY, on).apply()

    fun globalSound(ctx: Context): String = p(ctx).getString(KEY_SOUND_OVERRIDE, "auto") ?: "auto"
    fun setGlobalSound(ctx: Context, mode: String) = p(ctx).edit().putString(KEY_SOUND_OVERRIDE, mode).apply()

    fun isCharmsLocked(ctx: Context): Boolean = p(ctx).getBoolean(KEY_CHARMS_LOCKED, false)
    fun setCharmsLocked(ctx: Context, locked: Boolean) = p(ctx).edit().putBoolean(KEY_CHARMS_LOCKED, locked).apply()

    fun isCharmsTouchThrough(ctx: Context): Boolean = p(ctx).getBoolean(KEY_CHARMS_TOUCH_THROUGH, false)
    fun setCharmsTouchThrough(ctx: Context, on: Boolean) =
        p(ctx).edit().putBoolean(KEY_CHARMS_TOUCH_THROUGH, on).apply()

    fun charmsXNorm(ctx: Context): Float = p(ctx).getFloat(KEY_CHARMS_X_NORM, DEFAULT_X_NORM).coerceIn(0.04f, 0.96f)
    fun setCharmsXNorm(ctx: Context, norm: Float) =
        p(ctx).edit().putFloat(KEY_CHARMS_X_NORM, norm.coerceIn(0.04f, 0.96f)).apply()

    fun buddySizePercent(ctx: Context): Int = p(ctx).getInt(KEY_BUDDY_SIZE, 100).coerceIn(60, 150)
    fun setBuddySizePercent(ctx: Context, pct: Int) =
        p(ctx).edit().putInt(KEY_BUDDY_SIZE, pct.coerceIn(60, 150)).apply()

    fun buddyOpacityPercent(ctx: Context): Int = p(ctx).getInt(KEY_BUDDY_ALPHA, 100).coerceIn(25, 100)
    fun setBuddyOpacityPercent(ctx: Context, pct: Int) =
        p(ctx).edit().putInt(KEY_BUDDY_ALPHA, pct.coerceIn(25, 100)).apply()

    fun buddyEntrySide(ctx: Context): BuddyEntrySide = BuddyEntrySide.fromId(p(ctx).getInt(KEY_BUDDY_ENTRY_SIDE, 0))
    fun setBuddyEntrySide(ctx: Context, side: BuddyEntrySide) =
        p(ctx).edit().putInt(KEY_BUDDY_ENTRY_SIDE, side.id).apply()

    fun buddyOutfitId(ctx: Context, buddyId: String): String =
        p(ctx).getString("$KEY_BUDDY_OUTFIT_PREFIX$buddyId", "").orEmpty()

    fun setBuddyOutfitId(ctx: Context, buddyId: String, outfitId: String) =
        p(ctx).edit().putString("$KEY_BUDDY_OUTFIT_PREFIX$buddyId", outfitId).apply()

    fun buddyDressColor(ctx: Context, buddyId: String): Int =
        p(ctx).getInt("$KEY_BUDDY_DRESS_COLOR_PREFIX$buddyId", 0)

    fun setBuddyDressColor(ctx: Context, buddyId: String, color: Int) =
        p(ctx).edit().putInt("$KEY_BUDDY_DRESS_COLOR_PREFIX$buddyId", color).apply()

    fun isCalendarEventsBuddyEnabled(ctx: Context): Boolean = p(ctx).getBoolean(KEY_CALENDAR_BUDDY_ALL, false)
    fun setCalendarEventsBuddyEnabled(ctx: Context, on: Boolean) =
        p(ctx).edit().putBoolean(KEY_CALENDAR_BUDDY_ALL, on).apply()

    fun isEventBuddyAnnounce(ctx: Context, eventId: Long): Boolean {
        if (eventId <= 0L) return false
        val set = p(ctx).getStringSet(KEY_CALENDAR_BUDDY_EVENT_IDS, emptySet()) ?: emptySet()
        return eventId.toString() in set
    }

    fun setEventBuddyAnnounce(ctx: Context, eventId: Long, on: Boolean) {
        if (eventId <= 0L) return
        val cur = (p(ctx).getStringSet(KEY_CALENDAR_BUDDY_EVENT_IDS, emptySet()) ?: emptySet()).toMutableSet()
        if (on) cur.add(eventId.toString()) else cur.remove(eventId.toString())
        p(ctx).edit().putStringSet(KEY_CALENDAR_BUDDY_EVENT_IDS, cur).apply()
    }

    fun shouldAnnounceCalendarEvent(ctx: Context, eventId: Long): Boolean =
        isCalendarEventsBuddyEnabled(ctx) || isEventBuddyAnnounce(ctx, eventId)

    fun focusTimerEndMs(ctx: Context): Long = p(ctx).getLong(KEY_FOCUS_TIMER_END_MS, 0L)
    fun setFocusTimerEndMs(ctx: Context, endMs: Long) =
        p(ctx).edit().putLong(KEY_FOCUS_TIMER_END_MS, endMs).apply()

    fun buddySpeedPercent(ctx: Context): Int = p(ctx).getInt(KEY_BUDDY_SPEED_PCT, 55).coerceIn(30, 150)
    fun setBuddySpeedPercent(ctx: Context, pct: Int) =
        p(ctx).edit().putInt(KEY_BUDDY_SPEED_PCT, pct.coerceIn(30, 150)).apply()

    fun buddySpeedMode(ctx: Context): Int = p(ctx).getInt(KEY_BUDDY_SPEED, 1).coerceIn(0, 2)
    fun setBuddySpeedMode(ctx: Context, mode: Int) = p(ctx).edit().putInt(KEY_BUDDY_SPEED, mode).apply()

    fun buddyBubbleStyle(ctx: Context): Int = p(ctx).getInt(KEY_BUBBLE_STYLE, 0).coerceIn(0, 2)
    fun setBuddyBubbleStyle(ctx: Context, style: Int) = p(ctx).edit().putInt(KEY_BUBBLE_STYLE, style).apply()

    fun isBuddyPeekOnly(ctx: Context): Boolean = p(ctx).getBoolean(KEY_BUDDY_PEEK_ONLY, false)
    fun setBuddyPeekOnly(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean(KEY_BUDDY_PEEK_ONLY, on).apply()

    fun isPanchBriefEnabled(ctx: Context): Boolean = p(ctx).getBoolean(KEY_PANCH_BRIEF, true)
    fun setPanchBriefEnabled(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean(KEY_PANCH_BRIEF, on).apply()

    fun isRahuAlertEnabled(ctx: Context): Boolean = p(ctx).getBoolean(KEY_RAHU_ALERT, true)
    fun setRahuAlertEnabled(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean(KEY_RAHU_ALERT, on).apply()

    fun isNallaSparkleEnabled(ctx: Context): Boolean = p(ctx).getBoolean(KEY_NALLA_SPARKLE, true)
    fun setNallaSparkleEnabled(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean(KEY_NALLA_SPARKLE, on).apply()

    fun isNightCheckinEnabled(ctx: Context): Boolean = p(ctx).getBoolean(KEY_NIGHT_CHECKIN, true)
    fun setNightCheckinEnabled(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean(KEY_NIGHT_CHECKIN, on).apply()

    fun isQuickPanchGlanceEnabled(ctx: Context): Boolean = p(ctx).getBoolean(KEY_QUICK_GLANCE, true)
    fun setQuickPanchGlanceEnabled(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean(KEY_QUICK_GLANCE, on).apply()

    fun userRasiIndex(ctx: Context): Int = p(ctx).getInt(KEY_RASI_INDEX, -1)
    fun setUserRasiIndex(ctx: Context, idx: Int) = p(ctx).edit().putInt(KEY_RASI_INDEX, idx).apply()

    fun showHomeShortcut(ctx: Context): Boolean = p(ctx).getBoolean(KEY_SHOW_HOME_SHORTCUT, true)
    fun setShowHomeShortcut(ctx: Context, on: Boolean) = p(ctx).edit().putBoolean(KEY_SHOW_HOME_SHORTCUT, on).apply()

    fun streakCount(ctx: Context): Int = p(ctx).getInt(KEY_STREAK, 0)
    fun recordHabitCompletion(ctx: Context, todayCode: String): Int {
        val prevDay = p(ctx).getString(KEY_STREAK_DAY, "").orEmpty()
        val cur = streakCount(ctx)
        val next = if (prevDay == todayCode) cur else cur + 1
        p(ctx).edit().putInt(KEY_STREAK, next).putString(KEY_STREAK_DAY, todayCode).apply()
        return next
    }

    fun allCharms(ctx: Context): List<CharmItem> = BuddyCatalog.builtInCharms + customCharms(ctx)

    fun activeCharms(ctx: Context): List<CharmItem> {
        val byId = allCharms(ctx).associateBy { it.id }
        val resolved = activeCharmIds(ctx).mapNotNull { byId[it] }
        return resolved.ifEmpty { listOf(BuddyCatalog.builtInCharms.first()) }
    }

    fun customCharms(ctx: Context): List<CharmItem> {
        val raw = p(ctx).getString(KEY_CUSTOM_CHARMS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i -> parseCustomCharm(arr.getJSONObject(i)) }
        }.getOrDefault(emptyList())
    }

    fun saveCustomCharm(ctx: Context, charm: CharmItem) {
        val list = customCharms(ctx).filterNot { it.id == charm.id } + charm
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("nameTa", c.nameTa)
                put("nameEn", c.nameEn)
                put("theme", c.theme.id)
                put("file", c.customImageFile)
                put("frame", c.frameStyle.id)
                put("ritual", c.ritual.id)
                put("sound", c.sound.id)
                put("quoteTa", c.quoteTa)
                put("quoteEn", c.quoteEn)
                put("accent", c.accentColor)
            })
        }
        p(ctx).edit().putString(KEY_CUSTOM_CHARMS, arr.toString()).apply()
    }

    fun deleteCustomCharm(ctx: Context, charmId: String) {
        val existing = customCharms(ctx)
        existing.firstOrNull { it.id == charmId }?.customImageFile?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { File(path).delete() }
        }
        val list = existing.filterNot { it.id == charmId }
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("nameTa", c.nameTa)
                put("nameEn", c.nameEn)
                put("theme", c.theme.id)
                put("file", c.customImageFile)
                put("frame", c.frameStyle.id)
                put("ritual", c.ritual.id)
                put("sound", c.sound.id)
                put("quoteTa", c.quoteTa)
                put("quoteEn", c.quoteEn)
                put("accent", c.accentColor)
            })
        }
        p(ctx).edit().putString(KEY_CUSTOM_CHARMS, arr.toString()).apply()
        val updatedActive = activeCharmIds(ctx).filterNot { it == charmId }
        setActiveCharmIds(ctx, updatedActive.ifEmpty { listOf("yaazh_lotus") })
    }

    private fun parseCustomCharm(o: JSONObject): CharmItem = CharmItem(
        id = o.optString("id"),
        nameTa = o.optString("nameTa"),
        nameEn = o.optString("nameEn"),
        theme = CharmTheme.CUSTOM,
        customImageFile = o.optString("file"),
        frameStyle = CharmFrameStyle.fromId(o.optString("frame")),
        ritual = CharmRitual.fromId(o.optString("ritual")),
        sound = CharmSound.fromId(o.optString("sound")),
        quoteTa = o.optString("quoteTa"),
        quoteEn = o.optString("quoteEn"),
        storyTa = "பயனர் உருவாக்கிய அதிர்ஷ்டப் பதக்கம்",
        storyEn = "User-created lucky charm",
        accentColor = o.optInt("accent", 0xFFD4A23E.toInt()),
        isCustom = true
    )

    fun allBuddies(ctx: Context): List<BuddyProfile> = BuddyCatalog.builtInBuddies + customBuddies(ctx)

    fun activeBuddy(ctx: Context): BuddyProfile {
        val id = activeBuddyId(ctx)
        return allBuddies(ctx).firstOrNull { it.id == id } ?: BuddyCatalog.builtInBuddies.first()
    }

    fun customBuddies(ctx: Context): List<BuddyProfile> {
        val raw = p(ctx).getString(KEY_CUSTOM_BUDDIES, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                BuddyProfile(
                    id = o.optString("id"),
                    nameTa = o.optString("nameTa"),
                    nameEn = o.optString("nameEn"),
                    taglineTa = o.optString("taglineTa", "உங்கள் சொந்தத் தோழன்"),
                    taglineEn = o.optString("taglineEn", "Your custom screen buddy"),
                    customIdleFile = o.optString("idleFile"),
                    customMoveFile = o.optString("moveFile"),
                    customWalk2File = o.optString("walk2File"),
                    customHappyFile = o.optString("happyFile"),
                    isSpriteSheet2x2 = o.optBoolean("sheet2x2", false),
                    mirrorWalk2 = o.optBoolean("mirrorWalk2", true),
                    genderRig = BuddyGenderRig.fromId(o.optString("genderRig", BuddyGenderRig.BOY.id)),
                    skinKind = BuddyCustomSkinKind.fromId(
                        o.optString(
                            "skinKind",
                            if (o.optBoolean("sheet2x2", false)) {
                                BuddyCustomSkinKind.AUTO_SHEET_2X2.id
                            } else {
                                BuddyCustomSkinKind.SINGLE_PHOTO.id
                            }
                        )
                    ),
                    customVideoFramesDir = o.optString("videoDir"),
                    faceOutfitId = o.optString("faceOutfitId", "a_chudidar"),
                    faceDressColor = o.optInt("faceDressColor", 0),
                    headScalePercent = o.optInt("headScale", 100),
                    hostBuddyId = o.optString("hostBuddyId", "aqua_girl"),
                    faceOffsetYPct = o.optInt("faceOffsetY", 0),
                    frameStyle = CharmFrameStyle.fromId(o.optString("frame")),
                    motionStyle = BuddyMotionStyle.fromId(o.optString("motion")),
                    auraStyle = BuddyAuraStyle.fromId(o.optString("aura")),
                    accentColor = o.optInt("accent", 0xFF0F5132.toInt()),
                    defaultGreetTa = o.optString("greetTa"),
                    defaultGreetEn = o.optString("greetEn"),
                    happyReplyTa = o.optString("happyTa", "அருமை Buddy! ✨"),
                    happyReplyEn = o.optString("happyEn", "Great job, Buddy! ✨"),
                    isCustom = true
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun buddyToJson(b: BuddyProfile): JSONObject = JSONObject().apply {
        put("id", b.id)
        put("nameTa", b.nameTa)
        put("nameEn", b.nameEn)
        put("taglineTa", b.taglineTa)
        put("taglineEn", b.taglineEn)
        put("idleFile", b.customIdleFile)
        put("moveFile", b.customMoveFile)
        put("walk2File", b.customWalk2File)
        put("happyFile", b.customHappyFile)
        put("sheet2x2", b.isSpriteSheet2x2)
        put("mirrorWalk2", b.mirrorWalk2)
        put("genderRig", b.genderRig.id)
        put("skinKind", b.skinKind.id)
        put("videoDir", b.customVideoFramesDir)
        put("faceOutfitId", b.faceOutfitId)
        put("faceDressColor", b.faceDressColor)
        put("headScale", b.headScalePercent)
        put("hostBuddyId", b.hostBuddyId)
        put("faceOffsetY", b.faceOffsetYPct)
        put("frame", b.frameStyle.id)
        put("motion", b.motionStyle.id)
        put("aura", b.auraStyle.id)
        put("accent", b.accentColor)
        put("greetTa", b.defaultGreetTa)
        put("greetEn", b.defaultGreetEn)
        put("happyTa", b.happyReplyTa)
        put("happyEn", b.happyReplyEn)
    }

    fun saveCustomBuddy(ctx: Context, buddy: BuddyProfile) {
        val list = customBuddies(ctx).filterNot { it.id == buddy.id } + buddy
        val arr = JSONArray()
        list.forEach { arr.put(buddyToJson(it)) }
        p(ctx).edit().putString(KEY_CUSTOM_BUDDIES, arr.toString()).apply()
    }

    fun deleteCustomBuddy(ctx: Context, buddyId: String) {
        val existing = customBuddies(ctx)
        existing.firstOrNull { it.id == buddyId }?.customVideoFramesDir?.takeIf { it.isNotBlank() }?.let { dir ->
            runCatching { File(dir).deleteRecursively() }
        }
        val list = existing.filterNot { it.id == buddyId }
        val arr = JSONArray()
        list.forEach { arr.put(buddyToJson(it)) }
        p(ctx).edit().putString(KEY_CUSTOM_BUDDIES, arr.toString()).apply()
        if (activeBuddyId(ctx) == buddyId) {
            setActiveBuddyId(ctx, "murugar")
        }
    }

    fun allReminders(ctx: Context): List<BuddyReminderItem> {
        val raw = p(ctx).getString(KEY_REMINDERS, "").orEmpty()
        if (raw.isBlank()) {
            saveReminders(ctx, BuddyCatalog.defaultHabits)
            return BuddyCatalog.defaultHabits
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                BuddyReminderItem(
                    id = o.optString("id"),
                    titleTa = o.optString("titleTa"),
                    titleEn = o.optString("titleEn"),
                    messageTa = o.optString("msgTa"),
                    messageEn = o.optString("msgEn"),
                    hour = o.optInt("hour", 9),
                    minute = o.optInt("minute", 0),
                    repeatIntervalMinutes = o.optInt("interval", 0),
                    enabled = o.optBoolean("enabled", false),
                    buddyId = o.optString("buddyId"),
                    isPreset = o.optBoolean("preset", false),
                    emoji = o.optString("emoji", "🔔"),
                    completedCount = o.optInt("done", 0)
                )
            }
        }.getOrDefault(BuddyCatalog.defaultHabits)
    }

    fun saveReminders(ctx: Context, items: List<BuddyReminderItem>) {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("titleTa", r.titleTa)
                put("titleEn", r.titleEn)
                put("msgTa", r.messageTa)
                put("msgEn", r.messageEn)
                put("hour", r.hour)
                put("minute", r.minute)
                put("interval", r.repeatIntervalMinutes)
                put("enabled", r.enabled)
                put("buddyId", r.buddyId)
                put("preset", r.isPreset)
                put("emoji", r.emoji)
                put("done", r.completedCount)
            })
        }
        p(ctx).edit().putString(KEY_REMINDERS, arr.toString()).apply()
    }

    fun customAssetDir(ctx: Context): File = File(ctx.filesDir, "yaazh_buddy_assets").apply { mkdirs() }

    fun deleteReminder(ctx: Context, reminderId: String) {
        val next = allReminders(ctx).filterNot { it.id == reminderId }
        saveReminders(ctx, next)
    }

    fun resetDefaults(ctx: Context) {
        setHangMode(ctx, HangMode.SEPARATE_STRINGS)
        setChainStyle(ctx, ChainStyle.GOLD_CHAIN)
        setActiveCharmIds(ctx, listOf("yaazh_lotus", "vel_lotus", "temple_bell"))
        setActiveBuddyId(ctx, "murugar")
        setCharmSizePercent(ctx, 100)
        setChainLengthPercent(ctx, 100)
        setCharmOpacityPercent(ctx, 100)
        setGyroSwayEnabled(ctx, true)
        setGlobalSound(ctx, "auto")
        setCharmsLocked(ctx, false)
        setCharmsTouchThrough(ctx, false)
        setBuddySizePercent(ctx, 100)
        setBuddyOpacityPercent(ctx, 100)
        setBuddyEntrySide(ctx, BuddyEntrySide.LEFT)
        setBuddySpeedPercent(ctx, 55)
        setBuddySpeedMode(ctx, 1)
        setBuddyBubbleStyle(ctx, 0)
        setBuddyPeekOnly(ctx, false)
    }
}
