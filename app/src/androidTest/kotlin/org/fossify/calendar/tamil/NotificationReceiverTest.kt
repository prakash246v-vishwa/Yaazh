package org.fossify.calendar.tamil

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.fossify.calendar.extensions.cancelNotification
import org.fossify.calendar.extensions.eventsDB
import org.fossify.calendar.helpers.EVENT_ID
import org.fossify.calendar.helpers.EVENT_OCCURRENCE_TS
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.REMINDER_NOTIFICATION
import org.fossify.calendar.models.Event
import org.fossify.calendar.receivers.NotificationReceiver
import org.fossify.calendar.tamil.data.VirathamReminderEntity
import org.fossify.calendar.tamil.data.YaazhDatabase
import org.fossify.calendar.tamil.reminders.VirathamAlarmScheduler
import org.joda.time.DateTime
import org.joda.time.LocalDate
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Phase 3 (AUD-04): deterministic receiver-level verification.
 * Drives the REAL NotificationReceiver with controlled DB rows and observes
 * posted notifications / scheduled alarms. Delivery timing semantics are
 * asserted via NotificationManager state, not sleeps alone (condition polls
 * with deadlines).
 */
@RunWith(AndroidJUnit4::class)
class NotificationReceiverTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val insertedIds = mutableListOf<Long>()
    private var virathamTestKey: String? = null

    @Before
    fun setUp() {
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun tearDown() {
        insertedIds.forEach { context.cancelNotification(it) }
        if (insertedIds.isNotEmpty()) {
            context.eventsDB.deleteEvents(insertedIds)
            insertedIds.clear()
        }
        virathamTestKey?.let { key ->
            runCatching {
                YaazhDatabase.getInstance(context).virathamReminderDao().upsert(VirathamReminderEntity(typeKey = key, enabled = false))
                VirathamAlarmScheduler.rescheduleAll(context)
            }
        }
    }

    private fun epochSec(date: LocalDate, hour: Int): Long =
        date.toDateTimeAtStartOfDay().withHourOfDay(hour).millis / 1000

    private fun insertEvent(event: Event): Long {
        val id = context.eventsDB.insertOrUpdate(event)
        insertedIds.add(id)
        return id
    }

    private fun fireReceiver(eventId: Long, occurrenceTS: Long) {
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra(EVENT_ID, eventId)
            putExtra(EVENT_OCCURRENCE_TS, occurrenceTS)
        }
        NotificationReceiver().onReceive(context, intent)
    }

    private fun activeNotificationIds(): Set<Int> {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return manager.activeNotifications.map { it.id }.toSet()
    }

    private fun awaitNotification(eventId: Long, timeoutSec: Long = 15): Boolean {
        val deadline = System.currentTimeMillis() + timeoutSec * 1000
        while (System.currentTimeMillis() < deadline) {
            if (activeNotificationIds().contains(eventId.toInt())) return true
            Thread.sleep(250)
        }
        return false
    }

    private fun awaitNoNotification(eventId: Long, observeMs: Long = 4000): Boolean {
        val deadline = System.currentTimeMillis() + observeMs
        while (System.currentTimeMillis() < deadline) {
            if (activeNotificationIds().contains(eventId.toInt())) return false
            Thread.sleep(250)
        }
        return true
    }

    private fun dumpsysAlarmContains(needle: String, timeoutSec: Long = 20): Boolean {
        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val deadline = System.currentTimeMillis() + timeoutSec * 1000
        while (System.currentTimeMillis() < deadline) {
            val found = runCatching {
                val pfd = uiAutomation.executeShellCommand("dumpsys alarm")
                val text = BufferedReader(InputStreamReader(java.io.FileInputStream(pfd.fileDescriptor))).readText()
                pfd.close()
                text.contains(needle)
            }.getOrDefault(false)
            if (found) return true
            Thread.sleep(1000)
        }
        return false
    }

    @Test
    fun receiverPostsNotificationForScheduledEvent() {
        val tomorrow = LocalDate.now().plusDays(1)
        val startTS = epochSec(tomorrow, 10)
        val id = insertEvent(
            Event(
                id = null,
                startTS = startTS,
                endTS = startTS + 3600,
                title = "Audit Notify Event",
                reminder1Minutes = 0,
                reminder1Type = REMINDER_NOTIFICATION,
                importId = "audit-notify-1"
            )
        )

        fireReceiver(id, startTS)

        assertTrue("Notification for event $id was not posted", awaitNotification(id))
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = manager.activeNotifications.first { it.id == id.toInt() }
        val title = posted.notification.extras.getCharSequence(android.app.Notification.EXTRA_TITLE)
        assertNotNull(title)
        assertTrue(title.toString().contains("Audit Notify Event"))
    }

    @Test
    fun skippedOccurrenceDoesNotPostButReschedulesNext() {
        val tomorrow = LocalDate.now().plusDays(1)
        val startTS = epochSec(tomorrow, 10)
        val occurrenceCode = Formatter.getDayCodeFromTS(startTS)
        val id = insertEvent(
            Event(
                id = null,
                startTS = startTS,
                endTS = startTS + 3600,
                title = "Audit Skipped Occurrence",
                reminder1Minutes = 0,
                reminder1Type = REMINDER_NOTIFICATION,
                repeatInterval = org.fossify.calendar.helpers.YEAR,
                repetitionExceptions = listOf(occurrenceCode),
                importId = "audit-notify-skip"
            )
        )

        fireReceiver(id, startTS)

        assertTrue("Skipped occurrence must not post a notification", awaitNoNotification(id))
        // The chain must continue: a future alarm for this event must be armed.
        assertTrue(
            "No future alarm armed after skipped occurrence",
            dumpsysAlarmContains("NotificationReceiver")
        )
    }

    @Test
    fun receiverIgnoresMissingEventWithoutCrashing() {
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra(EVENT_ID, 999999001L)
            putExtra(EVENT_OCCURRENCE_TS, System.currentTimeMillis() / 1000)
        }
        // Must return normally; no notification for the absent id may appear.
        NotificationReceiver().onReceive(context, intent)
        assertNull(
            context.getSystemService(Context.NOTIFICATION_SERVICE)
                .let { it as NotificationManager }
                .activeNotifications
                .firstOrNull { it.id == 999999001 }
        )
    }

    @Test
    fun virathamSchedulerArmsAlarmForEnabledType() {
        val key = VirathamTypeKeyForTest
        virathamTestKey = key
        val dao = YaazhDatabase.getInstance(context).virathamReminderDao()
        dao.upsert(
            VirathamReminderEntity(
                typeKey = key,
                enabled = true,
                hour = 23,
                minute = 59
            )
        )

        val latch = CountDownLatch(1)
        Thread {
            runCatching { VirathamAlarmScheduler.rescheduleAll(context) }
            latch.countDown()
        }.start()
        assertTrue("Viratham reschedule timed out", latch.await(120, TimeUnit.SECONDS))

        assertTrue(
            "No Viratham alarm armed after rescheduleAll",
            dumpsysAlarmContains("VirathamNotificationReceiver")
        )
        // Leave global state clean for other tests.
        dao.upsert(VirathamReminderEntity(typeKey = key, enabled = false))
        virathamTestKey = null
        VirathamAlarmScheduler.rescheduleAll(context)
    }

    companion object {
        private const val VirathamTypeKeyForTest = "ekadashi"
    }
}
