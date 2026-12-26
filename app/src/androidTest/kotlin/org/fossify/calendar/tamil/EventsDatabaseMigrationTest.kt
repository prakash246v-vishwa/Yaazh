package org.fossify.calendar.tamil

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.fossify.calendar.databases.EventsDatabase
import org.fossify.calendar.models.Event
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * AUD-02: verifies the EventsDatabase v11 -> v12 migration (and the
 * 8 -> 12 chain where exported schemas exist) against real Room schema
 * validation, with representative pre-migration data preserved.
 */
@RunWith(AndroidJUnit4::class)
class EventsDatabaseMigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        EventsDatabase::class.java
    )

    private fun insertV8EraEvent(db: SupportSQLiteDatabase, includeV11Columns: Boolean = false) {
        db.execSQL(
            "INSERT INTO event_types (id, title, color, caldav_calendar_id, caldav_display_name, caldav_email, type) " +
                "VALUES (7, 'Local Calendar', -16734432, 0, '', '', 0)"
        )
        val v11Extra = if (includeV11Columns) ", access_level, status" else ""
        db.execSQL(
            "INSERT INTO events (id, start_ts, end_ts, title, location, description, " +
                "reminder_1_minutes, reminder_2_minutes, reminder_3_minutes, " +
                "reminder_1_type, reminder_2_type, reminder_3_type, repeat_interval, repeat_rule, repeat_limit, " +
                "repetition_exceptions, attendees, import_id, time_zone, flags, event_type, parent_id, last_updated, " +
                "source, availability, color, type$v11Extra) VALUES (" +
                "42, 1767225600, 1767229200, 'Murali Birthday', 'Home', 'Gift pending', " +
                "1440, 0, -1, 0, 0, 0, 31536000, 0, 0, " +
                "'', '', 'test-import-42', 'Asia/Kolkata', 0, 7, 0, 1767225600, " +
                "'simple-calendar', 0, -16734432, 0" +
                if (includeV11Columns) ", 0, 1)" else ")"
        )
    }

    @Test
    fun migration11To12_preservesEventAndCalendarData() {
        val dbName = "migration-v11-test.db"
        context.deleteDatabase(dbName)
        val db = helper.createDatabase(dbName, 11)
        insertV8EraEvent(db, includeV11Columns = true)
        db.close()

        val migrated = Room.databaseBuilder(context, EventsDatabase::class.java, dbName)
            .addMigrations(EventsDatabase.MIGRATION_11_12)
            .allowMainThreadQueries()
            .build()
        try {
            val event = migrated.EventsDao().getEventWithId(42)
            assertNotNull("Pre-migration event must survive v11->v12", event)
            assertEquals("Murali Birthday", event!!.title)
            assertEquals("Home", event.location)
            assertEquals("Gift pending", event.description)
            assertEquals(1440, event.reminder1Minutes)
            assertEquals(31536000, event.repeatInterval)
            assertEquals(7L, event.calendarId)
            // New v12 structured columns default correctly for legacy rows.
            assertEquals("", event.yaazhEventType)
            assertEquals("", event.personName)
            assertEquals("", event.secondaryPersonName)
            assertEquals("", event.relationship)
            assertEquals(0, event.originalYear)
            assertEquals(0, event.ageDisplayEnabled)

            val calendars = migrated.CalendarsDao().getCalendars()
            assertTrue(calendars.any { it.id == 7L && it.title == "Local Calendar" })
        } finally {
            migrated.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun migrationChain8To12_preservesEventData() {
        val dbName = "migration-chain-test.db"
        context.deleteDatabase(dbName)
        val db = helper.createDatabase(dbName, 8)
        insertV8EraEvent(db)
        db.close()

        val migrated = Room.databaseBuilder(context, EventsDatabase::class.java, dbName)
            .addMigrations(
                EventsDatabase.MIGRATION_8_9,
                EventsDatabase.MIGRATION_9_10,
                EventsDatabase.MIGRATION_10_11,
                EventsDatabase.MIGRATION_11_12
            )
            .allowMainThreadQueries()
            .build()
        try {
            val event = migrated.EventsDao().getEventWithId(42)
            assertNotNull("Pre-migration event must survive the 8->12 chain", event)
            assertEquals("Murali Birthday", event!!.title)
            assertEquals("", event.yaazhEventType)
            assertEquals(0, event.originalYear)
        } finally {
            migrated.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun freshV12Database_roundTripsStructuredEvent() {
        val db = Room.inMemoryDatabaseBuilder(context, EventsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val event = Event(
                id = null,
                startTS = 1767225600,
                endTS = 1767229200,
                title = "Arun Birthday",
                yaazhEventType = "birthday",
                personName = "Arun",
                relationship = "Brother",
                originalYear = 2002,
                ageDisplayEnabled = 1
            )
            val newId = db.EventsDao().insertOrUpdate(event)
            val stored = db.EventsDao().getEventWithId(newId)
            assertNotNull(stored)
            assertEquals("birthday", stored!!.yaazhEventType)
            assertEquals("Arun", stored.personName)
            assertEquals(2002, stored.originalYear)
            assertEquals(1, stored.ageDisplayEnabled)
        } finally {
            db.close()
        }
    }

    @Test
    fun migration11To12_hasCorrectVersions() {
        assertEquals(11, EventsDatabase.MIGRATION_11_12.startVersion)
        assertEquals(12, EventsDatabase.MIGRATION_11_12.endVersion)
    }
}
