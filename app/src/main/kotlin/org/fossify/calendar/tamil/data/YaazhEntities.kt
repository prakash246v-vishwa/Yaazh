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
    indices = [Index(value = ["date_code"])]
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
)

@Entity(tableName = "pack_state")
data class PackStateEntity(
    @PrimaryKey val packId: String,
    @ColumnInfo(name = "version") val version: String,
    @ColumnInfo(name = "sha256") val sha256: String,
    @ColumnInfo(name = "source") val source: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
