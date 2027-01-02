@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.ui

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.view.View
import org.fossify.calendar.R
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.helpers.FLAG_ALL_DAY
import org.fossify.calendar.helpers.LOCAL_CALENDAR_ID
import org.fossify.calendar.helpers.REMINDER_NOTIFICATION
import org.fossify.calendar.helpers.REMINDER_OFF
import org.fossify.calendar.helpers.SOURCE_SIMPLE_CALENDAR
import org.fossify.calendar.helpers.THEME_MODE_DARK
import org.fossify.calendar.helpers.THEME_MODE_LIGHT
import org.fossify.calendar.helpers.YAAZH_COLOR_ACCENT
import org.fossify.calendar.helpers.YAAZH_COLOR_APP_BG
import org.fossify.calendar.helpers.YAAZH_COLOR_CARD_BG
import org.fossify.calendar.helpers.YAAZH_COLOR_CHROME_BAR
import org.fossify.calendar.helpers.YAAZH_COLOR_HEADING
import org.fossify.calendar.helpers.YAAZH_COLOR_PRIMARY_TEXT
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.models.BilingualText
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.DateTimeZone
import org.joda.time.LocalDate

@Suppress("TooManyFunctions")
object YaazhThemeHelper {
    const val HERO_LIGHT_TEXT = 0xFFFAF4E6.toInt()
    const val HERO_GOLD_TEXT = 0xFFE6B84D.toInt()
    private const val DARK_LUMINANCE_THRESHOLD = 0.35
    private const val LIGHT_TILE_MAX_LUMINANCE = 0.45
    private const val DARK_INK_MIN_LUMINANCE = 0.22
    private const val MIN_CONTRAST_RATIO = 3.2

    data class HeritagePalette(
        val backgroundColor: Int,
        val cardColor: Int,
        val borderColor: Int,
        val textColor: Int,
        val mutedTextColor: Int,
        val primaryColor: Int,
        val accentColor: Int,
        val headingColor: Int = primaryColor,
        val isDark: Boolean = false,
        val elevatedCardColor: Int = cardColor,
        val pillBgColor: Int = accentColor,
        val pillTextColor: Int = textColor,
        val specialCardFill: Int = cardColor,
        val tileNormalBg: Int = cardColor,
        val tileTodayBg: Int = elevatedCardColor,
        val tileGovtBg: Int = elevatedCardColor,
        val chromeBarColor: Int = 0xFF093020.toInt(),
    )

    fun isSystemNightMode(context: Context): Boolean {
        val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return uiMode == Configuration.UI_MODE_NIGHT_YES
    }

    @Suppress("UnusedParameter", "FunctionOnlyReturningConstant")
    fun isDarkActive(context: Context, preset: Int = context.config.heritageBgPreset): Boolean = false

    fun getPalette(context: Context, preset: Int = context.config.heritageBgPreset): HeritagePalette {
        val spec = YaazhThemesCatalog.specFor(preset)
        return applyCustomPaletteOverrides(context, spec.light)
    }

    private fun applyCustomPaletteOverrides(
        context: Context,
        base: HeritagePalette,
    ): HeritagePalette {
        val cfg = context.config
        val effectiveBg = cfg.customColor(YAAZH_COLOR_APP_BG).takeIf { it != 0 } ?: base.backgroundColor
        val effectiveIsDark = relativeLuminance(effectiveBg) < DARK_LUMINANCE_THRESHOLD
        val effectiveCard = resolveEffectiveCard(
            cfg.customColor(YAAZH_COLOR_CARD_BG).takeIf { it != 0 }, effectiveIsDark, base.cardColor
        )
        val customPrimaryText = cfg.customColor(YAAZH_COLOR_PRIMARY_TEXT).takeIf { it != 0 }
        val safeText = resolveSafeText(customPrimaryText, effectiveIsDark, base)
        val customHeading = cfg.customColor(YAAZH_COLOR_HEADING).takeIf { it != 0 }
        val effectiveHeading = ensureReadableInk(customHeading ?: base.headingColor, effectiveCard, safeText)
        val customTodayFill = cfg.customColor(org.fossify.calendar.helpers.YAAZH_COLOR_TODAY_DATE).takeIf { it != 0 }

        return base.copy(
            backgroundColor = effectiveBg,
            cardColor = effectiveCard,
            textColor = ensureReadableInk(safeText, effectiveCard, base.textColor),
            headingColor = effectiveHeading,
            accentColor = cfg.customColor(YAAZH_COLOR_ACCENT).takeIf { it != 0 } ?: base.accentColor,
            chromeBarColor = cfg.customColor(YAAZH_COLOR_CHROME_BAR).takeIf { it != 0 } ?: base.chromeBarColor,
            tileTodayBg = customTodayFill?.let { blendArgb(effectiveCard, it, 0.22f) } ?: base.tileTodayBg,
            isDark = effectiveIsDark
        )
    }

    private fun resolveEffectiveCard(customCard: Int?, effectiveIsDark: Boolean, baseCard: Int): Int {
        customCard ?: return baseCard
        return if (effectiveIsDark && relativeLuminance(customCard) > LIGHT_TILE_MAX_LUMINANCE) {
            blendArgb(baseCard, customCard, 0.25f)
        } else {
            customCard
        }
    }

    private fun resolveSafeText(customText: Int?, effectiveIsDark: Boolean, base: HeritagePalette): Int {
        if (customText != null) return customText
        return when {
            effectiveIsDark && !base.isDark -> 0xFFF4ECD8.toInt()
            !effectiveIsDark && base.isDark -> 0xFF1D241E.toInt()
            else -> base.textColor
        }
    }

    fun relativeLuminance(argb: Int): Double {
        fun linear(channel: Int): Double {
            val s = channel / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = linear((argb shr 16) and 0xFF)
        val g = linear((argb shr 8) and 0xFF)
        val b = linear(argb and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(fg: Int, bg: Int): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun blendArgb(color1: Int, color2: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val a = (((color1 ushr 24) and 0xFF) * inv + ((color2 ushr 24) and 0xFF) * ratio).toInt()
        val r = (((color1 shr 16) and 0xFF) * inv + ((color2 shr 16) and 0xFF) * ratio).toInt()
        val g = (((color1 shr 8) and 0xFF) * inv + ((color2 shr 8) and 0xFF) * ratio).toInt()
        val b = ((color1 and 0xFF) * inv + (color2 and 0xFF) * ratio).toInt()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun ensureReadableInk(candidate: Int, bg: Int, fallback: Int): Int {
        val contrast = contrastRatio(candidate, bg)
        if (contrast >= MIN_CONTRAST_RATIO) return candidate
        val fallbackContrast = contrastRatio(fallback, bg)
        if (fallbackContrast >= MIN_CONTRAST_RATIO) return fallback
        return if (relativeLuminance(bg) < DARK_LUMINANCE_THRESHOLD) {
            0xFFF4ECD8.toInt()
        } else {
            0xFF1D241E.toInt()
        }
    }

    /** Prevents saved light-mode tile fills from turning dark-mode grid cells bright white. */
    fun adaptTileFillColor(customColor: Int, palette: HeritagePalette, fallback: Int): Int {
        if (customColor == 0) return fallback
        val lum = relativeLuminance(customColor)
        return when {
            palette.isDark && lum > LIGHT_TILE_MAX_LUMINANCE -> fallback
            !palette.isDark && lum < DARK_INK_MIN_LUMINANCE -> fallback
            else -> customColor
        }
    }

    /** Ensures customized date ink stays legible against the active tile fill in both light & dark modes. */
    fun adaptTileInkColor(customColor: Int, tileBg: Int, fallback: Int): Int {
        if (customColor == 0) return fallback
        return ensureReadableInk(customColor, tileBg, fallback)
    }

    fun styleCard(view: View, palette: HeritagePalette, cornerDp: Float = 14f) {
        val density = view.resources.displayMetrics.density
        view.background = GradientDrawable().apply {
            setColor(palette.cardColor)
            setStroke((1 * density).toInt().coerceAtLeast(1), palette.borderColor)
            cornerRadius = cornerDp * density
        }
    }

    fun styleElevatedBox(view: View, palette: HeritagePalette, cornerDp: Float = 12f) {
        val density = view.resources.displayMetrics.density
        view.background = GradientDrawable().apply {
            setColor(palette.elevatedCardColor)
            setStroke((1 * density).toInt().coerceAtLeast(1), palette.borderColor)
            cornerRadius = cornerDp * density
        }
    }

    fun stylePill(view: View, palette: HeritagePalette, cornerDp: Float = 18f) {
        val density = view.resources.displayMetrics.density
        view.background = GradientDrawable().apply {
            setColor(palette.pillBgColor)
            setStroke((1 * density).toInt().coerceAtLeast(1), palette.accentColor)
            cornerRadius = cornerDp * density
        }
    }

    fun formatBilingual(context: Context, text: BilingualText): String {
        return text.format(context.config.tamilLanguageMode)
    }

    fun applyPresetToFossifyTheme(context: Context, preset: Int) {
        context.config.heritageBgPreset = preset
        val palette = getPalette(context, preset)
        context.config.backgroundColor = palette.backgroundColor
        context.config.textColor = palette.textColor
        context.config.primaryColor = palette.primaryColor
        context.config.accentColor = palette.accentColor
    }

    fun addObservanceToPersonalCalendar(
        activity: Activity,
        date: LocalDate,
        title: String,
        description: String,
    ) {
        val startDT = date.toDateTimeAtStartOfDay(DateTimeZone.getDefault())
        val startTS = startDT.seconds()
        val endTS = startTS
        val event = Event(
            id = null,
            startTS = startTS,
            endTS = endTS,
            title = title,
            description = description,
            reminder1Minutes = 0,
            reminder2Minutes = REMINDER_OFF,
            reminder3Minutes = REMINDER_OFF,
            reminder1Type = REMINDER_NOTIFICATION,
            timeZone = DateTimeZone.getDefault().id,
            flags = FLAG_ALL_DAY,
            calendarId = LOCAL_CALENDAR_ID,
            source = SOURCE_SIMPLE_CALENDAR
        )
        ensureBackgroundThread {
            activity.eventsHelper.insertEvent(
                event = event,
                addToCalDAV = false,
                showToasts = false
            ) {
                activity.runOnUiThread {
                    activity.toast(R.string.yaazh_added_to_calendar)
                }
            }
        }
    }
}
