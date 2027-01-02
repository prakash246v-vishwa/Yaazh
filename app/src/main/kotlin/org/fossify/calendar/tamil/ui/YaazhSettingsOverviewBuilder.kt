package org.fossify.calendar.tamil.ui

import android.content.Intent
import android.graphics.Typeface
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.fossify.calendar.R
import org.fossify.calendar.activities.SettingsActivity
import org.fossify.calendar.databinding.ActivitySettingsBinding

/**
 * Compact categorized Quick-Jump hub inside SettingsActivity (without duplicating
 * Google Sync / Crash Log / About / Language entries already shown cleanly in More tab).
 */
internal object YaazhSettingsOverviewBuilder {
    private const val CARD_PAD_H_DP = 14
    private const val CARD_PAD_V_DP = 11
    private const val CARD_CORNER_DP = 12f
    private const val ICON_SIZE_DP = 22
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
        entries.forEachIndexed { idx, entry ->
            val (rowView, _) = buildRow(activity, entry, palette, density)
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
    }

    private fun buildEntries(
        activity: SettingsActivity,
        binding: ActivitySettingsBinding,
        languageSummary: String,
    ): List<Entry> = listOf(
        Entry(
            R.drawable.ic_globe_vector,
            YaazhLabels.pickUi(activity, "செயலி மொழி", "App Language (மொழி)", "App Language"),
            languageSummary
        ) {
            activity.openYaazhLanguageModePicker()
        },
        Entry(
            R.drawable.ic_bell_outline_vector,
            YaazhLabels.pickUi(
                activity, "அறிவிப்புகள் & அலாரம்", "Alarms & Reminders", "Alarms & Notifications"
            ),
            YaazhLabels.pickUi(
                activity,
                "நினைவூட்டல் ஒலி, அதிர்வு & விரதம்",
                "Sounds, Vibration & Snooze",
                "Sounds, vibration & snooze"
            )
        ) {
            binding.settingsNestedScrollview.smoothScrollTo(0, binding.settingsRemindersLabel.top)
        },
        Entry(
            R.drawable.ic_event_available_vector,
            YaazhLabels.pickUi(
                activity, "காப்பு & மீட்டெடுப்பு", "Backup & Restore", "Backup & Restore"
            ),
            YaazhLabels.pickUi(
                activity,
                "தானியங்கி காப்பு & ICS ஏற்றுமதி",
                "Auto Backup, Export & Import",
                "Auto backup, export & import"
            )
        ) {
            binding.settingsNestedScrollview.smoothScrollTo(0, binding.settingsBackupsLabel.top)
        },
        Entry(
            R.drawable.ic_color_outline_vector,
            YaazhLabels.pickUi(
                activity, "தீம்ஸ் & விட்ஜெட் ஸ்டுடியோ", "Themes & Custom Widgets", "Themes & Glass Widgets Studio"
            ),
            YaazhLabels.pickUi(
                activity,
                "மரகதப் பனி, சொந்த தீம் & Sliders",
                "Emerald Mist, Custom Colors & Sliders",
                "Emerald Mist, Custom Colors & Sliders"
            )
        ) {
            activity.startActivity(Intent(activity, YaazhCustomizationActivity::class.java))
        }
    )

    private fun buildRow(
        activity: SettingsActivity,
        entry: Entry,
        palette: YaazhThemeHelper.HeritagePalette,
        density: Float,
    ): Pair<LinearLayout, TextView> {
        val padH = (CARD_PAD_H_DP * density).toInt()
        val padV = (CARD_PAD_V_DP * density).toInt()
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            isClickable = true
            isFocusable = true
            setOnClickListener { entry.action() }
        }
        val iconPx = (ICON_SIZE_DP * density).toInt()
        row.addView(
            ImageView(activity).apply {
                layoutParams = LinearLayout.LayoutParams(iconPx, iconPx)
                setImageResource(entry.iconRes)
                setColorFilter(palette.headingColor)
            }
        )
        val col = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = (TEXT_START_MARGIN_DP * density).toInt()
            }
        }
        col.addView(
            TextView(activity).apply {
                text = entry.title
                textSize = TITLE_SP
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(palette.headingColor)
            }
        )
        val sub = TextView(activity).apply {
            text = entry.subtitle
            textSize = SUBTITLE_SP
            setTextColor(palette.mutedTextColor)
        }
        col.addView(sub)
        row.addView(col)
        row.addView(
            TextView(activity).apply {
                text = "›"
                textSize = CHEVRON_SP
                setTextColor(palette.accentColor)
            }
        )
        return row to sub
    }
}
