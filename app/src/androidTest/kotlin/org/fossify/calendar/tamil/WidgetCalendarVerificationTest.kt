package org.fossify.calendar.tamil

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.fossify.calendar.R
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsDB
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.MonthlyCalendarImpl
import org.fossify.calendar.helpers.MyWidgetDateProvider
import org.fossify.calendar.helpers.MyWidgetMonthlyProvider
import org.fossify.calendar.helpers.MyWidgetNextFestivalProvider
import org.fossify.calendar.helpers.MyWidgetPanchangamProvider
import org.fossify.calendar.helpers.MyWidgetUpcomingProvider
import org.fossify.calendar.helpers.ROW_MODE_ADAPTIVE
import org.fossify.calendar.helpers.ROW_MODE_STANDARD
import org.fossify.calendar.helpers.YEAR
import org.fossify.calendar.interfaces.MonthlyCalendar
import org.fossify.calendar.models.DayMonthly
import org.fossify.calendar.models.Event
import org.joda.time.DateTime
import org.joda.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Phase 2 (AUD-01/AUD-06/AUD-12): deterministic widget + smart-row verification.
 * Tests exercise the production query/provider/layout code paths on the emulator.
 * Launcher *binding* is attempted via AppWidgetHost and honestly skipped (Assumption)
 * when the platform does not allow instrumentation binding.
 */
@RunWith(AndroidJUnit4::class)
class WidgetCalendarVerificationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val insertedIds = mutableListOf<Long>()

    @After
    fun tearDown() {
        if (insertedIds.isNotEmpty()) {
            context.eventsDB.deleteEvents(insertedIds)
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
    fun upcomingQueryResolvesRecurringAndCrossMonthOrder() {
        val today = LocalDate.now()
        val birthdayId = insertEvent(
            Event(
                id = null,
                startTS = epochSec(LocalDate(2026, 1, 3)),
                endTS = epochSec(LocalDate(2026, 1, 3)) + 3600,
                title = "Murali Birthday",
                yaazhEventType = "birthday",
                personName = "Murali",
                repeatInterval = YEAR,
                importId = "audit-birthday-2026"
            )
        )
        val inFiveDaysId = insertEvent(
            Event(
                id = null,
                startTS = epochSec(today.plusDays(5)),
                endTS = epochSec(today.plusDays(5)) + 3600,
                title = "AuditWidgetSoon",
                importId = "audit-soon"
            )
        )
        val inFortyDaysId = insertEvent(
            Event(
                id = null,
                startTS = epochSec(today.plusDays(40)),
                endTS = epochSec(today.plusDays(40)) + 3600,
                title = "AuditWidgetLater",
                importId = "audit-later"
            )
        )

        val fetched = MyWidgetUpcomingProvider.fetchUpcomingEvents(context)
        val ours = fetched.filter { it.id in setOf(birthdayId, inFiveDaysId, inFortyDaysId) }
        assertEquals(3, ours.size)
        assertEquals(ours.sortedBy { it.startTS }, ours)

        val birthdayOccurrence = ours.first { it.id == birthdayId }
        var expectedNext = LocalDate(today.year, 1, 3)
        if (expectedNext.isBefore(today)) {
            expectedNext = expectedNext.plusYears(1)
        }
        val occurrenceDate = Formatter.getDateTimeFromTS(birthdayOccurrence.startTS).toLocalDate()
        assertEquals(expectedNext, occurrenceDate)
    }

    @Test
    fun upcomingWidgetLayoutInflatesWithReadableEmptyState() {
        val views = RemoteViews(context.packageName, R.layout.widget_upcoming_reminders)
        val parent = FrameLayout(context)
        val inflated = views.apply(context, parent)
        val title = inflated.findViewById<TextView>(R.id.widget_upcoming_title)
        val empty = inflated.findViewById<TextView>(R.id.widget_upcoming_empty)
        assertNotNull(title)
        assertNotNull(empty)
        assertTrue(title!!.text.isNotBlank())
        assertTrue(empty!!.text.isNotBlank())
    }

    @Test
    fun monthlyWidgetNumberLayoutContainsTamilNumberView() {
        val views = RemoteViews(context.packageName, R.layout.day_monthly_number_view)
        val inflated = views.apply(context, FrameLayout(context))
        assertNotNull(inflated.findViewById<TextView>(R.id.widget_tamil_day_number))
    }

    @Test
    fun monthlyWidgetGridLayoutsInflate() {
        listOf(R.layout.fragment_month_widget, R.layout.fragment_month_widget_grid).forEach { layoutId ->
            val views = RemoteViews(context.packageName, layoutId)
            val inflated = views.apply(context, FrameLayout(context))
            assertTrue(inflated.childCount >= 0)
        }
    }

    @Test
    fun widgetMetadataIsRegisteredForAllProviders() {
        val manager = AppWidgetManager.getInstance(context)
        val host = AppWidgetHost(context, HOST_ID)
        val providers = listOf(
            MyWidgetDateProvider::class.java,
            MyWidgetMonthlyProvider::class.java,
            MyWidgetPanchangamProvider::class.java,
            MyWidgetNextFestivalProvider::class.java,
            MyWidgetUpcomingProvider::class.java
        )
        providers.forEach { providerClass ->
            val component = ComponentName(context, providerClass)
            val widgetId = host.allocateAppWidgetId(component)
            try {
                val info = manager.getAppWidgetInfo(widgetId)
                assertNotNull("No AppWidgetInfo for ${providerClass.simpleName}", info)
                assertEquals(component.flattenToString(), info!!.provider.flattenToString())
                assertTrue(info.updatePeriodMillis > 0)
            } finally {
                host.deleteAppWidgetId(widgetId)
            }
        }
        host.stopListening()
    }

    @Test
    fun appWidgetHostBindingAttempt() {
        val manager = AppWidgetManager.getInstance(context)
        val host = AppWidgetHost(context, HOST_ID)
        val component = ComponentName(context, MyWidgetUpcomingProvider::class.java)
        val widgetId = host.allocateAppWidgetId(component)
        try {
            val bound = manager.bindAppWidgetIdIfAllowed(widgetId, component)
            Assume.assumeTrue(
                "Emulator/instrumentation environment does not permit widget binding",
                bound
            )
            MyWidgetUpcomingProvider().onUpdate(context, manager, intArrayOf(widgetId))
            host.startListening()
            try {
                val view = host.getViewForAppWidget(widgetId, null)
                assertNotNull(view)
            } finally {
                host.stopListening()
            }
        } finally {
            host.deleteAppWidgetId(widgetId)
        }
    }

    @Test
    fun january2027SmartRowWrapsOnlyIntoEmptyFirstRowCells() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val latch = CountDownLatch(1)
        var captured: ArrayList<DayMonthly>? = null
        val callback = object : MonthlyCalendar {
            override fun updateMonthlyCalendar(
                context: Context,
                month: String,
                days: ArrayList<DayMonthly>,
                checkedEvents: Boolean,
                currTargetDate: DateTime,
            ) {
                captured = days
                latch.countDown()
            }
        }

        val oldFirstDay = context.config.firstDayOfWeek
        val oldRowMode = context.config.calendarRowMode
        try {
            context.config.firstDayOfWeek = Calendar.SUNDAY
            context.config.calendarRowMode = ROW_MODE_ADAPTIVE
            val impl = MonthlyCalendarImpl(callback, context)
            impl.updateMonthlyCalendar(DateTime(2027, 1, 15, 12, 0))
            assertTrue("Month data callback timed out", latch.await(20, TimeUnit.SECONDS))
            val days = captured!!
            // Jan 2027 (Sun-first): 5 leading empties + 31 days = 36 cells -> smart wrap to 35.
            // Jan 31 (Sunday) must sit in the empty first-row Sunday cell; all dates present once.
            assertEquals(35, days.size)
            assertEquals("20270131", days[0].code)
            assertEquals(31, days[0].value)
            assertEquals(3, days[7].value)
            assertEquals((1..31).toSet(), days.filter { it.isThisMonth }.map { it.value }.toSet())
            assertEquals(31, days.filter { it.isThisMonth }.size)

            // Standard mode preserves the chronological 6-row layout.
            val latch2 = CountDownLatch(1)
            var captured2: ArrayList<DayMonthly>? = null
            val callback2 = object : MonthlyCalendar {
                override fun updateMonthlyCalendar(
                    context: Context,
                    month: String,
                    days: ArrayList<DayMonthly>,
                    checkedEvents: Boolean,
                    currTargetDate: DateTime,
                ) {
                    captured2 = days
                    latch2.countDown()
                }
            }
            context.config.calendarRowMode = ROW_MODE_STANDARD
            val impl2 = MonthlyCalendarImpl(callback2, context)
            impl2.updateMonthlyCalendar(DateTime(2027, 1, 15, 12, 0))
            assertTrue(latch2.await(20, TimeUnit.SECONDS))
            val standardDays = captured2!!
            assertEquals(42, standardDays.size)
            assertEquals("20270131", standardDays[35].code)
            instrumentation.runOnMainSync { }
        } finally {
            context.config.firstDayOfWeek = oldFirstDay
            context.config.calendarRowMode = oldRowMode
        }
    }

    companion object {
        private const val HOST_ID = 4211
    }
}
