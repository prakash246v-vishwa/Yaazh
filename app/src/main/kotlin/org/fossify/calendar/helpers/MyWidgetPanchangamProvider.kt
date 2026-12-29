@file:Suppress("MagicNumber")

package org.fossify.calendar.helpers

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import org.fossify.calendar.R
import org.fossify.calendar.activities.SplashActivity
import org.fossify.calendar.extensions.config
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhLiveTimeAdvisor
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.LocalDate

class MyWidgetPanchangamProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        ensureBackgroundThread {
            try {
                val today = LocalDate.now()
                val city = CityRepository.getSelectedCity(context)
                val info = TamilPackRepository(context).getDayInfo(today, city)
                val p = info.panchangam
                val use24h = context.config.use24HourFormat
                val style = YaazhWidgetStyleHelper.resolve(context)
                val liveChip = YaazhLiveTimeAdvisor.evaluate(context, p).compactChip
                val tithi = YaazhThemeHelper.formatBilingual(context, p.tithi.name)
                val paksha = YaazhThemeHelper.formatBilingual(context, p.paksha)
                val nakshatra = YaazhThemeHelper.formatBilingual(context, p.nakshatra.name)
                val sunrise = TamilFormatter.formatMinutesOfDay(p.sunriseMinutes, use24h)
                val sunset = TamilFormatter.formatMinutesOfDay(p.sunsetMinutes, use24h)

                appWidgetManager.getAppWidgetIds(getComponentName(context)).forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_panchangam).apply {
                        YaazhWidgetStyleHelper.applyCardBackground(this, R.id.widget_panchangam_background, style)
                        setInt(R.id.widget_panchangam_box_main, "setBackgroundResource", style.innerCardDrawableRes)
                        setInt(R.id.widget_panchangam_box_timings, "setBackgroundResource", style.innerCardDrawableRes)
                        setInt(R.id.widget_panchangam_live_chip, "setBackgroundResource", style.badgeBgDrawableRes)

                        setTextColor(R.id.widget_panchangam_title, style.titleColor)
                        setTextColor(R.id.widget_panchangam_live_chip, style.badgeTextColor)
                        setTextColor(R.id.widget_panchangam_tithi, style.primaryTextColor)
                        setTextColor(R.id.widget_panchangam_nakshatra, style.primaryTextColor)
                        setTextColor(R.id.widget_panchangam_sun, style.primaryTextColor)
                        setTextColor(R.id.widget_panchangam_rahu, style.goldTextColor)
                        setTextColor(R.id.widget_panchangam_yama_kuligai, style.mutedTextColor)

                        setTextViewText(
                            R.id.widget_panchangam_title,
                            YaazhLabels.pickCompact(context, "பஞ்சாங்கம்", "Panchangam")
                        )
                        setTextViewText(R.id.widget_panchangam_live_chip, liveChip)
                        setViewVisibility(
                            R.id.widget_panchangam_live_chip,
                            if (context.config.widgetShowLiveChip) android.view.View.VISIBLE else android.view.View.GONE
                        )
                        val scaleFactor = context.config.widgetTextScalePercent / 100f
                        setFloat(R.id.widget_panchangam_tithi, "setTextSize", 12f * scaleFactor)
                        setFloat(R.id.widget_panchangam_nakshatra, "setTextSize", 12f * scaleFactor)
                        setFloat(R.id.widget_panchangam_sun, "setTextSize", 12f * scaleFactor)
                        setFloat(R.id.widget_panchangam_rahu, "setTextSize", 12f * scaleFactor)
                        setTextViewText(
                            R.id.widget_panchangam_tithi,
                            "${YaazhLabels.pickCompact(context, "திதி", "Tithi")}: $paksha - $tithi"
                        )
                        val nakshatraLabel = YaazhLabels.pickCompact(context, "நட்சத்திரம்", "Nakshatra")
                        setTextViewText(
                            R.id.widget_panchangam_nakshatra,
                            "$nakshatraLabel: $nakshatra (P${p.nakshatraPadam})"
                        )
                        setTextViewText(R.id.widget_panchangam_sun, "☀ $sunrise – $sunset")
                        setTextViewText(
                            R.id.widget_panchangam_rahu,
                            "${YaazhLabels.pickCompact(context, "ராகு காலம்", "Rahu")}: " +
                                TamilFormatter.formatWindow(p.rahuKalam, use24h)
                        )
                        setTextViewText(
                            R.id.widget_panchangam_yama_kuligai,
                            "${YaazhLabels.pickCompact(context, "எமகண்டம்", "Yama")}: " +
                                "${TamilFormatter.formatWindow(p.yamagandam, use24h)} • " +
                                "${YaazhLabels.pickCompact(context, "குளிகை", "Kuligai")}: " +
                                TamilFormatter.formatWindow(p.kuligai, use24h)
                        )
                        setupOpenIntent(context, this, today)
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private fun getComponentName(context: Context) = ComponentName(context, MyWidgetPanchangamProvider::class.java)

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
            views.setOnClickPendingIntent(R.id.widget_panchangam_holder, pendingIntent)
        }
    }

    companion object {
        private const val OPEN_INTENT_ID_VALUE = 71
    }
}
