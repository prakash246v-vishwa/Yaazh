package org.fossify.calendar.tamil.ui

import android.os.Bundle
import org.fossify.calendar.BuildConfig
import org.fossify.calendar.R
import org.fossify.calendar.activities.SimpleActivity
import org.fossify.calendar.databinding.ActivityYaazhInfoBinding
import org.fossify.commons.extensions.viewBinding

class YaazhPrivacyActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityYaazhInfoBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        supportActionBar?.hide()

        val palette = YaazhThemeHelper.getPalette(this)
        binding.infoRoot.setBackgroundColor(palette.backgroundColor)
        YaazhThemeHelper.styleCard(binding.infoBodyCard, palette)
        binding.infoToolbarTitle.text = getString(R.string.yaazh_privacy_title)
        binding.infoHeading.text = getString(R.string.yaazh_privacy_title)
        binding.infoVersion.text = "v${BuildConfig.VERSION_NAME} • Offline-First"
        binding.infoBodyText.text = buildString {
            appendLine(getString(R.string.yaazh_privacy_summary))
            appendLine()
            appendLine("Minimal OAuth Scopes Used When You Connect Google:")
            appendLine("• calendar.calendarlist.readonly — read your Google calendar list")
            appendLine("• calendar.events — create, update & delete events on enabled calendars")
            appendLine()
            append(
                "You can revoke tokens and disconnect any Google account at any time in " +
                    "Settings -> Google Calendar Sync."
            )
        }
        binding.infoBackBtn.setOnClickListener { finish() }
    }
}
