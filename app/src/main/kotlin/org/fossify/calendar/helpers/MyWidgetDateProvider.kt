@file:Suppress("MagicNumber")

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
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.models.ObservanceCategory
import org.fossify.calendar.tamil.ui.YaazhArtworkHelper
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhLiveTimeAdvisor
import org.fossify.calendar.tamil.ui.YaazhOccasionArtworkRegistry
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.getLaunchIntent
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.LocalDate

class MyWidgetDateProvider : AppWidgetProvider() {
    private val openAppIntentId = 1

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        ensureBackgroundThread {
            try {
                val today = LocalDate.now()
                val city = CityRepository.getSelectedCity(context)
                val info = TamilPackRepository(context).getDayInfo(today, city)
                val style = YaazhWidgetStyleHelper.resolve(context)
                val monthShort = YaazhLabels.gregorianMonth(context, today.monthOfYear)
                val weekdayShort = YaazhThemeHelper.formatBilingual(context, info.tamilDate.weekday)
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
                        YaazhWidgetStyleHelper.applyCardBackground(this, R.id.widget_date_background, style)
                        setInt(R.id.widget_tamil_date, "setBackgroundResource", style.badgeBgDrawableRes)
                        setInt(R.id.widget_special_row, "setBackgroundResource", style.innerCardDrawableRes)
                        applyWidgetTextColors(this, style.primaryTextColor)
                        setTextColor(R.id.widget_tamil_date, style.badgeTextColor)
                        setTextColor(R.id.widget_panchangam_line, style.mutedTextColor)

                        setTextViewText(R.id.widget_date, today.dayOfMonth.toString())
                        setTextViewText(R.id.widget_month, "$monthShort • $weekdayShort")
                        setTextViewText(R.id.widget_tamil_date, tamilLabel)
                        setViewVisibility(
                            R.id.widget_tamil_date,
                            if (context.config.widgetShowTamilBadge) View.VISIBLE else View.GONE
                        )
                        val scaleFactor = context.config.widgetTextScalePercent / 100f
                        setFloat(R.id.widget_month, "setTextSize", 13f * scaleFactor)
                        setFloat(R.id.widget_panchangam_line, "setTextSize", 11.5f * scaleFactor)
                        val specialObs = info.observances.firstOrNull { it.isGovtHoliday }
                            ?: info.observances.firstOrNull { it.category == ObservanceCategory.FESTIVAL }
                            ?: info.observances.firstOrNull { it.virathamType != null }
                        if (specialObs != null) {
                            val iconRes = YaazhOccasionArtworkRegistry.resolve(specialObs).illustrationRes
                            val bmp = YaazhArtworkHelper.getOccasionBitmap(context, iconRes)
                            if (bmp != null) {
                                setImageViewBitmap(R.id.widget_special_icon, bmp)
                            } else {
                                setImageViewResource(R.id.widget_special_icon, iconRes)
                            }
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
                        val liveChip = YaazhLiveTimeAdvisor.evaluate(context, pInfo).compactChip
                        setTextViewText(
                            R.id.widget_panchangam_line,
                            "$liveChip • $tithiName • $nakName\n" +
                                "${YaazhLabels.pickCompact(context, "ராகு", "Rahu")} $rahuTime"
                        )
                        setViewVisibility(
                            R.id.widget_panchangam_line,
                            if (context.config.widgetShowLiveChip) View.VISIBLE else View.GONE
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
                openAppIntentId,
                this,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_date_holder, pendingIntent)
        }
    }
}
