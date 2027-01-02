package org.fossify.calendar.tamil

import android.content.Context
import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.fossify.calendar.R
import org.fossify.calendar.activities.MainActivity
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsDB
import org.fossify.calendar.helpers.YEAR
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.ui.YaazhCrashLogger
import org.fossify.calendar.tamil.ui.YaazhEventCustomAlerts
import org.fossify.calendar.tamil.ui.YaazhEventIconPrefs
import org.joda.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReminderVerificationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val insertedIds = mutableListOf<Long>()

    @After
    fun cleanUp() {
        if (insertedIds.isNotEmpty()) {
            runCatching { context.eventsDB.deleteEvents(insertedIds) }
            insertedIds.clear()
        }
    }

    private fun insertEvent(event: Event): Long {
        val id = context.eventsDB.insertOrUpdate(event)
        insertedIds.add(id)
        return id
    }

    private fun epochSec(date: LocalDate, hour: Int = 10): Long {
        return date.toDateTimeAtStartOfDay().withHourOfDay(hour).millis / 1000
    }

    @Test
    fun remindersTabHandlesRealEventsAcrossAllFilterTabsWithoutCrashing() {
        context.config.onboardingCompleted = true
        val today = LocalDate.now()
        insertEvent(
            Event(
                id = null,
                startTS = epochSec(today.plusDays(2)),
                endTS = epochSec(today.plusDays(2)) + 3600,
                title = "Murali Birthday",
                yaazhEventType = "birthday",
                personName = "Murali",
                repeatInterval = YEAR,
                flags = 1,
                reminder1Minutes = 15
            )
        )
        insertEvent(
            Event(
                id = null,
                startTS = epochSec(today.plusDays(210)),
                endTS = epochSec(today.plusDays(210)) + 3600,
                title = "Future Year Birthday",
                yaazhEventType = "birthday",
                personName = "Kavin",
                repeatInterval = YEAR,
                flags = 1
            )
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.openRemindersTab()
            }
            Thread.sleep(1500)
            val tabIds = listOf(
                R.id.reminders_tab_upcoming,
                R.id.reminders_tab_completed,
                R.id.reminders_tab_snoozed,
                R.id.reminders_tab_viratham,
                R.id.reminders_tab_personal
            )
            tabIds.forEach { id ->
                scenario.onActivity { activity ->
                    assertFalse(activity.isFinishing)
                    activity.findViewById<View>(id)?.performClick()
                }
                Thread.sleep(500)
            }
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
                assertNotNull(activity.findViewById<View>(R.id.reminders_recycler))
            }
        }
    }

    @Test
    fun staleEventIconPrefsCustomAlertsAndCrashLoggerWorkSafely() {
        val prefs = context.getSharedPreferences("yaazh_event_categories", Context.MODE_PRIVATE)
        prefs.edit().putInt("icon_title_StaleCrashTest", 0x7fff9999).commit()
        assertEquals(0, YaazhEventIconPrefs.iconForTitle(context, "StaleCrashTest"))

        YaazhEventIconPrefs.saveIconForTitle(context, "ValidIconTest", R.drawable.art_yaazh_bell)
        assertEquals(R.drawable.art_yaazh_bell, YaazhEventIconPrefs.iconForTitle(context, "ValidIconTest"))

        YaazhEventCustomAlerts.saveAlerts(context, 8888L, "imp_8888", listOf(-86400L, -3600L, 0L, 28800L))
        val loaded = YaazhEventCustomAlerts.getAlertOffsetsSec(context, Event(id = 8888L, importId = "imp_8888"))
        assertEquals(4, loaded.size)
        YaazhEventCustomAlerts.deleteAlerts(context, 8888L, "imp_8888")

        YaazhCrashLogger.record(context, "TestDiag", IllegalStateException("diag-check"))
        assertTrue(YaazhCrashLogger.readLogs(context).contains("diag-check"))
        YaazhCrashLogger.clearLogs(context)
    }
}
