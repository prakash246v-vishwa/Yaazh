@file:Suppress("MagicNumber")

package org.fossify.calendar.helpers

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import org.fossify.calendar.R
import org.fossify.calendar.activities.SplashActivity
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.launchNewEventOrTaskActivity
import org.fossify.calendar.tamil.ui.YaazhEventTitleFormatter
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getColoredBitmap
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.Days
import org.joda.time.LocalDate

/**
 * Upcoming personal reminders widget.
 * Update path is deliberately synchronous (no nested async callbacks) and
 * always finishes its goAsync() token; any failure falls back to a
 * RemoteViews with the empty-state text so the widget is never blank.
 */
class MyWidgetUpcomingProvider : AppWidgetProvider() {
    private val newEventAction = "org.fossify.calendar.widget.UPCOMING_NEW_EVENT"

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        refresh(context)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        // Publish a readable state synchronously first so the widget is never
        // a blank rectangle, even if the async data refresh is delayed/killed.
        appWidgetIds.forEach { widgetId ->
            runCatching {
                appWidgetManager.updateAppWidget(widgetId, buildViews(context, emptyList(), widgetId))
            }.onFailure { error ->
                Log.w(TAG, "Initial widget publish failed: ${error.javaClass.simpleName}")
            }
        }
        refresh(context)
    }

    @Suppress("TooGenericExceptionCaught")
    private fun refresh(context: Context) {
        val pendingResult = goAsync()
        ensureBackgroundThread {
            try {
                updateWidgets(context)
            } catch (e: Exception) {
                Log.w(TAG, "Upcoming widget update failed: ${e.javaClass.simpleName}")
                runCatching { updateWithFallback(context) }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private fun updateWidgets(context: Context) {
        val upcoming = fetchUpcomingEvents(context)
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
        appWidgetManager.getAppWidgetIds(getComponentName(context)).forEach { widgetId ->
            val views = buildViews(context, upcoming, widgetId)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    private fun updateWithFallback(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
        appWidgetManager.getAppWidgetIds(getComponentName(context)).forEach { widgetId ->
            appWidgetManager.updateAppWidget(widgetId, buildViews(context, emptyList(), widgetId))
        }
    }

    private fun buildViews(
        context: Context,
        allUpcoming: List<org.fossify.calendar.models.Event>,
        widgetId: Int,
    ): RemoteViews {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val count = prefs.getInt(KEY_COUNT + widgetId, context.config.widgetUpcomingCount)
            .coerceIn(1, MAX_ROWS)
        val categoryFilter = prefs.getString(KEY_CATEGORIES + widgetId, context.config.widgetUpcomingCategories)
            .orEmpty()
            .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val bgMode = prefs.getInt(KEY_BG + widgetId, 0)
        val upcoming = if (categoryFilter.isEmpty()) {
            allUpcoming
        } else {
            allUpcoming.filter { it.yaazhEventType in categoryFilter }
        }.take(count)
        val bgColor = when (bgMode) {
            1 -> context.getColor(R.color.yaazh_emerald_dark)
            2 -> CREAM_WIDGET_BG
            3 -> android.graphics.Color.TRANSPARENT
            else -> context.config.widgetBgColor
        }
        val textColor = if (bgMode == 2) CREAM_WIDGET_TEXT else context.config.widgetTextColor
        val today = LocalDate.now()
        return RemoteViews(context.packageName, R.layout.widget_upcoming_reminders).apply {
            applyColorFilter(R.id.widget_upcoming_background, bgColor)
            setTextColor(R.id.widget_upcoming_title, textColor)
            setTextViewText(
                R.id.widget_upcoming_title,
                YaazhLabels.pickCompact(context, "வரவிருக்கும் நினைவூட்டல்கள்", "Upcoming Reminders")
            )
            runCatching {
                setImageViewBitmap(
                    R.id.widget_upcoming_add,
                    context.resources.getColoredBitmap(
                        org.fossify.commons.R.drawable.ic_plus_vector, textColor
                    )
                )
            }
            setupNewEventIntent(context, this)
            setupOpenIntent(context, this)

            val rowIds = intArrayOf(
                R.id.widget_upcoming_1, R.id.widget_upcoming_2, R.id.widget_upcoming_3,
                R.id.widget_upcoming_4, R.id.widget_upcoming_5
            )
            if (upcoming.isEmpty()) {
                setTextColor(R.id.widget_upcoming_empty, textColor)
                setTextViewText(
                    R.id.widget_upcoming_empty,
                    YaazhLabels.pickCompact(
                        context,
                        "வரவிருக்கும் நினைவூட்டல்கள் இல்லை",
                        "No upcoming reminders"
                    )
                )
                setViewVisibility(R.id.widget_upcoming_empty, View.VISIBLE)
                rowIds.forEach { setViewVisibility(it, View.GONE) }
            } else {
                setViewVisibility(R.id.widget_upcoming_empty, View.GONE)
                rowIds.forEachIndexed { index, rowId ->
                    val event = upcoming.getOrNull(index)
                    if (event == null) {
                        setViewVisibility(rowId, View.GONE)
                    } else {
                        val eventDate = Formatter.getDateTimeFromTS(event.startTS).toLocalDate()
                        val daysLeft = Days.daysBetween(today, eventDate).days
                        val whenLabel = YaazhLabels.countdownLabel(context, daysLeft)
                        val title = YaazhEventTitleFormatter.displayTitle(context, event)
                        setTextColor(rowId, textColor)
                        setTextViewText(rowId, "$title • $whenLabel")
                        setViewVisibility(rowId, View.VISIBLE)
                    }
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == newEventAction) {
            context.launchNewEventOrTaskActivity()
        } else {
            super.onReceive(context, intent)
        }
    }

    private fun getComponentName(context: Context) = ComponentName(context, MyWidgetUpcomingProvider::class.java)

    private fun setupNewEventIntent(context: Context, views: RemoteViews) {
        Intent(context, MyWidgetUpcomingProvider::class.java).apply {
            action = newEventAction
            val pendingIntent = PendingIntent.getBroadcast(
                context, 0, this, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_upcoming_add, pendingIntent)
        }
    }

    private fun setupOpenIntent(context: Context, views: RemoteViews) {
        Intent(context, SplashActivity::class.java).apply {
            val pendingIntent = PendingIntent.getActivity(
                context,
                OPEN_INTENT_ID_VALUE,
                this,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_upcoming_holder, pendingIntent)
        }
    }

    companion object {
        /**
         * Single source for the widget query: future occurrences (recurring events
         * already expanded by the events helper), holiday calendars excluded,
         * chronological order. Per-widget category/count filtering happens in
         * buildViews, so fetch generously (FETCH_LIMIT) before filtering.
         */
        internal fun fetchUpcomingEvents(context: Context): List<org.fossify.calendar.models.Event> {
            val nowSec = getNowSeconds()
            val toSec = nowSec + UPCOMING_WINDOW_DAYS * SECONDS_PER_DAY
            val hiddenIds = GoogleHolidayCalendarClassifier.hiddenCalendarIds(
                context.eventsHelper.getCalendarsSync()
            )
            var upcoming: List<org.fossify.calendar.models.Event> = emptyList()
            context.eventsHelper.getEventsSync(nowSec, toSec, -1L, true, "") { events ->
                upcoming = events
                    .asSequence()
                    .filter { !it.isTask() && it.calendarId !in hiddenIds }
                    .sortedBy { it.startTS }
                    .distinctBy { it.id to it.startTS }
                    .take(FETCH_LIMIT)
                    .toList()
            }
            return upcoming
        }

        private const val TAG = "YaazhWidgetUpcoming"
        private const val OPEN_INTENT_ID_VALUE = 73
        private const val MAX_ROWS = 5
        private const val FETCH_LIMIT = 50
        private const val UPCOMING_WINDOW_DAYS = 400
        private const val SECONDS_PER_DAY = 86400L
        private const val PREFS_NAME = "yaazh_widget_upcoming"
        private const val KEY_COUNT = "count_"
        private const val KEY_CATEGORIES = "categories_"
        private const val KEY_BG = "bg_"
        private const val CREAM_WIDGET_BG = 0xFFFFF7E0.toInt()
        private const val CREAM_WIDGET_TEXT = 0xFF2F2A26.toInt()
    }
}
