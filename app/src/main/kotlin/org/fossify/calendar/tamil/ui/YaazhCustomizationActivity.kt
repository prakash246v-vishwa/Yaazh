@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.ui

import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RoundRectShape
import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.WindowCompat
import org.fossify.calendar.R
import org.fossify.calendar.activities.SimpleActivity
import org.fossify.calendar.databinding.ActivityYaazhCustomizationBinding
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.updateWidgets
import org.fossify.calendar.helpers.BORDER_STYLE_DASHED
import org.fossify.calendar.helpers.BORDER_STYLE_NONE
import org.fossify.calendar.helpers.BORDER_STYLE_SOLID
import org.fossify.calendar.helpers.DATE_BOX_EMERALD_PILL
import org.fossify.calendar.helpers.DATE_BOX_GOLD_FRAME
import org.fossify.calendar.helpers.DATE_BOX_MINIMAL
import org.fossify.calendar.helpers.DATE_BOX_ROUNDED
import org.fossify.calendar.helpers.FONT_STYLE_BOLD_HERITAGE
import org.fossify.calendar.helpers.FONT_STYLE_CLASSIC
import org.fossify.calendar.helpers.FONT_STYLE_SERIF
import org.fossify.calendar.helpers.HERITAGE_BG_CREAM
import org.fossify.calendar.helpers.HERITAGE_BG_DARK_FOREST
import org.fossify.calendar.helpers.HERITAGE_BG_EMERALD_MIST
import org.fossify.calendar.helpers.HERITAGE_BG_TEMPLE_GOLD
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_GOWRI
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_NALLA
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_KULIGAI
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_YAMA
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_RAHU
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_SUN
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_KARANAM
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_YOGAM
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_NAKSHATRA
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_TITHI
import org.fossify.calendar.helpers.ACCOUNT_BAR_COMPACT
import org.fossify.calendar.helpers.ACCOUNT_BAR_HIDDEN
import org.fossify.calendar.helpers.ACCOUNT_BAR_STANDARD
import org.fossify.calendar.helpers.ROW_MODE_ADAPTIVE
import org.fossify.calendar.helpers.ROW_MODE_SMART
import org.fossify.calendar.helpers.ROW_MODE_STANDARD
import org.fossify.calendar.helpers.ANIMATION_DURATION_FAST
import org.fossify.calendar.helpers.ANIMATION_DURATION_NORMAL
import org.fossify.calendar.helpers.ANIMATION_DURATION_SLOW
import org.fossify.calendar.helpers.ANIMATION_FADE
import org.fossify.calendar.helpers.ANIMATION_NONE
import org.fossify.calendar.helpers.ANIMATION_SLIDE
import org.fossify.calendar.helpers.YAAZH_COLOR_BORDER_FESTIVAL
import org.fossify.calendar.helpers.YAAZH_COLOR_BORDER_HOLIDAY
import org.fossify.calendar.helpers.YAAZH_COLOR_BORDER_NORMAL
import org.fossify.calendar.helpers.YAAZH_COLOR_CELL_BG_FESTIVAL
import org.fossify.calendar.helpers.YAAZH_COLOR_CELL_BG_GOVT
import org.fossify.calendar.helpers.YAAZH_COLOR_CELL_BG_NORMAL
import org.fossify.calendar.helpers.YAAZH_COLOR_CELL_BG_PERSONAL
import org.fossify.calendar.helpers.YAAZH_COLOR_CELL_BG_SATURDAY
import org.fossify.calendar.helpers.YAAZH_COLOR_CELL_BG_SUNDAY
import org.fossify.calendar.helpers.YAAZH_COLOR_CELL_BG_VIRATHAM
import org.fossify.calendar.helpers.YAAZH_COLOR_FESTIVAL_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_GOVT_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_MUHURTHAM_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_PERSONAL_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_SELECTED_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_TAMIL_FESTIVAL
import org.fossify.calendar.helpers.YAAZH_COLOR_TAMIL_NORMAL
import org.fossify.calendar.helpers.YAAZH_COLOR_TODAY_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_VIRATHAM_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_WEEKDAY_HEADER_TEXT
import org.fossify.calendar.helpers.YAAZH_COLOR_WEEKDAY_PILL
import org.fossify.calendar.helpers.YAAZH_COLOR_WEEKEND_PILL
import org.fossify.calendar.helpers.YAAZH_SCALE_BORDER_THICKNESS
import org.fossify.calendar.helpers.YAAZH_SCALE_CELL_HEIGHT
import org.fossify.calendar.helpers.YAAZH_SCALE_CORNER_RADIUS
import org.fossify.calendar.helpers.YAAZH_SCALE_FESTIVAL_ICON
import org.fossify.calendar.helpers.YAAZH_SCALE_FESTIVAL_NAME
import org.fossify.calendar.helpers.YAAZH_SCALE_GREGORIAN_TEXT
import org.fossify.calendar.helpers.YAAZH_SCALE_PERSONAL_ICON
import org.fossify.calendar.helpers.YAAZH_SCALE_TAMIL_TEXT
import org.fossify.calendar.helpers.YAAZH_SCALE_WEEKDAY_TEXT
import org.fossify.commons.dialogs.ColorPickerDialog
import org.fossify.commons.extensions.toast
import org.json.JSONObject
import org.fossify.commons.extensions.viewBinding

@Suppress("LargeClass", "TooManyFunctions")
class YaazhCustomizationActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityYaazhCustomizationBinding::inflate)
    private var selectedAccentColor: Int = 0
    private var selectedBoxStyle: Int = DATE_BOX_GOLD_FRAME
    private var selectedBorderStyle: Int = BORDER_STYLE_SOLID
    private var selectedFontStyle: Int = FONT_STYLE_CLASSIC
    private var selectedThemePreset: Int = HERITAGE_BG_CREAM
    private var selRowMode = ROW_MODE_ADAPTIVE
    private var selAccountMode = ACCOUNT_BAR_COMPACT
    private var selAnimStyle = ANIMATION_SLIDE
    private var selAnimDuration = ANIMATION_DURATION_NORMAL
    private var selShowFestivalNames = true
    private var selShowPersonalSection = true
    private var selPersonalMax = 4
    private var selWidgetCount = 5
    private var selWidgetCategories = ""
    private val colorTemps = mutableMapOf<String, Int>()
    private val scaleTemps = mutableMapOf<String, Int>()
    private val panchTemps = mutableMapOf<String, Boolean>()
    private val cycleValueViews = mutableMapOf<String, TextView>()
    private val colorSwatchViews = mutableMapOf<String, View>()
    private val sampleCells = mutableListOf<LinearLayout>()
    private val sampleNumberViews = mutableListOf<TextView>()
    private val sampleTamilViews = mutableListOf<TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        supportActionBar?.hide()
        setupEdgeToEdge(
            padTopSystem = listOf(binding.customHeaderBar),
            padBottomImeAndSystem = listOf(binding.customRoot),
        )

        selRowMode = config.calendarRowMode
        selAccountMode = config.accountBarMode
        selAnimStyle = config.animationStyle
        selAnimDuration = config.animationDurationMode
        selShowFestivalNames = config.showFestivalNames
        selShowPersonalSection = config.showPersonalSection
        selPersonalMax = config.personalSectionMaxItems
        selWidgetCount = config.widgetUpcomingCount
        selWidgetCategories = config.widgetUpcomingCategories
        colorSlots.forEach { slot -> colorTemps[slot.key] = config.customColor(slot.key) }
        scaleSlots.forEach { slot -> scaleTemps[slot.key] = config.scalePercent(slot.key) }

        selectedAccentColor = config.yaazhTileAccentColor
        selectedBoxStyle = config.dateBoxStyle
        selectedBorderStyle = config.borderStyle
        selectedFontStyle = config.yaazhFontStyle
        selectedThemePreset = config.heritageBgPreset

        binding.customHeader.text = YaazhLabels.pickCompact(
            this,
            "தோற்ற அமைப்புகள்",
            getString(R.string.yaazh_customization_title)
        )
        binding.customApplyBtn.text = YaazhLabels.pickCompact(
            this,
            "முன்னோட்டம் பார்க்கவும்",
            getString(R.string.yaazh_preview_button)
        )
        binding.customDateBoxLabel.text = YaazhLabels.pick(this, "தேதி பெட்டி பாணி", "Date Box Style")
        binding.customColorsLabel.text = YaazhLabels.pick(this, "நிறங்கள்", "Colors")
        binding.customBorderLabel.text = YaazhLabels.pick(this, "விளிம்பு பாணி", "Border Style")
        binding.customFontLabel.text = YaazhLabels.pick(this, "எழுத்துரு பாணி", "Font Style")
        binding.customThemeLabel.text = YaazhLabels.pick(this, "தீம்", "Theme")
        binding.borderSolid.text = YaazhLabels.pick(this, "திடம்", "Solid")
        binding.borderDashed.text = YaazhLabels.pick(this, "கோடு", "Dashed")
        binding.borderNone.text = YaazhLabels.pick(this, "இல்லை", "None")
        binding.themeCreamLabel.text = YaazhLabels.pick(this, "கிரீம்", "Cream")
        binding.themeTempleGoldLabel.text = YaazhLabels.pick(this, "தங்கம்", "Gold")
        binding.themeEmeraldMistLabel.text = YaazhLabels.pick(this, "மரகதம்", "Emerald")
        binding.themeDarkForestLabel.text = YaazhLabels.pick(this, "இரவு", "Night")
        binding.customPreviewGregorian.text = YaazhLabels.pick(
            this,
            "15 ஜன 2027 • வெள்ளிக்கிழமை",
            "15 Jan 2027 • Friday"
        )
        binding.customBackBtn.setOnClickListener { finish() }

        setupVisualOptionClicks()
        renderColorSwatches()
        buildPreviewSamples()
        buildAdvancedSections()
        refreshPreview()
        refreshAdvancedValues()
    }

    private fun setupVisualOptionClicks() {
        mapOf(
            binding.boxRounded to DATE_BOX_ROUNDED,
            binding.boxGold to DATE_BOX_GOLD_FRAME,
            binding.boxEmerald to DATE_BOX_EMERALD_PILL,
            binding.boxMinimal to DATE_BOX_MINIMAL
        ).forEach { (view, value) ->
            view.setOnClickListener {
                selectedBoxStyle = value
                refreshPreview()
            }
        }

        mapOf(
            binding.borderSolid to BORDER_STYLE_SOLID,
            binding.borderDashed to BORDER_STYLE_DASHED,
            binding.borderNone to BORDER_STYLE_NONE
        ).forEach { (view, value) ->
            view.setOnClickListener {
                selectedBorderStyle = value
                refreshPreview()
            }
        }

        mapOf(
            binding.fontClassic to FONT_STYLE_CLASSIC,
            binding.fontBold to FONT_STYLE_BOLD_HERITAGE,
            binding.fontSerif to FONT_STYLE_SERIF
        ).forEach { (view, value) ->
            view.setOnClickListener {
                selectedFontStyle = value
                refreshPreview()
            }
        }

        mapOf(
            binding.themeCream to HERITAGE_BG_CREAM,
            binding.themeTempleGold to HERITAGE_BG_TEMPLE_GOLD,
            binding.themeEmeraldMist to HERITAGE_BG_EMERALD_MIST,
            binding.themeDarkForest to HERITAGE_BG_DARK_FOREST
        ).forEach { (view, value) ->
            view.setOnClickListener {
                selectedThemePreset = value
                refreshPreview()
            }
        }

        binding.customApplyBtn.setOnClickListener {
            config.dateBoxStyle = selectedBoxStyle
            config.borderStyle = selectedBorderStyle
            config.yaazhFontStyle = selectedFontStyle
            config.heritageBgPreset = selectedThemePreset
            config.yaazhTileAccentColor = selectedAccentColor
            config.calendarRowMode = selRowMode
            config.accountBarMode = selAccountMode
            config.animationStyle = selAnimStyle
            config.animationDurationMode = selAnimDuration
            config.showFestivalNames = selShowFestivalNames
            config.showPersonalSection = selShowPersonalSection
            config.personalSectionMaxItems = selPersonalMax
            config.widgetUpcomingCount = selWidgetCount
            config.widgetUpcomingCategories = selWidgetCategories
            colorTemps.forEach { (key, value) -> config.setCustomColor(key, value) }
            scaleTemps.forEach { (key, value) -> config.setScalePercent(key, value) }
            panchTemps.forEach { (key, value) -> config.setPanchangamFieldVisible(key, value) }
            YaazhThemeHelper.applyPresetToFossifyTheme(this, selectedThemePreset)
            updateWidgets()
            toast(R.string.yaazh_customization_saved)
            finish()
        }
    }

    private fun renderColorSwatches() {
        val swatches = listOf(
            getColor(R.color.yaazh_antique_gold),
            getColor(R.color.yaazh_emerald_primary),
            getColor(R.color.yaazh_viratham_purple),
            getColor(R.color.yaazh_festival_crimson),
            getColor(R.color.yaazh_muhurtham_teal),
            Color.parseColor("#1D4ED8"),
            getColor(R.color.yaazh_rahu_amber)
        )
        val density = resources.displayMetrics.density
        val sizePx = (SWATCH_SIZE_DP * density).toInt()
        val marginPx = (SWATCH_MARGIN_DP * density).toInt()
        val row = binding.customColorSwatchesRow
        row.removeAllViews()

        for (colorVal in swatches) {
            val selected = colorVal == selectedAccentColor
            val strokePx = if (selected) (SWATCH_SELECTED_STROKE_DP * density).toInt() else 1
            val strokeColor = if (selected) Color.BLACK else Color.LTGRAY
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(colorVal)
                setStroke(strokePx, strokeColor)
            }
            val dot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply { marginEnd = marginPx }
                background = bg
                setOnClickListener {
                    selectedAccentColor = colorVal
                    renderColorSwatches()
                    refreshPreview()
                }
            }
            row.addView(dot)
        }
    }

    @Suppress("CyclomaticComplexMethod", "LongMethod", "ComplexCondition")
    private fun refreshPreview() {
        val palette = YaazhThemeHelper.getPalette(this, selectedThemePreset)
        binding.customRoot.setBackgroundColor(palette.backgroundColor)
        binding.customScroll.setBackgroundColor(palette.backgroundColor)
        binding.customHeaderBar.setBackgroundColor(palette.backgroundColor)
        binding.customHeader.setTextColor(palette.textColor)
        binding.customBackBtn.setColorFilter(palette.textColor)
        val isDark = selectedThemePreset == HERITAGE_BG_DARK_FOREST
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !isDark

        val density = resources.displayMetrics.density
        val corner = if (selectedBoxStyle == DATE_BOX_ROUNDED) PREVIEW_ROUND_CORNER_DP else PREVIEW_STD_CORNER_DP
        val radiusPx = corner * density
        binding.customPreviewCard.background = if (selectedBorderStyle == BORDER_STYLE_DASHED) {
            makeDashedDrawable(selectedAccentColor, radiusPx, density)
        } else {
            GradientDrawable().apply {
                setColor(
                    if (selectedBoxStyle == DATE_BOX_EMERALD_PILL) {
                        getColor(R.color.yaazh_emerald_surface)
                    } else {
                        palette.cardColor
                    }
                )
                cornerRadius = radiusPx
                if (selectedBorderStyle != BORDER_STYLE_NONE) {
                    setStroke((PREVIEW_STROKE_DP * density).toInt(), selectedAccentColor)
                }
            }
        }

        binding.customPreviewTamil.setTextColor(palette.headingColor)
        binding.customPreviewGregorian.setTextColor(palette.textColor)
        val tf = when (selectedFontStyle) {
            FONT_STYLE_BOLD_HERITAGE -> Typeface.DEFAULT_BOLD
            FONT_STYLE_SERIF -> Typeface.SERIF
            else -> Typeface.DEFAULT
        }
        binding.customPreviewTamil.typeface = tf
        binding.customPreviewGregorian.typeface = tf
        binding.customPreviewTamil.textSize = 13f * ((scaleTemps[YAAZH_SCALE_TAMIL_TEXT] ?: 100) / 100f)
        binding.customPreviewGregorian.textSize = 15f * ((scaleTemps[YAAZH_SCALE_GREGORIAN_TEXT] ?: 100) / 100f)
        binding.customPreviewCard.background = GradientDrawable().apply {
            setColor(colorTemps[YAAZH_COLOR_CELL_BG_NORMAL]?.takeIf { it != 0 } ?: palette.cardColor)
            cornerRadius = radiusPx
            if (selectedBorderStyle != BORDER_STYLE_NONE) {
                val borderColor = colorTemps[YAAZH_COLOR_BORDER_NORMAL]?.takeIf { it != 0 } ?: selectedAccentColor
                setStroke((PREVIEW_STROKE_DP * density).toInt(), borderColor)
            }
        }
        refreshPreviewSamples()

        listOf(
            binding.customDateBoxLabel,
            binding.customColorsLabel,
            binding.customBorderLabel,
            binding.customFontLabel,
            binding.customThemeLabel
        ).forEach { it.setTextColor(palette.headingColor) }
        sectionHeaderViews.forEach { it.setTextColor(palette.headingColor) }
        rowLabelViews.forEach { it.setTextColor(palette.textColor) }
        rowValueViews.forEach { it.setTextColor(palette.accentColor) }

        YaazhVisualCardsRenderer.renderAll(
            binding = binding,
            selectedBox = selectedBoxStyle,
            selectedBorder = selectedBorderStyle,
            selectedFont = selectedFontStyle,
            selectedTheme = selectedThemePreset,
            accent = selectedAccentColor,
            palette = palette,
            density = density
        )
    }

    private fun makeDashedDrawable(strokeColor: Int, radiusPx: Float, density: Float): ShapeDrawable {
        val radii = FloatArray(RADII_COUNT) { radiusPx }
        return ShapeDrawable(RoundRectShape(radii, null, null)).apply {
            paint.color = strokeColor
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = PREVIEW_STROKE_DP * density
            paint.pathEffect = DashPathEffect(floatArrayOf(DASH_LEN, DASH_LEN), 0f)
        }
    }


    private val sectionHeaderViews = mutableListOf<TextView>()
    private val rowLabelViews = mutableListOf<TextView>()
    private val rowValueViews = mutableListOf<TextView>()

    private data class ColorSlot(val key: String, val labelTa: String, val labelEn: String, val defaultColor: Int)
    private data class ScaleSlot(val key: String, val labelTa: String, val labelEn: String)

    private val colorSlots: List<ColorSlot> = listOf(
        ColorSlot(YAAZH_COLOR_GOVT_DATE, "அரசு விடுமுறை தேதி", "Govt Holiday Date", 0xFFC0392B.toInt()),
        ColorSlot(YAAZH_COLOR_FESTIVAL_DATE, "பண்டிகை தேதி", "Festival Date", 0xFF2F2A26.toInt()),
        ColorSlot(YAAZH_COLOR_VIRATHAM_DATE, "விரத தேதி", "Viratham Date", 0xFF6D28D9.toInt()),
        ColorSlot(YAAZH_COLOR_TODAY_DATE, "இன்று தேதி", "Today Date", 0xFF093020.toInt()),
        ColorSlot(YAAZH_COLOR_SELECTED_DATE, "தேர்ந்த தேதி", "Selected Date", 0xFF0F5132.toInt()),
        ColorSlot(YAAZH_COLOR_TAMIL_NORMAL, "தமிழ் தேதி", "Tamil Date", 0xFF8E6411.toInt()),
        ColorSlot(YAAZH_COLOR_TAMIL_FESTIVAL, "பண்டிகை தமிழ் தேதி", "Festival Tamil Date", 0xFF8E6411.toInt()),
        ColorSlot(YAAZH_COLOR_WEEKDAY_PILL, "வார நாள் தலைப்பு", "Weekday Header", 0xFF0F5132.toInt()),
        ColorSlot(YAAZH_COLOR_WEEKEND_PILL, "வார இறுதி தலைப்பு", "Weekend Header", 0xFFC0392B.toInt()),
        ColorSlot(YAAZH_COLOR_CELL_BG_NORMAL, "சாதாரண பெட்டி பின்னணி", "Normal Cell", 0xFFFFFDF7.toInt()),
        ColorSlot(YAAZH_COLOR_CELL_BG_GOVT, "அரசு விடுமுறை பின்னணி", "Govt Cell", 0xFFFBF0C8.toInt()),
        ColorSlot(YAAZH_COLOR_CELL_BG_FESTIVAL, "பண்டிகை பின்னணி", "Festival Cell", 0xFFFFFDF7.toInt()),
        ColorSlot(YAAZH_COLOR_BORDER_NORMAL, "விளிம்பு நிறம்", "Border Color", 0xFFD9C08A.toInt())
    )

    private data class PanchFieldSlot(val key: String, val labelTa: String, val labelEn: String)

    private val panchFieldSlots = listOf(
        PanchFieldSlot(YAAZH_PANCH_SHOW_TITHI, "திதி", "Tithi"),
        PanchFieldSlot(YAAZH_PANCH_SHOW_NAKSHATRA, "நட்சத்திரம்", "Nakshatra"),
        PanchFieldSlot(YAAZH_PANCH_SHOW_YOGAM, "யோகம்", "Yogam"),
        PanchFieldSlot(YAAZH_PANCH_SHOW_KARANAM, "கரணம்", "Karanam"),
        PanchFieldSlot(YAAZH_PANCH_SHOW_SUN, "சூரிய உதயம்/அஸ்தமனம்", "Sunrise/Sunset"),
        PanchFieldSlot(YAAZH_PANCH_SHOW_RAHU, "ராகு காலம்", "Rahu Kalam"),
        PanchFieldSlot(YAAZH_PANCH_SHOW_YAMA, "எமகண்டம்", "Yamagandam"),
        PanchFieldSlot(YAAZH_PANCH_SHOW_KULIGAI, "குளிகை", "Kuligai"),
        PanchFieldSlot(YAAZH_PANCH_SHOW_NALLA, "நல்ல நேரம்", "Nalla Neram"),
        PanchFieldSlot(YAAZH_PANCH_SHOW_GOWRI, "கௌரி நல்ல நேரம்", "Gowri Nalla Neram")
    )

    private val scaleSlots: List<ScaleSlot> = listOf(
        ScaleSlot(YAAZH_SCALE_GREGORIAN_TEXT, "ஆங்கில தேதி அளவு", "English Date Size"),
        ScaleSlot(YAAZH_SCALE_TAMIL_TEXT, "தமிழ் தேதி அளவு", "Tamil Date Size"),
        ScaleSlot(YAAZH_SCALE_WEEKDAY_TEXT, "வார தலைப்பு அளவு", "Weekday Header Size"),
        ScaleSlot(YAAZH_SCALE_FESTIVAL_ICON, "பண்டிகை ஐகான் அளவு", "Festival Icon Size"),
        ScaleSlot(YAAZH_SCALE_PERSONAL_ICON, "தனிப்பட்ட ஐகான் அளவு", "Personal Icon Size"),
        ScaleSlot(YAAZH_SCALE_CELL_HEIGHT, "பெட்டி உயரம்", "Cell Height"),
        ScaleSlot(YAAZH_SCALE_BORDER_THICKNESS, "விளிம்பு தடிமன்", "Border Thickness"),
        ScaleSlot(YAAZH_SCALE_CORNER_RADIUS, "மூலை வளைவு", "Corner Radius")
    )

    private fun sectionTitle(parent: LinearLayout, ta: String, en: String) {
        val density = resources.displayMetrics.density
        val palette = YaazhThemeHelper.getPalette(this, selectedThemePreset)
        val view = TextView(this).apply {
            text = YaazhLabels.pickCompact(this@YaazhCustomizationActivity, ta, en)
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
            setPadding(0, (18 * density).toInt(), 0, (6 * density).toInt())
        }
        sectionHeaderViews.add(view)
        parent.addView(view)
    }

    private fun cycleRow(
        parent: LinearLayout,
        id: String,
        ta: String,
        en: String,
        valueProvider: () -> String,
        onTap: () -> Unit,
    ) {
        val density = resources.displayMetrics.density
        val palette = YaazhThemeHelper.getPalette(this, selectedThemePreset)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = (48 * density).toInt()
            setPadding(0, (8 * density).toInt(), 0, (8 * density).toInt())
            setOnClickListener {
                onTap()
                refreshAdvancedValues()
                refreshPreview()
            }
        }
        val labelView = TextView(this).apply {
            text = YaazhLabels.pickCompact(this@YaazhCustomizationActivity, ta, en)
            textSize = 13f
            setTextColor(palette.textColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        rowLabelViews.add(labelView)
        row.addView(labelView)
        val valueView = TextView(this).apply {
            text = valueProvider()
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.accentColor)
        }
        cycleValueViews[id] = valueView
        rowValueViews.add(valueView)
        row.addView(valueView)
        parent.addView(row)
    }

    private fun colorRow(parent: LinearLayout, slot: ColorSlot) {
        val density = resources.displayMetrics.density
        val palette = YaazhThemeHelper.getPalette(this, selectedThemePreset)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = (48 * density).toInt()
            setPadding(0, (7 * density).toInt(), 0, (7 * density).toInt())
            setOnClickListener {
                val current = colorTemps[slot.key]?.takeIf { it != 0 } ?: slot.defaultColor
                ColorPickerDialog(this@YaazhCustomizationActivity, current, true) { wasPositive, newColor ->
                    if (wasPositive) {
                        colorTemps[slot.key] = newColor
                        refreshAdvancedValues()
                        refreshPreview()
                    }
                }
            }
        }
        val labelView = TextView(this).apply {
            text = YaazhLabels.pickCompact(this@YaazhCustomizationActivity, slot.labelTa, slot.labelEn)
            textSize = 13f
            setTextColor(palette.textColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        rowLabelViews.add(labelView)
        row.addView(labelView)
        val swatch = View(this).apply {
            layoutParams = LinearLayout.LayoutParams((30 * density).toInt(), (30 * density).toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(slot.defaultColor)
                setStroke((1 * density).toInt(), Color.LTGRAY)
            }
        }
        colorSwatchViews[slot.key] = swatch
        row.addView(swatch)
        parent.addView(row)
    }

    private fun buildPreviewSamples() {
        val parent = binding.customScroll.getChildAt(0) as LinearLayout
        val density = resources.displayMetrics.density
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, (10 * density).toInt(), 0, 0)
        }
        val sampleNumbers = listOf("15", "3", "25", "24")
        val sampleTamils = listOf("2", "19", "10", "9")
        sampleNumbers.forEachIndexed { index, number ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = (6 * density).toInt()
                }
                setPadding(
                    (6 * density).toInt(),
                    (8 * density).toInt(),
                    (6 * density).toInt(),
                    (8 * density).toInt()
                )
            }
            val tamilView = TextView(this).apply {
                text = sampleTamils[index]
                textSize = 9f
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            val numberView = TextView(this).apply {
                text = number
                textSize = 18f
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
            }
            cell.addView(tamilView)
            cell.addView(numberView)
            sampleCells.add(cell)
            sampleNumberViews.add(numberView)
            sampleTamilViews.add(tamilView)
            row.addView(cell)
        }
        parent.addView(row, 1)
    }

    private fun refreshPreviewSamples() {
        fun effective(key: String, fallback: Int) = colorTemps[key]?.takeIf { it != 0 } ?: fallback
        val density = resources.displayMetrics.density
        val radius = 8 * density
        val gregScale = (scaleTemps[YAAZH_SCALE_GREGORIAN_TEXT] ?: 100) / 100f
        val tamilScale = (scaleTemps[YAAZH_SCALE_TAMIL_TEXT] ?: 100) / 100f
        val bgs = intArrayOf(
            effective(YAAZH_COLOR_CELL_BG_NORMAL, Color.parseColor("#FFFDF7")),
            effective(YAAZH_COLOR_CELL_BG_SUNDAY, Color.parseColor("#FFFDF7")),
            effective(YAAZH_COLOR_CELL_BG_FESTIVAL, Color.parseColor("#FFFDF7")),
            Color.parseColor("#FFE8A3")
        )
        val numbers = intArrayOf(
            getColor(R.color.yaazh_text_primary),
            effective(YAAZH_COLOR_GOVT_DATE, Color.parseColor("#C0392B")),
            effective(YAAZH_COLOR_FESTIVAL_DATE, getColor(R.color.yaazh_text_primary)),
            effective(YAAZH_COLOR_TODAY_DATE, getColor(R.color.yaazh_emerald_dark))
        )
        val tamils = intArrayOf(
            effective(YAAZH_COLOR_TAMIL_NORMAL, getColor(R.color.yaazh_text_gold)),
            effective(YAAZH_COLOR_TAMIL_NORMAL, getColor(R.color.yaazh_text_gold)),
            effective(YAAZH_COLOR_TAMIL_FESTIVAL, getColor(R.color.yaazh_text_gold)),
            getColor(R.color.yaazh_emerald_dark)
        )
        sampleCells.forEachIndexed { index, cell ->
            cell.background = GradientDrawable().apply {
                setColor(bgs[index])
                cornerRadius = radius
                if (index == 3) {
                    setStroke((2 * density).toInt(), selectedAccentColor)
                }
            }
        }
        sampleNumberViews.forEachIndexed { index, view ->
            view.setTextColor(numbers[index])
            view.textSize = 18f * gregScale
        }
        sampleTamilViews.forEachIndexed { index, view ->
            view.setTextColor(tamils[index])
            view.textSize = 9f * tamilScale
        }
    }

    @Suppress("CyclomaticComplexMethod", "LongMethod", "ComplexCondition")
    private fun buildAdvancedSections() {
        val parent = binding.customScroll.getChildAt(0) as LinearLayout
        val density = resources.displayMetrics.density

        sectionTitle(parent, "நாட்காட்டி அமைப்புகள்", "Calendar Settings")
        cycleRow(parent, "rowMode", "வரிசை முறை", "Calendar Row Mode", {
            when (selRowMode) {
                ROW_MODE_SMART -> "Smart 5"
                ROW_MODE_STANDARD -> YaazhLabels.pickCompact(this, "வழக்கமானது", "Standard")
                else -> "Adaptive"
            }
        }) {
            selRowMode = when (selRowMode) {
                ROW_MODE_ADAPTIVE -> ROW_MODE_SMART
                ROW_MODE_SMART -> ROW_MODE_STANDARD
                else -> ROW_MODE_ADAPTIVE
            }
        }
        cycleRow(parent, "accountBar", "கணக்கு பட்டை", "Account Bar", {
            when (selAccountMode) {
                ACCOUNT_BAR_HIDDEN -> YaazhLabels.pickCompact(this, "மறை", "Hidden")
                ACCOUNT_BAR_STANDARD -> YaazhLabels.pickCompact(this, "வழக்கமானது", "Standard")
                else -> YaazhLabels.pickCompact(this, "சுருக்கம்", "Compact")
            }
        }) {
            selAccountMode = when (selAccountMode) {
                ACCOUNT_BAR_COMPACT -> ACCOUNT_BAR_STANDARD
                ACCOUNT_BAR_STANDARD -> ACCOUNT_BAR_HIDDEN
                else -> ACCOUNT_BAR_COMPACT
            }
        }
        cycleRow(parent, "festivalNames", "பண்டிகை பெயர்கள்", "Festival Names", {
            visibilityLabel(selShowFestivalNames)
        }) { selShowFestivalNames = !selShowFestivalNames }
        cycleRow(parent, "personalSection", "தனிப்பட்ட பிரிவு", "Personal Section", {
            visibilityLabel(selShowPersonalSection)
        }) { selShowPersonalSection = !selShowPersonalSection }
        cycleRow(parent, "personalMax", "அதிகபட்ச உருப்படிகள்", "Max Items Shown", { selPersonalMax.toString() }) {
            selPersonalMax = when (selPersonalMax) {
                2 -> 4
                4 -> 6
                6 -> 10
                else -> 2
            }
        }

        sectionTitle(parent, "அனிமேஷன்", "Animation")
        cycleRow(parent, "animStyle", "பாணி", "Style", {
            when (selAnimStyle) {
                ANIMATION_FADE -> YaazhLabels.pickCompact(this, "மங்கல்", "Fade")
                ANIMATION_NONE -> YaazhLabels.pickCompact(this, "இல்லை", "None")
                else -> YaazhLabels.pickCompact(this, "வழுக்கல்", "Slide")
            }
        }) {
            selAnimStyle = when (selAnimStyle) {
                ANIMATION_SLIDE -> ANIMATION_FADE
                ANIMATION_FADE -> ANIMATION_NONE
                else -> ANIMATION_SLIDE
            }
        }
        cycleRow(parent, "animDuration", "வேகம்", "Speed", {
            when (selAnimDuration) {
                ANIMATION_DURATION_FAST -> YaazhLabels.pickCompact(this, "வேகம்", "Fast")
                ANIMATION_DURATION_SLOW -> YaazhLabels.pickCompact(this, "மெதுவாக", "Slow")
                else -> YaazhLabels.pickCompact(this, "வழக்கமானது", "Normal")
            }
        }) {
            selAnimDuration = when (selAnimDuration) {
                ANIMATION_DURATION_NORMAL -> ANIMATION_DURATION_FAST
                ANIMATION_DURATION_FAST -> ANIMATION_DURATION_SLOW
                else -> ANIMATION_DURATION_NORMAL
            }
        }

        sectionTitle(parent, "அளவுகள்", "Sizes")
        scaleSlots.forEach { slot ->
            cycleRow(parent, "scale_${slot.key}", slot.labelTa, slot.labelEn, {
                "${scaleTemps[slot.key] ?: 100}%"
            }) {
                val options = intArrayOf(70, 85, 100, 115, 130, 150)
                val current = scaleTemps[slot.key] ?: 100
                val nextIndex = (options.indexOf(current) + 1).mod(options.size)
                scaleTemps[slot.key] = options[nextIndex]
            }
        }

        sectionTitle(parent, "நிறங்கள்", "Colors")
        colorSlots.forEach { slot -> colorRow(parent, slot) }

        sectionTitle(parent, "பஞ்சாங்கம் புலங்கள்", "Panchangam Fields")
        panchFieldSlots.forEach { slot ->
            cycleRow(parent, "panch_${slot.key}", slot.labelTa, slot.labelEn, {
                visibilityLabel(panchTemps[slot.key] ?: true)
            }) {
                panchTemps[slot.key] = !(panchTemps[slot.key] ?: true)
            }
        }

        sectionTitle(parent, "விட்ஜெட் நினைவூட்டல்கள்", "Reminder Widget")
        cycleRow(parent, "widgetCount", "உருப்படிகள் எண்ணிக்கை", "Visible Events", { selWidgetCount.toString() }) {
            selWidgetCount = if (selWidgetCount >= 5) 1 else selWidgetCount + 1
        }
        cycleRow(parent, "widgetCats", "பிரிவுகள்", "Categories", { widgetCategoryLabel() }) {
            selWidgetCategories = when (selWidgetCategories) {
                "" -> "birthday,wedding_anniversary,anniversary"
                "birthday,wedding_anniversary,anniversary" -> "medical,appointment,meeting,work,travel,education"
                else -> ""
            }
        }

        sectionTitle(parent, "தீம் முன்னமைவுகள்", "Theme Presets")
        val presetNames = listOf(
            "YAAZH Original" to "original",
            "Emerald Temple" to "emerald",
            "Antique Gold" to "gold",
            "Warm Cream" to "cream",
            "Traditional Dark" to "dark",
            "Deep Green Night" to "deepgreen",
            "Minimal Light" to "minlight",
            "Minimal Dark" to "mindark",
            "High Contrast" to "contrast"
        )
        val presetRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (4 * density).toInt(), 0, (4 * density).toInt())
        }
        presetNames.forEach { (label, id) ->
            presetRow.addView(TextView(this).apply {
                text = label
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(getColor(R.color.yaazh_emerald_dark))
                background = GradientDrawable().apply {
                    setColor(getColor(R.color.yaazh_antique_gold_soft))
                    cornerRadius = 14 * density
                    setStroke((1 * density).toInt(), getColor(R.color.yaazh_antique_gold))
                }
                setPadding((10 * density).toInt(), (6 * density).toInt(), (10 * density).toInt(), (6 * density).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = (8 * density).toInt() }
                setOnClickListener {
                    applyThemePreset(id)
                    refreshAdvancedValues()
                    refreshPreview()
                }
            })
        }
        val presetScroll = android.widget.HorizontalScrollView(this).apply { addView(presetRow) }
        parent.addView(presetScroll)

        cycleRow(parent, "customThemes", "தனிப்பயன் தீம்கள்", "Custom Themes", {
            YaazhLabels.pickCompact(this, "நிர்வகி", "Manage")
        }) { showCustomThemesDialog() }

        cycleRow(parent, "resetColors", "நிறங்கள் & அளவுகள் மீட்டு", "Reset Colors & Sizes", {
            YaazhLabels.pickCompact(this, "மீட்டு", "Reset")
        }) { resetColorAndSizeTemps() }

        cycleRow(parent, "resetAll", "அனைத்து தோற்றத்தையும் மீட்டு", "Reset All Appearance", {
            YaazhLabels.pickCompact(this, "மீட்டு", "Reset")
        }) { resetAllAppearanceTemps() }
    }

    private fun visibilityLabel(visible: Boolean): String {
        return if (visible) {
            YaazhLabels.pickCompact(this, "காட்டு", "Visible")
        } else {
            YaazhLabels.pickCompact(this, "மறை", "Hidden")
        }
    }

    private fun widgetCategoryLabel(): String = when (selWidgetCategories) {
        "birthday,wedding_anniversary,anniversary" ->
            YaazhLabels.pickCompact(this, "பிறந்தநாள் & ஆண்டுவிழா", "Birthdays & Anniversaries")
        "medical,appointment,meeting,work,travel,education" ->
            YaazhLabels.pickCompact(this, "சந்திப்பு & வேலை", "Appointments & Work")
        else -> YaazhLabels.pickCompact(this, "அனைத்தும்", "All")
    }

    @Suppress("CyclomaticComplexMethod", "LongMethod", "ComplexCondition")
    private fun refreshAdvancedValues() {
        cycleValueViews.forEach { (_, view) ->
            val parentRow = view.parent as? LinearLayout
            val callback = parentRow?.getTag() as? (() -> String)
            if (callback != null) {
                view.text = callback()
            }
        }
        // Recompute cycle labels from their registries (ids are stable)
        cycleValueViews["rowMode"]?.text = when (selRowMode) {
            ROW_MODE_SMART -> "Smart 5"
            ROW_MODE_STANDARD -> YaazhLabels.pickCompact(this, "வழக்கமானது", "Standard")
            else -> "Adaptive"
        }
        cycleValueViews["accountBar"]?.text = when (selAccountMode) {
            ACCOUNT_BAR_HIDDEN -> YaazhLabels.pickCompact(this, "மறை", "Hidden")
            ACCOUNT_BAR_STANDARD -> YaazhLabels.pickCompact(this, "வழக்கமானது", "Standard")
            else -> YaazhLabels.pickCompact(this, "சுருக்கம்", "Compact")
        }
        cycleValueViews["festivalNames"]?.text =
            visibilityLabel(selShowFestivalNames)
        cycleValueViews["personalSection"]?.text =
            visibilityLabel(selShowPersonalSection)
        cycleValueViews["personalMax"]?.text = selPersonalMax.toString()
        cycleValueViews["animStyle"]?.text = when (selAnimStyle) {
            ANIMATION_FADE -> YaazhLabels.pickCompact(this, "மங்கல்", "Fade")
            ANIMATION_NONE -> YaazhLabels.pickCompact(this, "இல்லை", "None")
            else -> YaazhLabels.pickCompact(this, "வழுக்கல்", "Slide")
        }
        cycleValueViews["animDuration"]?.text = when (selAnimDuration) {
            ANIMATION_DURATION_FAST -> YaazhLabels.pickCompact(this, "வேகம்", "Fast")
            ANIMATION_DURATION_SLOW -> YaazhLabels.pickCompact(this, "மெதுவாக", "Slow")
            else -> YaazhLabels.pickCompact(this, "வழக்கமானது", "Normal")
        }
        panchFieldSlots.forEach { slot ->
            cycleValueViews["panch_${slot.key}"]?.text = visibilityLabel(panchTemps[slot.key] ?: true)
        }
        cycleValueViews["widgetCount"]?.text = selWidgetCount.toString()
        cycleValueViews["widgetCats"]?.text = widgetCategoryLabel()
        scaleSlots.forEach { slot ->
            cycleValueViews["scale_${slot.key}"]?.text = "${scaleTemps[slot.key] ?: 100}%"
        }
        colorSlots.forEach { slot ->
            val swatch = colorSwatchViews[slot.key] ?: return@forEach
            val colorValue = colorTemps[slot.key]?.takeIf { it != 0 } ?: slot.defaultColor
            (swatch.background as? GradientDrawable)?.setColor(colorValue)
        }
        refreshPreviewSamples()
    }

    private fun resetColorAndSizeTemps() {
        colorTemps.keys.forEach { colorTemps[it] = 0 }
        scaleTemps.keys.forEach { scaleTemps[it] = 100 }
        refreshAdvancedValues()
        refreshPreview()
    }

    private fun resetAllAppearanceTemps() {
        resetColorAndSizeTemps()
        selectedAccentColor = getColor(R.color.yaazh_antique_gold)
        selectedBoxStyle = DATE_BOX_GOLD_FRAME
        selectedBorderStyle = BORDER_STYLE_SOLID
        selectedFontStyle = FONT_STYLE_CLASSIC
        selectedThemePreset = HERITAGE_BG_CREAM
        selRowMode = ROW_MODE_ADAPTIVE
        selAccountMode = ACCOUNT_BAR_COMPACT
        selAnimStyle = ANIMATION_SLIDE
        selAnimDuration = ANIMATION_DURATION_NORMAL
        selShowFestivalNames = true
        selShowPersonalSection = true
        selPersonalMax = 4
        selWidgetCount = 5
        selWidgetCategories = ""
        panchTemps.keys.forEach { panchTemps[it] = true }
        renderColorSwatches()
        refreshAdvancedValues()
        refreshPreview()
    }

    private fun applyThemePreset(id: String) {
        fun clearColors() {
            colorTemps.keys.forEach { colorTemps[it] = 0 }
        }
        when (id) {
            "emerald" -> {
                selectedThemePreset = HERITAGE_BG_EMERALD_MIST
                selectedAccentColor = getColor(R.color.yaazh_emerald_primary)
            }
            "gold" -> {
                selectedThemePreset = HERITAGE_BG_TEMPLE_GOLD
                selectedAccentColor = getColor(R.color.yaazh_antique_gold)
            }
            "cream" -> {
                selectedThemePreset = HERITAGE_BG_CREAM
                selectedAccentColor = getColor(R.color.yaazh_rahu_amber)
            }
            "dark" -> {
                selectedThemePreset = HERITAGE_BG_DARK_FOREST
                selectedAccentColor = getColor(R.color.yaazh_antique_gold)
            }
            "deepgreen" -> {
                selectedThemePreset = HERITAGE_BG_DARK_FOREST
                selectedAccentColor = getColor(R.color.yaazh_emerald_primary)
            }
            "minlight" -> {
                selectedThemePreset = HERITAGE_BG_CREAM
                selectedBoxStyle = DATE_BOX_MINIMAL
                selectedBorderStyle = BORDER_STYLE_NONE
            }
            "mindark" -> {
                selectedThemePreset = HERITAGE_BG_DARK_FOREST
                selectedBoxStyle = DATE_BOX_MINIMAL
                selectedBorderStyle = BORDER_STYLE_NONE
            }
            "contrast" -> {
                selectedThemePreset = HERITAGE_BG_DARK_FOREST
                selectedAccentColor = getColor(R.color.yaazh_antique_gold_bright)
                scaleTemps[YAAZH_SCALE_GREGORIAN_TEXT] = 115
                scaleTemps[YAAZH_SCALE_TAMIL_TEXT] = 115
            }
            else -> {
                clearColors()
                scaleTemps.keys.forEach { scaleTemps[it] = 100 }
                selectedThemePreset = HERITAGE_BG_CREAM
                selectedAccentColor = getColor(R.color.yaazh_antique_gold)
                selectedBoxStyle = DATE_BOX_GOLD_FRAME
                selectedBorderStyle = BORDER_STYLE_SOLID
                selectedFontStyle = FONT_STYLE_CLASSIC
            }
        }
        renderColorSwatches()
    }

    private fun customThemesRoot(): JSONObject {
        val raw = config.customThemesJson
        return if (raw.isBlank()) JSONObject() else runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
    }

    private fun themeBundleToJson(): JSONObject {
        val bundle = JSONObject()
        bundle.put("accent", selectedAccentColor)
        bundle.put("box", selectedBoxStyle)
        bundle.put("border", selectedBorderStyle)
        bundle.put("font", selectedFontStyle)
        bundle.put("theme", selectedThemePreset)
        bundle.put("rowMode", selRowMode)
        bundle.put("accountMode", selAccountMode)
        bundle.put("animStyle", selAnimStyle)
        bundle.put("animDuration", selAnimDuration)
        bundle.put("showFestivalNames", selShowFestivalNames)
        bundle.put("showPersonalSection", selShowPersonalSection)
        bundle.put("personalMax", selPersonalMax)
        bundle.put("widgetCount", selWidgetCount)
        bundle.put("widgetCategories", selWidgetCategories)
        val colors = JSONObject()
        colorTemps.forEach { (k, v) -> colors.put(k, v) }
        bundle.put("colors", colors)
        val scales = JSONObject()
        scaleTemps.forEach { (k, v) -> scales.put(k, v) }
        bundle.put("scales", scales)
        return bundle
    }

    private fun applyThemeBundle(bundle: JSONObject) {
        selectedAccentColor = bundle.optInt("accent", selectedAccentColor)
        selectedBoxStyle = bundle.optInt("box", selectedBoxStyle)
        selectedBorderStyle = bundle.optInt("border", selectedBorderStyle)
        selectedFontStyle = bundle.optInt("font", selectedFontStyle)
        selectedThemePreset = bundle.optInt("theme", selectedThemePreset)
        selRowMode = bundle.optInt("rowMode", selRowMode)
        selAccountMode = bundle.optInt("accountMode", selAccountMode)
        selAnimStyle = bundle.optInt("animStyle", selAnimStyle)
        selAnimDuration = bundle.optInt("animDuration", selAnimDuration)
        selShowFestivalNames = bundle.optBoolean("showFestivalNames", selShowFestivalNames)
        selShowPersonalSection = bundle.optBoolean("showPersonalSection", selShowPersonalSection)
        selPersonalMax = bundle.optInt("personalMax", selPersonalMax)
        selWidgetCount = bundle.optInt("widgetCount", selWidgetCount)
        selWidgetCategories = bundle.optString("widgetCategories", selWidgetCategories)
        val colors = bundle.optJSONObject("colors")
        if (colors != null) {
            colorSlots.forEach { slot -> colorTemps[slot.key] = colors.optInt(slot.key, 0) }
        }
        val scales = bundle.optJSONObject("scales")
        if (scales != null) {
            scaleSlots.forEach { slot -> scaleTemps[slot.key] = scales.optInt(slot.key, 100) }
        }
        renderColorSwatches()
        refreshAdvancedValues()
        refreshPreview()
    }

    private fun showCustomThemesDialog() {
        val root = customThemesRoot()
        val names = root.keys().asSequence().toList().sorted()
        val options = ArrayList<String>()
        options.add(YaazhLabels.pickCompact(this, "புதிய தீமை சேமி", "Save current as new theme"))
        options.addAll(names)
        AlertDialog.Builder(this)
            .setTitle(YaazhLabels.pickCompact(this, "தனிப்பயன் தீம்கள்", "Custom Themes"))
            .setItems(options.toTypedArray()) { _, which ->
                if (which == 0) {
                    promptThemeName(null) { name ->
                        val updated = customThemesRoot()
                        updated.put(name, themeBundleToJson())
                        config.customThemesJson = updated.toString()
                        toast(R.string.yaazh_customization_saved)
                    }
                } else {
                    val name = names[which - 1]
                    val bundle = root.optJSONObject(name)
                    if (bundle != null) {
                        applyThemeBundle(bundle)
                    }
                    showThemeActionsDialog(name)
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showThemeActionsDialog(name: String) {
        AlertDialog.Builder(this)
            .setTitle(name)
            .setItems(
                arrayOf(
                    YaazhLabels.pickCompact(this, "மறுபெயரிடு", "Rename"),
                    YaazhLabels.pickCompact(this, "நீக்கு", "Delete")
                )
            ) { _, which ->
                if (which == 0) {
                    promptThemeName(name) { newName ->
                        val updated = customThemesRoot()
                        val bundle = updated.optJSONObject(name)
                        updated.remove(name)
                        if (bundle != null) updated.put(newName, bundle)
                        config.customThemesJson = updated.toString()
                    }
                } else {
                    val updated = customThemesRoot()
                    updated.remove(name)
                    config.customThemesJson = updated.toString()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun promptThemeName(existingName: String?, callback: (String) -> Unit) {
        val input = EditText(this).apply {
            if (existingName != null) setText(existingName)
            hint = YaazhLabels.pickCompact(this@YaazhCustomizationActivity, "தீம் பெயர்", "Theme name")
        }
        AlertDialog.Builder(this)
            .setTitle(
                if (existingName == null) {
                    YaazhLabels.pickCompact(this, "புதிய தீம்", "New Theme")
                } else {
                    YaazhLabels.pickCompact(this, "மறுபெயரிடு", "Rename")
                }
            )
            .setView(input)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    callback(name)
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    companion object {
        private const val SWATCH_SIZE_DP = 32
        private const val SWATCH_MARGIN_DP = 10
        private const val SWATCH_SELECTED_STROKE_DP = 3
        private const val PREVIEW_ROUND_CORNER_DP = 22f
        private const val PREVIEW_STD_CORNER_DP = 12f
        private const val PREVIEW_STROKE_DP = 2f
        private const val RADII_COUNT = 8
        private const val DASH_LEN = 12f
    }
}

private object YaazhVisualCardsRenderer {
    private const val CARD_CORNER_DP = 12f
    private const val CORNER_ROUNDED_DP = 18f
    private const val CORNER_GOLD_DP = 10f
    private const val CORNER_EMERALD_DP = 12f
    private const val CORNER_MINIMAL_DP = 3f
    private const val SELECTED_STROKE_DP = 2.5f
    private const val NORMAL_STROKE_DP = 1f
    private const val RADII_COUNT = 8
    private const val DASH_LEN = 10f

    fun renderAll(
        binding: ActivityYaazhCustomizationBinding,
        selectedBox: Int,
        selectedBorder: Int,
        selectedFont: Int,
        selectedTheme: Int,
        accent: Int,
        palette: YaazhThemeHelper.HeritagePalette,
        density: Float,
    ) {
        renderBoxCards(binding, selectedBox, accent, palette, density)
        renderBorderCards(binding, selectedBorder, accent, palette, density)
        renderFontAndThemeCards(binding, selectedFont, selectedTheme, accent, palette, density)
    }

    private fun renderBoxCards(
        binding: ActivityYaazhCustomizationBinding,
        selectedBox: Int,
        accent: Int,
        palette: YaazhThemeHelper.HeritagePalette,
        density: Float,
    ) {
        val ctx = binding.root.context
        val selStroke = (SELECTED_STROKE_DP * density).toInt()
        val normStroke = (NORMAL_STROKE_DP * density).toInt()

        val goldFill = ctx.getColor(R.color.yaazh_antique_gold_soft)
        val emeraldFill = ctx.getColor(R.color.yaazh_emerald_surface)
        val boxItems = listOf(
            Triple(binding.boxRounded, DATE_BOX_ROUNDED, Pair(CORNER_ROUNDED_DP, palette.cardColor)),
            Triple(binding.boxGold, DATE_BOX_GOLD_FRAME, Pair(CORNER_GOLD_DP, goldFill)),
            Triple(binding.boxEmerald, DATE_BOX_EMERALD_PILL, Pair(CORNER_EMERALD_DP, emeraldFill)),
            Triple(binding.boxMinimal, DATE_BOX_MINIMAL, Pair(CORNER_MINIMAL_DP, palette.cardColor))
        )
        boxItems.forEach { (view, style, spec) ->
            val isSel = style == selectedBox
            view.background = GradientDrawable().apply {
                setColor(spec.second)
                cornerRadius = spec.first * density
                setStroke(if (isSel) selStroke else normStroke, if (isSel) accent else palette.borderColor)
            }
        }
    }

    private fun renderBorderCards(
        binding: ActivityYaazhCustomizationBinding,
        selectedBorder: Int,
        accent: Int,
        palette: YaazhThemeHelper.HeritagePalette,
        density: Float,
    ) {
        val selStroke = (SELECTED_STROKE_DP * density).toInt()
        val normStroke = (NORMAL_STROKE_DP * density).toInt()
        val radiusPx = CARD_CORNER_DP * density
        val isSolid = selectedBorder == BORDER_STYLE_SOLID
        val isDashed = selectedBorder == BORDER_STYLE_DASHED

        binding.borderSolid.apply {
            setTextColor(palette.textColor)
            background = GradientDrawable().apply {
                setColor(palette.cardColor)
                cornerRadius = radiusPx
                setStroke(if (isSolid) selStroke else normStroke, if (isSolid) accent else palette.textColor)
            }
        }
        binding.borderDashed.apply {
            setTextColor(palette.textColor)
            val radii = FloatArray(RADII_COUNT) { radiusPx }
            val dashW = if (isDashed) SELECTED_STROKE_DP else NORMAL_STROKE_DP
            background = ShapeDrawable(RoundRectShape(radii, null, null)).apply {
                paint.color = if (isDashed) accent else palette.textColor
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = dashW * density
                paint.pathEffect = DashPathEffect(floatArrayOf(DASH_LEN, DASH_LEN), 0f)
            }
        }
        binding.borderNone.apply {
            setTextColor(palette.textColor)
            background = GradientDrawable().apply {
                setColor(palette.cardColor)
                cornerRadius = radiusPx
                if (selectedBorder == BORDER_STYLE_NONE) {
                    setStroke(selStroke, accent)
                }
            }
        }
    }

    private fun renderFontAndThemeCards(
        binding: ActivityYaazhCustomizationBinding,
        selectedFont: Int,
        selectedTheme: Int,
        accent: Int,
        palette: YaazhThemeHelper.HeritagePalette,
        density: Float,
    ) {
        val ctx = binding.root.context
        val selStroke = (SELECTED_STROKE_DP * density).toInt()
        val normStroke = (NORMAL_STROKE_DP * density).toInt()
        val radiusPx = CARD_CORNER_DP * density

        listOf(
            binding.fontClassic to FONT_STYLE_CLASSIC,
            binding.fontBold to FONT_STYLE_BOLD_HERITAGE,
            binding.fontSerif to FONT_STYLE_SERIF
        ).forEach { (view, fStyle) ->
            val isSel = fStyle == selectedFont
            view.setTextColor(palette.textColor)
            view.background = GradientDrawable().apply {
                setColor(if (isSel) ctx.getColor(R.color.yaazh_antique_gold_soft) else palette.cardColor)
                cornerRadius = radiusPx
                setStroke(if (isSel) selStroke else normStroke, if (isSel) accent else palette.borderColor)
            }
        }

        val themes = listOf(
            Triple(binding.themeCream, HERITAGE_BG_CREAM, R.drawable.art_yaazh_year_courtyard),
            Triple(binding.themeTempleGold, HERITAGE_BG_TEMPLE_GOLD, R.drawable.art_yaazh_day_banner),
            Triple(binding.themeEmeraldMist, HERITAGE_BG_EMERALD_MIST, R.drawable.art_yaazh_month_header),
            Triple(binding.themeDarkForest, HERITAGE_BG_DARK_FOREST, R.drawable.art_yaazh_night_temple)
        )
        themes.forEach { (view, preset, artRes) ->
            val isSel = preset == selectedTheme
            YaazhArtworkHelper.applyBannerBackground(
                view = view,
                resId = artRes,
                topCornerDp = CARD_CORNER_DP,
                bottomCornerDp = CARD_CORNER_DP,
                targetWidthPx = THEME_THUMB_PX
            )
            view.foreground = GradientDrawable().apply {
                setColor(Color.TRANSPARENT)
                cornerRadius = radiusPx
                setStroke(if (isSel) selStroke else normStroke, if (isSel) accent else palette.borderColor)
            }
        }
    }

    private const val THEME_THUMB_PX = 280
}
