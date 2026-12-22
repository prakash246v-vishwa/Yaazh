package org.fossify.calendar.tamil.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface FestivalDao {
    @Query("SELECT * FROM festival_entries WHERE date_code = :dateCode ORDER BY is_govt_holiday DESC, title_en ASC")
    fun getByDateCode(dateCode: String): List<FestivalEntity>

    @Query("SELECT * FROM festival_entries WHERE date_code LIKE :monthPrefix ORDER BY date_code ASC")
    fun getByMonthPrefix(monthPrefix: String): List<FestivalEntity>

    @Query("SELECT * FROM festival_entries WHERE year = :year ORDER BY date_code ASC")
    fun getByYear(year: Int): List<FestivalEntity>

    @Query("SELECT * FROM festival_entries ORDER BY date_code ASC")
    fun getAll(): List<FestivalEntity>

    @Query("SELECT COUNT(*) FROM festival_entries")
    fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(items: List<FestivalEntity>)

    @Query("DELETE FROM festival_entries")
    fun clearAll()
}

@Dao
interface MuhurthamDao {
    @Query("SELECT * FROM muhurtham_entries WHERE dateCode = :dateCode")
    fun getByDateCode(dateCode: String): MuhurthamEntity?

    @Query("SELECT * FROM muhurtham_entries WHERE dateCode LIKE :monthPrefix ORDER BY dateCode ASC")
    fun getByMonthPrefix(monthPrefix: String): List<MuhurthamEntity>

    @Query("SELECT * FROM muhurtham_entries WHERE year = :year ORDER BY dateCode ASC")
    fun getByYear(year: Int): List<MuhurthamEntity>

    @Query("SELECT COUNT(*) FROM muhurtham_entries")
    fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(items: List<MuhurthamEntity>)

    @Query("DELETE FROM muhurtham_entries")
    fun clearAll()
}

@Dao
interface VirathamReminderDao {
    @Query("SELECT * FROM viratham_reminders")
    fun getAll(): List<VirathamReminderEntity>

    @Query("SELECT * FROM viratham_reminders WHERE enabled = 1")
    fun getEnabled(): List<VirathamReminderEntity>

    @Query("SELECT * FROM viratham_reminders WHERE typeKey = :typeKey")
    fun getByKey(typeKey: String): VirathamReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsert(item: VirathamReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(items: List<VirathamReminderEntity>)
}

@Dao
interface VirathamOccurrenceDao {
    @Query("SELECT * FROM viratham_occurrences")
    fun getAll(): List<VirathamOccurrenceEntity>

    @Query("SELECT * FROM viratham_occurrences WHERE type_key = :typeKey ORDER BY date_code ASC")
    fun getByType(typeKey: String): List<VirathamOccurrenceEntity>

    @Query("SELECT * FROM viratham_occurrences WHERE type_key = :typeKey AND date_code = :dateCode LIMIT 1")
    fun getByTypeAndDate(typeKey: String, dateCode: String): VirathamOccurrenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsert(item: VirathamOccurrenceEntity)

    @Query("DELETE FROM viratham_occurrences WHERE type_key = :typeKey")
    fun deleteByType(typeKey: String)

    @Query("DELETE FROM viratham_occurrences WHERE type_key = :typeKey AND date_code = :dateCode")
    fun deleteByTypeAndDate(typeKey: String, dateCode: String)
}

@Dao
interface PackStateDao {
    @Query("SELECT * FROM pack_state WHERE packId = :packId")
    fun getState(packId: String): PackStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsert(state: PackStateEntity)
}

@Dao
interface GoogleAccountDao {
    @Query("SELECT * FROM google_accounts ORDER BY added_at ASC")
    fun getAll(): List<GoogleAccountEntity>

    @Query("SELECT * FROM google_accounts WHERE is_connected = 1 ORDER BY added_at ASC")
    fun getConnected(): List<GoogleAccountEntity>

    @Query("SELECT email FROM google_accounts WHERE is_connected = 1")
    fun getConnectedEmails(): List<String>

    @Query("SELECT email FROM google_accounts WHERE is_connected = 1 AND sync_mode = 'oauth'")
    fun getConnectedOAuthEmails(): List<String>

    @Query("SELECT * FROM google_accounts WHERE email = :email")
    fun getByEmail(email: String): GoogleAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsert(account: GoogleAccountEntity)

    @Query("DELETE FROM google_accounts WHERE email = :email")
    fun deleteByEmail(email: String)
}

@Dao
interface GoogleCalendarDao {
    @Query("SELECT * FROM google_calendars WHERE account_email = :email ORDER BY is_primary DESC, summary ASC")
    fun getByAccount(email: String): List<GoogleCalendarEntity>

    @Query("SELECT * FROM google_calendars WHERE is_enabled = 1")
    fun getEnabled(): List<GoogleCalendarEntity>

    @Query("SELECT * FROM google_calendars WHERE local_calendar_id = :localCalendarId LIMIT 1")
    fun getByLocalCalendarId(localCalendarId: Long): GoogleCalendarEntity?

    @Query("SELECT * FROM google_calendars WHERE compositeId = :compositeId")
    fun getByCompositeId(compositeId: String): GoogleCalendarEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsert(calendar: GoogleCalendarEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertAll(calendars: List<GoogleCalendarEntity>)

    @Query("DELETE FROM google_calendars WHERE account_email = :email")
    fun deleteByAccount(email: String)
}

@Dao
interface GoogleEventLinkDao {
    @Query("SELECT * FROM google_event_links WHERE localEventId = :localEventId")
    fun getByLocalEventId(localEventId: Long): GoogleEventLinkEntity?

    @Query(
        "SELECT * FROM google_event_links WHERE account_email = :email " +
            "AND google_calendar_id = :googleCalendarId AND google_event_id = :googleEventId LIMIT 1"
    )
    fun getByRemoteId(
        email: String,
        googleCalendarId: String,
        googleEventId: String,
    ): GoogleEventLinkEntity?

    @Query(
        "SELECT * FROM google_event_links WHERE account_email = :email " +
            "AND google_calendar_id = :googleCalendarId"
    )
    fun getByCalendar(email: String, googleCalendarId: String): List<GoogleEventLinkEntity>

    @Query("SELECT * FROM google_event_links WHERE sync_status != 'SYNCED'")
    fun getPendingDirty(): List<GoogleEventLinkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsert(link: GoogleEventLinkEntity)

    @Query("DELETE FROM google_event_links WHERE localEventId = :localEventId")
    fun deleteByLocalEventId(localEventId: Long)

    @Query("DELETE FROM google_event_links WHERE account_email = :email")
    fun deleteByAccount(email: String)
}

@Dao
interface ReminderStateDao {
    @Query("SELECT * FROM reminder_states")
    fun getAll(): List<ReminderStateEntity>

    @Query("SELECT * FROM reminder_states WHERE reminderKey = :key")
    fun getByKey(key: String): ReminderStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsert(state: ReminderStateEntity)

    @Query("DELETE FROM reminder_states WHERE reminderKey = :key")
    fun deleteByKey(key: String)
}
