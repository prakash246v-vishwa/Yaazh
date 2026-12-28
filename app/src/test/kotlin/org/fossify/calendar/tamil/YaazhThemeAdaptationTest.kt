package org.fossify.calendar.tamil

import androidx.core.graphics.ColorUtils
import org.fossify.calendar.tamil.ui.YaazhCustomAssets
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.calendar.tamil.ui.YaazhThemesCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies all 12 curated Light & Dark YAAZH themes have legible contrast and
 * light-mode custom overrides adapt safely under Dark Mode.
 */
class YaazhThemeAdaptationTest {
    @Test
    fun `all 12 curated themes satisfy contrast and dark flag in both light and dark modes`() {
        assertEquals(12, YaazhThemesCatalog.themes.size)
        YaazhThemesCatalog.themes.forEach { spec ->
            assertFalse("${spec.nameEn} light palette must have isDark=false", spec.light.isDark)
            assertTrue("${spec.nameEn} dark palette must have isDark=true", spec.dark.isDark)

            listOf(spec.light, spec.dark).forEach { palette ->
                val textCardContrast = ColorUtils.calculateContrast(palette.textColor, palette.cardColor)
                val headingCardContrast = ColorUtils.calculateContrast(palette.headingColor, palette.cardColor)
                val pillContrast = ColorUtils.calculateContrast(palette.pillTextColor, palette.pillBgColor)
                assertTrue(
                    "${spec.nameEn} (dark=${palette.isDark}) text/card contrast too low: $textCardContrast",
                    textCardContrast >= 4.5
                )
                assertTrue(
                    "${spec.nameEn} (dark=${palette.isDark}) heading/card contrast too low: $headingCardContrast",
                    headingCardContrast >= 3.2
                )
                assertTrue(
                    "${spec.nameEn} (dark=${palette.isDark}) pill contrast too low: $pillContrast",
                    pillContrast >= 4.0
                )
            }
        }
    }

    @Test
    fun `dark mode adapts light custom tile fill and dark ink to stay legible`() {
        val darkCreamPalette = YaazhThemesCatalog.specFor(0).dark
        val lightWhiteTile = 0xFFFFFDF7.toInt()
        val adaptedTile = YaazhThemeHelper.adaptTileFillColor(
            lightWhiteTile,
            darkCreamPalette,
            darkCreamPalette.tileNormalBg
        )
        assertEquals(darkCreamPalette.tileNormalBg, adaptedTile)

        val darkCharcoalInk = 0xFF093020.toInt()
        val adaptedInk = YaazhThemeHelper.adaptTileInkColor(
            darkCharcoalInk,
            darkCreamPalette.tileNormalBg,
            darkCreamPalette.textColor
        )
        assertNotEquals(darkCharcoalInk, adaptedInk)
        assertTrue(
            ColorUtils.calculateContrast(adaptedInk, darkCreamPalette.tileNormalBg) >= 3.2
        )
    }

    @Test
    fun `custom category asset keys are deterministic and distinct`() {
        val birthday = YaazhCustomAssets.categorySlot("birthday")
        val wedding = YaazhCustomAssets.categorySlot("wedding")
        assertNotEquals(birthday, wedding)
        assertEquals("cat_birthday", birthday)
    }

    @Test
    fun `all 12 preset IDs resolve uniquely and ensureReadableInk repairs low contrast`() {
        val resolvedIds = (0..11).map { YaazhThemesCatalog.specFor(it).id }.toSet()
        assertEquals(12, resolvedIds.size)

        val darkCard = YaazhThemesCatalog.specFor(0).dark.cardColor
        val darkInkOnDark = 0xFF0F5132.toInt()
        val fixedDarkInk = YaazhThemeHelper.ensureReadableInk(
            darkInkOnDark,
            darkCard,
            YaazhThemesCatalog.specFor(0).dark.headingColor
        )
        assertNotEquals(darkInkOnDark, fixedDarkInk)
        assertTrue(ColorUtils.calculateContrast(fixedDarkInk, darkCard) >= 3.2)

        val lightCard = YaazhThemesCatalog.specFor(0).light.cardColor
        val lightInkOnLight = 0xFFF4ECD8.toInt()
        val fixedLightInk = YaazhThemeHelper.ensureReadableInk(
            lightInkOnLight,
            lightCard,
            YaazhThemesCatalog.specFor(0).light.textColor
        )
        assertNotEquals(lightInkOnLight, fixedLightInk)
        assertTrue(ColorUtils.calculateContrast(fixedLightInk, lightCard) >= 3.2)
    }
}
