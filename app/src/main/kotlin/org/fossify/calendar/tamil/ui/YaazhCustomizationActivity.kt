package org.fossify.calendar.tamil.ui

import android.graphics.Typeface
import android.os.Bundle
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        title = getString(R.string.yaazh_customization_title)

        loadCurrentSelections()
        setupListeners()
        refreshPreview()
    }

    private fun loadCurrentSelections() {
        when (config.dateBoxStyle) {
            DATE_BOX_ROUNDED -> binding.boxRounded.isChecked = true
            DATE_BOX_EMERALD_PILL -> binding.boxEmerald.isChecked = true
            DATE_BOX_MINIMAL -> binding.boxMinimal.isChecked = true
            else -> binding.boxGold.isChecked = true
        }
        when (config.borderStyle) {
            BORDER_STYLE_DASHED -> binding.borderDashed.isChecked = true
            BORDER_STYLE_NONE -> binding.borderNone.isChecked = true
            else -> binding.borderSolid.isChecked = true
        }
        when (config.yaazhFontStyle) {
            FONT_STYLE_BOLD_HERITAGE -> binding.fontBold.isChecked = true
            FONT_STYLE_SERIF -> binding.fontSerif.isChecked = true
            else -> binding.fontClassic.isChecked = true
        }
        when (config.heritageBgPreset) {
            HERITAGE_BG_TEMPLE_GOLD -> binding.themeTempleGold.isChecked = true
            HERITAGE_BG_EMERALD_MIST -> binding.themeEmeraldMist.isChecked = true
            HERITAGE_BG_DARK_FOREST -> binding.themeDarkForest.isChecked = true
            else -> binding.themeCream.isChecked = true
        }
    }

    private fun setupListeners() {
        binding.customDateBoxGroup.setOnCheckedChangeListener { _, _ -> refreshPreview() }
        binding.customBorderGroup.setOnCheckedChangeListener { _, _ -> refreshPreview() }
        binding.customFontGroup.setOnCheckedChangeListener { _, _ -> refreshPreview() }
        binding.customThemeGroup.setOnCheckedChangeListener { _, _ -> refreshPreview() }

        binding.customApplyBtn.setOnClickListener {
            saveChoices()
            YaazhThemeHelper.applyPresetToFossifyTheme(this, selectedThemePreset())
            updateWidgets()
            toast(R.string.event_updated)
            finish()
        }
    }

    private fun selectedThemePreset(): Int = when (binding.customThemeGroup.checkedRadioButtonId) {
        R.id.theme_temple_gold -> HERITAGE_BG_TEMPLE_GOLD
        R.id.theme_emerald_mist -> HERITAGE_BG_EMERALD_MIST
        R.id.theme_dark_forest -> HERITAGE_BG_DARK_FOREST
        else -> HERITAGE_BG_CREAM
    }

    private fun saveChoices() {
        config.dateBoxStyle = when (binding.customDateBoxGroup.checkedRadioButtonId) {
            R.id.box_rounded -> DATE_BOX_ROUNDED
            R.id.box_emerald -> DATE_BOX_EMERALD_PILL
            R.id.box_minimal -> DATE_BOX_MINIMAL
            else -> DATE_BOX_GOLD_FRAME
        }
        config.borderStyle = when (binding.customBorderGroup.checkedRadioButtonId) {
            R.id.border_dashed -> BORDER_STYLE_DASHED
            R.id.border_none -> BORDER_STYLE_NONE
            else -> BORDER_STYLE_SOLID
        }
        config.yaazhFontStyle = when (binding.customFontGroup.checkedRadioButtonId) {
            R.id.font_bold -> FONT_STYLE_BOLD_HERITAGE
            R.id.font_serif -> FONT_STYLE_SERIF
            else -> FONT_STYLE_CLASSIC
        }
        config.heritageBgPreset = selectedThemePreset()
    }

    private fun refreshPreview() {
        saveChoices()
        val palette = YaazhThemeHelper.getPalette(this)
        binding.customScroll.setBackgroundColor(palette.backgroundColor)
        binding.customHeader.setTextColor(palette.primaryColor)
        YaazhThemeHelper.styleCard(binding.customPreviewCard, palette)

        binding.customPreviewTamil.setTextColor(palette.primaryColor)
        binding.customPreviewGregorian.setTextColor(palette.textColor)

        val tf = when (config.yaazhFontStyle) {
            FONT_STYLE_BOLD_HERITAGE -> Typeface.DEFAULT_BOLD
            FONT_STYLE_SERIF -> Typeface.SERIF
            else -> Typeface.DEFAULT
        }
        binding.customPreviewTamil.typeface = tf
        binding.customPreviewGregorian.typeface = tf
    }
}
