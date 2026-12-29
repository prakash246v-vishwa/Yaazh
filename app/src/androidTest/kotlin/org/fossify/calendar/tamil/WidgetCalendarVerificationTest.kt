package org.fossify.calendar.tamil

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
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
import org.fossify.calendar.helpers.YaazhWidgetStyleHelper
import org.fossify.calendar.helpers.ROW_MODE_ADAPTIVE
import org.fossify.calendar.helpers.ROW_MODE_STANDARD
import org.fossify.calendar.helpers.YEAR
import org.fossify.calendar.interfaces.MonthlyCalendar
import org.fossify.calendar.models.DayMonthly
import org.fossify.calendar.models.Event
import org.joda.time.DateTime
import org.joda.time.DateTimeConstants
import org.joda.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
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
        // The yearly birthday may legitimately appear twice inside the 400-day
        // window (this year's and next year's occurrence); at least the three
        // distinct events must be present, in chronological order.
        assertTrue(ours.size >= 3)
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
    fun upcomingWidgetLayoutInflatesWithResourceBackedDefaults() {
        val views = RemoteViews(context.packageName, R.layout.widget_upcoming_reminders)
        val inflated = views.apply(context, FrameLayout(context))
        val title = inflated.findViewById<TextView>(R.id.widget_upcoming_title)
        val empty = inflated.findViewById<TextView>(R.id.widget_upcoming_empty)
        assertNotNull(title)
        assertNotNull(empty)
        assertEquals(context.getString(R.string.widget_upcoming_reminders), title!!.text.toString())
        assertEquals(context.getString(R.string.no_upcoming_events), empty!!.text.toString())
    }

    @Test
    fun upcomingWidgetAddButtonMeets48dpTouchTarget() {
        val views = RemoteViews(context.packageName, R.layout.widget_upcoming_reminders)
        val inflated = views.apply(context, FrameLayout(context))
        val add = inflated.findViewById<ImageView>(R.id.widget_upcoming_add)
        assertNotNull(add)
        val minPx = (48 * context.resources.displayMetrics.density).toInt()
        assertTrue("Add button must be at least 48dp", add!!.layoutParams.width >= minPx)
        assertTrue("Add button must be at least 48dp", add!!.layoutParams.height >= minPx)
    }

    @Test
    fun panchangamWidgetTitleUsesResourceDefault() {
        val views = RemoteViews(context.packageName, R.layout.widget_panchangam)
        val inflated = views.apply(context, FrameLayout(context))
        val title = inflated.findViewById<TextView>(R.id.widget_panchangam_title)
        assertNotNull(title)
        assertEquals(context.getString(R.string.widget_panchangam), title!!.text.toString())
    }

    @Test
    fun dateWidgetAppliesConfiguredTextColorToAllDynamicTextFields() {
        val custom = Color.MAGENTA
        val views = RemoteViews(context.packageName, R.layout.widget_date)
        MyWidgetDateProvider().applyWidgetTextColors(views, custom)
        val inflated = views.apply(context, FrameLayout(context))
        listOf(
            R.id.widget_date,
            R.id.widget_month,
            R.id.widget_tamil_date,
            R.id.widget_special_name,
            R.id.widget_panchangam_line,
        ).forEach { id ->
            val text = inflated.findViewById<TextView>(id)
            assertNotNull("Missing text view for id $id", text)
            assertEquals(custom, text!!.currentTextColor)
        }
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
            assertNotNull(inflated)
        }
    }

    @Test
    fun widgetMetadataAndHostBinding() {
        val manager = AppWidgetManager.getInstance(context)
        val host = AppWidgetHost(context, HOST_ID)
        val providers = listOf(
            MyWidgetDateProvider::class.java,
            MyWidgetMonthlyProvider::class.java,
            MyWidgetPanchangamProvider::class.java,
            MyWidgetNextFestivalProvider::class.java,
            MyWidgetUpcomingProvider::class.java
        )
        val allocatedIds = mutableListOf<Int>()
        try {
            providers.forEach { providerClass ->
                val component = ComponentName(context, providerClass)
                val widgetId = host.allocateAppWidgetId()
                allocatedIds.add(widgetId)
                val bound = manager.bindAppWidgetIdIfAllowed(widgetId, component)
                Assume.assumeTrue(
                    "Emulator/instrumentation environment does not permit widget binding for ${providerClass.simpleName}",
                    bound
                )
                val info = manager.getAppWidgetInfo(widgetId)
                assertNotNull("No AppWidgetInfo for ${providerClass.simpleName}", info)
                assertEquals(component.flattenToString(), info!!.provider.flattenToString())
                assertTrue(info.updatePeriodMillis > 0)
            }

            // Hosted view verification for all bound widgets when AppWidgetHost permits binding.
            host.startListening()
            try {
                allocatedIds.zip(providers).forEach { (widgetId, providerClass) ->
                    val info = manager.getAppWidgetInfo(widgetId)!!
                    when (providerClass) {
                        MyWidgetDateProvider::class.java ->
                            MyWidgetDateProvider().onUpdate(context, manager, intArrayOf(widgetId))
                        MyWidgetMonthlyProvider::class.java ->
                            MyWidgetMonthlyProvider().onUpdate(context, manager, intArrayOf(widgetId))
                        MyWidgetPanchangamProvider::class.java ->
                            MyWidgetPanchangamProvider().onUpdate(context, manager, intArrayOf(widgetId))
                        MyWidgetNextFestivalProvider::class.java ->
                            MyWidgetNextFestivalProvider().onUpdate(context, manager, intArrayOf(widgetId))
                        MyWidgetUpcomingProvider::class.java ->
                            MyWidgetUpcomingProvider().onUpdate(context, manager, intArrayOf(widgetId))
                    }
                    val view = host.createView(context, widgetId, info)
                    assertNotNull("Host view null for ${providerClass.simpleName}", view)
                }
            } finally {
                host.stopListening()
            }
        } finally {
            allocatedIds.forEach { host.deleteAppWidgetId(it) }
        }
    }

    @Test
    fun renderAllWidgetsLightAndDarkAndCapturePngs() {
        val outDir = File(context.filesDir, "widgets").apply { mkdirs() }
        val oldBg = context.config.widgetBgColor
        val oldText = context.config.widgetTextColor
        try {
            val lightBg = Color.parseColor("#FAF4E6")
            val lightText = Color.parseColor("#1D241E")
            val darkBg = Color.parseColor("#0A1712")
            val darkText = Color.parseColor("#F4ECD8")

            renderWidgetVariants(outDir, "light", lightBg, lightText)
            renderWidgetVariants(outDir, "dark", darkBg, darkText)
            assertEquals(10, outDir.listFiles { f -> f.extension == "png" && f.length() > 0L }?.size ?: 0)
        } finally {
            context.config.widgetBgColor = oldBg
            context.config.widgetTextColor = oldText
        }
    }

    private fun renderWidgetVariants(outDir: File, suffix: String, bgColor: Int, textColor: Int) {
        context.config.widgetBgColor = bgColor
        context.config.widgetTextColor = textColor
        val style = YaazhWidgetStyleHelper.resolve(
            context,
            if (suffix == "dark") {
                org.fossify.calendar.helpers.WIDGET_GLASS_SMOKE
            } else {
                org.fossify.calendar.helpers.WIDGET_GLASS_FROST
            }
        )

        val dateViews = RemoteViews(context.packageName, R.layout.widget_date).apply {
            YaazhWidgetStyleHelper.applyCardBackground(this, R.id.widget_date_background, style)
            setInt(R.id.widget_tamil_date, "setBackgroundResource", style.badgeBgDrawableRes)
            setInt(R.id.widget_special_row, "setBackgroundResource", style.innerCardDrawableRes)
            MyWidgetDateProvider().applyWidgetTextColors(this, style.primaryTextColor)
            setTextColor(R.id.widget_tamil_date, style.badgeTextColor)
            setTextViewText(R.id.widget_date, "27")
            setTextViewText(R.id.widget_month, "Dec • Sunday")
            setTextViewText(R.id.widget_tamil_date, "மார்கழி 12")
            setTextViewText(R.id.widget_special_name, "சதுர்த்தி")
            setTextViewText(R.id.widget_panchangam_line, "✦ நல்ல நேரம் • திதி சதுர்த்தி • நட்சத்திரம் ஆயில்யம்")
        }
        renderAndSave(dateViews, 320, 260, File(outDir, "widget_date_$suffix.png"))

        val panchViews = RemoteViews(context.packageName, R.layout.widget_panchangam).apply {
            YaazhWidgetStyleHelper.applyCardBackground(this, R.id.widget_panchangam_background, style)
            setInt(R.id.widget_panchangam_box_main, "setBackgroundResource", style.innerCardDrawableRes)
            setInt(R.id.widget_panchangam_box_timings, "setBackgroundResource", style.innerCardDrawableRes)
            setInt(R.id.widget_panchangam_live_chip, "setBackgroundResource", style.badgeBgDrawableRes)
            setTextColor(R.id.widget_panchangam_title, style.titleColor)
            setTextColor(R.id.widget_panchangam_live_chip, style.badgeTextColor)
            listOf(
                R.id.widget_panchangam_tithi,
                R.id.widget_panchangam_nakshatra,
                R.id.widget_panchangam_sun,
                R.id.widget_panchangam_rahu,
                R.id.widget_panchangam_yama_kuligai
            ).forEach { setTextColor(it, style.primaryTextColor) }
            setTextViewText(R.id.widget_panchangam_title, context.getString(R.string.widget_panchangam))
            setTextViewText(R.id.widget_panchangam_live_chip, "✦ நல்ல நேரம்")
            setTextViewText(R.id.widget_panchangam_tithi, "திதி: தேய்பிறை - சதுர்த்தி")
            setTextViewText(R.id.widget_panchangam_nakshatra, "நட்சத்திரம்: ஆயில்யம் (P2)")
            setTextViewText(R.id.widget_panchangam_sun, "☀ 06:29 AM – 05:51 PM")
            setTextViewText(R.id.widget_panchangam_rahu, "ராகு காலம்: 04:26 PM - 05:51 PM")
            setTextViewText(R.id.widget_panchangam_yama_kuligai, "எமகண்டம்: 12:10 PM • குளிகை: 03:01 PM")
        }
        renderAndSave(panchViews, 340, 240, File(outDir, "widget_panchangam_$suffix.png"))

        val festViews = RemoteViews(context.packageName, R.layout.widget_next_festival).apply {
            YaazhWidgetStyleHelper.applyCardBackground(this, R.id.widget_next_festival_background, style)
            setInt(R.id.widget_next_festival_icon, "setBackgroundResource", style.innerCardDrawableRes)
            setInt(R.id.widget_next_festival_countdown, "setBackgroundResource", style.badgeBgDrawableRes)
            setTextColor(R.id.widget_next_festival_name, style.primaryTextColor)
            setTextColor(R.id.widget_next_festival_date, style.goldTextColor)
            setTextColor(R.id.widget_next_festival_countdown, style.badgeTextColor)
            setTextColor(R.id.widget_next_festival_sub, style.mutedTextColor)
            setImageViewResource(R.id.widget_next_festival_icon, R.drawable.art_yaazh_sun)
            setTextViewText(R.id.widget_next_festival_name, "தைப் பொங்கல்")
            setTextViewText(R.id.widget_next_festival_date, "ஜனவரி 14 • தை 1")
            setTextViewText(R.id.widget_next_festival_countdown, "இன்னும் 18 நாட்கள்")
            setTextViewText(R.id.widget_next_festival_sub, "அடுத்த விரதம்: அஷ்டமி (டிச 31)")
        }
        renderAndSave(festViews, 260, 220, File(outDir, "widget_next_festival_$suffix.png"))

        val upViews = RemoteViews(context.packageName, R.layout.widget_upcoming_reminders).apply {
            YaazhWidgetStyleHelper.applyCardBackground(this, R.id.widget_upcoming_background, style)
            setTextColor(R.id.widget_upcoming_title, style.titleColor)
            setTextViewText(R.id.widget_upcoming_title, "வரவிருக்கும் நினைவூட்டல்கள்")
            setTextViewText(R.id.widget_upcoming_subtitle, "மார்கழி 13 • திங்கள்")
            setTextColor(R.id.widget_upcoming_subtitle, style.mutedTextColor)
            setInt(R.id.widget_upcoming_row_1, "setBackgroundResource", style.innerCardDrawableRes)
            setInt(R.id.widget_upcoming_badge_1, "setBackgroundResource", style.badgeBgDrawableRes)
            setImageViewResource(R.id.widget_upcoming_icon_1, R.drawable.ic_yaazh2_birthday)
            setTextColor(R.id.widget_upcoming_1, style.primaryTextColor)
            setTextViewText(R.id.widget_upcoming_1, "Murali பிறந்தநாள்\nஜனவரி 3")
            setTextColor(R.id.widget_upcoming_badge_1, style.badgeTextColor)
            setTextViewText(R.id.widget_upcoming_badge_1, "இன்னும் 6 நாட்கள்")
            setViewVisibility(R.id.widget_upcoming_row_1, View.VISIBLE)
            setViewVisibility(R.id.widget_upcoming_empty, View.GONE)
        }
        renderAndSave(upViews, 340, 220, File(outDir, "widget_upcoming_$suffix.png"))

        val monthlyViews = RemoteViews(context.packageName, R.layout.fragment_month_widget).apply {
            YaazhWidgetStyleHelper.applyCardBackground(this, R.id.widget_month_background, style)
            setTextColor(R.id.top_value, style.titleColor)
            setTextViewText(R.id.top_value, "மார்கழி • டிசம்பர் 2026")
        }
        renderAndSave(monthlyViews, 380, 380, File(outDir, "widget_monthly_$suffix.png"))
    }

    private fun renderAndSave(views: RemoteViews, widthDp: Int, heightDp: Int, dest: File) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val density = context.resources.displayMetrics.density
            val wPx = (widthDp * density).toInt()
            val hPx = (heightDp * density).toInt()
            val host = FrameLayout(context)
            val rendered = views.apply(context, host)
            assertNotNull(rendered)
            rendered.measure(
                View.MeasureSpec.makeMeasureSpec(wPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(hPx, View.MeasureSpec.EXACTLY)
            )
            rendered.layout(0, 0, wPx, hPx)
            assertTrue("Widget width must be positive", rendered.width > 0)
            assertTrue("Widget height must be positive", rendered.height > 0)
            val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            rendered.draw(canvas)
            FileOutputStream(dest).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bmp.recycle()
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
            context.config.firstDayOfWeek = DateTimeConstants.SUNDAY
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
