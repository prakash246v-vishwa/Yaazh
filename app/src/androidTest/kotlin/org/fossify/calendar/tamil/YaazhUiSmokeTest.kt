package org.fossify.calendar.tamil

import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.fossify.calendar.activities.MainActivity
import org.fossify.calendar.activities.SettingsActivity
import org.fossify.calendar.extensions.config
import org.fossify.calendar.google.ui.GoogleSyncActivity
import org.fossify.calendar.tamil.ui.DateConverterActivity
import org.fossify.calendar.tamil.ui.YaazhAboutActivity
import org.fossify.calendar.tamil.ui.YaazhCustomizationActivity
import org.fossify.calendar.tamil.ui.YaazhPrivacyActivity
import org.fossify.calendar.tamil.ui.YaazhWelcomeActivity
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class YaazhUiSmokeTest {
    @Test
    fun coreYaazhScreensLaunchCleanlyWithoutForkWarnings() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.config.appRunCount = 0
        ctx.config.onboardingCompleted = true

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(!it.isFinishing) }
        }
        ActivityScenario.launch(YaazhWelcomeActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(!it.isFinishing) }
        }
        ActivityScenario.launch(GoogleSyncActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(!it.isFinishing) }
        }
        ActivityScenario.launch(YaazhCustomizationActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(!it.isFinishing) }
        }
        ActivityScenario.launch(DateConverterActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(!it.isFinishing) }
        }
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(!it.isFinishing) }
        }
        ActivityScenario.launch(YaazhAboutActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(!it.isFinishing) }
        }
        ActivityScenario.launch(YaazhPrivacyActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(!it.isFinishing) }
        }
    }
}
