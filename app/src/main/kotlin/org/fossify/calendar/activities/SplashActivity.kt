package org.fossify.calendar.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.getNewEventTimestampFromCode
import org.fossify.calendar.helpers.*
import org.fossify.calendar.tamil.ui.YaazhWelcomeActivity
import org.fossify.commons.extensions.isAutoTheme
import org.fossify.commons.extensions.isSystemInDarkMode
import org.fossify.commons.helpers.SIDELOADING_FALSE
import org.joda.time.DateTime

class SplashActivity : AppCompatActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(
            org.fossify.calendar.tamil.ui.YaazhLocaleHelper.wrapContext(newBase)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        config.appSideloadingStatus = SIDELOADING_FALSE
        if (isAutoTheme()) {
            val isDark = isSystemInDarkMode()
            val textRes = if (isDark) {
                org.fossify.commons.R.color.theme_dark_text_color
            } else {
                org.fossify.commons.R.color.theme_light_text_color
            }
            val bgRes = if (isDark) {
                org.fossify.commons.R.color.theme_dark_background_color
            } else {
                org.fossify.commons.R.color.theme_light_background_color
            }
            config.textColor = resources.getColor(textRes, theme)
            config.backgroundColor = resources.getColor(bgRes, theme)
        }
        initActivity()
    }

    private fun initActivity() {
        when {
            intent.extras?.containsKey(DAY_CODE) == true -> Intent(this, MainActivity::class.java).apply {
                putExtra(DAY_CODE, intent.getStringExtra(DAY_CODE))
                putExtra(VIEW_TO_OPEN, intent.getIntExtra(VIEW_TO_OPEN, LAST_VIEW))
                startActivity(this)
            }

            intent.extras?.containsKey(EVENT_ID) == true -> Intent(this, MainActivity::class.java).apply {
                putExtra(EVENT_ID, intent.getLongExtra(EVENT_ID, 0L))
                putExtra(EVENT_OCCURRENCE_TS, intent.getLongExtra(EVENT_OCCURRENCE_TS, 0L))
                putExtra(IS_TASK, intent.getBooleanExtra(IS_TASK, false))
                startActivity(this)
            }

            intent.action == SHORTCUT_NEW_EVENT -> {
                val dayCode = Formatter.getDayCodeFromDateTime(DateTime())
                Intent(this, EventActivity::class.java).apply {
                    putExtra(NEW_EVENT_START_TS, getNewEventTimestampFromCode(dayCode))
                    startActivity(this)
                }
            }

            intent.action == SHORTCUT_NEW_TASK -> {
                val dayCode = Formatter.getDayCodeFromDateTime(DateTime())
                Intent(this, TaskActivity::class.java).apply {
                    putExtra(NEW_EVENT_START_TS, getNewEventTimestampFromCode(dayCode))
                    startActivity(this)
                }
            }

            !config.onboardingCompleted -> startActivity(Intent(this, YaazhWelcomeActivity::class.java))
            else -> startActivity(Intent(this, MainActivity::class.java))
        }
        finish()
    }
}
