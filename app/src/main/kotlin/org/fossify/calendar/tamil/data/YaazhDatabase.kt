package org.fossify.calendar.tamil.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Isolated Room database for YAAZH Tamil festivals, Muhurtham dates, Viratham reminder preferences,
 * and offline/optional-online pack metadata. Never shares tables with Fossify's events.db.
 */
@Database(
    entities = [
        FestivalEntity::class,
        MuhurthamEntity::class,
        VirathamReminderEntity::class,
        PackStateEntity::class
    ],
    version = 1
)
abstract class YaazhDatabase : RoomDatabase() {
    abstract fun festivalDao(): FestivalDao
    abstract fun muhurthamDao(): MuhurthamDao
    abstract fun virathamReminderDao(): VirathamReminderDao
    abstract fun packStateDao(): PackStateDao

    companion object {
        @Volatile
        private var instance: YaazhDatabase? = null

        fun getInstance(context: Context): YaazhDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    YaazhDatabase::class.java,
                    "yaazh_tamil.db"
                ).build().also { instance = it }
            }
        }
    }
}
