package org.fossify.calendar

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.hasDummyAlarm
import org.fossify.calendar.google.GoogleSyncWorker
import org.fossify.calendar.helpers.THEME_MODE_LIGHT
import org.fossify.calendar.jobs.AppStartupWorker
import org.fossify.calendar.tamil.ui.YaazhCrashLogger
import org.fossify.calendar.tamil.ui.YaazhLocaleHelper
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.FossifyApp

class App : FossifyApp() {
    override fun onCreate() {
        YaazhCrashLogger.install(this)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        initializeYaazhHeritageDefaults()
        super.onCreate()
        YaazhLocaleHelper.applyAppLocale(this)
        if (!hasDummyAlarm()) {
            AppStartupWorker.start(this)
        }
        if (config.googleSyncEnabled) {
            GoogleSyncWorker.ensurePeriodicScheduled(this)
        }
        org.fossify.commons.helpers.ensureBackgroundThread {
            org.fossify.calendar.buddy.BuddyReminderScheduler.rescheduleAll(this)
        }
        org.fossify.calendar.buddy.BuddyOverlayService.sync(this)
    }

    private fun initializeYaazhHeritageDefaults() {
        val cfg = config
        cfg.yaazhThemeMode = THEME_MODE_LIGHT
        if (!cfg.yaazhThemeInitialized) {
            cfg.primaryColor = ContextCompat.getColor(this, R.color.yaazh_emerald_primary)
            cfg.accentColor = ContextCompat.getColor(this, R.color.yaazh_antique_gold)
            cfg.backgroundColor = ContextCompat.getColor(this, R.color.yaazh_warm_cream)
            cfg.textColor = ContextCompat.getColor(this, R.color.yaazh_text_primary)
            cfg.appIconColor = ContextCompat.getColor(this, R.color.yaazh_emerald_primary)
            cfg.widgetBgColor = ContextCompat.getColor(this, R.color.yaazh_warm_cream_card)
            cfg.widgetTextColor = ContextCompat.getColor(this, R.color.yaazh_text_primary)
            cfg.highlightWeekends = true
            cfg.highlightWeekendsColor = ContextCompat.getColor(this, R.color.yaazh_festival_crimson)
            cfg.yaazhThemeInitialized = true
        } else if (YaazhThemeHelper.relativeLuminance(cfg.backgroundColor) < DARK_BG_LUMINANCE_THRESHOLD) {
            YaazhThemeHelper.applyPresetToFossifyTheme(this, cfg.heritageBgPreset)
        }
    }

    companion object {
        private const val DARK_BG_LUMINANCE_THRESHOLD = 0.35
    }
}
