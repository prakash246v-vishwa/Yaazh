@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import org.fossify.calendar.extensions.config
import org.fossify.calendar.helpers.HERO_PILL_AUTO_CATEGORY
import org.fossify.calendar.helpers.HERO_PILL_CREAM_GOLD
import org.fossify.calendar.helpers.HERO_PILL_EMERALD_MINT
import org.fossify.calendar.helpers.HERO_PILL_FROST_GLASS
import org.fossify.commons.dialogs.ColorPickerDialog

/**
 * Self-contained customizer section & live preview for Day View / Panchangam
 * Hero Event Highlight Pills inside [YaazhCustomizationActivity].
 */
internal object YaazhHeroHighlightCustomUi {

    class State(ctx: Context) {
        var style: Int = ctx.config.heroPillStyle
        var bgColor: Int = ctx.config.heroPillBgColor
        var borderColor: Int = ctx.config.heroPillBorderColor
        var textColor: Int = ctx.config.heroPillTextColor
        var showIcon: Boolean = ctx.config.heroPillShowIcon
        var showTime: Boolean = ctx.config.heroPillShowTime
        var showAlerts: Boolean = ctx.config.heroPillShowAlerts
        var showLocation: Boolean = ctx.config.heroPillShowLocation
        var stackAll: Boolean = ctx.config.heroPillStackAll
        var radiusPct: Int = ctx.config.heroPillRadiusPercent
        var textPct: Int = ctx.config.heroPillTextPercent
        var opacityPct: Int = ctx.config.heroPillOpacityPercent

        fun saveToConfig(ctx: Context) {
            ctx.config.heroPillStyle = style
            ctx.config.heroPillBgColor = bgColor
            ctx.config.heroPillBorderColor = borderColor
            ctx.config.heroPillTextColor = textColor
            ctx.config.heroPillShowIcon = showIcon
            ctx.config.heroPillShowTime = showTime
            ctx.config.heroPillShowAlerts = showAlerts
            ctx.config.heroPillShowLocation = showLocation
            ctx.config.heroPillStackAll = stackAll
            ctx.config.heroPillRadiusPercent = radiusPct
            ctx.config.heroPillTextPercent = textPct
            ctx.config.heroPillOpacityPercent = opacityPct
        }

        fun toAppearance(): YaazhHeroHighlightHelper.PillAppearance =
            YaazhHeroHighlightHelper.PillAppearance(
                style = style,
                bgOverride = bgColor,
                borderOverride = borderColor,
                textOverride = textColor,
                showIcon = showIcon,
                showTime = showTime,
                showAlerts = showAlerts,
                showLocation = showLocation,
                stackAll = stackAll,
                radiusPercent = radiusPct,
                textPercent = textPct,
                opacityPercent = opacityPct
            )
    }

    @Suppress("LongParameterList")
    fun buildSection(
        activity: YaazhCustomizationActivity,
        parent: LinearLayout,
        state: State,
        palette: YaazhThemeHelper.HeritagePalette,
        addSectionTitle: (LinearLayout, String, String) -> Unit,
        addCycleRow: (LinearLayout, String, String, String, () -> String, () -> Unit) -> Unit,
        addSliderRow: (LinearLayout, String, String, String, Int, Int, Int, String, (Int) -> Unit) -> Unit,
    ) {
        addSectionTitle(parent, "நாள் நிகழ்வு Highlight அட்டை", "Day Event Highlight Card")
        val d = activity.resources.displayMetrics.density
        val previewCard = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding((12 * d).toInt(), (10 * d).toInt(), (12 * d).toInt(), (12 * d).toInt())
            background = GradientDrawable().apply {
                setColor(0xFF0F422C.toInt())
                cornerRadius = 14 * d
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (8 * d).toInt() }
        }
        fun refreshPreview() {
            previewCard.removeAllViews()
            previewCard.addView(TextView(activity).apply {
                text = YaazhLabels.pickCompact(activity, "முன்னோட்டம் • ஜன 3", "Preview • Jan 3")
                textSize = 10.5f
                setTextColor(0xFFF5C75B.toInt())
            })
            previewCard.addView(
                YaazhHeroHighlightHelper.buildSamplePill(
                    activity,
                    YaazhLabels.pickCompact(activity, "பிறந்தநாள் விழா", "Birthday"),
                    YaazhLabels.pickCompact(activity, "முழு நாள்", "All day"),
                    2,
                    YaazhLabels.pickCompact(activity, "சென்னை", "Chennai"),
                    state.toAppearance()
                )
            )
        }
        refreshPreview()
        parent.addView(previewCard)

        addCycleRow(parent, "heroStyle", "அட்டை பாணி", "Highlight Style", { styleLabel(activity, state.style) }) {
            state.style = (state.style + 1) % 4
            state.bgColor = 0
            state.borderColor = 0
            state.textColor = 0
            refreshPreview()
        }
        addColorPickRow(activity, parent, palette, "அட்டை பின்னணி நிறம்", "Pill Background Color", { state.bgColor }) {
            state.bgColor = it
            refreshPreview()
        }
        addColorPickRow(activity, parent, palette, "விளிம்பு நிறம்", "Pill Border Color", { state.borderColor }) {
            state.borderColor = it
            refreshPreview()
        }
        addColorPickRow(activity, parent, palette, "எழுத்து நிறம்", "Pill Text Color", { state.textColor }) {
            state.textColor = it
            refreshPreview()
        }
        addCycleRow(
            parent, "heroIcon", "நிகழ்வு ஐகான் காட்டு", "Show Event Icon", { onOff(activity, state.showIcon) }
        ) {
            state.showIcon = !state.showIcon
            refreshPreview()
        }
        addCycleRow(parent, "heroTime", "நேரம் / முழு நாள் காட்டு", "Show Time / All Day", {
            onOff(activity, state.showTime)
        }) {
            state.showTime = !state.showTime
            refreshPreview()
        }
        addCycleRow(parent, "heroAlerts", "நினைவூட்டல் எண்ணிக்கை 🔔", "Show Alert Count 🔔", {
            onOff(activity, state.showAlerts)
        }) {
            state.showAlerts = !state.showAlerts
            refreshPreview()
        }
        addCycleRow(parent, "heroLoc", "இடம் காட்டு 📍", "Show Location 📍", { onOff(activity, state.showLocation) }) {
            state.showLocation = !state.showLocation
            refreshPreview()
        }
        addCycleRow(parent, "heroStack", "அனைத்து நிகழ்வுகளையும் அடுக்கு", "Stack Multiple Events", {
            if (state.stackAll) {
                YaazhLabels.pickCompact(activity, "அனைத்தும்", "All")
            } else {
                YaazhLabels.pickCompact(activity, "1 + (+N)", "Compact +N")
            }
        }) {
            state.stackAll = !state.stackAll
            refreshPreview()
        }
        addSliderRow(parent, "heroRadius", "மூலை வளைவு", "Pill Corner Roundness", 30, 160, state.radiusPct, "%") {
            state.radiusPct = it
            refreshPreview()
        }
        addSliderRow(parent, "heroTextSize", "எழுத்து அளவு", "Pill Text Size", 80, 135, state.textPct, "%") {
            state.textPct = it
            refreshPreview()
        }
        addSliderRow(parent, "heroOpacity", "ஒளிபுகு அளவு", "Pill Opacity", 35, 100, state.opacityPct, "%") {
            state.opacityPct = it
            refreshPreview()
        }
    }

    @Suppress("LongParameterList")
    private fun addColorPickRow(
        activity: YaazhCustomizationActivity,
        parent: LinearLayout,
        palette: YaazhThemeHelper.HeritagePalette,
        ta: String,
        en: String,
        currentColor: () -> Int,
        onPicked: (Int) -> Unit,
    ) {
        val d = activity.resources.displayMetrics.density
        val swatch = android.view.View(activity).apply {
            val s = (26 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(s, s)
        }
        fun refreshSwatch() {
            val c = currentColor()
            swatch.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (c != 0) c else 0xFFFFF6D6.toInt())
                setStroke((1.5f * d).toInt().coerceAtLeast(1), palette.borderColor)
            }
        }
        refreshSwatch()
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = (46 * d).toInt()
            setPadding(0, (6 * d).toInt(), 0, (6 * d).toInt())
            addView(TextView(activity).apply {
                text = YaazhLabels.pickCompact(activity, ta, en)
                textSize = 13f
                setTextColor(palette.textColor)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(swatch)
            setOnClickListener {
                val init = currentColor().takeIf { it != 0 } ?: 0xFFFFF6D6.toInt()
                ColorPickerDialog(activity, init) { wasSet, color ->
                    if (wasSet) {
                        onPicked(color)
                        refreshSwatch()
                    }
                }
            }
            setOnLongClickListener {
                onPicked(0)
                refreshSwatch()
                true
            }
        }
        parent.addView(row)
    }

    private fun styleLabel(ctx: Context, style: Int): String = when (style) {
        HERO_PILL_FROST_GLASS -> YaazhLabels.pickCompact(ctx, "கண்ணாடி (Glass)", "Frosted Glass")
        HERO_PILL_AUTO_CATEGORY -> YaazhLabels.pickCompact(ctx, "வகை நிறம் (Auto)", "Auto Category")
        HERO_PILL_EMERALD_MINT -> YaazhLabels.pickCompact(ctx, "மரகத மின்ட்", "Emerald Mint")
        else -> YaazhLabels.pickCompact(ctx, "கிரீம் & தங்கம்", "Cream & Gold")
    }

    private fun onOff(ctx: Context, v: Boolean): String = if (v) {
        YaazhLabels.pickCompact(ctx, "ஆம்", "Show")
    } else {
        YaazhLabels.pickCompact(ctx, "மறை", "Hide")
    }
}
