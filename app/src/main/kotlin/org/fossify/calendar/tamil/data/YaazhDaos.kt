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
interface PackStateDao {
    @Query("SELECT * FROM pack_state WHERE packId = :packId")
    fun getState(packId: String): PackStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsert(state: PackStateEntity)
}
