@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.ui

import org.fossify.calendar.R
import org.fossify.calendar.helpers.HERITAGE_BG_MORNING_SKY
import org.fossify.calendar.helpers.HERITAGE_BG_PEARL_BENTO

internal object YaazhModernThemes {
    val specs: List<YaazhThemesCatalog.ThemeSpec> = listOf(
        YaazhThemesCatalog.ThemeSpec(
            id = HERITAGE_BG_PEARL_BENTO,
            nameTa = "முத்து பென்டோ",
            nameEn = "Pearl Bento Glass",
            isDarkFirst = false,
            previewArtRes = R.drawable.art_yaazh_year_courtyard,
            light = YaazhThemeHelper.HeritagePalette(
                backgroundColor = 0xFFF3F6F4.toInt(),
                cardColor = 0xFFFFFFFF.toInt(),
                elevatedCardColor = 0xFFEAF3EE.toInt(),
                borderColor = 0xFFD4E2D9.toInt(),
                textColor = 0xFF102019.toInt(),
                mutedTextColor = 0xFF4F665B.toInt(),
                primaryColor = 0xFF0B614B.toInt(),
                accentColor = 0xFFD4A74A.toInt(),
                headingColor = 0xFF0B614B.toInt(),
                pillBgColor = 0xFFE5F4EC.toInt(),
                pillTextColor = 0xFF094233.toInt(),
                specialCardFill = 0xFFF8FCFA.toInt(),
                tileNormalBg = 0xFFFFFFFF.toInt(),
                tileTodayBg = 0xFFDDF3E8.toInt(),
                tileGovtBg = 0xFFFFF0F1.toInt(),
                chromeBarColor = 0xFF084B3A.toInt(),
                isDark = false
            ),
            dark = YaazhThemeHelper.HeritagePalette(
                backgroundColor = 0xFFF3F6F4.toInt(),
                cardColor = 0xFFFFFFFF.toInt(),
                elevatedCardColor = 0xFFEAF3EE.toInt(),
                borderColor = 0xFFD4E2D9.toInt(),
                textColor = 0xFF102019.toInt(),
                mutedTextColor = 0xFF4F665B.toInt(),
                primaryColor = 0xFF0B614B.toInt(),
                accentColor = 0xFFD4A74A.toInt(),
                headingColor = 0xFF0B614B.toInt(),
                pillBgColor = 0xFFE5F4EC.toInt(),
                pillTextColor = 0xFF094233.toInt(),
                specialCardFill = 0xFFF8FCFA.toInt(),
                tileNormalBg = 0xFFFFFFFF.toInt(),
                tileTodayBg = 0xFFDDF3E8.toInt(),
                tileGovtBg = 0xFFFFF0F1.toInt(),
                chromeBarColor = 0xFF084B3A.toInt(),
                isDark = false
            )
        ),
        YaazhThemesCatalog.ThemeSpec(
            id = HERITAGE_BG_MORNING_SKY,
            nameTa = "வானவில் காலை",
            nameEn = "Morning Azure",
            isDarkFirst = false,
            previewArtRes = R.drawable.art_yaazh_year_courtyard,
            light = YaazhThemeHelper.HeritagePalette(
                backgroundColor = 0xFFF2F6FC.toInt(),
                cardColor = 0xFFFFFFFF.toInt(),
                elevatedCardColor = 0xFFE8F0FE.toInt(),
                borderColor = 0xFFD0DEF2.toInt(),
                textColor = 0xFF0F1B33.toInt(),
                mutedTextColor = 0xFF4E607E.toInt(),
                primaryColor = 0xFF1E40AF.toInt(),
                accentColor = 0xFFC9972C.toInt(),
                headingColor = 0xFF1E3A8A.toInt(),
                pillBgColor = 0xFFE0EBFF.toInt(),
                pillTextColor = 0xFF172554.toInt(),
                specialCardFill = 0xFFF7FAFF.toInt(),
                tileNormalBg = 0xFFFFFFFF.toInt(),
                tileTodayBg = 0xFFDBEAFE.toInt(),
                tileGovtBg = 0xFFFFF1F2.toInt(),
                chromeBarColor = 0xFF162D6E.toInt(),
                isDark = false
            ),
            dark = YaazhThemeHelper.HeritagePalette(
                backgroundColor = 0xFFF2F6FC.toInt(),
                cardColor = 0xFFFFFFFF.toInt(),
                elevatedCardColor = 0xFFE8F0FE.toInt(),
                borderColor = 0xFFD0DEF2.toInt(),
                textColor = 0xFF0F1B33.toInt(),
                mutedTextColor = 0xFF4E607E.toInt(),
                primaryColor = 0xFF1E40AF.toInt(),
                accentColor = 0xFFC9972C.toInt(),
                headingColor = 0xFF1E3A8A.toInt(),
                pillBgColor = 0xFFE0EBFF.toInt(),
                pillTextColor = 0xFF172554.toInt(),
                specialCardFill = 0xFFF7FAFF.toInt(),
                tileNormalBg = 0xFFFFFFFF.toInt(),
                tileTodayBg = 0xFFDBEAFE.toInt(),
                tileGovtBg = 0xFFFFF1F2.toInt(),
                chromeBarColor = 0xFF162D6E.toInt(),
                isDark = false
            )
        )
    )
}
