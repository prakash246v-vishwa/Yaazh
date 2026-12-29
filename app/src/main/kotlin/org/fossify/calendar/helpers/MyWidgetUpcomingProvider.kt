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
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.ui.YaazhArtworkHelper
import org.fossify.calendar.tamil.ui.YaazhEventCategoryIcons
import org.fossify.calendar.tamil.ui.YaazhEventTitleFormatter
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhOccasionArtworkRegistry
import org.fossify.commons.extensions.getColoredBitmap
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.Days
import org.joda.time.LocalDate

/**
 * Upcoming personal reminders widget styled with YAAZH Heritage cards,
 * category cutout icons, deduplicated upcoming occurrences, and countdown badges.
 */
class MyWidgetUpcomingProvider : AppWidgetProvider() {
    private val newEventAction = "org.fossify.calendar.widget.UPCOMING_NEW_EVENT"

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        refresh(context)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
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
        allUpcoming: List<Event>,
        widgetId: Int,
    ): RemoteViews {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val count = prefs.getInt(KEY_COUNT + widgetId, context.config.widgetUpcomingCount)
            .coerceIn(1, MAX_ROWS)
        val categoryFilter = prefs.getString(KEY_CATEGORIES + widgetId, context.config.widgetUpcomingCategories)
            .orEmpty()
            .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val bgMode = prefs.getInt(KEY_BG + widgetId, 0)
        val explicitGlass = when (bgMode) {
            1 -> WIDGET_GLASS_FROST
            2 -> WIDGET_GLASS_EMERALD
            3 -> WIDGET_GLASS_SMOKE
            4 -> WIDGET_GLASS_CREAM
            else -> null
        }
        val style = YaazhWidgetStyleHelper.resolve(context, explicitGlass)
        val upcoming = if (categoryFilter.isEmpty()) {
            allUpcoming
        } else {
            allUpcoming.filter { it.yaazhEventType in categoryFilter }
        }.take(count)

        val today = LocalDate.now()
        val todayTamilSub = runCatching {
            val td = TamilPackRepository(context).getDayInfo(today, CityRepository.getSelectedCity(context)).tamilDate
            val m = YaazhLabels.pickCompact(context, td.month.ta, td.month.en)
            "$m ${td.dayOfMonth} • ${YaazhLabels.pickCompact(context, td.weekday.ta, td.weekday.en)}"
        }.getOrDefault("")

        return RemoteViews(context.packageName, R.layout.widget_upcoming_reminders).apply {
            YaazhWidgetStyleHelper.applyCardBackground(this, R.id.widget_upcoming_background, style)
            setTextColor(R.id.widget_upcoming_title, style.titleColor)
            setTextViewText(
                R.id.widget_upcoming_title,
                YaazhLabels.pickCompact(context, "வரவிருக்கும் நினைவூட்டல்கள்", "Upcoming Reminders")
            )
            setTextColor(R.id.widget_upcoming_subtitle, style.mutedTextColor)
            setTextViewText(R.id.widget_upcoming_subtitle, todayTamilSub)
            setViewVisibility(
                R.id.widget_upcoming_subtitle,
                if (todayTamilSub.isNotBlank()) View.VISIBLE else View.GONE
            )
            setInt(R.id.widget_upcoming_add, "setBackgroundResource", style.badgeBgDrawableRes)
            runCatching {
                setImageViewBitmap(
                    R.id.widget_upcoming_add,
                    context.resources.getColoredBitmap(
                        org.fossify.commons.R.drawable.ic_plus_vector, style.badgeTextColor
                    )
                )
            }
            setupNewEventIntent(context, this)
            setupOpenIntent(context, this)

            val rowContainerIds = intArrayOf(
                R.id.widget_upcoming_row_1, R.id.widget_upcoming_row_2, R.id.widget_upcoming_row_3,
                R.id.widget_upcoming_row_4, R.id.widget_upcoming_row_5
            )
            val iconIds = intArrayOf(
                R.id.widget_upcoming_icon_1, R.id.widget_upcoming_icon_2, R.id.widget_upcoming_icon_3,
                R.id.widget_upcoming_icon_4, R.id.widget_upcoming_icon_5
            )
            val textIds = intArrayOf(
                R.id.widget_upcoming_1, R.id.widget_upcoming_2, R.id.widget_upcoming_3,
                R.id.widget_upcoming_4, R.id.widget_upcoming_5
            )
            val badgeIds = intArrayOf(
                R.id.widget_upcoming_badge_1, R.id.widget_upcoming_badge_2, R.id.widget_upcoming_badge_3,
                R.id.widget_upcoming_badge_4, R.id.widget_upcoming_badge_5
            )
            if (upcoming.isEmpty()) {
                setTextColor(R.id.widget_upcoming_empty, style.mutedTextColor)
                setTextViewText(
                    R.id.widget_upcoming_empty,
                    YaazhLabels.pickCompact(
                        context,
                        "வரவிருக்கும் நினைவூட்டல்கள் இல்லை",
                        "No upcoming reminders"
                    )
                )
                setViewVisibility(R.id.widget_upcoming_empty, View.VISIBLE)
                rowContainerIds.forEach { setViewVisibility(it, View.GONE) }
            } else {
                setViewVisibility(R.id.widget_upcoming_empty, View.GONE)
                rowContainerIds.forEachIndexed { index, containerId ->
                    val event = upcoming.getOrNull(index)
                    if (event == null) {
                        setViewVisibility(containerId, View.GONE)
                    } else {
                        bindUpcomingEventRow(
                            context = context,
                            views = this,
                            today = today,
                            event = event,
                            containerId = containerId,
                            iconId = iconIds[index],
                            textId = textIds[index],
                            badgeId = badgeIds[index],
                            style = style
                        )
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
         * Fetches chronological future occurrences with holiday calendars excluded,
         * keeping only the single nearest occurrence per recurring event series or
         * normalized display title so birthdays do not repeat 365+ days down the list.
         */
        internal fun fetchUpcomingEvents(context: Context): List<Event> {
            val nowSec = getNowSeconds()
            val toSec = nowSec + UPCOMING_WINDOW_DAYS * SECONDS_PER_DAY
            val hiddenIds = GoogleHolidayCalendarClassifier.hiddenCalendarIds(
                context.eventsHelper.getCalendarsSync()
            )
            var upcoming: List<Event> = emptyList()
            context.eventsHelper.getEventsSync(nowSec, toSec, -1L, true, "") { events ->
                upcoming = events
                    .asSequence()
                    .filter { !it.isTask() && it.calendarId !in hiddenIds }
                    .sortedBy { it.startTS }
                    .distinctBy { event ->
                        YaazhEventTitleFormatter.displayTitle(context, event).trim().lowercase()
                    }
                    .distinctBy { event ->
                        val normTitle = YaazhEventTitleFormatter.displayTitle(context, event).trim().lowercase()
                        val seriesId = event.id?.takeIf { it > 0L }?.toString()
                        seriesId ?: normTitle
                    }
                    .distinctBy { event ->
                        val normTitle = YaazhEventTitleFormatter.displayTitle(context, event).trim().lowercase()
                        val dayCode = Formatter.getDayCodeFromTS(event.startTS)
                        normTitle to dayCode
                    }
                    .take(FETCH_LIMIT)
                    .toList()
            }
            return upcoming
        }

        private const val TAG = "YaazhWidgetUpcoming"
        private const val OPEN_INTENT_ID_VALUE = 73
        private const val MAX_ROWS = 5
        private const val FETCH_LIMIT = 50
        private const val UPCOMING_WINDOW_DAYS = 364
        private const val SECONDS_PER_DAY = 86400L
        private const val PREFS_NAME = "yaazh_widget_upcoming"
        private const val KEY_COUNT = "count_"
        private const val KEY_CATEGORIES = "categories_"
        private const val KEY_BG = "bg_"
    }
}

@Suppress("LongParameterList")
private fun bindUpcomingEventRow(
    context: Context,
    views: RemoteViews,
    today: LocalDate,
    event: Event,
    containerId: Int,
    iconId: Int,
    textId: Int,
    badgeId: Int,
    style: YaazhWidgetStyleHelper.WidgetStyle,
) {
    val eventDate = Formatter.getDateTimeFromTS(event.startTS).toLocalDate()
    val daysLeft = Days.daysBetween(today, eventDate).days
    val whenLabel = YaazhLabels.countdownLabel(context, daysLeft)
    val rawTitle = YaazhEventTitleFormatter.displayTitle(context, event)
    val title = rawTitle.ifBlank {
        YaazhEventCategoryIcons.contentDescriptionForType(context, event.yaazhEventType)
    }
    val monthShort = YaazhLabels.gregorianMonth(context, eventDate.monthOfYear)
    val fallbackIcon = YaazhEventCategoryIcons.iconResForType(event.yaazhEventType).takeIf { it != 0 }
        ?: YaazhOccasionArtworkRegistry.resolveForEventOrNull(event.title, event.importId)?.illustrationRes
        ?: R.drawable.art_yaazh_bell

    val scaleFactor = context.config.widgetTextScalePercent / 100f
    views.setInt(containerId, "setBackgroundResource", style.innerCardDrawableRes)
    views.setTextColor(textId, style.primaryTextColor)
    views.setTextViewText(textId, "$title\n$monthShort ${eventDate.dayOfMonth}")
    views.setFloat(textId, "setTextSize", 13f * scaleFactor)
    views.setInt(textId, "setMaxLines", 2)
    views.setInt(badgeId, "setBackgroundResource", style.badgeBgDrawableRes)
    views.setTextColor(badgeId, style.badgeTextColor)
    views.setTextViewText(badgeId, whenLabel)

    val bmp = YaazhArtworkHelper.getPersonalEventBitmap(
        context, event.yaazhEventType, event.title, fallbackIcon
    )
    if (bmp != null) {
        views.setImageViewBitmap(iconId, bmp)
    } else {
        views.setImageViewResource(iconId, fallbackIcon)
    }
    views.setViewVisibility(containerId, View.VISIBLE)
}
