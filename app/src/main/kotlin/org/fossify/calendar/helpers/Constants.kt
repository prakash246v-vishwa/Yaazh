package org.fossify.calendar.helpers

import android.provider.CalendarContract.Events
import org.fossify.calendar.activities.EventActivity
import org.fossify.calendar.activities.TaskActivity
import org.fossify.commons.helpers.MONTH_SECONDS
import org.joda.time.DateTime
import org.joda.time.DateTimeConstants
import java.util.UUID

const val STORED_LOCALLY_ONLY = 0
const val ROW_COUNT = 6
const val COLUMN_COUNT = 7
const val SCHEDULE_CALDAV_REQUEST_CODE = 10000
const val AUTOMATIC_BACKUP_REQUEST_CODE = 10001
const val DUMMY_ALARM_REQUEST_CODE = 10002
const val FETCH_INTERVAL = 3 * MONTH_SECONDS
const val MAX_SEARCH_YEAR =
    2051218800L  // 2035, limit search results for events repeating indefinitely

// endless scrolling updating
const val MIN_EVENTS_TRESHOLD = 30
const val INITIAL_EVENTS = 0
const val UPDATE_TOP = 1
const val UPDATE_BOTTOM = 2

const val DAY_CODE = "day_code"
const val YEAR_LABEL = "year"
const val EVENT_ID = "event_id"
const val IS_DUPLICATE_INTENT = "is_duplicate_intent"
const val EVENT_OCCURRENCE_TS = "event_occurrence_ts"
const val IS_TASK_COMPLETED = "is_task_completed"
const val NEW_EVENT_START_TS = "new_event_start_ts"
const val WEEK_START_TIMESTAMP = "week_start_timestamp"
const val NEW_EVENT_SET_HOUR_DURATION = "new_event_set_hour_duration"
const val WEEK_START_DATE_TIME = "week_start_date_time"
const val YEAR_TO_OPEN = "year_to_open"
const val CALDAV = "Caldav"
const val VIEW_TO_OPEN = "view_to_open"
const val SHORTCUT_NEW_EVENT = "shortcut_new_event"
const val SHORTCUT_NEW_TASK = "shortcut_new_task"
const val LOCAL_CALENDAR_ID = 1L
const val TIME_ZONE = "time_zone"
const val CURRENT_TIME_ZONE = "current_time_zone"
const val IS_TASK = "is_task"

const val MONTHLY_VIEW = 1
const val YEARLY_VIEW = 2
const val EVENTS_LIST_VIEW = 3
const val WEEKLY_VIEW = 4
const val DAILY_VIEW = 5
const val LAST_VIEW = 6
const val MONTHLY_DAILY_VIEW = 7

const val REMINDER_OFF = -1
const val REMINDER_DEFAULT_VALUE = "$REMINDER_OFF,$REMINDER_OFF,$REMINDER_OFF"

const val OTHER_EVENT = 0
const val BIRTHDAY_EVENT = 1
const val ANNIVERSARY_EVENT = 2
const val HOLIDAY_EVENT = 3

const val ITEM_EVENT = 0
const val ITEM_SECTION_DAY = 1
const val ITEM_SECTION_MONTH = 2

const val DEFAULT_START_TIME_NEXT_FULL_HOUR = -1
const val DEFAULT_START_TIME_CURRENT_TIME = -2

const val TYPE_EVENT = 0
const val TYPE_TASK = 1

const val TWELVE_HOURS = 43200
const val DAY = 86400
const val WEEK = 604800
const val MONTH =
    2592001    // exact value not taken into account, Joda is used for adding months and years
const val YEAR = 31536000

const val EVENT_PERIOD_TODAY = -1
const val EVENT_PERIOD_CUSTOM = -2

const val AUTO_BACKUP_INTERVAL_IN_DAYS = 1

const val EVENT_LIST_PERIOD = "event_list_period"

// Shared Preferences
const val WEEK_NUMBERS = "week_numbers"
const val START_WEEKLY_AT = "start_weekly_at"
const val START_WEEK_WITH_CURRENT_DAY = "start_week_with_current_day"
const val SHOW_MIDNIGHT_SPANNING_EVENTS_AT_TOP = "show_midnight_spanning_events_at_top"
const val ALLOW_CUSTOMIZE_DAY_COUNT = "allow_customise_day_count"
const val VIBRATE = "vibrate"
const val REMINDER_SOUND_URI = "reminder_sound_uri"
const val REMINDER_SOUND_TITLE = "reminder_sound_title"
const val VIEW = "view"
const val LAST_EVENT_REMINDER_MINUTES = "reminder_minutes"
const val LAST_EVENT_REMINDER_MINUTES_2 = "reminder_minutes_2"
const val LAST_EVENT_REMINDER_MINUTES_3 = "reminder_minutes_3"
const val DISPLAY_CALENDARS = "display_event_types"
const val QUICK_FILTER_CALENDARS = "quick_filter_event_types"
const val HOLIDAY_PATHS = "holiday_paths"
const val HOLIDAY_REMINDERS = "holiday_reminders"
const val HOLIDAY_DATA_VERSION = "holiday_data_version"
const val HOLIDAY_MANAGEMENT_NOTICE = "holiday_management_notice"
const val MANAGED_HOLIDAY_PREFIX = "managed-holiday:"
const val LIST_WIDGET_VIEW_TO_OPEN = "list_widget_view_to_open"
const val CALDAV_SYNC = "caldav_sync"
const val CALDAV_SYNCED_CALENDAR_IDS = "caldav_synced_calendar_ids"
const val LAST_USED_CALDAV_CALENDAR = "last_used_caldav_calendar"
const val LAST_USED_LOCAL_CALENDAR_ID = "last_used_local_event_type_id"
const val LAST_USED_IGNORE_CALENDARS_STATE = "last_used_ignore_event_types_state"
const val DISPLAY_PAST_EVENTS = "display_past_events"
const val DISPLAY_DESCRIPTION = "display_description"
const val REPLACE_DESCRIPTION = "replace_description"
const val SHOW_GRID = "show_grid"
const val LOOP_REMINDERS = "loop_reminders"
const val DIM_PAST_EVENTS = "dim_past_events"
const val DIM_COMPLETED_TASKS = "dim_completed_tasks"
const val LAST_SOUND_URI = "last_sound_uri"
const val LAST_REMINDER_CHANNEL_ID = "last_reminder_channel_ID"
const val REMINDER_AUDIO_STREAM = "reminder_audio_stream"
const val USE_PREVIOUS_EVENT_REMINDERS = "use_previous_event_reminders"
const val DEFAULT_REMINDER_1 = "default_reminder_1"
const val DEFAULT_REMINDER_2 = "default_reminder_2"
const val DEFAULT_REMINDER_3 = "default_reminder_3"
const val PULL_TO_REFRESH = "pull_to_refresh"
const val LAST_VIBRATE_ON_REMINDER = "last_vibrate_on_reminder"
const val DEFAULT_START_TIME = "default_start_time"
const val DEFAULT_DURATION = "default_duration"
const val DEFAULT_CALENDAR_ID = "default_event_type_id"
const val ALLOW_CHANGING_TIME_ZONES = "allow_changing_time_zones"
const val ADD_BIRTHDAYS_AUTOMATICALLY = "add_birthdays_automatically"
const val ADD_ANNIVERSARIES_AUTOMATICALLY = "add_anniversaries_automatically"
const val BIRTHDAY_REMINDERS = "birthday_reminders"
const val ANNIVERSARY_REMINDERS = "anniversary_reminders"
const val LAST_EXPORT_PATH = "last_export_path"
const val EXPORT_EVENTS = "export_events"
const val EXPORT_TASKS = "export_tasks"
const val EXPORT_PAST_EVENTS = "export_past_events"
const val WEEKLY_VIEW_ITEM_HEIGHT_MULTIPLIER = "weekly_view_item_height_multiplier"
const val WEEKLY_VIEW_DAYS = "weekly_view_days"
const val HIGHLIGHT_WEEKENDS = "highlight_weekends"
const val HIGHLIGHT_WEEKENDS_COLOR = "highlight_weekends_color"
const val LAST_USED_EVENT_SPAN = "last_used_event_span"
const val ALLOW_CREATING_TASKS = "allow_creating_tasks"
const val WAS_FILTERED_OUT_WARNING_SHOWN = "was_filtered_out_warning_shown"
const val AUTO_BACKUP = "auto_backup"
const val AUTO_BACKUP_FOLDER = "auto_backup_folder"
const val AUTO_BACKUP_FILENAME = "auto_backup_filename"
const val AUTO_BACKUP_CALENDARS = "auto_backup_event_types"
const val AUTO_BACKUP_EVENTS = "auto_backup_events"
const val AUTO_BACKUP_TASKS = "auto_backup_tasks"
const val AUTO_BACKUP_PAST_ENTRIES = "auto_backup_past_entries"
const val LAST_AUTO_BACKUP_TIME = "last_auto_backup_time"
const val LAST_USED_SHOW_LIST_WIDGET_HEADER = "last_used_show_widget_header"

// YAAZH Tamil Calendar & Heritage Preferences
const val YAAZH_THEME_INITIALIZED = "yaazh_theme_initialized"
const val YAAZH_SHOW_TAMIL_IN_MONTH = "yaazh_show_tamil_in_month"
const val YAAZH_SHOW_VIRATHAM_BADGES = "yaazh_show_viratham_badges"
const val YAAZH_TAMIL_LANGUAGE_MODE = "yaazh_tamil_language_mode"
const val YAAZH_PANCHANGAM_CITY_ID = "yaazh_panchangam_city_id"
const val YAAZH_DATE_BOX_STYLE = "yaazh_date_box_style"
const val YAAZH_BORDER_STYLE = "yaazh_border_style"
const val YAAZH_FONT_STYLE = "yaazh_font_style"
const val YAAZH_HERITAGE_BG_PRESET = "yaazh_heritage_bg_preset"
const val YAAZH_ONLINE_UPDATES_ENABLED = "yaazh_online_updates_enabled"
const val YAAZH_LAST_PACK_CHECK_TS = "yaazh_last_pack_check_ts"
const val YAAZH_INSTALLED_PACK_VERSION = "yaazh_installed_pack_version"
const val YAAZH_ONBOARDING_COMPLETED = "yaazh_onboarding_completed"
const val YAAZH_TILE_ACCENT_COLOR = "yaazh_tile_accent_color"
const val YAAZH_YEAR_VIEW_MODE = "yaazh_year_view_mode"
const val YAAZH_GOOGLE_SYNC_ENABLED = "yaazh_google_sync_enabled"
const val YAAZH_LAST_GOOGLE_SYNC_TS = "yaazh_last_google_sync_ts"
const val YAAZH_CALENDAR_ROW_MODE = "yaazh_calendar_row_mode"
const val YAAZH_ACCOUNT_BAR_MODE = "yaazh_account_bar_mode"
const val YAAZH_SHOW_FESTIVAL_NAMES = "yaazh_show_festival_names"
const val YAAZH_SHOW_PERSONAL_SECTION = "yaazh_show_personal_section"
const val YAAZH_PERSONAL_SECTION_MAX_ITEMS = "yaazh_personal_section_max_items"
const val YAAZH_ANIMATION_STYLE = "yaazh_animation_style"
const val YAAZH_ANIMATION_DURATION = "yaazh_animation_duration"
const val YAAZH_WIDGET_UPCOMING_COUNT = "yaazh_widget_upcoming_count"
const val YAAZH_WIDGET_UPCOMING_CATEGORIES = "yaazh_widget_upcoming_categories"
const val YAAZH_CUSTOM_THEMES_JSON = "yaazh_custom_themes_json"
const val YAAZH_COLOR_GOVT_DATE = "yaazh_color_govt_date"
const val YAAZH_COLOR_FESTIVAL_DATE = "yaazh_color_festival_date"
const val YAAZH_COLOR_VIRATHAM_DATE = "yaazh_color_viratham_date"
const val YAAZH_COLOR_MUHURTHAM_DATE = "yaazh_color_muhurtham_date"
const val YAAZH_COLOR_PERSONAL_DATE = "yaazh_color_personal_date"
const val YAAZH_COLOR_TODAY_DATE = "yaazh_color_today_date"
const val YAAZH_COLOR_SELECTED_DATE = "yaazh_color_selected_date"
const val YAAZH_COLOR_TAMIL_NORMAL = "yaazh_color_tamil_normal"
const val YAAZH_COLOR_TAMIL_FESTIVAL = "yaazh_color_tamil_festival"
const val YAAZH_COLOR_WEEKDAY_PILL = "yaazh_color_weekday_pill"
const val YAAZH_COLOR_WEEKEND_PILL = "yaazh_color_weekend_pill"
const val YAAZH_COLOR_WEEKDAY_HEADER_TEXT = "yaazh_color_weekday_header_text"
const val YAAZH_COLOR_CELL_BG_NORMAL = "yaazh_color_cell_bg_normal"
const val YAAZH_COLOR_CELL_BG_SUNDAY = "yaazh_color_cell_bg_sunday"
const val YAAZH_COLOR_CELL_BG_SATURDAY = "yaazh_color_cell_bg_saturday"
const val YAAZH_COLOR_CELL_BG_GOVT = "yaazh_color_cell_bg_govt"
const val YAAZH_COLOR_CELL_BG_FESTIVAL = "yaazh_color_cell_bg_festival"
const val YAAZH_COLOR_CELL_BG_VIRATHAM = "yaazh_color_cell_bg_viratham"
const val YAAZH_COLOR_CELL_BG_PERSONAL = "yaazh_color_cell_bg_personal"
const val YAAZH_COLOR_BORDER_NORMAL = "yaazh_color_border_normal"
const val YAAZH_COLOR_BORDER_FESTIVAL = "yaazh_color_border_festival"
const val YAAZH_COLOR_BORDER_HOLIDAY = "yaazh_color_border_holiday"
const val YAAZH_COLOR_APP_BG = "yaazh_color_app_bg"
const val YAAZH_COLOR_CARD_BG = "yaazh_color_card_bg"
const val YAAZH_COLOR_HEADING = "yaazh_color_heading"
const val YAAZH_COLOR_PRIMARY_TEXT = "yaazh_color_primary_text"
const val YAAZH_COLOR_CHROME_BAR = "yaazh_color_chrome_bar"
const val YAAZH_COLOR_ACCENT = "yaazh_color_accent"
const val YAAZH_SCALE_GREGORIAN_TEXT = "yaazh_scale_gregorian_text"
const val YAAZH_SCALE_TAMIL_TEXT = "yaazh_scale_tamil_text"
const val YAAZH_SCALE_WEEKDAY_TEXT = "yaazh_scale_weekday_text"
const val YAAZH_SCALE_FESTIVAL_ICON = "yaazh_scale_festival_icon"
const val YAAZH_SCALE_PERSONAL_ICON = "yaazh_scale_personal_icon"
const val YAAZH_SCALE_FESTIVAL_NAME = "yaazh_scale_festival_name"
const val YAAZH_SCALE_CELL_HEIGHT = "yaazh_scale_cell_height"
const val YAAZH_SCALE_BORDER_THICKNESS = "yaazh_scale_border_thickness"
const val YAAZH_SCALE_CORNER_RADIUS = "yaazh_scale_corner_radius"
const val YAAZH_SCALE_HEADER_BANNER = "yaazh_scale_header_banner"
const val YAAZH_THEME_MODE = "yaazh_theme_mode"
const val YAAZH_ICON_STYLE = "yaazh_icon_style"
const val YAAZH_WALLPAPER_DIM_PERCENT = "yaazh_wallpaper_dim_percent"

const val ROW_MODE_ADAPTIVE = 0
const val ROW_MODE_SMART = 1
const val ROW_MODE_STANDARD = 2

const val ACCOUNT_BAR_COMPACT = 0
const val ACCOUNT_BAR_STANDARD = 1
const val ACCOUNT_BAR_HIDDEN = 2

const val ANIMATION_SLIDE = 0
const val ANIMATION_FADE = 1
const val ANIMATION_NONE = 2

const val ANIMATION_DURATION_FAST = 0
const val ANIMATION_DURATION_NORMAL = 1
const val ANIMATION_DURATION_SLOW = 2
const val DEFAULT_SCALE_PERCENT = 100
const val SMART_ROW_CELLS = 35
const val DEFAULT_WIDGET_UPCOMING_COUNT = 5
const val DEFAULT_PERSONAL_SECTION_MAX_ITEMS = 4
const val YAAZH_PANCH_SHOW_TITHI = "yaazh_panch_show_tithi"
const val YAAZH_PANCH_SHOW_NAKSHATRA = "yaazh_panch_show_nakshatra"
const val YAAZH_PANCH_SHOW_YOGAM = "yaazh_panch_show_yogam"
const val YAAZH_PANCH_SHOW_KARANAM = "yaazh_panch_show_karanam"
const val YAAZH_PANCH_SHOW_SUN = "yaazh_panch_show_sun"
const val YAAZH_PANCH_SHOW_RAHU = "yaazh_panch_show_rahu"
const val YAAZH_PANCH_SHOW_YAMA = "yaazh_panch_show_yama"
const val YAAZH_PANCH_SHOW_KULIGAI = "yaazh_panch_show_kuligai"
const val YAAZH_PANCH_SHOW_NALLA = "yaazh_panch_show_nalla"
const val YAAZH_PANCH_SHOW_GOWRI = "yaazh_panch_show_gowri"
const val YEAR_MODE_TAMIL_CARDS = 0
const val YEAR_MODE_MINI_GRIDS = 1

const val TAMIL_LANG_BILINGUAL = 0
const val TAMIL_LANG_TAMIL_ONLY = 1
const val TAMIL_LANG_ENGLISH_ONLY = 2

const val YAAZH_SETTINGS_LANG_STYLE = "yaazh_settings_lang_style"
const val SETTINGS_LANG_EASY_HYBRID = 0
const val SETTINGS_LANG_PURE_TAMIL = 1
const val SETTINGS_LANG_ENGLISH = 2

const val DATE_BOX_ROUNDED = 0
const val DATE_BOX_GOLD_FRAME = 1
const val DATE_BOX_EMERALD_PILL = 2
const val DATE_BOX_MINIMAL = 3

const val BORDER_STYLE_SOLID = 0
const val BORDER_STYLE_DASHED = 1
const val BORDER_STYLE_NONE = 2

const val FONT_STYLE_CLASSIC = 0
const val FONT_STYLE_BOLD_HERITAGE = 1
const val FONT_STYLE_SERIF = 2

const val HERITAGE_BG_CREAM = 0
const val HERITAGE_BG_TEMPLE_GOLD = 1
const val HERITAGE_BG_EMERALD_MIST = 2
const val HERITAGE_BG_DARK_FOREST = 3
const val HERITAGE_BG_LOTUS_ROSE = 4
const val HERITAGE_BG_PEACOCK_TEAL = 5
const val HERITAGE_BG_SAFFRON_SAND = 6
const val HERITAGE_BG_MIDNIGHT_GOLD = 7
const val HERITAGE_BG_INDIGO_NIGHT = 8
const val HERITAGE_BG_ROYAL_CRIMSON = 9
const val HERITAGE_BG_PEACOCK_NIGHT = 10
const val HERITAGE_BG_OBSIDIAN = 11
const val HERITAGE_BG_PEARL_BENTO = 12
const val HERITAGE_BG_MORNING_SKY = 13

const val THEME_MODE_SYSTEM = 0
const val THEME_MODE_LIGHT = 1
const val THEME_MODE_DARK = 2

const val YAAZH_WIDGET_GLASS_STYLE = "yaazh_widget_glass_style"
const val YAAZH_WIDGET_SHOW_TAMIL_BADGE = "yaazh_widget_show_tamil_badge"
const val YAAZH_WIDGET_SHOW_LIVE_CHIP = "yaazh_widget_show_live_chip"
const val YAAZH_WIDGET_TEXT_SIZE_SCALE = "yaazh_widget_text_size_scale"
const val WIDGET_GLASS_FROST = 0
const val WIDGET_GLASS_EMERALD = 1
const val WIDGET_GLASS_SMOKE = 2
const val WIDGET_GLASS_CREAM = 3

const val ICON_STYLE_AUTO = 0
const val ICON_STYLE_ORIGINAL = 1
const val ICON_STYLE_HALO = 2
const val ICON_STYLE_SOFT_PILL = 3
const val ICON_STYLE_TINT_ACCENT = 4

const val DEFAULT_WALLPAPER_DIM_PERCENT = 55

const val YAAZH_CELL_HEIGHT_REBASED_V18 = "yaazh_cell_height_rebased_v18"
const val MONTH_CELL_HEIGHT_BASE_REBASE = 0.85f

const val YAAZH_HERO_PILL_STYLE = "yaazh_hero_pill_style"
const val YAAZH_HERO_PILL_BG_COLOR = "yaazh_hero_pill_bg_color"
const val YAAZH_HERO_PILL_BORDER_COLOR = "yaazh_hero_pill_border_color"
const val YAAZH_HERO_PILL_TEXT_COLOR = "yaazh_hero_pill_text_color"
const val YAAZH_HERO_PILL_SHOW_ICON = "yaazh_hero_pill_show_icon"
const val YAAZH_HERO_PILL_SHOW_TIME = "yaazh_hero_pill_show_time"
const val YAAZH_HERO_PILL_SHOW_ALERTS = "yaazh_hero_pill_show_alerts"
const val YAAZH_HERO_PILL_SHOW_LOCATION = "yaazh_hero_pill_show_location"
const val YAAZH_HERO_PILL_STACK_ALL = "yaazh_hero_pill_stack_all"
const val YAAZH_HERO_PILL_RADIUS_PCT = "yaazh_hero_pill_radius_pct"
const val YAAZH_HERO_PILL_TEXT_PCT = "yaazh_hero_pill_text_pct"
const val YAAZH_HERO_PILL_OPACITY_PCT = "yaazh_hero_pill_opacity_pct"
const val YAAZH_USER_BIRTH_RASI_IDX = "yaazh_user_birth_rasi_idx"
const val YAAZH_V191_DEFAULT_MIGRATED = "yaazh_v191_default_migrated"

const val HERO_PILL_CREAM_GOLD = 0
const val HERO_PILL_FROST_GLASS = 1
const val HERO_PILL_AUTO_CATEGORY = 2
const val HERO_PILL_EMERALD_MINT = 3

const val VIRATHAM_ALARM_BASE_REQUEST_CODE = 1_000_000

// repeat_rule for monthly and yearly repetition
const val REPEAT_SAME_DAY =
    1                           // i.e. 25th every month, or 3rd june (if yearly repetition)
const val REPEAT_ORDER_WEEKDAY_USE_LAST =
    2             // i.e. every last sunday. 4th if a month has 4 sundays, 5th if 5 (or last sunday in june, if yearly)
const val REPEAT_LAST_DAY = 3                           // i.e. every last day of the month
const val REPEAT_ORDER_WEEKDAY =
    4                      // i.e. every 4th sunday, even if a month has 4 sundays only (will stay 4th even at months with 5)

// special event and task flags
const val FLAG_ALL_DAY = 1
const val FLAG_IS_IN_PAST = 2
const val FLAG_MISSING_YEAR = 4
const val FLAG_TASK_COMPLETED = 8

// constants related to ICS file exporting / importing
const val BEGIN_CALENDAR = "BEGIN:VCALENDAR"
const val END_CALENDAR = "END:VCALENDAR"
const val CALENDAR_PRODID = "PRODID:-//YAAZH//NONSGML Yaazh Tamil Calendar//EN"
const val CALENDAR_VERSION = "VERSION:2.0"
const val BEGIN_EVENT = "BEGIN:VEVENT"
const val END_EVENT = "END:VEVENT"
const val BEGIN_TASK = "BEGIN:VTODO"
const val END_TASK = "END:VTODO"
const val BEGIN_ALARM = "BEGIN:VALARM"
const val END_ALARM = "END:VALARM"
const val DUE = "DUE"
const val DTSTART = "DTSTART"
const val DTEND = "DTEND"
const val LAST_MODIFIED = "LAST-MODIFIED"
const val DTSTAMP = "DTSTAMP:"
const val DURATION = "DURATION:"
const val SUMMARY = "SUMMARY"
const val DESCRIPTION = "DESCRIPTION"
const val DESCRIPTION_EXPORT = "DESCRIPTION:"
val DESCRIPTION_REGEX =
    Regex("""DESCRIPTION(?:(?:;[^:;]*="[^"]*")*;?(?:;LANGUAGE=[^:;]*)?(?:;[^:;]*="[^"]*")*)*:(.*(?:\r?\n\s+.*)*)""")
const val UID = "UID:"
const val ACTION = "ACTION:"
const val TRANSP = "TRANSP:"
const val ATTENDEE = "ATTENDEE:"
const val MAILTO = "mailto:"
const val TRIGGER = "TRIGGER"
const val RRULE = "RRULE:"
const val CATEGORIES = "CATEGORIES:"
const val STATUS = "STATUS:"
const val EXDATE = "EXDATE"
const val BYDAY = "BYDAY"
const val BYMONTHDAY = "BYMONTHDAY"
const val BYMONTH = "BYMONTH"
const val LOCATION = "LOCATION"
const val RECURRENCE_ID = "RECURRENCE-ID"
const val SEQUENCE = "SEQUENCE"
const val TZID = "TZID"
const val COLOR = "COLOR:"
const val FOSSIFY_COLOR = "X-FOSSIFY-EVENT-COLOR:"

// this tag isn't a standard ICS tag, but there's no official way of adding a category color in an ics file
const val SMT_CATEGORY_COLOR = "X-SMT-CATEGORY-COLOR:"
const val CATEGORY_COLOR = "X-FOSSIFY-CATEGORY-COLOR:"
const val CATEGORY_COLOR_LEGACY = "CATEGORY_COLOR:"
const val SMT_MISSING_YEAR = "X-SMT-MISSING-YEAR:"
const val MISSING_YEAR = "X-FOSSIFY-MISSING-YEAR:"

const val DISPLAY = "DISPLAY"
const val EMAIL = "EMAIL"
const val FREQ = "FREQ"
const val UNTIL = "UNTIL"
const val COUNT = "COUNT"
const val INTERVAL = "INTERVAL"
const val CONFIRMED = "CONFIRMED"
const val COMPLETED = "COMPLETED"
const val VALUE = "VALUE"
const val DATE = "DATE"

const val DAILY = "DAILY"
const val WEEKLY = "WEEKLY"
const val MONTHLY = "MONTHLY"
const val YEARLY = "YEARLY"

const val MO = "MO"
const val TU = "TU"
const val WE = "WE"
const val TH = "TH"
const val FR = "FR"
const val SA = "SA"
const val SU = "SU"

const val OPAQUE = "OPAQUE"
const val TRANSPARENT = "TRANSPARENT"

const val SOURCE_SIMPLE_CALENDAR = "simple-calendar"
const val SOURCE_IMPORTED_ICS = "imported-ics"
const val SOURCE_CONTACT_BIRTHDAY = "contact-birthday"
const val SOURCE_CONTACT_ANNIVERSARY = "contact-anniversary"

const val DELETE_SELECTED_OCCURRENCE = 0
const val DELETE_FUTURE_OCCURRENCES = 1
const val DELETE_ALL_OCCURRENCES = 2

const val EDIT_SELECTED_OCCURRENCE = 0
const val EDIT_FUTURE_OCCURRENCES = 1
const val EDIT_ALL_OCCURRENCES = 2

const val REMINDER_NOTIFICATION = 0
const val REMINDER_EMAIL = 1

const val EVENT = "EVENT"
const val TASK = "TASK"
const val START_TS = "START_TS"
const val END_TS = "END_TS"
const val ORIGINAL_START_TS = "ORIGINAL_START_TS"
const val ORIGINAL_END_TS = "ORIGINAL_END_TS"
const val REMINDER_1_MINUTES = "REMINDER_1_MINUTES"
const val REMINDER_2_MINUTES = "REMINDER_2_MINUTES"
const val REMINDER_3_MINUTES = "REMINDER_3_MINUTES"
const val REMINDER_1_TYPE = "REMINDER_1_TYPE"
const val REMINDER_2_TYPE = "REMINDER_2_TYPE"
const val REMINDER_3_TYPE = "REMINDER_3_TYPE"
const val REPEAT_INTERVAL = "REPEAT_INTERVAL"
const val REPEAT_LIMIT = "REPEAT_LIMIT"
const val REPEAT_RULE = "REPEAT_RULE"
const val ATTENDEES = "ATTENDEES"
const val ORIGINAL_ATTENDEES = "ORIGINAL_ATTENDEES"
const val AVAILABILITY = "AVAILABILITY"
const val CLASS = "CLASS"
const val CALENDAR_ID = "CALENDAR_ID"
const val EVENT_CALENDAR_ID = "EVENT_CALENDAR_ID"
const val IS_NEW_EVENT = "IS_NEW_EVENT"
const val EVENT_COLOR = "EVENT_COLOR"

// From Status attribute (RFC 5545 3.8.1.11)
const val CANCELLED = "CANCELLED"
const val TENTATIVE = "TENTATIVE"

//From Classification attribute (RFC 2445 4.8.1.3)
const val PUBLIC = "PUBLIC"
const val PRIVATE = "PRIVATE"
const val CONFIDENTIAL = "CONFIDENTIAL"

// actions
const val ACTION_MARK_COMPLETED = "ACTION_MARK_COMPLETED"

fun getNowSeconds() = System.currentTimeMillis() / 1000L

fun isWeekend(dayOfWeek: Int): Boolean {
    val weekendDays = listOf(DateTimeConstants.SATURDAY, DateTimeConstants.SUNDAY)
    return dayOfWeek in weekendDays
}

fun getActivityToOpen(isTask: Boolean) = if (isTask) {
    TaskActivity::class.java
} else {
    EventActivity::class.java
}

fun generateImportId(): String {
    return UUID.randomUUID().toString().replace("-", "") + System.currentTimeMillis().toString()
}

// 6 am is the hardcoded automatic backup time, intervals shorter than 1 day are not yet supported.
fun getNextAutoBackupTime(): DateTime {
    val now = DateTime.now()
    val sixHour = now.withHourOfDay(6)
    return if (now.millis < sixHour.millis) {
        sixHour
    } else {
        sixHour.plusDays(AUTO_BACKUP_INTERVAL_IN_DAYS)
    }
}

fun getPreviousAutoBackupTime(): DateTime {
    val nextBackupTime = getNextAutoBackupTime()
    return nextBackupTime.minusDays(AUTO_BACKUP_INTERVAL_IN_DAYS)
}

fun getStatusStringFromEventStatus(statusCode: Int): String {
    return when (statusCode) {
        Events.STATUS_CONFIRMED -> CONFIRMED
        Events.STATUS_CANCELED -> CANCELLED
        else -> TENTATIVE
    }
}

fun getAccessLevelStringFromEventAccessLevel(accessLevel: Int): String {
    return when (accessLevel) {
        Events.ACCESS_PRIVATE -> PRIVATE
        Events.ACCESS_CONFIDENTIAL -> CONFIDENTIAL
        else -> PUBLIC
    }
}
