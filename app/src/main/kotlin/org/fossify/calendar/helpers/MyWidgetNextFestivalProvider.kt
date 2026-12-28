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
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.models.DayObservance
import org.fossify.calendar.tamil.models.ObservanceCategory
import org.fossify.calendar.tamil.ui.YaazhArtworkHelper
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhOccasionArtworkRegistry
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.Days
import org.joda.time.LocalDate

class MyWidgetNextFestivalProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        ensureBackgroundThread {
            try {
                val today = LocalDate.now()
                val city = CityRepository.getSelectedCity(context)
                val repo = TamilPackRepository(context)
                var nextFestival: Pair<LocalDate, DayObservance>? = null
                var nextViratham: Pair<LocalDate, DayObservance>? = null
                for (offset in 0..MAX_SCAN_DAYS) {
                    val date = today.plusDays(offset)
                    val info = repo.getDayInfo(date, city)
                    if (nextFestival == null) {
                        info.observances.firstOrNull {
                            it.isGovtHoliday || it.category == ObservanceCategory.FESTIVAL
                        }?.let { nextFestival = date to it }
                    }
                    if (nextViratham == null) {
                        info.observances.firstOrNull { it.virathamType != null }?.let { nextViratham = date to it }
                    }
                    if (nextFestival != null && nextViratham != null) break
                }
                val chosen = nextFestival ?: nextViratham
                val style = YaazhWidgetStyleHelper.resolve(context)

                appWidgetManager.getAppWidgetIds(getComponentName(context)).forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_next_festival).apply {
                        YaazhWidgetStyleHelper.applyCardBackground(
                            this, R.id.widget_next_festival_background, style
                        )
                        setInt(R.id.widget_next_festival_icon, "setBackgroundResource", style.innerCardDrawableRes)
                        setInt(R.id.widget_next_festival_countdown, "setBackgroundResource", style.badgeBgDrawableRes)
                        setTextColor(R.id.widget_next_festival_name, style.primaryTextColor)
                        setTextColor(R.id.widget_next_festival_date, style.goldTextColor)
                        setTextColor(R.id.widget_next_festival_countdown, style.badgeTextColor)
                        setTextColor(R.id.widget_next_festival_sub, style.mutedTextColor)

                        if (chosen != null) {
                            val (date, obs) = chosen
                            val info = repo.getDayInfo(date, city)
                            val iconRes = YaazhOccasionArtworkRegistry.resolve(obs).illustrationRes
                            val bmp = YaazhArtworkHelper.getOccasionBitmap(context, iconRes)
                            if (bmp != null) {
                                setImageViewBitmap(R.id.widget_next_festival_icon, bmp)
                            } else {
                                setImageViewResource(R.id.widget_next_festival_icon, iconRes)
                            }
                            setTextViewText(
                                R.id.widget_next_festival_name,
                                YaazhThemeHelper.formatBilingual(context, obs.title)
                            )
                            val monthLabel = YaazhLabels.gregorianMonth(context, date.monthOfYear)
                            val gregorian = "$monthLabel ${date.dayOfMonth}"
                            val tamilMonth = YaazhLabels.pickCompact(
                                context,
                                info.tamilDate.month.ta,
                                info.tamilDate.month.en
                            )
                            val tamil = "$tamilMonth ${info.tamilDate.dayOfMonth}"
                            setTextViewText(R.id.widget_next_festival_date, "$gregorian • $tamil")
                            val daysLeft = Days.daysBetween(today, date).days
                            setTextViewText(
                                R.id.widget_next_festival_countdown,
                                YaazhLabels.countdownLabel(context, daysLeft)
                            )
                            val viratham = nextViratham
                            if (viratham != null && viratham != chosen) {
                                val (vDate, vObs) = viratham
                                val vTitle = YaazhThemeHelper.formatBilingual(context, vObs.title)
                                val vMonth = YaazhLabels.gregorianMonth(context, vDate.monthOfYear)
                                val prefix = YaazhLabels.pickCompact(context, "அடுத்த விரதம்", "Next Viratham")
                                setTextViewText(
                                    R.id.widget_next_festival_sub,
                                    "$prefix: $vTitle ($vMonth ${vDate.dayOfMonth})"
                                )
                                setViewVisibility(R.id.widget_next_festival_sub, View.VISIBLE)
                            } else {
                                setViewVisibility(R.id.widget_next_festival_sub, View.GONE)
                            }
                            setupOpenIntent(context, this, date)
                        } else {
                            setImageViewResource(R.id.widget_next_festival_icon, R.drawable.art_yaazh_sun)
                            setTextViewText(
                                R.id.widget_next_festival_name,
                                YaazhLabels.pickCompact(context, "விரைவில்", "Coming Soon")
                            )
                            setTextViewText(R.id.widget_next_festival_date, "")
                            setTextViewText(R.id.widget_next_festival_countdown, "")
                            setViewVisibility(R.id.widget_next_festival_sub, View.GONE)
                            setupOpenIntent(context, this, today)
                        }
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private fun getComponentName(context: Context) = ComponentName(context, MyWidgetNextFestivalProvider::class.java)

    private fun setupOpenIntent(context: Context, views: RemoteViews, date: LocalDate) {
        Intent(context, SplashActivity::class.java).apply {
            putExtra(DAY_CODE, Formatter.getDayCodeFromDateTime(date.toDateTimeAtStartOfDay()))
            putExtra(VIEW_TO_OPEN, DAILY_VIEW)
            val pendingIntent = PendingIntent.getActivity(
                context,
                OPEN_INTENT_ID_VALUE,
                this,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_next_festival_holder, pendingIntent)
        }
    }

    companion object {
        private const val OPEN_INTENT_ID_VALUE = 72
        private const val MAX_SCAN_DAYS = 120
    }
}
