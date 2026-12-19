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
import android.widget.RadioButton
import android.widget.RadioGroup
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        supportActionBar?.hide()
        setupEdgeToEdge(
            padTopSystem = listOf(binding.customHeaderBar),
            padBottomImeAndSystem = listOf(binding.customRoot),
        )

        selectedAccentColor = config.yaazhTileAccentColor
        binding.customBackBtn.setOnClickListener { finish() }

        loadBoxAndBorderSelections()
        loadFontAndThemeSelections()
        renderColorSwatches()
        setupListeners()
        refreshPreview()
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
            row.addView(createSwatchView(colorVal, sizePx, marginPx, density))
        }
    }

    private fun createSwatchView(
        colorVal: Int,
        sizePx: Int,
        marginPx: Int,
        density: Float,
    ): View {
        val selected = colorVal == selectedAccentColor
        val strokePx = if (selected) (SWATCH_SELECTED_STROKE_DP * density).toInt() else 1
        val strokeColor = if (selected) Color.BLACK else Color.LTGRAY
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(colorVal)
            setStroke(strokePx, strokeColor)
        }
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply {
                marginEnd = marginPx
            }
            background = bg
            setOnClickListener {
                selectedAccentColor = colorVal
                renderColorSwatches()
                refreshPreview()
            }
        }
    }

    private fun loadBoxAndBorderSelections() {
        val boxId = mapOf(
            DATE_BOX_ROUNDED to R.id.box_rounded,
            DATE_BOX_EMERALD_PILL to R.id.box_emerald,
            DATE_BOX_MINIMAL to R.id.box_minimal
        )[config.dateBoxStyle] ?: R.id.box_gold
        binding.customDateBoxGroup.check(boxId)

        val borderId = mapOf(
            BORDER_STYLE_DASHED to R.id.border_dashed,
            BORDER_STYLE_NONE to R.id.border_none
        )[config.borderStyle] ?: R.id.border_solid
        binding.customBorderGroup.check(borderId)
    }

    private fun loadFontAndThemeSelections() {
        val fontId = mapOf(
            FONT_STYLE_BOLD_HERITAGE to R.id.font_bold,
            FONT_STYLE_SERIF to R.id.font_serif
        )[config.yaazhFontStyle] ?: R.id.font_classic
        binding.customFontGroup.check(fontId)

        val themeId = mapOf(
            HERITAGE_BG_TEMPLE_GOLD to R.id.theme_temple_gold,
            HERITAGE_BG_EMERALD_MIST to R.id.theme_emerald_mist,
            HERITAGE_BG_DARK_FOREST to R.id.theme_dark_forest
        )[config.heritageBgPreset] ?: R.id.theme_cream
        binding.customThemeGroup.check(themeId)
    }

    private fun setupListeners() {
        binding.customDateBoxGroup.setOnCheckedChangeListener { _, _ -> refreshPreview() }
        binding.customBorderGroup.setOnCheckedChangeListener { _, _ -> refreshPreview() }
        binding.customFontGroup.setOnCheckedChangeListener { _, _ -> refreshPreview() }
        binding.customThemeGroup.setOnCheckedChangeListener { _, _ -> refreshPreview() }

        binding.customApplyBtn.setOnClickListener {
            saveChoices()
            YaazhThemeHelper.applyPresetToFossifyTheme(this, YaazhCustomizationMapper.themePreset(binding))
            updateWidgets()
            toast(R.string.yaazh_customization_saved)
            finish()
        }
    }

    private fun saveChoices() {
        config.dateBoxStyle = YaazhCustomizationMapper.boxStyle(binding)
        config.borderStyle = YaazhCustomizationMapper.borderStyle(binding)
        config.yaazhFontStyle = YaazhCustomizationMapper.fontStyle(binding)
        config.heritageBgPreset = YaazhCustomizationMapper.themePreset(binding)
        config.yaazhTileAccentColor = selectedAccentColor
    }

    private fun refreshPreview() {
        val boxStyle = YaazhCustomizationMapper.boxStyle(binding)
        val borderStyle = YaazhCustomizationMapper.borderStyle(binding)
        val fontStyle = YaazhCustomizationMapper.fontStyle(binding)
        val palette = YaazhThemeHelper.getPalette(this, YaazhCustomizationMapper.themePreset(binding))
        binding.customRoot.setBackgroundColor(palette.backgroundColor)
        binding.customScroll.setBackgroundColor(palette.backgroundColor)

        val density = resources.displayMetrics.density
        val corner = if (boxStyle == DATE_BOX_ROUNDED) PREVIEW_ROUND_CORNER_DP else PREVIEW_STD_CORNER_DP
        val radiusPx = corner * density

        if (borderStyle == BORDER_STYLE_DASHED) {
            val radii = FloatArray(RADII_COUNT) { radiusPx }
            val shape = ShapeDrawable(RoundRectShape(radii, null, null)).apply {
                paint.color = selectedAccentColor
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = PREVIEW_STROKE_DP * density
                paint.pathEffect = DashPathEffect(floatArrayOf(DASH_LEN, DASH_LEN), 0f)
            }
            binding.customPreviewCard.background = shape
        } else {
            binding.customPreviewCard.background = GradientDrawable().apply {
                setColor(
                    if (boxStyle == DATE_BOX_EMERALD_PILL) {
                        getColor(R.color.yaazh_emerald_surface)
                    } else {
                        palette.cardColor
                    }
                )
                cornerRadius = radiusPx
                if (borderStyle != BORDER_STYLE_NONE) {
                    setStroke((PREVIEW_STROKE_DP * density).toInt(), selectedAccentColor)
                }
            }
        }

        binding.customPreviewTamil.setTextColor(palette.primaryColor)
        binding.customPreviewGregorian.setTextColor(palette.textColor)
        val tf = when (fontStyle) {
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

        listOf(
            binding.customDateBoxGroup,
            binding.customBorderGroup,
            binding.customFontGroup,
            binding.customThemeGroup
        ).forEach { tintRadioGroup(it, palette.textColor) }
    }

    private fun tintRadioGroup(group: RadioGroup, color: Int) {
        for (i in 0 until group.childCount) {
            (group.getChildAt(i) as? RadioButton)?.setTextColor(color)
        }
    }

    companion object {
        private const val SWATCH_SIZE_DP = 34
        private const val SWATCH_MARGIN_DP = 10
        private const val SWATCH_SELECTED_STROKE_DP = 3
        private const val PREVIEW_ROUND_CORNER_DP = 22f
        private const val PREVIEW_STD_CORNER_DP = 12f
        private const val PREVIEW_STROKE_DP = 2f
        private const val RADII_COUNT = 8
        private const val DASH_LEN = 12f
    }
}

private object YaazhCustomizationMapper {
    fun themePreset(b: ActivityYaazhCustomizationBinding): Int = when (b.customThemeGroup.checkedRadioButtonId) {
        R.id.theme_temple_gold -> HERITAGE_BG_TEMPLE_GOLD
        R.id.theme_emerald_mist -> HERITAGE_BG_EMERALD_MIST
        R.id.theme_dark_forest -> HERITAGE_BG_DARK_FOREST
        else -> HERITAGE_BG_CREAM
    }

    fun boxStyle(b: ActivityYaazhCustomizationBinding): Int = when (b.customDateBoxGroup.checkedRadioButtonId) {
        R.id.box_rounded -> DATE_BOX_ROUNDED
        R.id.box_emerald -> DATE_BOX_EMERALD_PILL
        R.id.box_minimal -> DATE_BOX_MINIMAL
        else -> DATE_BOX_GOLD_FRAME
    }

    fun borderStyle(b: ActivityYaazhCustomizationBinding): Int = when (b.customBorderGroup.checkedRadioButtonId) {
        R.id.border_dashed -> BORDER_STYLE_DASHED
        R.id.border_none -> BORDER_STYLE_NONE
        else -> BORDER_STYLE_SOLID
    }

    fun fontStyle(b: ActivityYaazhCustomizationBinding): Int = when (b.customFontGroup.checkedRadioButtonId) {
        R.id.font_bold -> FONT_STYLE_BOLD_HERITAGE
        R.id.font_serif -> FONT_STYLE_SERIF
        else -> FONT_STYLE_CLASSIC
    }
}
