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
                val monthShort = today.toString("MMM")
                val tamilLabel = buildString {
                    append("${info.tamilDate.month.ta} ${info.tamilDate.dayOfMonth}")
                    val badge = info.observances.firstOrNull { it.virathamType != null }?.virathamType?.badgeSymbol
                    if (badge != null) {
                        append(" $badge")
                    }
                }

                appWidgetManager.getAppWidgetIds(getComponentName(context)).forEach { widgetId ->
                    RemoteViews(context.packageName, R.layout.widget_date).apply {
                        applyColorFilter(R.id.widget_date_background, context.config.widgetBgColor)
                        setTextColor(R.id.widget_date, context.config.widgetTextColor)
                        setTextColor(R.id.widget_month, context.config.widgetTextColor)
                        setTextViewText(R.id.widget_date, today.dayOfMonth.toString())
                        setTextViewText(R.id.widget_month, monthShort)
                        setTextViewText(R.id.widget_tamil_date, tamilLabel)

                        setupAppOpenIntent(context, this)
                        appWidgetManager.updateAppWidget(widgetId, this)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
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
