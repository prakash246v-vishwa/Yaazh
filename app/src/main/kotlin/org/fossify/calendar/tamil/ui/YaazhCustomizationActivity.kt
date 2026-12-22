package org.fossify.calendar.tamil.ui

import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RoundRectShape
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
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
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.viewBinding

class YaazhCustomizationActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityYaazhCustomizationBinding::inflate)
    private var selectedAccentColor: Int = 0
    private var selectedBoxStyle: Int = DATE_BOX_GOLD_FRAME
    private var selectedBorderStyle: Int = BORDER_STYLE_SOLID
    private var selectedFontStyle: Int = FONT_STYLE_CLASSIC
    private var selectedThemePreset: Int = HERITAGE_BG_CREAM

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        supportActionBar?.hide()
        setupEdgeToEdge(
            padTopSystem = listOf(binding.customHeaderBar),
            padBottomImeAndSystem = listOf(binding.customRoot),
        )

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
        refreshPreview()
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

    private fun refreshPreview() {
        val palette = YaazhThemeHelper.getPalette(this, selectedThemePreset)
        binding.customRoot.setBackgroundColor(palette.backgroundColor)
        binding.customScroll.setBackgroundColor(palette.backgroundColor)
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

        binding.customPreviewTamil.setTextColor(palette.primaryColor)
        binding.customPreviewGregorian.setTextColor(palette.textColor)
        val tf = when (selectedFontStyle) {
            FONT_STYLE_BOLD_HERITAGE -> Typeface.DEFAULT_BOLD
            FONT_STYLE_SERIF -> Typeface.SERIF
            else -> Typeface.DEFAULT
        }
        binding.customPreviewTamil.typeface = tf
        binding.customPreviewGregorian.typeface = tf

        listOf(
            binding.customDateBoxLabel,
            binding.customColorsLabel,
            binding.customBorderLabel,
            binding.customFontLabel,
            binding.customThemeLabel
        ).forEach { it.setTextColor(palette.primaryColor) }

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
