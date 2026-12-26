package org.fossify.calendar.tamil.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "festival_entries",
    indices = [Index(value = ["date_code"]), Index(value = ["year"])]
)
data class FestivalEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "date_code") val dateCode: String,
    @ColumnInfo(name = "year") val year: Int,
    @ColumnInfo(name = "title_ta") val titleTa: String,
    @ColumnInfo(name = "title_en") val titleEn: String,
    @ColumnInfo(name = "description_ta") val descriptionTa: String,
    @ColumnInfo(name = "description_en") val descriptionEn: String,
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "is_govt_holiday") val isGovtHoliday: Boolean = false,
)

@Entity(
    tableName = "muhurtham_entries",
    indices = [Index(value = ["dateCode"])]
)
data class MuhurthamEntity(
    @PrimaryKey val dateCode: String,
    @ColumnInfo(name = "year") val year: Int,
    @ColumnInfo(name = "paksha") val paksha: String,
    @ColumnInfo(name = "note_ta") val noteTa: String,
    @ColumnInfo(name = "note_en") val noteEn: String,
    @ColumnInfo(name = "is_preferred") val isPreferred: Boolean = true,
)

@Entity(tableName = "viratham_reminders")
data class VirathamReminderEntity(
    @PrimaryKey val typeKey: String,
    @ColumnInfo(name = "enabled") val enabled: Boolean = false,
    @ColumnInfo(name = "hour") val hour: Int = 6,
    @ColumnInfo(name = "minute") val minute: Int = 0,
    @ColumnInfo(name = "eve_reminder") val eveReminder: Boolean = false,
    @ColumnInfo(name = "tone_id", defaultValue = "'default'") val toneId: String = "default",
    @ColumnInfo(name = "notes", defaultValue = "''") val notes: String = "",
)

@Entity(
    tableName = "viratham_occurrences",
    primaryKeys = ["type_key", "date_code"],
    indices = [Index(value = ["type_key"]), Index(value = ["date_code"])]
)
data class VirathamOccurrenceEntity(
    @ColumnInfo(name = "type_key") val typeKey: String,
    @ColumnInfo(name = "date_code") val dateCode: String,
    @ColumnInfo(name = "enabled") val enabled: Boolean = true,
    @ColumnInfo(name = "tone_id") val toneId: String = "",
    @ColumnInfo(name = "notes") val notes: String = "",
)

@Entity(tableName = "pack_state")
data class PackStateEntity(
    @PrimaryKey val packId: String,
    @ColumnInfo(name = "version") val version: String,
    @ColumnInfo(name = "sha256") val sha256: String,
    @ColumnInfo(name = "source") val source: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(tableName = "google_accounts")
data class GoogleAccountEntity(
    @PrimaryKey val email: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "photo_url") val photoUrl: String = "",
    @ColumnInfo(name = "granted_scopes") val grantedScopes: String = "",
    @ColumnInfo(name = "consent_granted") val consentGranted: Boolean = false,
    @ColumnInfo(name = "is_connected") val isConnected: Boolean = true,
    @ColumnInfo(name = "last_synced_at") val lastSyncedAt: Long = 0L,
    @ColumnInfo(name = "last_error") val lastError: String = "",
    @ColumnInfo(name = "added_at") val addedAt: Long = 0L,
    @ColumnInfo(name = "sync_mode", defaultValue = "'oauth'") val syncMode: String = "oauth",
)

@Entity(
    tableName = "google_calendars",
    indices = [
        Index(value = ["account_email"]),
        Index(value = ["local_calendar_id"])
    ]
)
data class GoogleCalendarEntity(
    @PrimaryKey val compositeId: String,
    @ColumnInfo(name = "account_email") val accountEmail: String,
    @ColumnInfo(name = "google_calendar_id") val googleCalendarId: String,
    @ColumnInfo(name = "summary") val summary: String,
    @ColumnInfo(name = "color_hex") val colorHex: String,
    @ColumnInfo(name = "access_role") val accessRole: String,
    @ColumnInfo(name = "is_primary") val isPrimary: Boolean = false,
    @ColumnInfo(name = "is_enabled") val isEnabled: Boolean = true,
    @ColumnInfo(name = "sync_token") val syncToken: String = "",
    @ColumnInfo(name = "last_synced_at") val lastSyncedAt: Long = 0L,
    @ColumnInfo(name = "local_calendar_id") val localCalendarId: Long = 0L,
)

@Entity(
    tableName = "google_event_links",
    indices = [
        Index(value = ["account_email"]),
        Index(value = ["google_calendar_id", "google_event_id"]),
        Index(value = ["sync_status"])
    ]
)
data class GoogleEventLinkEntity(
    @PrimaryKey val localEventId: Long,
    @ColumnInfo(name = "account_email") val accountEmail: String,
    @ColumnInfo(name = "google_calendar_id") val googleCalendarId: String,
    @ColumnInfo(name = "google_event_id") val googleEventId: String,
    @ColumnInfo(name = "etag") val etag: String = "",
    @ColumnInfo(name = "ical_uid") val iCalUid: String = "",
    @ColumnInfo(name = "recurring_event_id") val recurringEventId: String = "",
    @ColumnInfo(name = "sync_status") val syncStatus: String,
    @ColumnInfo(name = "last_remote_updated") val lastRemoteUpdated: Long = 0L,
    @ColumnInfo(name = "last_synced_at") val lastSyncedAt: Long = 0L,
)

@Entity(tableName = "reminder_states")
data class ReminderStateEntity(
    @PrimaryKey val reminderKey: String,
    @ColumnInfo(name = "snoozed_until_ts") val snoozedUntilTs: Long = 0L,
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0L,
)
