package org.fossify.calendar.helpers

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import org.fossify.calendar.R
import org.fossify.calendar.activities.SplashActivity
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.launchNewEventOrTaskActivity
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.tamil.ui.YaazhEventTitleFormatter
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getColoredBitmap
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.Days
import org.joda.time.LocalDate

class MyWidgetUpcomingProvider : AppWidgetProvider() {
        private val NEW_EVENT_ACTION = "org.fossify.calendar.widget.UPCOMING_NEW_EVENT"

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        val nowSec = Formatter.getNowSeconds()
        val toSec = nowSec + UPCOMING_WINDOW_DAYS * SECONDS_PER_DAY
        context.eventsHelper.getEvents(nowSec.toLong(), toSec.toLong()) { events ->
            ensureBackgroundThread {
                try {
                    val hiddenIds = GoogleHolidayCalendarClassifier.hiddenCalendarIds(
                        context.eventsHelper.getCalendarsSync()
                    )
                    val upcoming = events
                        .asSequence()
                        .filter { !it.isTask() && it.calendarId !in hiddenIds }
                        .sortedBy { it.startTS }
                        .distinctBy { it.id to it.startTS }
                        .take(MAX_ROWS)
                        .toList()
                    val textColor = context.config.widgetTextColor
                    val today = LocalDate.now()

                    appWidgetManager.getAppWidgetIds(getComponentName(context)).forEach { widgetId ->
                        val views = RemoteViews(context.packageName, R.layout.widget_upcoming_reminders).apply {
                            applyColorFilter(R.id.widget_upcoming_background, context.config.widgetBgColor)
                            setTextColor(R.id.widget_upcoming_title, textColor)
                            setTextViewText(
                                R.id.widget_upcoming_title,
                                YaazhLabels.pickCompact(
                                    context, "வரவிருக்கும் நினைவூட்டல்கள்", "Upcoming Reminders"
                                )
                            )
                            setImageViewBitmap(
                                R.id.widget_upcoming_add,
                                context.resources.getColoredBitmap(
                                    org.fossify.commons.R.drawable.ic_plus_vector, textColor
                                )
                            )
                            setupNewEventIntent(context, this)
                            setupOpenIntent(context, this)

                            val rowIds = intArrayOf(
                                R.id.widget_upcoming_1, R.id.widget_upcoming_2, R.id.widget_upcoming_3,
                                R.id.widget_upcoming_4, R.id.widget_upcoming_5
                            )
                            rowIds.forEachIndexed { index, rowId ->
                                val event = upcoming.getOrNull(index)
                                if (event == null) {
                                    setViewVisibility(rowId, View.GONE)
                                } else {
                                    val eventDate = Formatter.getDateTimeFromTS(event.startTS).toLocalDate()
                                    val daysLeft = Days.daysBetween(today, eventDate).days
                                    val whenLabel = when {
                                        daysLeft <= 0 -> YaazhLabels.pickCompact(context, "இன்று", "Today")
                                        daysLeft == 1 -> YaazhLabels.pickCompact(context, "நாளை", "Tomorrow")
                                        else -> YaazhLabels.pickCompact(
                                            context, "இன்னும் $daysLeft நாள்", "$daysLeft days left"
                                        )
                                    }
                                    val title = YaazhEventTitleFormatter.displayTitle(context, event)
                                    setTextColor(rowId, textColor)
                                    setTextViewText(rowId, "$title • $whenLabel")
                                    setViewVisibility(rowId, View.VISIBLE)
                                }
                            }
                            appWidgetManager.updateAppWidget(widgetId, this)
                        }
                        appWidgetManager.updateAppWidget(widgetId, views)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == NEW_EVENT_ACTION) {
            context.launchNewEventOrTaskActivity()
        } else {
            super.onReceive(context, intent)
        }
    }

    private fun getComponentName(context: Context) = ComponentName(context, MyWidgetUpcomingProvider::class.java)

    private fun setupNewEventIntent(context: Context, views: RemoteViews) {
        Intent(context, MyWidgetUpcomingProvider::class.java).apply {
            action = NEW_EVENT_ACTION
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
        private const val OPEN_INTENT_ID_VALUE = 73

        private const val MAX_ROWS = 5
        private const val UPCOMING_WINDOW_DAYS = 180
        private const val SECONDS_PER_DAY = 86400L
    }
}
