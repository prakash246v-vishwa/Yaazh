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
import android.view.View
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.models.ObservanceCategory
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhOccasionArtworkRegistry
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getLaunchIntent
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.LocalDate

class MyWidgetDateProvider : AppWidgetProvider() {
    private val OPEN_APP_INTENT_ID = 1

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        ensureBackgroundThread {
            try {
                val today = LocalDate.now()
                val city = CityRepository.getSelectedCity(context)
                val info = TamilPackRepository(context).getDayInfo(today, city)
                val monthShort = YaazhLabels.gregorianMonth(context, today.monthOfYear)
                val tamilMonthName = YaazhLabels.pickCompact(
                    context,
                    info.tamilDate.month.ta,
                    info.tamilDate.month.en
                )
                val tamilLabel = buildString {
                    append("$tamilMonthName ${info.tamilDate.dayOfMonth}")
                    val badge = info.observances.firstOrNull { it.virathamType != null }?.virathamType?.badgeSymbol
                    if (badge != null) {
                        append(" $badge")
                    }
                }

                appWidgetManager.getAppWidgetIds(getComponentName(context)).forEach { widgetId ->
                    RemoteViews(context.packageName, R.layout.widget_date).apply {
                        applyColorFilter(R.id.widget_date_background, context.config.widgetBgColor)
                        applyWidgetTextColors(this, context.config.widgetTextColor)
                        setTextViewText(R.id.widget_date, today.dayOfMonth.toString())
                        setTextViewText(R.id.widget_month, monthShort)
                        setTextViewText(R.id.widget_tamil_date, tamilLabel)
                        val specialObs = info.observances.firstOrNull { it.isGovtHoliday }
                            ?: info.observances.firstOrNull { it.category == ObservanceCategory.FESTIVAL }
                            ?: info.observances.firstOrNull { it.virathamType != null }
                        if (specialObs != null) {
                            setImageViewResource(
                                R.id.widget_special_icon,
                                YaazhOccasionArtworkRegistry.resolve(specialObs).illustrationRes
                            )
                            setTextViewText(
                                R.id.widget_special_name,
                                YaazhThemeHelper.formatBilingual(context, specialObs.title)
                            )
                            setViewVisibility(R.id.widget_special_row, View.VISIBLE)
                        } else {
                            setViewVisibility(R.id.widget_special_row, View.GONE)
                        }
                        val pInfo = info.panchangam
                        val tithiName = YaazhThemeHelper.formatBilingual(context, pInfo.tithi.name)
                        val nakName = YaazhThemeHelper.formatBilingual(context, pInfo.nakshatra.name)
                        val rahuTime = TamilFormatter.formatWindow(pInfo.rahuKalam, context.config.use24HourFormat)
                        setTextViewText(
                            R.id.widget_panchangam_line,
                            "${YaazhLabels.pickCompact(context, "திதி", "Tithi")} $tithiName • " +
                                "${YaazhLabels.pickCompact(context, "நட்சத்திரம்", "Nakshatra")} $nakName • " +
                                "${YaazhLabels.pickCompact(context, "ராகு", "Rahu")} $rahuTime"
                        )

                        setupAppOpenIntent(context, this)
                        appWidgetManager.updateAppWidget(widgetId, this)
                    }
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    fun applyWidgetTextColors(views: RemoteViews, textColor: Int) {
        val ids = listOf(
            R.id.widget_date,
            R.id.widget_month,
            R.id.widget_tamil_date,
            R.id.widget_special_name,
            R.id.widget_panchangam_line,
        )
        ids.forEach { views.setTextColor(it, textColor) }
    }

    private fun getComponentName(context: Context) = ComponentName(context, MyWidgetDateProvider::class.java)

    private fun setupAppOpenIntent(context: Context, views: RemoteViews) {
        (context.getLaunchIntent() ?: Intent(context, SplashActivity::class.java)).apply {
            val pendingIntent = PendingIntent.getActivity(
                context,
                OPEN_APP_INTENT_ID,
                this,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_date_holder, pendingIntent)
        }
    }
}
