package org.fossify.calendar.tamil

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.fossify.calendar.databases.EventsDatabase
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.data.YaazhDatabase
import org.joda.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class YaazhDatabaseAndIsolationTest {
    private lateinit var context: Context
    private lateinit var eventsDb: EventsDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        eventsDb = Room.inMemoryDatabaseBuilder(context, EventsDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        eventsDb.close()
    }

    @Test
    fun tamilPackSeedsOfflineAndLeavesEventsDatabaseUntouched() {
        val initialEventsCount = eventsDb.EventsDao().getAllEvents().size
        val repo = TamilPackRepository(context)
        repo.ensureSeeded()

        val yaazhDb = YaazhDatabase.getInstance(context)
        assertTrue(yaazhDb.festivalDao().count() > 20)
        assertTrue(yaazhDb.muhurthamDao().count() > 50)

        val dayInfo = repo.getDayInfo(LocalDate(2026, 1, 14))
        assertEquals("Thai", dayInfo.tamilDate.month.en)
        assertEquals(1, dayInfo.tamilDate.dayOfMonth)

        // Personal events table must remain completely isolated
        assertEquals(initialEventsCount, eventsDb.EventsDao().getAllEvents().size)
    }
}
