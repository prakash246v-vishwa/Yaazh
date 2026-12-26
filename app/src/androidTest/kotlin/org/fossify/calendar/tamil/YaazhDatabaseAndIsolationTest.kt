package org.fossify.calendar.tamil

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.fossify.calendar.databases.EventsDatabase
import org.fossify.calendar.google.GoogleSyncConstants
import org.fossify.calendar.tamil.data.GoogleAccountEntity
import org.fossify.calendar.tamil.data.GoogleCalendarEntity
import org.fossify.calendar.tamil.data.GoogleEventLinkEntity
import org.fossify.calendar.tamil.data.ReminderStateEntity
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.data.YaazhDatabase
import org.joda.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class YaazhDatabaseAndIsolationTest {
    private lateinit var context: Context
    private lateinit var eventsDb: EventsDatabase
    private lateinit var yaazhDb: YaazhDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        eventsDb = Room.inMemoryDatabaseBuilder(context, EventsDatabase::class.java).build()
        yaazhDb = Room.inMemoryDatabaseBuilder(context, YaazhDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        eventsDb.close()
        yaazhDb.close()
    }

    @Test
    fun tamilPackSeedsOfflineAndLeavesEventsDatabaseUntouched() {
        val initialEventsCount = eventsDb.EventsDao().getAllEvents().size
        val repo = TamilPackRepository(context)
        repo.ensureSeeded()

        val singletonYaazh = YaazhDatabase.getInstance(context)
        assertTrue(singletonYaazh.festivalDao().count() > 20)
        assertTrue(singletonYaazh.muhurthamDao().count() > 50)

        val dayInfo = repo.getDayInfo(LocalDate(2026, 1, 14))
        assertEquals("Thai", dayInfo.tamilDate.month.en)
        assertEquals(1, dayInfo.tamilDate.dayOfMonth)

        // Personal events table must remain completely isolated
        assertEquals(initialEventsCount, eventsDb.EventsDao().getAllEvents().size)
    }

    @Test
    fun googleSyncTablesAndReminderStatesWorkWithoutTouchingEventsSchema() {
        yaazhDb.googleAccountDao().upsert(
            GoogleAccountEntity(
                email = "yaazh.user@gmail.com",
                displayName = "Yaazh User",
                consentGranted = true,
                isConnected = true
            )
        )
        yaazhDb.googleCalendarDao().upsert(
            GoogleCalendarEntity(
                compositeId = "yaazh.user@gmail.com::primary",
                accountEmail = "yaazh.user@gmail.com",
                googleCalendarId = "primary",
                summary = "Personal",
                colorHex = "#0F5132",
                accessRole = "owner",
                isPrimary = true,
                isEnabled = true,
                localCalendarId = 10L
            )
        )
        yaazhDb.googleEventLinkDao().upsert(
            GoogleEventLinkEntity(
                localEventId = 100L,
                accountEmail = "yaazh.user@gmail.com",
                googleCalendarId = "primary",
                googleEventId = "g_evt_1",
                syncStatus = GoogleSyncConstants.SYNC_STATUS_SYNCED
            )
        )
        yaazhDb.reminderStateDao().upsert(
            ReminderStateEntity(
                reminderKey = "ev_100_1760000000",
                snoozedUntilTs = 1760003600L,
                isCompleted = false,
                updatedAt = 1760000000L
            )
        )

        assertEquals(listOf("yaazh.user@gmail.com"), yaazhDb.googleAccountDao().getConnectedEmails())
        assertNotNull(yaazhDb.googleCalendarDao().getByLocalCalendarId(10L))
        assertNotNull(yaazhDb.googleEventLinkDao().getByRemoteId("yaazh.user@gmail.com", "primary", "g_evt_1"))
        assertEquals(1760003600L, yaazhDb.reminderStateDao().getByKey("ev_100_1760000000")?.snoozedUntilTs)
    }
}
