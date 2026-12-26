package org.fossify.calendar.tamil.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Isolated Room database for YAAZH Tamil festivals, Muhurtham dates, Viratham reminder preferences,
 * pack metadata, and Google OAuth sync state. Never shares tables with Fossify's events.db.
 */
@Database(
    entities = [
        FestivalEntity::class,
        MuhurthamEntity::class,
        VirathamReminderEntity::class,
        PackStateEntity::class,
        GoogleAccountEntity::class,
        GoogleCalendarEntity::class,
        GoogleEventLinkEntity::class,
        ReminderStateEntity::class,
        VirathamOccurrenceEntity::class
    ],
    version = 3
)
abstract class YaazhDatabase : RoomDatabase() {
    abstract fun festivalDao(): FestivalDao
    abstract fun muhurthamDao(): MuhurthamDao
    abstract fun virathamReminderDao(): VirathamReminderDao
    abstract fun virathamOccurrenceDao(): VirathamOccurrenceDao
    abstract fun packStateDao(): PackStateDao
    abstract fun googleAccountDao(): GoogleAccountDao
    abstract fun googleCalendarDao(): GoogleCalendarDao
    abstract fun googleEventLinkDao(): GoogleEventLinkDao
    abstract fun reminderStateDao(): ReminderStateDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `google_accounts` (
                        `email` TEXT NOT NULL PRIMARY KEY,
                        `display_name` TEXT NOT NULL,
                        `photo_url` TEXT NOT NULL,
                        `granted_scopes` TEXT NOT NULL,
                        `consent_granted` INTEGER NOT NULL,
                        `is_connected` INTEGER NOT NULL,
                        `last_synced_at` INTEGER NOT NULL,
                        `last_error` TEXT NOT NULL,
                        `added_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `google_calendars` (
                        `compositeId` TEXT NOT NULL PRIMARY KEY,
                        `account_email` TEXT NOT NULL,
                        `google_calendar_id` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `color_hex` TEXT NOT NULL,
                        `access_role` TEXT NOT NULL,
                        `is_primary` INTEGER NOT NULL,
                        `is_enabled` INTEGER NOT NULL,
                        `sync_token` TEXT NOT NULL,
                        `last_synced_at` INTEGER NOT NULL,
                        `local_calendar_id` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_google_calendars_account_email` " +
                        "ON `google_calendars` (`account_email`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_google_calendars_local_calendar_id` " +
                        "ON `google_calendars` (`local_calendar_id`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `google_event_links` (
                        `localEventId` INTEGER NOT NULL PRIMARY KEY,
                        `account_email` TEXT NOT NULL,
                        `google_calendar_id` TEXT NOT NULL,
                        `google_event_id` TEXT NOT NULL,
                        `etag` TEXT NOT NULL,
                        `ical_uid` TEXT NOT NULL,
                        `recurring_event_id` TEXT NOT NULL,
                        `sync_status` TEXT NOT NULL,
                        `last_remote_updated` INTEGER NOT NULL,
                        `last_synced_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_google_event_links_account_email` " +
                        "ON `google_event_links` (`account_email`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_google_event_links_google_calendar_id_google_event_id` " +
                        "ON `google_event_links` (`google_calendar_id`, `google_event_id`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_google_event_links_sync_status` " +
                        "ON `google_event_links` (`sync_status`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reminder_states` (
                        `reminderKey` TEXT NOT NULL PRIMARY KEY,
                        `snoozed_until_ts` INTEGER NOT NULL,
                        `is_completed` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private const val FROM_VERSION = 2
        private const val TO_VERSION = 3

        val MIGRATION_2_3: Migration = object : Migration(FROM_VERSION, TO_VERSION) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `viratham_reminders` ADD COLUMN `tone_id` TEXT NOT NULL DEFAULT 'default'")
                db.execSQL("ALTER TABLE `viratham_reminders` ADD COLUMN `notes` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `google_accounts` ADD COLUMN `sync_mode` TEXT NOT NULL DEFAULT 'oauth'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `viratham_occurrences` (
                        `type_key` TEXT NOT NULL,
                        `date_code` TEXT NOT NULL,
                        `enabled` INTEGER NOT NULL,
                        `tone_id` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        PRIMARY KEY(`type_key`, `date_code`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_viratham_occurrences_type_key` " +
                        "ON `viratham_occurrences` (`type_key`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_viratham_occurrences_date_code` " +
                        "ON `viratham_occurrences` (`date_code`)"
                )
            }
        }

        @Volatile
        private var instance: YaazhDatabase? = null

        fun getInstance(context: Context): YaazhDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    YaazhDatabase::class.java,
                    "yaazh_tamil.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
