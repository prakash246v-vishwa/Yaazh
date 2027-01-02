package org.fossify.calendar.helpers

import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import org.fossify.calendar.R
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.scheduleCalDAVSync
import org.fossify.commons.extensions.getDefaultAlarmTitle
import org.fossify.commons.helpers.BaseConfig
import org.fossify.commons.helpers.DAY_MINUTES
import org.fossify.commons.helpers.YEAR_SECONDS

@Suppress("TooManyFunctions")
class Config(context: Context) : BaseConfig(context) {
    companion object {
        private const val MIN_CELL_SCALE_PERCENT = 60
        private const val MAX_CELL_SCALE_PERCENT = 160
        fun newInstance(context: Context) = Config(context)
    }

    var showWeekNumbers: Boolean
        get() = prefs.getBoolean(WEEK_NUMBERS, false)
        set(showWeekNumbers) = prefs.edit().putBoolean(WEEK_NUMBERS, showWeekNumbers).apply()

    var startWeeklyAt: Int
        get() = prefs.getInt(START_WEEKLY_AT, 7)
        set(startWeeklyAt) = prefs.edit().putInt(START_WEEKLY_AT, startWeeklyAt).apply()

    var startWeekWithCurrentDay: Boolean
        get() = prefs.getBoolean(START_WEEK_WITH_CURRENT_DAY, false)
        set(startWeekWithCurrentDay) = prefs.edit()
            .putBoolean(START_WEEK_WITH_CURRENT_DAY, startWeekWithCurrentDay).apply()

    var showMidnightSpanningEventsAtTop: Boolean
        get() = prefs.getBoolean(SHOW_MIDNIGHT_SPANNING_EVENTS_AT_TOP, true)
        set(midnightSpanning) = prefs.edit()
            .putBoolean(SHOW_MIDNIGHT_SPANNING_EVENTS_AT_TOP, midnightSpanning).apply()

    var allowCustomizeDayCount: Boolean
        get() = prefs.getBoolean(ALLOW_CUSTOMIZE_DAY_COUNT, true)
        set(allow) = prefs.edit().putBoolean(ALLOW_CUSTOMIZE_DAY_COUNT, allow).apply()

    var vibrateOnReminder: Boolean
        get() = prefs.getBoolean(VIBRATE, false)
        set(vibrate) = prefs.edit().putBoolean(VIBRATE, vibrate).apply()

    @Deprecated("Not used on Oreo+ devices")
    var reminderSoundUri: String
        get() = prefs.getString(
            REMINDER_SOUND_URI,
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION).toString()
        )!!
        set(reminderSoundUri) = prefs.edit().putString(REMINDER_SOUND_URI, reminderSoundUri).apply()

    @Deprecated("Not used on Oreo+ devices")
    var reminderSoundTitle: String
        get() = prefs.getString(
            REMINDER_SOUND_TITLE,
            context.getDefaultAlarmTitle(RingtoneManager.TYPE_NOTIFICATION)
        )!!
        set(reminderSoundTitle) = prefs.edit().putString(REMINDER_SOUND_TITLE, reminderSoundTitle)
            .apply()

    @Deprecated("Not used on Oreo+ devices")
    var lastSoundUri: String
        get() = prefs.getString(LAST_SOUND_URI, "")!!
        set(lastSoundUri) = prefs.edit().putString(LAST_SOUND_URI, lastSoundUri).apply()

    var lastReminderChannel: Long
        get() = prefs.getLong(LAST_REMINDER_CHANNEL_ID, 0L)
        set(lastReminderChannel) = prefs.edit()
            .putLong(LAST_REMINDER_CHANNEL_ID, lastReminderChannel).apply()

    var storedView: Int
        get() = prefs.getInt(VIEW, MONTHLY_VIEW)
        set(view) = prefs.edit().putInt(VIEW, view).apply()

    var lastEventReminderMinutes1: Int
        get() = prefs.getInt(LAST_EVENT_REMINDER_MINUTES, 10)
        set(lastEventReminderMinutes) = prefs.edit()
            .putInt(LAST_EVENT_REMINDER_MINUTES, lastEventReminderMinutes).apply()

    var lastEventReminderMinutes2: Int
        get() = prefs.getInt(LAST_EVENT_REMINDER_MINUTES_2, REMINDER_OFF)
        set(lastEventReminderMinutes2) = prefs.edit()
            .putInt(LAST_EVENT_REMINDER_MINUTES_2, lastEventReminderMinutes2).apply()

    var lastEventReminderMinutes3: Int
        get() = prefs.getInt(LAST_EVENT_REMINDER_MINUTES_3, REMINDER_OFF)
        set(lastEventReminderMinutes3) = prefs.edit()
            .putInt(LAST_EVENT_REMINDER_MINUTES_3, lastEventReminderMinutes3).apply()

    var displayPastEvents: Int
        get() = prefs.getInt(DISPLAY_PAST_EVENTS, DAY_MINUTES)
        set(displayPastEvents) = prefs.edit().putInt(DISPLAY_PAST_EVENTS, displayPastEvents).apply()

    var displayCalendars: Set<String>
        get() = prefs.getStringSet(DISPLAY_CALENDARS, HashSet())!!
        set(displayCalendars) = prefs.edit().remove(DISPLAY_CALENDARS)
            .putStringSet(DISPLAY_CALENDARS, displayCalendars).apply()

    var quickFilterCalendars: Set<String>
        get() = prefs.getStringSet(QUICK_FILTER_CALENDARS, HashSet())!!
        set(quickFilterCalendars) = prefs.edit().remove(QUICK_FILTER_CALENDARS)
            .putStringSet(QUICK_FILTER_CALENDARS, quickFilterCalendars).apply()

    fun addQuickFilterCalendar(type: String) {
        val currQuickFilterCalendars = HashSet(quickFilterCalendars)
        currQuickFilterCalendars.add(type)
        quickFilterCalendars = currQuickFilterCalendars
    }

    val holidayPaths: Set<String>
        get() = prefs.getStringSet(HOLIDAY_PATHS, emptySet())!!.toSet()

    val holidayReminders: ArrayList<Int>
        get() = prefs.getString(HOLIDAY_REMINDERS, REMINDER_DEFAULT_VALUE)!!
            .split(",").map { it.toInt() }.toCollection(ArrayList())

    val holidayDataVersion: String
        get() = prefs.getString(HOLIDAY_DATA_VERSION, "")!!

    val hasPendingHolidayUpdate: Boolean
        get() = prefs.contains(HOLIDAY_PATHS) && holidayDataVersion.isEmpty()

    var showHolidayManagementNotice: Boolean
        get() = prefs.getBoolean(HOLIDAY_MANAGEMENT_NOTICE, false)
        set(show) = prefs.edit().putBoolean(HOLIDAY_MANAGEMENT_NOTICE, show).apply()

    fun initializeHolidayManagementNotice(versionCode: Int) {
        if (!prefs.contains(HOLIDAY_MANAGEMENT_NOTICE)) {
            showHolidayManagementNotice = lastVersion in 1..<versionCode
        }
    }

    fun saveHolidaySelection(paths: Set<String>, reminders: List<Int>, version: String): Boolean =
        prefs.edit()
            .putStringSet(HOLIDAY_PATHS, paths)
            .putString(HOLIDAY_REMINDERS, reminders.joinToString(","))
            .putString(HOLIDAY_DATA_VERSION, version)
            .commit()

    var listWidgetViewToOpen: Int
        get() = prefs.getInt(LIST_WIDGET_VIEW_TO_OPEN, DAILY_VIEW)
        set(viewToOpenFromListWidget) = prefs.edit()
            .putInt(LIST_WIDGET_VIEW_TO_OPEN, viewToOpenFromListWidget).apply()

    var caldavSync: Boolean
        get() = prefs.getBoolean(CALDAV_SYNC, false)
        set(caldavSync) {
            context.scheduleCalDAVSync(caldavSync)
            prefs.edit().putBoolean(CALDAV_SYNC, caldavSync).apply()
        }

    var caldavSyncedCalendarIds: String
        get() = prefs.getString(CALDAV_SYNCED_CALENDAR_IDS, "")!!
        set(calendarIDs) = prefs.edit().putString(CALDAV_SYNCED_CALENDAR_IDS, calendarIDs).apply()

    var lastUsedCaldavCalendarId: Int
        get() = prefs.getInt(
            LAST_USED_CALDAV_CALENDAR,
            getSyncedCalendarIdsAsList().firstOrNull() ?: STORED_LOCALLY_ONLY
        )
        set(calendarId) = prefs.edit().putInt(LAST_USED_CALDAV_CALENDAR, calendarId).apply()

    var lastUsedLocalCalendarId: Long
        get() = prefs.getLong(LAST_USED_LOCAL_CALENDAR_ID, LOCAL_CALENDAR_ID)
        set(lastUsedLocalCalendarId) = prefs.edit()
            .putLong(LAST_USED_LOCAL_CALENDAR_ID, lastUsedLocalCalendarId).apply()

    var lastUsedIgnoreCalendarsState: Boolean
        get() = prefs.getBoolean(LAST_USED_IGNORE_CALENDARS_STATE, false)
        set(lastUsedIgnoreCalendarsState) = prefs.edit()
            .putBoolean(LAST_USED_IGNORE_CALENDARS_STATE, lastUsedIgnoreCalendarsState).apply()

    var reminderAudioStream: Int
        get() = prefs.getInt(REMINDER_AUDIO_STREAM, AudioManager.STREAM_NOTIFICATION)
        set(reminderAudioStream) = prefs.edit().putInt(REMINDER_AUDIO_STREAM, reminderAudioStream)
            .apply()

    var replaceDescription: Boolean
        get() = prefs.getBoolean(REPLACE_DESCRIPTION, false)
        set(replaceDescription) = prefs.edit().putBoolean(REPLACE_DESCRIPTION, replaceDescription)
            .apply()

    var displayDescription: Boolean
        get() = prefs.getBoolean(DISPLAY_DESCRIPTION, true)
        set(displayDescription) = prefs.edit().putBoolean(DISPLAY_DESCRIPTION, displayDescription)
            .apply()

    var showGrid: Boolean
        get() = prefs.getBoolean(SHOW_GRID, false)
        set(showGrid) = prefs.edit().putBoolean(SHOW_GRID, showGrid).apply()

    var loopReminders: Boolean
        get() = prefs.getBoolean(LOOP_REMINDERS, false)
        set(loopReminders) = prefs.edit().putBoolean(LOOP_REMINDERS, loopReminders).apply()

    var dimPastEvents: Boolean
        get() = prefs.getBoolean(DIM_PAST_EVENTS, true)
        set(dimPastEvents) = prefs.edit().putBoolean(DIM_PAST_EVENTS, dimPastEvents).apply()

    var dimCompletedTasks: Boolean
        get() = prefs.getBoolean(DIM_COMPLETED_TASKS, true)
        set(dimCompletedTasks) = prefs.edit().putBoolean(DIM_COMPLETED_TASKS, dimCompletedTasks)
            .apply()

    fun getSyncedCalendarIdsAsList() =
        caldavSyncedCalendarIds.split(",").filter { it.trim().isNotEmpty() }
            .map { Integer.parseInt(it) }.toMutableList() as ArrayList<Int>

    fun getDisplayCalendarsAsList() =
        displayCalendars.map { it.toLong() }.toMutableList() as ArrayList<Long>

    fun addDisplayCalendar(type: String) {
        addDisplayCalendars(HashSet(listOf(type)))
    }

    private fun addDisplayCalendars(types: Set<String>) {
        val currDisplayCalendars = HashSet(displayCalendars)
        currDisplayCalendars.addAll(types)
        displayCalendars = currDisplayCalendars
    }

    fun removeDisplayCalendars(types: Set<String>) {
        val currDisplayCalendars = HashSet(displayCalendars)
        currDisplayCalendars.removeAll(types)
        displayCalendars = currDisplayCalendars
    }

    var usePreviousEventReminders: Boolean
        get() = prefs.getBoolean(USE_PREVIOUS_EVENT_REMINDERS, true)
        set(usePreviousEventReminders) = prefs.edit()
            .putBoolean(USE_PREVIOUS_EVENT_REMINDERS, usePreviousEventReminders).apply()

    var defaultReminder1: Int
        get() = prefs.getInt(DEFAULT_REMINDER_1, 10)
        set(defaultReminder1) = prefs.edit().putInt(DEFAULT_REMINDER_1, defaultReminder1).apply()

    var defaultReminder2: Int
        get() = prefs.getInt(DEFAULT_REMINDER_2, REMINDER_OFF)
        set(defaultReminder2) = prefs.edit().putInt(DEFAULT_REMINDER_2, defaultReminder2).apply()

    var defaultReminder3: Int
        get() = prefs.getInt(DEFAULT_REMINDER_3, REMINDER_OFF)
        set(defaultReminder3) = prefs.edit().putInt(DEFAULT_REMINDER_3, defaultReminder3).apply()

    var pullToRefresh: Boolean
        get() = prefs.getBoolean(PULL_TO_REFRESH, false)
        set(pullToRefresh) = prefs.edit().putBoolean(PULL_TO_REFRESH, pullToRefresh).apply()

    var lastVibrateOnReminder: Boolean
        get() = prefs.getBoolean(LAST_VIBRATE_ON_REMINDER, context.config.vibrateOnReminder)
        set(lastVibrateOnReminder) = prefs.edit()
            .putBoolean(LAST_VIBRATE_ON_REMINDER, lastVibrateOnReminder).apply()

    var defaultStartTime: Int
        get() = prefs.getInt(DEFAULT_START_TIME, DEFAULT_START_TIME_NEXT_FULL_HOUR)
        set(defaultStartTime) = prefs.edit().putInt(DEFAULT_START_TIME, defaultStartTime).apply()

    var defaultDuration: Int
        get() = prefs.getInt(DEFAULT_DURATION, 0)
        set(defaultDuration) = prefs.edit().putInt(DEFAULT_DURATION, defaultDuration).apply()

    var defaultCalendarId: Long
        get() = prefs.getLong(DEFAULT_CALENDAR_ID, -1L)
        set(defaultCalendarId) = prefs.edit().putLong(DEFAULT_CALENDAR_ID, defaultCalendarId)
            .apply()

    var allowChangingTimeZones: Boolean
        get() = prefs.getBoolean(ALLOW_CHANGING_TIME_ZONES, false)
        set(allowChangingTimeZones) = prefs.edit()
            .putBoolean(ALLOW_CHANGING_TIME_ZONES, allowChangingTimeZones).apply()

    var addBirthdaysAutomatically: Boolean
        get() = prefs.getBoolean(ADD_BIRTHDAYS_AUTOMATICALLY, false)
        set(addBirthdaysAutomatically) = prefs.edit()
            .putBoolean(ADD_BIRTHDAYS_AUTOMATICALLY, addBirthdaysAutomatically).apply()

    var addAnniversariesAutomatically: Boolean
        get() = prefs.getBoolean(ADD_ANNIVERSARIES_AUTOMATICALLY, false)
        set(addAnniversariesAutomatically) = prefs.edit()
            .putBoolean(ADD_ANNIVERSARIES_AUTOMATICALLY, addAnniversariesAutomatically).apply()

    var birthdayReminders: ArrayList<Int>
        get() = prefs.getString(BIRTHDAY_REMINDERS, REMINDER_DEFAULT_VALUE)!!.split(",")
            .map { it.toInt() }.toMutableList() as ArrayList<Int>
        set(birthdayReminders) = prefs.edit()
            .putString(BIRTHDAY_REMINDERS, birthdayReminders.joinToString(",")).apply()

    var anniversaryReminders: ArrayList<Int>
        get() = prefs.getString(ANNIVERSARY_REMINDERS, REMINDER_DEFAULT_VALUE)!!.split(",")
            .map { it.toInt() }.toMutableList() as ArrayList<Int>
        set(anniversaryReminders) = prefs.edit()
            .putString(ANNIVERSARY_REMINDERS, anniversaryReminders.joinToString(",")).apply()

    var exportEvents: Boolean
        get() = prefs.getBoolean(EXPORT_EVENTS, true)
        set(exportEvents) = prefs.edit().putBoolean(EXPORT_EVENTS, exportEvents).apply()

    var exportTasks: Boolean
        get() = prefs.getBoolean(EXPORT_TASKS, true)
        set(exportTasks) = prefs.edit().putBoolean(EXPORT_TASKS, exportTasks).apply()

    var exportPastEntries: Boolean
        get() = prefs.getBoolean(EXPORT_PAST_EVENTS, true)
        set(exportPastEvents) = prefs.edit().putBoolean(EXPORT_PAST_EVENTS, exportPastEvents)
            .apply()

    var weeklyViewItemHeightMultiplier: Float
        get() = prefs.getFloat(WEEKLY_VIEW_ITEM_HEIGHT_MULTIPLIER, 1f)
        set(weeklyViewItemHeightMultiplier) = prefs.edit()
            .putFloat(WEEKLY_VIEW_ITEM_HEIGHT_MULTIPLIER, weeklyViewItemHeightMultiplier).apply()

    var weeklyViewDays: Int
        get() = prefs.getInt(WEEKLY_VIEW_DAYS, 7)
        set(weeklyViewDays) = prefs.edit().putInt(WEEKLY_VIEW_DAYS, weeklyViewDays).apply()

    var highlightWeekends: Boolean
        get() = prefs.getBoolean(HIGHLIGHT_WEEKENDS, false)
        set(highlightWeekends) = prefs.edit().putBoolean(HIGHLIGHT_WEEKENDS, highlightWeekends)
            .apply()

    var highlightWeekendsColor: Int
        get() = prefs.getInt(HIGHLIGHT_WEEKENDS_COLOR, context.resources.getColor(R.color.red_text))
        set(highlightWeekendsColor) = prefs.edit()
            .putInt(HIGHLIGHT_WEEKENDS_COLOR, highlightWeekendsColor).apply()

    var lastUsedEventSpan: Int
        get() = prefs.getInt(LAST_USED_EVENT_SPAN, YEAR_SECONDS)
        set(lastUsedEventSpan) = prefs.edit().putInt(LAST_USED_EVENT_SPAN, lastUsedEventSpan)
            .apply()

    var allowCreatingTasks: Boolean
        get() = prefs.getBoolean(ALLOW_CREATING_TASKS, true)
        set(allowCreatingTasks) = prefs.edit().putBoolean(ALLOW_CREATING_TASKS, allowCreatingTasks)
            .apply()

    var wasFilteredOutWarningShown: Boolean
        get() = prefs.getBoolean(WAS_FILTERED_OUT_WARNING_SHOWN, false)
        set(wasFilteredOutWarningShown) = prefs.edit()
            .putBoolean(WAS_FILTERED_OUT_WARNING_SHOWN, wasFilteredOutWarningShown).apply()

    var autoBackupCalendars: Set<String>
        get() = prefs.getStringSet(AUTO_BACKUP_CALENDARS, HashSet())!!
        set(autoBackupCalendars) = prefs.edit().remove(AUTO_BACKUP_CALENDARS)
            .putStringSet(AUTO_BACKUP_CALENDARS, autoBackupCalendars).apply()

    var autoBackupEvents: Boolean
        get() = prefs.getBoolean(AUTO_BACKUP_EVENTS, true)
        set(autoBackupEvents) = prefs.edit().putBoolean(AUTO_BACKUP_EVENTS, autoBackupEvents)
            .apply()

    var autoBackupTasks: Boolean
        get() = prefs.getBoolean(AUTO_BACKUP_TASKS, true)
        set(autoBackupTasks) = prefs.edit().putBoolean(AUTO_BACKUP_TASKS, autoBackupTasks).apply()

    var autoBackupPastEntries: Boolean
        get() = prefs.getBoolean(AUTO_BACKUP_PAST_ENTRIES, true)
        set(autoBackupPastEntries) = prefs.edit()
            .putBoolean(AUTO_BACKUP_PAST_ENTRIES, autoBackupPastEntries).apply()

    var lastUsedShowListWidgetHeader: Boolean
        get() = prefs.getBoolean(LAST_USED_SHOW_LIST_WIDGET_HEADER, true)
        set(lastUsedShowListWidgetHeader) = prefs.edit()
            .putBoolean(LAST_USED_SHOW_LIST_WIDGET_HEADER, lastUsedShowListWidgetHeader).apply()

    var yaazhThemeInitialized: Boolean
        get() = prefs.getBoolean(YAAZH_THEME_INITIALIZED, false)
        set(value) = prefs.edit().putBoolean(YAAZH_THEME_INITIALIZED, value).apply()

    var showTamilInMonth: Boolean
        get() = prefs.getBoolean(YAAZH_SHOW_TAMIL_IN_MONTH, true)
        set(value) = prefs.edit().putBoolean(YAAZH_SHOW_TAMIL_IN_MONTH, value).apply()

    var showVirathamBadges: Boolean
        get() = prefs.getBoolean(YAAZH_SHOW_VIRATHAM_BADGES, true)
        set(value) = prefs.edit().putBoolean(YAAZH_SHOW_VIRATHAM_BADGES, value).apply()

    var tamilLanguageMode: Int
        get() = prefs.getInt(YAAZH_TAMIL_LANGUAGE_MODE, TAMIL_LANG_BILINGUAL)
        set(value) {
            val mappedStyle = when (value) {
                TAMIL_LANG_TAMIL_ONLY -> SETTINGS_LANG_PURE_TAMIL
                TAMIL_LANG_ENGLISH_ONLY -> SETTINGS_LANG_ENGLISH
                else -> SETTINGS_LANG_EASY_HYBRID
            }
            prefs.edit()
                .putInt(YAAZH_TAMIL_LANGUAGE_MODE, value)
                .putInt(YAAZH_SETTINGS_LANG_STYLE, mappedStyle)
                .apply()
        }

    var settingsLangStyle: Int
        get() = prefs.getInt(YAAZH_SETTINGS_LANG_STYLE, SETTINGS_LANG_EASY_HYBRID)
        set(value) = prefs.edit().putInt(YAAZH_SETTINGS_LANG_STYLE, value).apply()

    var panchangamCityId: String
        get() = prefs.getString(YAAZH_PANCHANGAM_CITY_ID, "chennai") ?: "chennai"
        set(value) = prefs.edit().putString(YAAZH_PANCHANGAM_CITY_ID, value).apply()

    var dateBoxStyle: Int
        get() = prefs.getInt(YAAZH_DATE_BOX_STYLE, DATE_BOX_GOLD_FRAME)
        set(value) = prefs.edit().putInt(YAAZH_DATE_BOX_STYLE, value).apply()

    var borderStyle: Int
        get() = prefs.getInt(YAAZH_BORDER_STYLE, BORDER_STYLE_SOLID)
        set(value) = prefs.edit().putInt(YAAZH_BORDER_STYLE, value).apply()

    var yaazhFontStyle: Int
        get() = prefs.getInt(YAAZH_FONT_STYLE, FONT_STYLE_CLASSIC)
        set(value) = prefs.edit().putInt(YAAZH_FONT_STYLE, value).apply()

    var heritageBgPreset: Int
        get() = prefs.getInt(YAAZH_HERITAGE_BG_PRESET, HERITAGE_BG_EMERALD_MIST)
        set(value) = prefs.edit().putInt(YAAZH_HERITAGE_BG_PRESET, value).apply()

    var onlineUpdatesEnabled: Boolean
        get() = prefs.getBoolean(YAAZH_ONLINE_UPDATES_ENABLED, false)
        set(value) = prefs.edit().putBoolean(YAAZH_ONLINE_UPDATES_ENABLED, value).apply()

    var lastPackCheckTs: Long
        get() = prefs.getLong(YAAZH_LAST_PACK_CHECK_TS, 0L)
        set(value) = prefs.edit().putLong(YAAZH_LAST_PACK_CHECK_TS, value).apply()

    var installedPackVersion: String
        get() = prefs.getString(YAAZH_INSTALLED_PACK_VERSION, "bundled-1.0.0") ?: "bundled-1.0.0"
        set(value) = prefs.edit().putString(YAAZH_INSTALLED_PACK_VERSION, value).apply()

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(YAAZH_ONBOARDING_COMPLETED, false)
        set(value) = prefs.edit().putBoolean(YAAZH_ONBOARDING_COMPLETED, value).apply()

    var yaazhTileAccentColor: Int
        get() = prefs.getInt(
            YAAZH_TILE_ACCENT_COLOR,
            context.resources.getColor(org.fossify.calendar.R.color.yaazh_antique_gold, null)
        )
        set(value) = prefs.edit().putInt(YAAZH_TILE_ACCENT_COLOR, value).apply()

    var yaazhYearViewMode: Int
        get() = prefs.getInt(YAAZH_YEAR_VIEW_MODE, YEAR_MODE_TAMIL_CARDS)
        set(value) = prefs.edit().putInt(YAAZH_YEAR_VIEW_MODE, value).apply()

    var googleSyncEnabled: Boolean
        get() = prefs.getBoolean(YAAZH_GOOGLE_SYNC_ENABLED, false)
        set(value) = prefs.edit().putBoolean(YAAZH_GOOGLE_SYNC_ENABLED, value).apply()

    var lastGoogleSyncTs: Long
        get() = prefs.getLong(YAAZH_LAST_GOOGLE_SYNC_TS, 0L)
        set(value) = prefs.edit().putLong(YAAZH_LAST_GOOGLE_SYNC_TS, value).apply()

    var calendarRowMode: Int
        get() = prefs.getInt(YAAZH_CALENDAR_ROW_MODE, ROW_MODE_ADAPTIVE)
        set(value) = prefs.edit().putInt(YAAZH_CALENDAR_ROW_MODE, value).apply()

    var accountBarMode: Int
        get() = prefs.getInt(YAAZH_ACCOUNT_BAR_MODE, ACCOUNT_BAR_COMPACT)
        set(value) = prefs.edit().putInt(YAAZH_ACCOUNT_BAR_MODE, value).apply()

    var showFestivalNames: Boolean
        get() = prefs.getBoolean(YAAZH_SHOW_FESTIVAL_NAMES, true)
        set(value) = prefs.edit().putBoolean(YAAZH_SHOW_FESTIVAL_NAMES, value).apply()

    var showPersonalSection: Boolean
        get() = prefs.getBoolean(YAAZH_SHOW_PERSONAL_SECTION, true)
        set(value) = prefs.edit().putBoolean(YAAZH_SHOW_PERSONAL_SECTION, value).apply()

    var personalSectionMaxItems: Int
        get() = prefs.getInt(YAAZH_PERSONAL_SECTION_MAX_ITEMS, DEFAULT_PERSONAL_SECTION_MAX_ITEMS)
        set(value) = prefs.edit().putInt(YAAZH_PERSONAL_SECTION_MAX_ITEMS, value).apply()

    var animationStyle: Int
        get() = prefs.getInt(YAAZH_ANIMATION_STYLE, ANIMATION_SLIDE)
        set(value) = prefs.edit().putInt(YAAZH_ANIMATION_STYLE, value).apply()

    var animationDurationMode: Int
        get() = prefs.getInt(YAAZH_ANIMATION_DURATION, ANIMATION_DURATION_NORMAL)
        set(value) = prefs.edit().putInt(YAAZH_ANIMATION_DURATION, value).apply()

    /** 0 = built-in default for this slot; non-zero is an ARGB color chosen by the user. */
    fun customColor(prefKey: String): Int = prefs.getInt(prefKey, 0)

    fun setCustomColor(prefKey: String, color: Int) =
        prefs.edit().putInt(prefKey, color).apply()

    fun scalePercent(prefKey: String): Int = prefs.getInt(prefKey, DEFAULT_SCALE_PERCENT)

    fun setScalePercent(prefKey: String, value: Int) =
        prefs.edit().putInt(prefKey, value).apply()

    var widgetUpcomingCount: Int
        get() = prefs.getInt(YAAZH_WIDGET_UPCOMING_COUNT, DEFAULT_WIDGET_UPCOMING_COUNT)
        set(value) = prefs.edit().putInt(YAAZH_WIDGET_UPCOMING_COUNT, value).apply()

    var widgetUpcomingCategories: String
        get() = prefs.getString(YAAZH_WIDGET_UPCOMING_CATEGORIES, "") ?: ""
        set(value) = prefs.edit().putString(YAAZH_WIDGET_UPCOMING_CATEGORIES, value).apply()

    fun panchangamFieldVisible(prefKey: String): Boolean = prefs.getBoolean(prefKey, true)

    fun setPanchangamFieldVisible(prefKey: String, visible: Boolean) =
        prefs.edit().putBoolean(prefKey, visible).apply()

    var customThemesJson: String
        get() = prefs.getString(YAAZH_CUSTOM_THEMES_JSON, "") ?: ""
        set(value) = prefs.edit().putString(YAAZH_CUSTOM_THEMES_JSON, value).apply()

    var yaazhThemeMode: Int
        get() = THEME_MODE_LIGHT
        set(value) = prefs.edit().putInt(YAAZH_THEME_MODE, THEME_MODE_LIGHT).apply()

    var widgetGlassStyle: Int
        get() = prefs.getInt(YAAZH_WIDGET_GLASS_STYLE, WIDGET_GLASS_FROST)
        set(value) = prefs.edit().putInt(YAAZH_WIDGET_GLASS_STYLE, value).apply()

    var widgetShowTamilBadge: Boolean
        get() = prefs.getBoolean(YAAZH_WIDGET_SHOW_TAMIL_BADGE, true)
        set(value) = prefs.edit().putBoolean(YAAZH_WIDGET_SHOW_TAMIL_BADGE, value).apply()

    var widgetShowLiveChip: Boolean
        get() = prefs.getBoolean(YAAZH_WIDGET_SHOW_LIVE_CHIP, true)
        set(value) = prefs.edit().putBoolean(YAAZH_WIDGET_SHOW_LIVE_CHIP, value).apply()

    var widgetTextScalePercent: Int
        get() = prefs.getInt(YAAZH_WIDGET_TEXT_SIZE_SCALE, DEFAULT_SCALE_PERCENT)
        set(value) = prefs.edit().putInt(YAAZH_WIDGET_TEXT_SIZE_SCALE, value).apply()

    var yaazhIconStyle: Int
        get() = prefs.getInt(YAAZH_ICON_STYLE, ICON_STYLE_AUTO)
        set(value) = prefs.edit().putInt(YAAZH_ICON_STYLE, value).apply()

    var wallpaperDimPercent: Int
        get() = prefs.getInt(YAAZH_WALLPAPER_DIM_PERCENT, DEFAULT_WALLPAPER_DIM_PERCENT)
        set(value) = prefs.edit().putInt(YAAZH_WALLPAPER_DIM_PERCENT, value).apply()

    var heroPillStyle: Int
        get() = prefs.getInt(YAAZH_HERO_PILL_STYLE, HERO_PILL_CREAM_GOLD)
        set(value) = prefs.edit().putInt(YAAZH_HERO_PILL_STYLE, value).apply()

    var heroPillBgColor: Int
        get() = prefs.getInt(YAAZH_HERO_PILL_BG_COLOR, 0)
        set(value) = prefs.edit().putInt(YAAZH_HERO_PILL_BG_COLOR, value).apply()

    var heroPillBorderColor: Int
        get() = prefs.getInt(YAAZH_HERO_PILL_BORDER_COLOR, 0)
        set(value) = prefs.edit().putInt(YAAZH_HERO_PILL_BORDER_COLOR, value).apply()

    var heroPillTextColor: Int
        get() = prefs.getInt(YAAZH_HERO_PILL_TEXT_COLOR, 0)
        set(value) = prefs.edit().putInt(YAAZH_HERO_PILL_TEXT_COLOR, value).apply()

    var heroPillShowIcon: Boolean
        get() = prefs.getBoolean(YAAZH_HERO_PILL_SHOW_ICON, true)
        set(value) = prefs.edit().putBoolean(YAAZH_HERO_PILL_SHOW_ICON, value).apply()

    var heroPillShowTime: Boolean
        get() = prefs.getBoolean(YAAZH_HERO_PILL_SHOW_TIME, true)
        set(value) = prefs.edit().putBoolean(YAAZH_HERO_PILL_SHOW_TIME, value).apply()

    var heroPillShowAlerts: Boolean
        get() = prefs.getBoolean(YAAZH_HERO_PILL_SHOW_ALERTS, true)
        set(value) = prefs.edit().putBoolean(YAAZH_HERO_PILL_SHOW_ALERTS, value).apply()

    var heroPillShowLocation: Boolean
        get() = prefs.getBoolean(YAAZH_HERO_PILL_SHOW_LOCATION, false)
        set(value) = prefs.edit().putBoolean(YAAZH_HERO_PILL_SHOW_LOCATION, value).apply()

    var heroPillStackAll: Boolean
        get() = prefs.getBoolean(YAAZH_HERO_PILL_STACK_ALL, true)
        set(value) = prefs.edit().putBoolean(YAAZH_HERO_PILL_STACK_ALL, value).apply()

    var heroPillRadiusPercent: Int
        get() = prefs.getInt(YAAZH_HERO_PILL_RADIUS_PCT, DEFAULT_SCALE_PERCENT)
        set(value) = prefs.edit().putInt(YAAZH_HERO_PILL_RADIUS_PCT, value).apply()

    var heroPillTextPercent: Int
        get() = prefs.getInt(YAAZH_HERO_PILL_TEXT_PCT, DEFAULT_SCALE_PERCENT)
        set(value) = prefs.edit().putInt(YAAZH_HERO_PILL_TEXT_PCT, value).apply()

    var heroPillOpacityPercent: Int
        get() = prefs.getInt(YAAZH_HERO_PILL_OPACITY_PCT, DEFAULT_SCALE_PERCENT)
        set(value) = prefs.edit().putInt(YAAZH_HERO_PILL_OPACITY_PCT, value).apply()

    var userBirthRasiIdx: Int
        get() = prefs.getInt(YAAZH_USER_BIRTH_RASI_IDX, -1)
        set(value) = prefs.edit().putInt(YAAZH_USER_BIRTH_RASI_IDX, value).apply()

    fun ensureV191DefaultsMigrated() {
        if (prefs.getBoolean(YAAZH_V191_DEFAULT_MIGRATED, false)) return
        val editor = prefs.edit()
        if (!prefs.contains(YAAZH_HERITAGE_BG_PRESET)) {
            editor.putInt(YAAZH_HERITAGE_BG_PRESET, HERITAGE_BG_EMERALD_MIST)
        }
        if (prefs.getInt(YAAZH_DATE_BOX_STYLE, DATE_BOX_GOLD_FRAME) == DATE_BOX_MINIMAL &&
            prefs.getInt(YAAZH_BORDER_STYLE, BORDER_STYLE_SOLID) == BORDER_STYLE_NONE
        ) {
            editor.putInt(YAAZH_BORDER_STYLE, BORDER_STYLE_SOLID)
        }
        editor.putBoolean(YAAZH_V191_DEFAULT_MIGRATED, true).apply()
    }

    /**
     * Rebases legacy month cell height scale cleanly so the sleek 85% baseline becomes 100% default
     * without double-shrinking users who already lowered cell height to ~85%.
     */
    fun ensureCellHeightRebased() {
        if (prefs.getBoolean(YAAZH_CELL_HEIGHT_REBASED_V18, false)) return
        val editor = prefs.edit()
        if (prefs.contains(YAAZH_SCALE_CELL_HEIGHT)) {
            val legacy = prefs.getInt(YAAZH_SCALE_CELL_HEIGHT, DEFAULT_SCALE_PERCENT)
            if (legacy != DEFAULT_SCALE_PERCENT) {
                val migrated = (legacy / MONTH_CELL_HEIGHT_BASE_REBASE).toInt()
                    .coerceIn(MIN_CELL_SCALE_PERCENT, MAX_CELL_SCALE_PERCENT)
                editor.putInt(YAAZH_SCALE_CELL_HEIGHT, migrated)
            }
        }
        editor.putBoolean(YAAZH_CELL_HEIGHT_REBASED_V18, true).apply()
    }
}
