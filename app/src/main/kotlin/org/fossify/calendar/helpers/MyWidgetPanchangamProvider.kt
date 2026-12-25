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
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.applyColorFilter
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
                val textColor = context.config.widgetTextColor
                val tithi = YaazhThemeHelper.formatBilingual(context, p.tithi.name)
                val paksha = YaazhThemeHelper.formatBilingual(context, p.paksha)
                val nakshatra = YaazhThemeHelper.formatBilingual(context, p.nakshatra.name)
                val sunrise = TamilFormatter.formatMinutesOfDay(p.sunriseMinutes, use24h)
                val sunset = TamilFormatter.formatMinutesOfDay(p.sunsetMinutes, use24h)

                appWidgetManager.getAppWidgetIds(getComponentName(context)).forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_panchangam).apply {
                        applyColorFilter(R.id.widget_panchangam_background, context.config.widgetBgColor)
                        setTextColor(R.id.widget_panchangam_title, textColor)
                        setTextColor(R.id.widget_panchangam_tithi, textColor)
                        setTextColor(R.id.widget_panchangam_nakshatra, textColor)
                        setTextColor(R.id.widget_panchangam_sun, textColor)
                        setTextColor(R.id.widget_panchangam_rahu, textColor)
                        setTextColor(R.id.widget_panchangam_yama_kuligai, textColor)

                        setTextViewText(
                            R.id.widget_panchangam_title,
                            YaazhLabels.pickCompact(context, "பஞ்சாங்கம்", "Panchangam")
                        )
                        setTextViewText(
                            R.id.widget_panchangam_tithi,
                            "${YaazhLabels.pickCompact(context, "திதி", "Tithi")}: $paksha - $tithi"
                        )
                        val nakshatraLabel = YaazhLabels.pickCompact(context, "நட்சத்திரம்", "Nakshatra")
                        setTextViewText(
                            R.id.widget_panchangam_nakshatra,
                            "$nakshatraLabel: $nakshatra (P${p.nakshatraPadam})"
                        )
                        setTextViewText(R.id.widget_panchangam_sun, "$sunrise – $sunset")
                        setTextViewText(
                            R.id.widget_panchangam_rahu,
                            "${YaazhLabels.pickCompact(context, "ராகு காலம்", "Rahu Kalam")}: " +
                                TamilFormatter.formatWindow(p.rahuKalam, use24h)
                        )
                        setTextViewText(
                            R.id.widget_panchangam_yama_kuligai,
                            "${YaazhLabels.pickCompact(context, "எமகண்டம்", "Yamagandam")}: " +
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
