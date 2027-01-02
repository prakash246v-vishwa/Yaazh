@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.ui

import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RoundRectShape
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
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
import org.fossify.calendar.helpers.HERITAGE_BG_LOTUS_ROSE
import org.fossify.calendar.helpers.HERITAGE_BG_PEACOCK_TEAL
import org.fossify.calendar.helpers.HERITAGE_BG_PEARL_BENTO
import org.fossify.calendar.helpers.HERITAGE_BG_MORNING_SKY
import org.fossify.calendar.helpers.HERITAGE_BG_ROYAL_CRIMSON
import org.fossify.calendar.helpers.HERITAGE_BG_SAFFRON_SAND
import org.fossify.calendar.helpers.HERITAGE_BG_TEMPLE_GOLD
import org.fossify.calendar.helpers.ICON_STYLE_AUTO
import org.fossify.calendar.helpers.ICON_STYLE_HALO
import org.fossify.calendar.helpers.ICON_STYLE_ORIGINAL
import org.fossify.calendar.helpers.ICON_STYLE_SOFT_PILL
import org.fossify.calendar.helpers.ICON_STYLE_TINT_ACCENT
import org.fossify.calendar.helpers.WIDGET_GLASS_CREAM
import org.fossify.calendar.helpers.WIDGET_GLASS_EMERALD
import org.fossify.calendar.helpers.WIDGET_GLASS_FROST
import org.fossify.calendar.helpers.WIDGET_GLASS_SMOKE
import org.fossify.calendar.helpers.YAAZH_COLOR_ACCENT
import org.fossify.calendar.helpers.YAAZH_COLOR_APP_BG
import org.fossify.calendar.helpers.YAAZH_COLOR_CARD_BG
import org.fossify.calendar.helpers.YAAZH_COLOR_CHROME_BAR
import org.fossify.calendar.helpers.YAAZH_COLOR_HEADING
import org.fossify.calendar.helpers.YAAZH_COLOR_PRIMARY_TEXT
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
import org.fossify.calendar.helpers.YAAZH_COLOR_BORDER_NORMAL
import org.fossify.calendar.helpers.YAAZH_COLOR_CELL_BG_FESTIVAL
import org.fossify.calendar.helpers.YAAZH_COLOR_CELL_BG_GOVT
import org.fossify.calendar.helpers.YAAZH_COLOR_CELL_BG_NORMAL
import org.fossify.calendar.helpers.YAAZH_COLOR_CELL_BG_SUNDAY
import org.fossify.calendar.helpers.YAAZH_COLOR_FESTIVAL_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_GOVT_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_SELECTED_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_TAMIL_FESTIVAL
import org.fossify.calendar.helpers.YAAZH_COLOR_TAMIL_NORMAL
import org.fossify.calendar.helpers.YAAZH_COLOR_TODAY_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_VIRATHAM_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_WEEKDAY_PILL
import org.fossify.calendar.helpers.YAAZH_COLOR_WEEKEND_PILL
import org.fossify.calendar.helpers.YAAZH_SCALE_BORDER_THICKNESS
import org.fossify.calendar.helpers.YAAZH_SCALE_CELL_HEIGHT
import org.fossify.calendar.helpers.YAAZH_SCALE_CORNER_RADIUS
import org.fossify.calendar.helpers.YAAZH_SCALE_FESTIVAL_ICON
import org.fossify.calendar.helpers.YAAZH_SCALE_FESTIVAL_NAME
import org.fossify.calendar.helpers.YAAZH_SCALE_GREGORIAN_TEXT
import org.fossify.calendar.helpers.YAAZH_SCALE_HEADER_BANNER
import org.fossify.calendar.helpers.YAAZH_SCALE_PERSONAL_ICON
import org.fossify.calendar.helpers.YAAZH_SCALE_TAMIL_TEXT
import org.fossify.calendar.helpers.YAAZH_SCALE_WEEKDAY_TEXT
import org.fossify.commons.dialogs.ColorPickerDialog
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.ensureBackgroundThread
import org.json.JSONObject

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
    private var selWidgetGlassStyle = WIDGET_GLASS_FROST
    private var selWidgetShowTamilBadge = true
    private var selWidgetShowLiveChip = true
    private var selWidgetTextScale = 100
    private var selIconStyle = ICON_STYLE_AUTO
    private var selWallpaperDim = 55
    private var heroHighlightState: YaazhHeroHighlightCustomUi.State? = null
    private var pendingAssetSlot: String? = null
    private var pendingAssetIsIcon: Boolean = false
    private var themeGalleryContainer: LinearLayout? = null
    private val colorTemps = mutableMapOf<String, Int>()
    private val scaleTemps = mutableMapOf<String, Int>()
    private val panchTemps = mutableMapOf<String, Boolean>()
    private val cycleValueViews = mutableMapOf<String, TextView>()
    private val sliderRows = mutableMapOf<String, LinearLayout>()
    private val colorSwatchViews = mutableMapOf<String, View>()
    private val sampleCells = mutableListOf<LinearLayout>()
    private val sampleNumberViews = mutableListOf<TextView>()
    private val sampleTamilViews = mutableListOf<TextView>()

    private val pickAssetLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val slot = pendingAssetSlot ?: return@registerForActivityResult
        val isIcon = pendingAssetIsIcon
        pendingAssetSlot = null
        if (uri == null) return@registerForActivityResult
        ensureBackgroundThread {
            val imported = YaazhCustomAssets.importFromUri(this, uri, slot, isIcon)
            runOnUiThread {
                if (imported && !isFinishing && !isDestroyed) {
                    refreshAdvancedValues()
                    refreshPreview()
                    updateWidgets()
                    toast(R.string.yaazh_customization_saved)
                }
            }
        }
    }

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
        selWidgetGlassStyle = config.widgetGlassStyle
        selWidgetShowTamilBadge = config.widgetShowTamilBadge
        selWidgetShowLiveChip = config.widgetShowLiveChip
        selWidgetTextScale = config.widgetTextScalePercent
        selIconStyle = config.yaazhIconStyle
        selWallpaperDim = config.wallpaperDimPercent
        config.ensureCellHeightRebased()
        heroHighlightState = YaazhHeroHighlightCustomUi.State(this)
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
        binding.themeDarkForestLabel.text = YaazhLabels.pick(this, "தாமரை", "Lotus")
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
            binding.themeDarkForest to HERITAGE_BG_LOTUS_ROSE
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
            config.yaazhIconStyle = selIconStyle
            config.wallpaperDimPercent = selWallpaperDim
            config.calendarRowMode = selRowMode
            config.accountBarMode = selAccountMode
            config.animationStyle = selAnimStyle
            config.animationDurationMode = selAnimDuration
            config.showFestivalNames = selShowFestivalNames
            config.showPersonalSection = selShowPersonalSection
            config.personalSectionMaxItems = selPersonalMax
            config.widgetUpcomingCount = selWidgetCount
            config.widgetUpcomingCategories = selWidgetCategories
            config.widgetGlassStyle = selWidgetGlassStyle
            config.widgetShowTamilBadge = selWidgetShowTamilBadge
            config.widgetShowLiveChip = selWidgetShowLiveChip
            config.widgetTextScalePercent = selWidgetTextScale
            colorTemps.forEach { (key, value) -> config.setCustomColor(key, value) }
            scaleTemps.forEach { (key, value) -> config.setScalePercent(key, value) }
            panchTemps.forEach { (key, value) -> config.setPanchangamFieldVisible(key, value) }
            heroHighlightState?.saveToConfig(this)
            YaazhThemeHelper.applyPresetToFossifyTheme(this, selectedThemePreset)
            updateWidgets()
            toast(R.string.yaazh_customization_saved)
            finish()
        }
    }

    private fun previewPalette(): YaazhThemeHelper.HeritagePalette {
        val spec = YaazhThemesCatalog.specFor(selectedThemePreset)
        val base = spec.light
        val bg = colorTemps[YAAZH_COLOR_APP_BG]?.takeIf { it != 0 } ?: base.backgroundColor
        val card = colorTemps[YAAZH_COLOR_CARD_BG]?.takeIf { it != 0 } ?: base.cardColor
        val heading = colorTemps[YAAZH_COLOR_HEADING]?.takeIf { it != 0 } ?: base.headingColor
        val text = colorTemps[YAAZH_COLOR_PRIMARY_TEXT]?.takeIf { it != 0 } ?: base.textColor
        return base.copy(
            backgroundColor = bg,
            cardColor = card,
            headingColor = YaazhThemeHelper.ensureReadableInk(heading, card, base.headingColor),
            textColor = YaazhThemeHelper.ensureReadableInk(text, card, base.textColor),
            isDark = false
        )
    }

    private fun renderColorSwatches() {
        val palette = previewPalette()
        val swatches = listOf(
            0xFFC9972C.toInt(),
            0xFF0F5132.toInt(),
            0xFF6D28D9.toInt(),
            0xFFC0392B.toInt(),
            0xFF0F766E.toInt(),
            0xFF1D4ED8.toInt(),
            0xFFD97706.toInt(),
            0xFFDB2777.toInt()
        )
        val density = resources.displayMetrics.density
        val sizePx = (SWATCH_SIZE_DP * density).toInt()
        val marginPx = (SWATCH_MARGIN_DP * density).toInt()
        val row = binding.customColorSwatchesRow
        row.removeAllViews()

        for (colorVal in swatches) {
            val selected = colorVal == selectedAccentColor
            val strokePx = if (selected) (SWATCH_SELECTED_STROKE_DP * density).toInt() else 1
            val strokeColor = if (selected) palette.textColor else palette.borderColor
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
        val customBtn = TextView(this).apply {
            text = "+"
            textSize = 16f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.textColor)
            layoutParams = LinearLayout.LayoutParams(sizePx, sizePx)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(palette.elevatedCardColor)
                setStroke((1.5f * density).toInt(), palette.accentColor)
            }
            setOnClickListener {
                ColorPickerDialog(this@YaazhCustomizationActivity, selectedAccentColor, true) { ok, picked ->
                    if (ok) {
                        selectedAccentColor = picked
                        renderColorSwatches()
                        refreshPreview()
                    }
                }
            }
        }
        row.addView(customBtn)
    }

    @Suppress("CyclomaticComplexMethod", "LongMethod", "ComplexCondition")
    private fun refreshPreview() {
        val palette = previewPalette()
        YaazhArtworkHelper.applyWallpaperBackground(binding.customRoot, palette)
        binding.customScroll.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        binding.customHeaderBar.setBackgroundColor(palette.backgroundColor)
        binding.customHeader.setTextColor(palette.textColor)
        binding.customBackBtn.setColorFilter(palette.textColor)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !palette.isDark

        val density = resources.displayMetrics.density
        val corner = if (selectedBoxStyle == DATE_BOX_ROUNDED) PREVIEW_ROUND_CORNER_DP else PREVIEW_STD_CORNER_DP
        val radiusPx = corner * density
        binding.customPreviewCard.background = if (selectedBorderStyle == BORDER_STYLE_DASHED) {
            makeDashedDrawable(selectedAccentColor, radiusPx, density)
        } else {
            GradientDrawable().apply {
                setColor(
                    if (selectedBoxStyle == DATE_BOX_EMERALD_PILL) {
                        palette.elevatedCardColor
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
        val cardFill = YaazhThemeHelper.adaptTileFillColor(
            colorTemps[YAAZH_COLOR_CELL_BG_NORMAL] ?: 0,
            palette,
            palette.cardColor
        )
        binding.customPreviewCard.background = GradientDrawable().apply {
            setColor(cardFill)
            cornerRadius = radiusPx
            if (selectedBorderStyle != BORDER_STYLE_NONE) {
                val borderColor = colorTemps[YAAZH_COLOR_BORDER_NORMAL]?.takeIf { it != 0 } ?: selectedAccentColor
                setStroke((PREVIEW_STROKE_DP * density).toInt(), borderColor)
            }
        }
        refreshPreviewSamples()
        rebuildThemeGallery(palette)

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

    private fun rebuildThemeGallery(palette: YaazhThemeHelper.HeritagePalette) {
        val container = themeGalleryContainer ?: return
        container.removeAllViews()
        container.addView(
            YaazhCustomAssetsUiHelper.buildCuratedThemeStrip(this, selectedThemePreset, palette) { spec ->
                selectedThemePreset = spec.id
                selectedAccentColor = spec.light.accentColor
                renderColorSwatches()
                refreshAdvancedValues()
                refreshPreview()
            }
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
        ColorSlot(YAAZH_COLOR_APP_BG, "பயன்பாட்டு பின்னணி", "App Background", 0xFFFBF7ED.toInt()),
        ColorSlot(YAAZH_COLOR_CARD_BG, "அட்டை பின்னணி", "Card Surface", 0xFFFFFEFA.toInt()),
        ColorSlot(YAAZH_COLOR_CHROME_BAR, "மேல்/கீழ் பட்டை நிறம்", "Header & Bottom Bar", 0xFF093827.toInt()),
        ColorSlot(YAAZH_COLOR_ACCENT, "தங்க / அலங்கார நிறம்", "Gold Accent Color", 0xFFC89223.toInt()),
        ColorSlot(YAAZH_COLOR_HEADING, "தலைப்பு நிறம்", "Heading Accent", 0xFF0D5942.toInt()),
        ColorSlot(YAAZH_COLOR_PRIMARY_TEXT, "முதன்மை எழுத்து", "Primary Text", 0xFF1D241E.toInt()),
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
        ScaleSlot(YAAZH_SCALE_FESTIVAL_NAME, "பண்டிகை பெயர் அளவு", "Festival Label Size"),
        ScaleSlot(YAAZH_SCALE_FESTIVAL_ICON, "பண்டிகை ஐகான் அளவு", "Festival Icon Size"),
        ScaleSlot(YAAZH_SCALE_PERSONAL_ICON, "தனிப்பட்ட ஐகான் அளவு", "Personal Icon Size"),
        ScaleSlot(YAAZH_SCALE_CELL_HEIGHT, "பெட்டி உயரம்", "Cell Height"),
        ScaleSlot(YAAZH_SCALE_BORDER_THICKNESS, "விளிம்பு தடிமன்", "Border Thickness"),
        ScaleSlot(YAAZH_SCALE_CORNER_RADIUS, "மூலை வளைவு", "Corner Radius"),
        ScaleSlot(YAAZH_SCALE_HEADER_BANNER, "தலைப்பு பேனர் உயரம்", "Header Banner Size")
    )

    private fun sectionTitle(parent: LinearLayout, ta: String, en: String) {
        val density = resources.displayMetrics.density
        val palette = previewPalette()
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

    private fun sliderRow(
        parent: LinearLayout,
        id: String,
        ta: String,
        en: String,
        min: Int,
        max: Int,
        initial: Int,
        suffix: String,
        onChanged: (Int) -> Unit,
    ) {
        val row = YaazhSliderControls.buildSliderRow(
            ctx = this,
            palette = previewPalette(),
            title = YaazhLabels.pickUi(this, ta, en, en),
            min = min,
            max = max,
            initial = initial,
            unitSuffix = suffix,
            onValueChanged = { v ->
                onChanged(v)
                refreshPreview()
            }
        )
        sliderRows[id] = row
        parent.addView(row)
    }

    private fun colorRow(parent: LinearLayout, slot: ColorSlot) {
        val density = resources.displayMetrics.density
        val palette = previewPalette()
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = (48 * density).toInt()
            setPadding(0, (7 * density).toInt(), 0, (7 * density).toInt())
            setOnClickListener {
                val curPalette = previewPalette()
                val current = colorTemps[slot.key]?.takeIf { it != 0 } ?: defaultForColorSlot(slot, curPalette)
                ColorPickerDialog(this@YaazhCustomizationActivity, current, true) { wasPositive, newColor ->
                    if (wasPositive) {
                        colorTemps[slot.key] = newColor
                        refreshAdvancedValues()
                        refreshPreview()
                    }
                }
            }
            setOnLongClickListener {
                colorTemps[slot.key] = 0
                refreshAdvancedValues()
                refreshPreview()
                toast(YaazhLabels.pickCompact(this@YaazhCustomizationActivity, "நிறம் மீட்கப்பட்டது", "Color reset"))
                true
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
                setColor(defaultForColorSlot(slot, palette))
                setStroke((1 * density).toInt(), palette.borderColor)
            }
        }
        colorSwatchViews[slot.key] = swatch
        row.addView(swatch)
        parent.addView(row)
    }

    private fun defaultForColorSlot(slot: ColorSlot, palette: YaazhThemeHelper.HeritagePalette): Int {
        return when (slot.key) {
            YAAZH_COLOR_APP_BG -> palette.backgroundColor
            YAAZH_COLOR_CARD_BG -> palette.cardColor
            YAAZH_COLOR_HEADING -> palette.headingColor
            YAAZH_COLOR_PRIMARY_TEXT -> palette.textColor
            YAAZH_COLOR_CELL_BG_NORMAL, YAAZH_COLOR_CELL_BG_FESTIVAL -> palette.tileNormalBg
            YAAZH_COLOR_CELL_BG_GOVT -> palette.tileGovtBg
            YAAZH_COLOR_BORDER_NORMAL -> palette.borderColor
            YAAZH_COLOR_TODAY_DATE -> if (palette.isDark) palette.accentColor else 0xFF093020.toInt()
            YAAZH_COLOR_FESTIVAL_DATE -> palette.textColor
            YAAZH_COLOR_TAMIL_NORMAL, YAAZH_COLOR_TAMIL_FESTIVAL -> palette.accentColor
            else -> slot.defaultColor
        }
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
        val palette = previewPalette()
        fun adaptBg(key: String, fallback: Int): Int =
            YaazhThemeHelper.adaptTileFillColor(colorTemps[key] ?: 0, palette, fallback)
        fun adaptInk(key: String, bg: Int, fallback: Int): Int =
            YaazhThemeHelper.adaptTileInkColor(colorTemps[key] ?: 0, bg, fallback)
        val density = resources.displayMetrics.density
        val radius = 8 * density * ((scaleTemps[YAAZH_SCALE_CORNER_RADIUS] ?: 100) / 100f)
        val gregScale = (scaleTemps[YAAZH_SCALE_GREGORIAN_TEXT] ?: 100) / 100f
        val tamilScale = (scaleTemps[YAAZH_SCALE_TAMIL_TEXT] ?: 100) / 100f
        val bgs = intArrayOf(
            adaptBg(YAAZH_COLOR_CELL_BG_NORMAL, palette.tileNormalBg),
            adaptBg(YAAZH_COLOR_CELL_BG_SUNDAY, palette.tileNormalBg),
            adaptBg(YAAZH_COLOR_CELL_BG_FESTIVAL, palette.tileGovtBg),
            palette.tileTodayBg
        )
        val numbers = intArrayOf(
            palette.textColor,
            adaptInk(YAAZH_COLOR_GOVT_DATE, bgs[1], 0xFFE05246.toInt()),
            adaptInk(YAAZH_COLOR_FESTIVAL_DATE, bgs[2], palette.textColor),
            adaptInk(YAAZH_COLOR_TODAY_DATE, bgs[3], palette.headingColor)
        )
        val tamilFallback = if (palette.isDark) palette.accentColor else 0xFF8E6411.toInt()
        val tamils = intArrayOf(
            adaptInk(YAAZH_COLOR_TAMIL_NORMAL, bgs[0], tamilFallback),
            adaptInk(YAAZH_COLOR_TAMIL_NORMAL, bgs[1], tamilFallback),
            adaptInk(YAAZH_COLOR_TAMIL_FESTIVAL, bgs[2], tamilFallback),
            palette.headingColor
        )
        sampleCells.forEachIndexed { index, cell ->
            cell.background = GradientDrawable().apply {
                setColor(bgs[index])
                cornerRadius = radius
                setStroke(
                    if (index == 3) (2 * density).toInt() else (1 * density).toInt(),
                    if (index == 3) selectedAccentColor else palette.borderColor
                )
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

        buildAppearanceAndAssetSections(parent)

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
        sliderRow(parent, "personalMax", "அதிகபட்ச உருப்படிகள்", "Max Items Shown", 1, 12, selPersonalMax, "") {
            selPersonalMax = it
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

        sectionTitle(parent, "அளவுகள் (இழுத்து அல்லது எண் தட்டி மாற்றவும்)", "Sizes (Slide or tap number)")
        scaleSlots.forEach { slot ->
            sliderRow(
                parent = parent,
                id = "scale_${slot.key}",
                ta = slot.labelTa,
                en = slot.labelEn,
                min = 60,
                max = 160,
                initial = scaleTemps[slot.key] ?: 100,
                suffix = "%"
            ) { v ->
                scaleTemps[slot.key] = v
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
        heroHighlightState?.let { st ->
            YaazhHeroHighlightCustomUi.buildSection(
                activity = this,
                parent = parent,
                state = st,
                palette = previewPalette(),
                addSectionTitle = ::sectionTitle,
                addCycleRow = ::cycleRow,
                addSliderRow = ::sliderRow
            )
        }

        sectionTitle(parent, "விட்ஜெட் & கண்ணாடி தீம்", "OriginOS Glass Widgets")
        cycleRow(parent, "widgetGlassStyle", "விட்ஜெட் கண்ணாடி பாணி", "Widget Glass Style", { widgetGlassLabel() }) {
            selWidgetGlassStyle = when (selWidgetGlassStyle) {
                WIDGET_GLASS_FROST -> WIDGET_GLASS_EMERALD
                WIDGET_GLASS_EMERALD -> WIDGET_GLASS_SMOKE
                WIDGET_GLASS_SMOKE -> WIDGET_GLASS_CREAM
                else -> WIDGET_GLASS_FROST
            }
        }
        cycleRow(parent, "widgetTamilBadge", "தமிழ் தேதி அடையாளம்", "Widget Tamil Badge", {
            visibilityLabel(selWidgetShowTamilBadge)
        }) { selWidgetShowTamilBadge = !selWidgetShowTamilBadge }
        cycleRow(parent, "widgetLiveChip", "நல்ல நேரம் / ராகு சில்", "Widget Live Time Chip", {
            visibilityLabel(selWidgetShowLiveChip)
        }) { selWidgetShowLiveChip = !selWidgetShowLiveChip }
        sliderRow(
            parent, "widgetTextScale", "விட்ஜெட் எழுத்து அளவு", "Widget Text Size",
            70, 150, selWidgetTextScale, "%"
        ) { selWidgetTextScale = it }
        sliderRow(
            parent, "widgetCount", "உருப்படிகள் எண்ணிக்கை", "Visible Events",
            1, 10, selWidgetCount, ""
        ) { selWidgetCount = it }
        cycleRow(parent, "widgetCats", "பிரிவுகள்", "Categories", { widgetCategoryLabel() }) {
            selWidgetCategories = when (selWidgetCategories) {
                "" -> "birthday,wedding_anniversary,anniversary"
                "birthday,wedding_anniversary,anniversary" -> "medical,appointment,meeting,work,travel,education"
                else -> ""
            }
        }

        sectionTitle(parent, "தீம் முன்னமைவுகள்", "Light Theme Presets")
        val presetNames = listOf(
            "Emerald Mist ★" to "emerald",
            "Pearl Bento Glass ✨" to "pearl",
            "Morning Azure ✨" to "sky",
            "YAAZH Original" to "original",
            "Antique Gold" to "gold",
            "Warm Cream" to "cream",
            "Lotus Rose" to "lotus",
            "Peacock Lagoon" to "peacock",
            "Vaikasi Indigo" to "indigo",
            "Minimal Light" to "minlight",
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

    private fun buildAppearanceAndAssetSections(parent: LinearLayout) {
        sectionTitle(parent, "பாரம்பரிய தீம் தொகுப்பு", "12 Curated Light Themes")
        themeGalleryContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        parent.addView(themeGalleryContainer)

        cycleRow(parent, "iconStyle", "ஐகான் பாணி", "Icon Style", { iconStyleLabel() }) {
            selIconStyle = when (selIconStyle) {
                ICON_STYLE_AUTO -> ICON_STYLE_ORIGINAL
                ICON_STYLE_ORIGINAL -> ICON_STYLE_HALO
                ICON_STYLE_HALO -> ICON_STYLE_SOFT_PILL
                ICON_STYLE_SOFT_PILL -> ICON_STYLE_TINT_ACCENT
                else -> ICON_STYLE_AUTO
            }
        }
        cycleRow(parent, "categoryIcons", "நிகழ்வு வகை ஐகான்கள்", "Event Category Icons", {
            YaazhLabels.pickCompact(this, "தனிப்பயன்", "Customize")
        }) {
            YaazhCustomAssetsUiHelper.showCategoryIconsDialog(
                context = this,
                onPickImageForCategory = { typeId ->
                    launchAssetPicker(YaazhCustomAssets.categorySlot(typeId), isIcon = true)
                },
                onChanged = {
                    updateWidgets()
                    refreshPreview()
                }
            )
        }

        sectionTitle(parent, "உங்கள் சொந்த படங்கள் & ஐகான்கள்", "Your Own Images & Assets")
        addCustomAssetRow(parent, YaazhCustomAssets.SLOT_MONTH_BANNER, "மாத முகப்பு படம்", "Month Banner Image")
        addCustomAssetRow(parent, YaazhCustomAssets.SLOT_DAY_BANNER, "நாள் முகப்பு படம்", "Day Banner Image")
        addCustomAssetRow(parent, YaazhCustomAssets.SLOT_MORE_BANNER, "மேலும் முகப்பு படம்", "More Banner Image")
        addCustomAssetRow(parent, YaazhCustomAssets.SLOT_WALLPAPER, "பயன்பாட்டு பின்னணி படம்", "App Wallpaper Photo")
        sliderRow(
            parent, "wallpaperDim", "பின்னணி மங்கல்", "Wallpaper Dim Opacity",
            0, 90, selWallpaperDim, "%"
        ) { selWallpaperDim = it }
        addCustomAssetRow(
            parent,
            YaazhCustomAssets.SLOT_BRAND_CREST,
            "யாழ் இலச்சினை (லோகோ)",
            "Center Brand Crest",
            isIcon = true
        )
    }

    private fun addCustomAssetRow(
        parent: LinearLayout,
        slotKey: String,
        ta: String,
        en: String,
        isIcon: Boolean = false,
    ) {
        cycleRow(parent, "asset_$slotKey", ta, en, { assetSlotStatusLabel(slotKey) }) {
            if (YaazhCustomAssets.hasCustomAsset(this, slotKey)) {
                val dlg = YaazhDialogHelper.builder(this)
                    .setTitle(YaazhLabels.pickCompact(this, ta, en))
                    .setItems(
                        arrayOf(
                            YaazhLabels.pickCompact(this, "புதிய படம் தேர்வு", "Choose New Image"),
                            YaazhLabels.pickCompact(this, "இயல்புநிலைக்கு மீட்டு", "Reset to Default")
                        )
                    ) { _, which ->
                        if (which == 0) {
                            launchAssetPicker(slotKey, isIcon)
                        } else {
                            YaazhCustomAssets.clearAsset(this, slotKey)
                            refreshAdvancedValues()
                            refreshPreview()
                            updateWidgets()
                        }
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .create()
                YaazhDialogHelper.showStyled(dlg, this)
            } else {
                launchAssetPicker(slotKey, isIcon)
            }
        }
    }

    private fun launchAssetPicker(slotKey: String, isIcon: Boolean) {
        pendingAssetSlot = slotKey
        pendingAssetIsIcon = isIcon
        pickAssetLauncher.launch(arrayOf("image/*"))
    }

    private fun assetSlotStatusLabel(slotKey: String): String {
        return if (YaazhCustomAssets.hasCustomAsset(this, slotKey)) {
            YaazhLabels.pickCompact(this, "சொந்த படம் ✓", "Custom ✓")
        } else {
            YaazhLabels.pickCompact(this, "தேர்வு செய்", "Choose")
        }
    }

    private fun widgetGlassLabel(): String = when (selWidgetGlassStyle) {
        WIDGET_GLASS_EMERALD -> YaazhLabels.pickCompact(this, "மரகதக் கண்ணாடி", "Emerald Glass")
        WIDGET_GLASS_SMOKE -> YaazhLabels.pickCompact(this, "புகைக் கண்ணாடி", "Smoked Glass")
        WIDGET_GLASS_CREAM -> YaazhLabels.pickCompact(this, "கிரீம் அட்டை", "Warm Cream")
        else -> YaazhLabels.pickCompact(this, "பனிக்கண்ணாடி (Glass)", "Frosted Glass")
    }

    private fun iconStyleLabel(): String = when (selIconStyle) {
        ICON_STYLE_ORIGINAL -> YaazhLabels.pickCompact(this, "அசல்", "Original")
        ICON_STYLE_HALO -> YaazhLabels.pickCompact(this, "தங்க வளையம்", "Gold Halo")
        ICON_STYLE_SOFT_PILL -> YaazhLabels.pickCompact(this, "மென் பெட்டி", "Soft Pill")
        ICON_STYLE_TINT_ACCENT -> YaazhLabels.pickCompact(this, "நிற ஐகான்", "Accent Tint")
        else -> YaazhLabels.pickCompact(this, "தானியங்கி", "Auto")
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
        sliderRows["personalMax"]?.let { YaazhSliderControls.updateSliderValue(it, selPersonalMax) }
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
        val palette = previewPalette()
        cycleValueViews["widgetGlassStyle"]?.text = widgetGlassLabel()
        cycleValueViews["widgetTamilBadge"]?.text = visibilityLabel(selWidgetShowTamilBadge)
        cycleValueViews["widgetLiveChip"]?.text = visibilityLabel(selWidgetShowLiveChip)
        sliderRows["widgetTextScale"]?.let { YaazhSliderControls.updateSliderValue(it, selWidgetTextScale) }
        cycleValueViews["iconStyle"]?.text = iconStyleLabel()
        sliderRows["wallpaperDim"]?.let { YaazhSliderControls.updateSliderValue(it, selWallpaperDim) }
        listOf(
            YaazhCustomAssets.SLOT_MONTH_BANNER,
            YaazhCustomAssets.SLOT_DAY_BANNER,
            YaazhCustomAssets.SLOT_MORE_BANNER,
            YaazhCustomAssets.SLOT_WALLPAPER,
            YaazhCustomAssets.SLOT_BRAND_CREST
        ).forEach { slot ->
            cycleValueViews["asset_$slot"]?.text = assetSlotStatusLabel(slot)
        }
        sliderRows["widgetCount"]?.let { YaazhSliderControls.updateSliderValue(it, selWidgetCount) }
        cycleValueViews["widgetCats"]?.text = widgetCategoryLabel()
        scaleSlots.forEach { slot ->
            sliderRows["scale_${slot.key}"]?.let {
                YaazhSliderControls.updateSliderValue(it, scaleTemps[slot.key] ?: 100)
            }
        }
        colorSlots.forEach { slot ->
            val swatch = colorSwatchViews[slot.key] ?: return@forEach
            val colorValue = colorTemps[slot.key]?.takeIf { it != 0 } ?: defaultForColorSlot(slot, palette)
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
        selectedThemePreset = HERITAGE_BG_EMERALD_MIST
        selRowMode = ROW_MODE_ADAPTIVE
        selAccountMode = ACCOUNT_BAR_COMPACT
        selAnimStyle = ANIMATION_SLIDE
        selAnimDuration = ANIMATION_DURATION_NORMAL
        selShowFestivalNames = true
        selShowPersonalSection = true
        selPersonalMax = 4
        selWidgetCount = 5
        selWidgetCategories = ""
        selWidgetGlassStyle = WIDGET_GLASS_FROST
        selWidgetShowTamilBadge = true
        selWidgetShowLiveChip = true
        selWidgetTextScale = 100
        selIconStyle = ICON_STYLE_AUTO
        selWallpaperDim = 55
        panchTemps.keys.forEach { panchTemps[it] = true }
        renderColorSwatches()
        refreshAdvancedValues()
        refreshPreview()
    }

    @Suppress("CyclomaticComplexMethod")
    private fun applyThemePreset(id: String) {
        fun clearColors() {
            colorTemps.keys.forEach { colorTemps[it] = 0 }
        }
        when (id) {
            "pearl" -> {
                clearColors()
                selectedThemePreset = HERITAGE_BG_PEARL_BENTO
                selectedAccentColor = 0xFFD4A74A.toInt()
                selectedBoxStyle = DATE_BOX_ROUNDED
                selectedBorderStyle = BORDER_STYLE_SOLID
            }
            "sky" -> {
                clearColors()
                selectedThemePreset = HERITAGE_BG_MORNING_SKY
                selectedAccentColor = 0xFFC9972C.toInt()
                selectedBoxStyle = DATE_BOX_ROUNDED
                selectedBorderStyle = BORDER_STYLE_SOLID
            }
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
            "lotus" -> {
                selectedThemePreset = HERITAGE_BG_LOTUS_ROSE
                selectedAccentColor = getColor(R.color.yaazh_festival_crimson)
            }
            "peacock" -> {
                selectedThemePreset = HERITAGE_BG_PEACOCK_TEAL
                selectedAccentColor = getColor(R.color.yaazh_emerald_primary)
            }
            "indigo" -> {
                selectedThemePreset = HERITAGE_BG_SAFFRON_SAND
                selectedAccentColor = getColor(R.color.yaazh_antique_gold)
            }
            "minlight" -> {
                selectedThemePreset = HERITAGE_BG_EMERALD_MIST
                selectedBoxStyle = DATE_BOX_MINIMAL
                selectedBorderStyle = BORDER_STYLE_SOLID
            }
            "contrast" -> {
                selectedThemePreset = HERITAGE_BG_ROYAL_CRIMSON
                selectedAccentColor = getColor(R.color.yaazh_antique_gold_bright)
                scaleTemps[YAAZH_SCALE_GREGORIAN_TEXT] = 115
                scaleTemps[YAAZH_SCALE_TAMIL_TEXT] = 115
            }
            else -> {
                clearColors()
                scaleTemps.keys.forEach { scaleTemps[it] = 100 }
                selectedThemePreset = HERITAGE_BG_EMERALD_MIST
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
        val dlg = YaazhDialogHelper.builder(this)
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
            .create()
        YaazhDialogHelper.showStyled(dlg, this)
    }

    private fun showThemeActionsDialog(name: String) {
        val dlg = YaazhDialogHelper.builder(this)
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
            .create()
        YaazhDialogHelper.showStyled(dlg, this)
    }

    private fun promptThemeName(existingName: String?, callback: (String) -> Unit) {
        val palette = previewPalette()
        val input = EditText(this).apply {
            if (existingName != null) setText(existingName)
            setTextColor(palette.textColor)
            setHintTextColor(palette.mutedTextColor)
            hint = YaazhLabels.pickCompact(this@YaazhCustomizationActivity, "தீம் பெயர்", "Theme name")
        }
        val dlg = YaazhDialogHelper.builder(this)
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
            .create()
        YaazhDialogHelper.showStyled(dlg, this)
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
        val selStroke = (SELECTED_STROKE_DP * density).toInt()
        val normStroke = (NORMAL_STROKE_DP * density).toInt()

        val goldFill = palette.pillBgColor
        val emeraldFill = palette.elevatedCardColor
        val boxItems = listOf(
            Triple(binding.boxRounded, DATE_BOX_ROUNDED, Pair(CORNER_ROUNDED_DP, palette.cardColor)),
            Triple(binding.boxGold, DATE_BOX_GOLD_FRAME, Pair(CORNER_GOLD_DP, goldFill)),
            Triple(binding.boxEmerald, DATE_BOX_EMERALD_PILL, Pair(CORNER_EMERALD_DP, emeraldFill)),
            Triple(binding.boxMinimal, DATE_BOX_MINIMAL, Pair(CORNER_MINIMAL_DP, palette.cardColor))
        )
        boxItems.forEach { (view, style, spec) ->
            val isSel = style == selectedBox
            (view as? TextView)?.setTextColor(
                if (style == DATE_BOX_GOLD_FRAME) palette.pillTextColor else palette.textColor
            )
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
        val selStroke = (SELECTED_STROKE_DP * density).toInt()
        val normStroke = (NORMAL_STROKE_DP * density).toInt()
        val radiusPx = CARD_CORNER_DP * density

        listOf(
            binding.fontClassic to FONT_STYLE_CLASSIC,
            binding.fontBold to FONT_STYLE_BOLD_HERITAGE,
            binding.fontSerif to FONT_STYLE_SERIF
        ).forEach { (view, fStyle) ->
            val isSel = fStyle == selectedFont
            view.setTextColor(if (isSel) palette.pillTextColor else palette.textColor)
            view.background = GradientDrawable().apply {
                setColor(if (isSel) palette.pillBgColor else palette.cardColor)
                cornerRadius = radiusPx
                setStroke(if (isSel) selStroke else normStroke, if (isSel) accent else palette.borderColor)
            }
        }

        val themes = listOf(
            Triple(binding.themeCream, HERITAGE_BG_CREAM, R.drawable.art_yaazh_year_courtyard),
            Triple(binding.themeTempleGold, HERITAGE_BG_TEMPLE_GOLD, R.drawable.art_yaazh_day_banner),
            Triple(binding.themeEmeraldMist, HERITAGE_BG_EMERALD_MIST, R.drawable.art_yaazh_month_header),
            Triple(binding.themeDarkForest, HERITAGE_BG_LOTUS_ROSE, R.drawable.art_yaazh_year_courtyard)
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
