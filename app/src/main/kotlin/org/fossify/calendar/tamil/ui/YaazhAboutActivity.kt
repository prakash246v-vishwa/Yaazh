package org.fossify.calendar.tamil.ui

import android.os.Bundle
import org.fossify.calendar.BuildConfig
import org.fossify.calendar.R
import org.fossify.calendar.activities.SimpleActivity
import org.fossify.calendar.databinding.ActivityYaazhInfoBinding
import org.fossify.commons.extensions.viewBinding

class YaazhAboutActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityYaazhInfoBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        supportActionBar?.hide()

        val palette = YaazhThemeHelper.getPalette(this)
        binding.infoRoot.setBackgroundColor(palette.backgroundColor)
        YaazhThemeHelper.styleCard(binding.infoBodyCard, palette)
        binding.infoToolbarTitle.text = getString(org.fossify.commons.R.string.about)
        binding.infoHeading.text = getString(R.string.app_name)
        binding.infoVersion.text = "v${BuildConfig.VERSION_NAME} • GNU GPL-3.0"
        binding.infoBodyText.text = buildString {
            appendLine(getString(R.string.yaazh_about_summary))
            appendLine()
            appendLine(
                "• Calculation Engine: Offline Thirukanitha (Drik) with Lahiri Ayanamsa " +
                    "& Tamil Nadu Sunset Sankranti rule."
            )
            appendLine(
                "• Databases: Isolated events.db (personal events) and yaazh_tamil.db " +
                    "(Tamil Panchangam, festivals & OAuth state)."
            )
            appendLine("• Google Calendar Sync: Official Google OAuth 2.0 + Calendar API v3.")
            appendLine()
            appendLine("Source & GPL-3.0 Attribution:")
            appendLine("https://github.com/prakash246v-vishwa/Yaazh")
            append(getString(R.string.yaazh_attribution_notice))
        }
        binding.infoBackBtn.setOnClickListener { finish() }
    }
}
