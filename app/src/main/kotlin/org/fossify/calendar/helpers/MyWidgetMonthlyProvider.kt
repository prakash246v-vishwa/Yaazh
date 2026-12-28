package org.fossify.calendar.helpers

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Paint
import android.view.View
import android.view.ViewGroup
import android.widget.RemoteViews
import android.widget.TextView
import org.fossify.calendar.R
import org.fossify.calendar.activities.SplashActivity
import org.fossify.calendar.extensions.*
import org.fossify.calendar.interfaces.MonthlyCalendar
import org.fossify.calendar.models.DayMonthly
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.commons.extensions.*
import org.fossify.commons.helpers.MEDIUM_ALPHA
import org.joda.time.DateTime
import org.joda.time.DateTimeConstants

class MyWidgetMonthlyProvider : AppWidgetProvider() {
    private val PREV = "prev"
    private val NEXT = "next"
    private val GO_TO_TODAY = "go_to_today"
    private val NEW_EVENT = "new_event"

    companion object {
        private const val RGB_COLOR_MASK = 0x00FFFFFF
        private var targetDate = DateTime.now().withDayOfMonth(1)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        performUpdate(context)
    }

    private fun performUpdate(context: Context) {
        MonthlyCalendarImpl(monthlyCalendar, context).getMonth(targetDate)
    }

    private fun getComponentName(context: Context) = ComponentName(context, MyWidgetMonthlyProvider::class.java)

    private fun setupIntent(context: Context, views: RemoteViews, action: String, id: Int) {
        Intent(context, MyWidgetMonthlyProvider::class.java).apply {
            this.action = action
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                id,
                this,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(id, pendingIntent)
        }
    }

    private fun setupAppOpenIntent(context: Context, views: RemoteViews, id: Int, dayCode: String) {
        (context.getLaunchIntent() ?: Intent(context, SplashActivity::class.java)).apply {
            putExtra(DAY_CODE, dayCode)
            putExtra(VIEW_TO_OPEN, MONTHLY_VIEW)
            val pendingIntent = PendingIntent.getActivity(
                context,
                Integer.parseInt(dayCode.substring(0, 6)),
                this,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(id, pendingIntent)
        }
    }

    private fun setupDayOpenIntent(context: Context, views: RemoteViews, id: Int, dayCode: String) {
        (context.getLaunchIntent() ?: Intent(context, SplashActivity::class.java)).apply {
            putExtra(DAY_CODE, dayCode)
            putExtra(VIEW_TO_OPEN, DAILY_VIEW)
            val pendingIntent = PendingIntent.getActivity(
                context,
                Integer.parseInt(dayCode),
                this,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(id, pendingIntent)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            PREV -> getPrevMonth(context)
            NEXT -> getNextMonth(context)
            GO_TO_TODAY -> goToToday(context)
            NEW_EVENT -> context.launchNewEventOrTaskActivity()
            else -> super.onReceive(context, intent)
        }
    }

    private fun getPrevMonth(context: Context) {
        targetDate = targetDate!!.minusMonths(1)
        MonthlyCalendarImpl(monthlyCalendar, context).getMonth(targetDate!!)
    }

    private fun getNextMonth(context: Context) {
        targetDate = targetDate!!.plusMonths(1)
        MonthlyCalendarImpl(monthlyCalendar, context).getMonth(targetDate!!)
    }

    private fun goToToday(context: Context) {
        targetDate = DateTime.now().withDayOfMonth(1)
        MonthlyCalendarImpl(monthlyCalendar, context).getMonth(targetDate!!)
    }

    private fun updateDays(context: Context, views: RemoteViews, days: List<DayMonthly>) {
        val displayWeekNumbers = context.config.showWeekNumbers
        val textColor = context.config.widgetTextColor
        val dimPastEvents = context.config.dimPastEvents
        val dimCompletedTasks = context.config.dimCompletedTasks
        val smallerFontSize = context.getWidgetFontSize() - 3f
        val res = context.resources
        val packageName = context.packageName
        views.apply {
            setTextColor(R.id.week_num, textColor)
            setTextSize(R.id.week_num, smallerFontSize)
            setViewVisibility(R.id.week_num, if (displayWeekNumbers) View.VISIBLE else View.GONE)
        }

        val weekCount = (days.size + COLUMN_COUNT - 1) / COLUMN_COUNT
        for (i in 0..5) {
            val id = res.getIdentifier("week_num_$i", "id", packageName)
            val weekDay = days.getOrNull(i * COLUMN_COUNT + 3)
            views.apply {
                if (weekDay != null && i < weekCount) {
                    // Fourth day of a week determines its week-of-year number
                    setText(id, "${weekDay.weekOfYear}:")
                }
                setTextColor(id, textColor)
                setTextSize(id, smallerFontSize)
                val showWeekNumber = displayWeekNumbers && weekDay != null && i < weekCount
                setViewVisibility(id, if (showWeekNumber) View.VISIBLE else View.GONE)
            }
        }

        val eventDayIndices = mutableMapOf<Pair<Long, Long>, MutableList<Int>>()
        val eventByKey = mutableMapOf<Pair<Long, Long>, Event>()
        for (i in days.indices) {
            for (event in days[i].dayEvents) {
                val key = Pair(event.id ?: 0L, event.startTS)
                eventDayIndices.getOrPut(key) { mutableListOf() }.add(i)
                if (key !in eventByKey) eventByKey[key] = event
            }
        }

        val sortedKeys = eventDayIndices.keys.sortedWith(
            compareBy(
                { -(eventDayIndices[it]!!.size) },
                { (eventByKey[it]!!.flags and FLAG_ALL_DAY) == 0 },
                { eventByKey[it]!!.startTS },
                { eventByKey[it]!!.endTS },
                { eventDayIndices[it]!!.firstOrNull() ?: 0 },
                { eventByKey[it]!!.title }
            )
        )

        val daySlotLists = buildDaySlotLists(days.size, sortedKeys, eventDayIndices, eventByKey)
        val eventFontSize = smallerFontSize - 3f
        val weekRowHeights = days.chunked(COLUMN_COUNT).map { week ->
            val events = week.flatMap { it.dayEvents }.distinctBy { it.id to it.startTS }
            getEventRowHeight(context, eventFontSize, events)
        }

        for (i in days.size until 42) {
            val id = res.getIdentifier("day_$i", "id", packageName)
            if (id != 0) {
                views.setViewVisibility(id, View.GONE)
            }
        }

        val tamilRepo = TamilPackRepository(context)
        val selectedCity = CityRepository.getSelectedCity(context)
        for (i in days.indices) {
            val day = days[i]
            val eventRowHeight = weekRowHeights[i / COLUMN_COUNT]
            val dayTextColor = if (context.config.highlightWeekends && day.isWeekend) {
                context.config.highlightWeekendsColor
            } else {
                textColor
            }
            val weakTextColor = dayTextColor.adjustAlpha(MEDIUM_ALPHA)
            val currTextColor = if (day.isThisMonth) dayTextColor else weakTextColor
            val id = res.getIdentifier("day_$i", "id", packageName)
            views.removeAllViews(id)
            addDayNumber(context, views, day, currTextColor, id, tamilRepo, selectedCity)
            setupDayOpenIntent(context, views, id, day.code)

            for (slotEvent in daySlotLists[i]) {
                if (slotEvent == null) {
                    views.addView(id, createSpacerView(packageName, eventFontSize, eventRowHeight))
                } else {
                    val key = Pair(slotEvent.id ?: 0L, slotEvent.startTS)
                    var eventTextColor = slotEvent.color.getContrastColor()
                    val shouldDim = (slotEvent.isTask() && slotEvent.isTaskCompleted() && dimCompletedTasks)
                        || (dimPastEvents && slotEvent.isPastEvent && !slotEvent.isTask())
                    if (shouldDim) {
                        eventTextColor = eventTextColor.adjustAlpha(MEDIUM_ALPHA)
                    }
                    val dayIndices = eventDayIndices[key]!!
                    val prevInRun = i > 0 && i % 7 != 0 && dayIndices.contains(i - 1)
                    val nextInRun = i < days.size - 1 && (i + 1) % 7 != 0 && dayIndices.contains(i + 1)
                    val showTitle = !prevInRun
                    val eventLayout = when {
                        prevInRun && nextInRun -> R.layout.day_monthly_event_view_widget_event_middle
                        prevInRun             -> R.layout.day_monthly_event_view_widget_event_end
                        nextInRun             -> R.layout.day_monthly_event_view_widget_event_start
                        else                  -> R.layout.day_monthly_event_view_widget
                    }
                    val newRemoteView = RemoteViews(packageName, eventLayout).apply {
                        setTextColor(R.id.day_monthly_event_id, eventTextColor)
                        setTextSize(R.id.day_monthly_event_id, eventFontSize)
                        setInt(R.id.day_monthly_event_id, "setMinHeight", eventRowHeight)
                        setInt(R.id.day_monthly_event_background, "setColorFilter", slotEvent.color)
                        val title = if (showTitle) slotEvent.title.replace(" ", "\u00A0") else ""
                        setText(R.id.day_monthly_event_id, title)
                        setVisibleIf(R.id.day_monthly_task_image, showTitle && slotEvent.isTask())
                        applyColorFilter(R.id.day_monthly_task_image, eventTextColor)
                        if (slotEvent.shouldStrikeThrough()) {
                            setInt(R.id.day_monthly_event_id, "setPaintFlags", Paint.ANTI_ALIAS_FLAG or Paint.STRIKE_THRU_TEXT_FLAG)
                        } else {
                            setInt(R.id.day_monthly_event_id, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)
                        }
                    }
                    views.addView(id, newRemoteView)
                }
            }
        }
    }

    private fun buildDaySlotLists(
        daysSize: Int,
        sortedKeys: List<Pair<Long, Long>>,
        eventDayIndices: Map<Pair<Long, Long>, List<Int>>,
        eventByKey: Map<Pair<Long, Long>, Event>
    ): Array<MutableList<Event?>> {
        val daySlotLists = Array(daysSize) { mutableListOf<Event?>() }
        for (key in sortedKeys) {
            val event = eventByKey.getValue(key)
            for (weekDays in eventDayIndices.getValue(key).groupBy { it / COLUMN_COUNT }.values) {
                placeWeekEvent(event, weekDays, daySlotLists)
            }
        }
        return daySlotLists
    }

    private fun placeWeekEvent(event: Event, weekDays: List<Int>, daySlotLists: Array<MutableList<Event?>>) {
        var slot = 0
        while (weekDays.any { daySlotLists[it].getOrNull(slot) != null }) {
            slot++
        }
        for (dayIdx in weekDays) {
            val slots = daySlotLists[dayIdx]
            while (slots.size <= slot) {
                slots.add(null)
            }
            slots[slot] = event
        }
    }

    private fun getEventRowHeight(context: Context, fontSize: Float, events: Collection<Event>): Int {
        val textView = TextView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            textSize = fontSize
            maxLines = 1
        }
        val measureSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        return events.maxOfOrNull { event ->
            textView.text = event.title
            textView.measure(measureSpec, measureSpec)
            textView.measuredHeight
        } ?: 0
    }

    private fun createSpacerView(packageName: String, fontSize: Float, rowHeight: Int): RemoteViews {
        return RemoteViews(packageName, R.layout.day_monthly_event_view_widget).apply {
            setText(R.id.day_monthly_event_id, " ")
            setTextSize(R.id.day_monthly_event_id, fontSize)
            setInt(R.id.day_monthly_event_id, "setMinHeight", rowHeight)
            setViewVisibility(R.id.day_monthly_event_background, View.INVISIBLE)
            setViewVisibility(R.id.day_monthly_task_image, View.GONE)
            setInt(R.id.day_monthly_event_id, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)
        }
    }

    private fun addDayNumber(
        context: Context,
        views: RemoteViews,
        day: DayMonthly,
        textColor: Int,
        id: Int,
        tamilRepo: TamilPackRepository,
        selectedCity: org.fossify.calendar.tamil.models.CityLocation,
    ) {
        val newRemoteView = RemoteViews(context.packageName, R.layout.day_monthly_number_view).apply {
            setText(R.id.day_monthly_number_id, day.value.toString())
            val tamilDay = if (day.isThisMonth) {
                TamilFormatter.parseDayCode(day.code)?.let { date ->
                    runCatching {
                        tamilRepo.getDayInfo(date, selectedCity)
                            .tamilDate.dayOfMonth.toString()
                    }.getOrNull()
                }
            } else {
                null
            }
            if (tamilDay != null) {
                setText(R.id.widget_tamil_day_number, tamilDay)
                setViewVisibility(R.id.widget_tamil_day_number, View.VISIBLE)
            } else {
                setViewVisibility(R.id.widget_tamil_day_number, View.GONE)
            }
            setTextSize(R.id.day_monthly_number_id, context.getWidgetFontSize() - 3f)
            if (day.isToday) {
                setTextColor(R.id.day_monthly_number_id, textColor.getContrastColor())
                setTextColor(R.id.widget_tamil_day_number, textColor.getContrastColor())
                setViewVisibility(R.id.day_monthly_number_background, View.VISIBLE)
                setInt(R.id.day_monthly_number_background, "setColorFilter", textColor)
            } else {
                setTextColor(R.id.day_monthly_number_id, textColor)
                setTextColor(R.id.widget_tamil_day_number, textColor)
                setViewVisibility(R.id.day_monthly_number_background, View.GONE)
            }
        }
        views.addView(id, newRemoteView)
    }

    private val monthlyCalendar = object : MonthlyCalendar {
        override fun updateMonthlyCalendar(context: Context, month: String, days: ArrayList<DayMonthly>, checkedEvents: Boolean, currTargetDate: DateTime) {
            val largerFontSize = context.getWidgetFontSize() + 3f
            val textColor = context.config.widgetTextColor
            val showGrid = context.config.showGrid
            val resources = context.resources

            val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
            appWidgetManager.getAppWidgetIds(getComponentName(context)).forEach {
                val layoutId = if (showGrid) R.layout.fragment_month_widget_grid else R.layout.fragment_month_widget

                val views = RemoteViews(context.packageName, layoutId)
                val tamilMonth = runCatching {
                    val lastInMonth = days.lastOrNull { it.isThisMonth }
                    lastInMonth?.let { TamilFormatter.parseDayCode(it.code) }?.let { d ->
                        val city = CityRepository.getSelectedCity(context)
                        val td = TamilPackRepository(context).getDayInfo(d, city).tamilDate
                        org.fossify.calendar.tamil.ui.YaazhLabels.pickCompact(context, td.month.ta, td.month.en)
                    }
                }.getOrNull()
                val headerMonth = if (!tamilMonth.isNullOrBlank()) "$tamilMonth • $month" else month
                views.setText(R.id.top_value, headerMonth)

                val cfgBg = context.config.widgetBgColor
                val untouchedWhite = (cfgBg and RGB_COLOR_MASK) == RGB_COLOR_MASK
                if (untouchedWhite) {
                    val style = YaazhWidgetStyleHelper.resolveForTextColor(context, textColor)
                    YaazhWidgetStyleHelper.applyCardBackground(views, R.id.widget_month_background, style)
                    views.setTextColor(R.id.top_value, style.titleColor)
                } else {
                    views.applyColorFilter(R.id.widget_month_background, cfgBg)
                    views.setTextColor(R.id.top_value, textColor)
                }
                views.setTextSize(R.id.top_value, largerFontSize)

                var bmp = resources.getColoredBitmap(org.fossify.commons.R.drawable.ic_chevron_left_vector, textColor)
                views.setImageViewBitmap(R.id.top_left_arrow, bmp)

                bmp = resources.getColoredBitmap(org.fossify.commons.R.drawable.ic_chevron_right_vector, textColor)
                views.setImageViewBitmap(R.id.top_right_arrow, bmp)

                bmp = resources.getColoredBitmap(R.drawable.ic_today_vector, textColor)
                views.setImageViewBitmap(R.id.top_go_to_today, bmp)

                bmp = resources.getColoredBitmap(org.fossify.commons.R.drawable.ic_plus_vector, textColor)
                views.setImageViewBitmap(R.id.top_new_event, bmp)

                val shouldGoToTodayBeVisible = currTargetDate.withTime(0, 0, 0, 0) != DateTime.now().withDayOfMonth(1).withTime(0, 0, 0, 0)
                views.setVisibleIf(R.id.top_go_to_today, shouldGoToTodayBeVisible)

                updateDayLabels(context, views, resources, textColor)
                updateDays(context, views, days)
                setupIntent(context, views, PREV, R.id.top_left_arrow)
                setupIntent(context, views, NEXT, R.id.top_right_arrow)
                setupIntent(context, views, GO_TO_TODAY, R.id.top_go_to_today)
                setupIntent(context, views, NEW_EVENT, R.id.top_new_event)

                val monthCode = days.firstOrNull { it.code.substring(6) == "01" }?.code ?: Formatter.getTodayCode()
                setupAppOpenIntent(context, views, R.id.top_value, monthCode)

                try {
                    appWidgetManager.updateAppWidget(it, views)
                } catch (ignored: RuntimeException) {
                }
            }
        }
    }

    private fun updateDayLabels(context: Context, views: RemoteViews, resources: Resources, textColor: Int) {
        val config = context.config
        val firstDayOfWeek = config.firstDayOfWeek
        val smallerFontSize = context.getWidgetFontSize()
        val packageName = context.packageName
        val letters = context.resources.getStringArray(org.fossify.commons.R.array.week_days_short)

        for (i in 0..6) {
            val id = resources.getIdentifier("label_$i", "id", packageName)
            val dayTextColor = if (context.config.highlightWeekends && context.isWeekendIndex(i)) {
                context.config.highlightWeekendsColor
            } else {
                textColor
            }

            views.setTextColor(id, dayTextColor)
            views.setTextSize(id, smallerFontSize)

            var index = i
            if (firstDayOfWeek != DateTimeConstants.MONDAY) {
                index = (index + firstDayOfWeek - 1) % 7
            }

            views.setText(id, letters[index])
        }
    }
}
