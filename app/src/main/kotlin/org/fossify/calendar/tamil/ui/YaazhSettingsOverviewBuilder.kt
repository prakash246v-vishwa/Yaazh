package org.fossify.calendar.tamil.ui

import android.content.Intent
import android.graphics.Typeface
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.fossify.calendar.BuildConfig
import org.fossify.calendar.R
import org.fossify.calendar.activities.SettingsActivity
import org.fossify.calendar.databinding.ActivitySettingsBinding
import org.fossify.calendar.extensions.config
import org.fossify.calendar.google.ui.GoogleSyncActivity
import org.fossify.calendar.tamil.data.YaazhDatabase
import org.fossify.commons.helpers.ensureBackgroundThread

internal object YaazhSettingsOverviewBuilder {
    private const val CARD_PAD_H_DP = 14
    private const val CARD_PAD_V_DP = 12
    private const val CARD_CORNER_DP = 12f
    private const val ICON_SIZE_DP = 24
    private const val TEXT_START_MARGIN_DP = 12
    private const val TITLE_SP = 14f
    private const val SUBTITLE_SP = 12f
    private const val CHEVRON_SP = 18f

    data class Entry(
        val iconRes: Int,
        val title: String,
        val subtitle: String,
        val action: () -> Unit,
    )

    fun populate(
        activity: SettingsActivity,
        binding: ActivitySettingsBinding,
        languageSummary: String,
    ) {
        val container = binding.settingsScreen9Container
        val palette = YaazhThemeHelper.getPalette(activity)
        binding.settingsCoordinator.setBackgroundColor(palette.backgroundColor)
        container.removeAllViews()

        val unifiedCard = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            YaazhThemeHelper.styleCard(this, palette, CARD_CORNER_DP)
        }
        container.addView(unifiedCard)

        val entries = buildEntries(activity, binding, languageSummary)
        val density = activity.resources.displayMetrics.density
        val dividerColor = palette.borderColor
        var googleSubView: TextView? = null
        entries.forEachIndexed { idx, entry ->
            val (rowView, subView) = buildRow(activity, entry, palette, density)
            if (idx == 1) {
                googleSubView = subView
            }
            unifiedCard.addView(rowView)
            if (idx < entries.lastIndex) {
                unifiedCard.addView(
                    android.view.View(activity).apply {
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
                        setBackgroundColor(dividerColor)
                    }
                )
            }
        }

        ensureBackgroundThread {
            val count = YaazhDatabase.getInstance(activity.applicationContext)
                .googleAccountDao()
                .getConnected()
                .size
            if (count > 0) {
                activity.runOnUiThread {
                    googleSubView?.text = YaazhLabels.pickCompact(
                activity,
                "$count Google கணக்கு இணைக்கப்பட்டுள்ளது",
                "$count Google account(s) connected"
            )
                }
            }
        }
    }

    private fun buildEntries(
        activity: SettingsActivity,
        binding: ActivitySettingsBinding,
        languageSummary: String,
    ): List<Entry> = listOf(
        Entry(
            R.drawable.ic_globe_vector,
            YaazhLabels.pickSettings(activity, "காலண்டர் மொழி", "Calendar Language"),
            languageSummary
        ) {
            binding.settingsYaazhLangModeHolder.performClick()
        },
        Entry(
            R.drawable.ic_calendar_vector,
            YaazhLabels.pickSettings(activity, "காலண்டர் இணைப்பு", "Google Calendar Sync"),
            YaazhLabels.pickSettings(activity, "Google & CalDAV", "In-app Google OAuth & CalDAV")
        ) {
            activity.startActivity(Intent(activity, GoogleSyncActivity::class.java))
        },
        Entry(
            R.drawable.ic_bell_outline_vector,
            YaazhLabels.pickSettings(activity, "அறிவிப்புகள்", "Notifications & Alarms"),
            YaazhLabels.pickSettings(activity, "நினைவூட்டல்கள் & அலாரம்", "Reminders & Viratham alerts")
        ) {
            binding.settingsNestedScrollview.smoothScrollTo(0, binding.settingsRemindersLabel.top)
        },
        Entry(
            R.drawable.ic_color_outline_vector,
            YaazhLabels.pickSettings(activity, "தோற்றம் & அளவுகள்", "Appearance & Sliders"),
            YaazhLabels.pickSettings(activity, "தீம், தேதி பெட்டி & அளவுகள்", "Themes, Date Box & Sizes")
        ) {
            activity.startActivity(Intent(activity, YaazhCustomizationActivity::class.java))
        },
        Entry(
            R.drawable.ic_event_available_vector,
            YaazhLabels.pickSettings(activity, "தரவு சேமிப்பு", "Backup & Restore"),
            YaazhLabels.pickSettings(activity, "தரவு மேலாண்மை", "Export & Auto Backup")
        ) {
            binding.settingsNestedScrollview.smoothScrollTo(0, binding.settingsBackupsLabel.top)
        },
        Entry(
            R.drawable.ic_today_vector,
            YaazhLabels.pickSettings(activity, "விட்ஜெட்டுகள்", "Home Widgets"),
            YaazhLabels.pickSettings(activity, "முகப்புத் திரை விட்ஜெட்டுகள்", "OriginOS Glass Widgets")
        ) {
            binding.settingsNestedScrollview.smoothScrollTo(0, binding.settingsWidgetsLabel.top)
        },
        Entry(
            R.drawable.ic_lock_outline_vector,
            YaazhLabels.pickSettings(activity, "தனியுரிமை", "Privacy"),
            YaazhLabels.pickSettings(activity, "தரவு பாதுகாப்பு", "Offline-first Data Privacy")
        ) {
            activity.startActivity(Intent(activity, YaazhPrivacyActivity::class.java))
        },
        Entry(
            R.drawable.ic_bell_outline_vector,
            YaazhLabels.pickSettings(activity, "கண்டறியும் பதிவு", "Diagnostic & Crash Log"),
            YaazhLabels.pickSettings(activity, "பிழை விவரம் பார் / நகலெடு", "Inspect or copy crash log")
        ) {
            YaazhCrashLogger.showDialog(activity)
        },
        Entry(
            org.fossify.commons.R.drawable.ic_info_vector,
            YaazhLabels.pickSettings(activity, "செயலி பற்றி", "About App"),
            "v${BuildConfig.VERSION_NAME} • GNU GPL-3.0"
        ) {
            activity.startActivity(Intent(activity, YaazhAboutActivity::class.java))
        }
    )

    private fun buildRow(
        activity: SettingsActivity,
        entry: Entry,
        palette: YaazhThemeHelper.HeritagePalette,
        density: Float,
    ): Pair<LinearLayout, TextView> {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                (CARD_PAD_H_DP * density).toInt(),
                (CARD_PAD_V_DP * density).toInt(),
                (CARD_PAD_H_DP * density).toInt(),
                (CARD_PAD_V_DP * density).toInt()
            )
            val ripple = android.util.TypedValue()
            activity.theme.resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)
            setBackgroundResource(ripple.resourceId)
            setOnClickListener { entry.action() }
        }
        val iconView = ImageView(activity).apply {
            layoutParams = LinearLayout.LayoutParams(
                (ICON_SIZE_DP * density).toInt(),
                (ICON_SIZE_DP * density).toInt()
            )
            setImageResource(entry.iconRes)
            setColorFilter(palette.headingColor)
        }
        val textCol = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = (TEXT_START_MARGIN_DP * density).toInt()
            }
        }
        textCol.addView(
            TextView(activity).apply {
                text = entry.title
                textSize = TITLE_SP
                setTypeface(null, Typeface.BOLD)
                setTextColor(palette.textColor)
            }
        )
        val subView = TextView(activity).apply {
            text = entry.subtitle
            textSize = SUBTITLE_SP
            setTextColor(palette.mutedTextColor)
        }
        textCol.addView(subView)
        val chevron = TextView(activity).apply {
            text = "›"
            textSize = CHEVRON_SP
            setTextColor(palette.accentColor)
        }
        row.addView(iconView)
        row.addView(textCol)
        row.addView(chevron)
        return row to subView
    }
}
