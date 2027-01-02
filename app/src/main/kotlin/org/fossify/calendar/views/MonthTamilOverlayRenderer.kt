@file:Suppress("MagicNumber")

package org.fossify.calendar.views

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import org.fossify.calendar.R
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.isWeekendIndex
import org.fossify.calendar.helpers.BORDER_STYLE_NONE
import org.fossify.calendar.helpers.BORDER_STYLE_DASHED
import org.fossify.calendar.helpers.COLUMN_COUNT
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
import org.fossify.calendar.helpers.YAAZH_COLOR_TAMIL_FESTIVAL
import org.fossify.calendar.helpers.YAAZH_COLOR_TAMIL_NORMAL
import org.fossify.calendar.helpers.YAAZH_COLOR_WEEKDAY_HEADER_TEXT
import org.fossify.calendar.helpers.YAAZH_COLOR_WEEKDAY_PILL
import org.fossify.calendar.helpers.YAAZH_COLOR_WEEKEND_PILL
import org.fossify.calendar.helpers.YAAZH_SCALE_CORNER_RADIUS
import org.fossify.calendar.helpers.YAAZH_SCALE_FESTIVAL_ICON
import org.fossify.calendar.helpers.YAAZH_SCALE_FESTIVAL_NAME
import org.fossify.calendar.helpers.YAAZH_SCALE_PERSONAL_ICON
import org.fossify.calendar.helpers.YAAZH_SCALE_TAMIL_TEXT
import org.fossify.calendar.helpers.YAAZH_SCALE_WEEKDAY_TEXT
import org.fossify.calendar.helpers.YAAZH_SCALE_BORDER_THICKNESS
import org.fossify.calendar.helpers.DATE_BOX_EMERALD_PILL
import org.fossify.calendar.helpers.DATE_BOX_GOLD_FRAME
import org.fossify.calendar.helpers.DATE_BOX_MINIMAL
import org.fossify.calendar.helpers.DATE_BOX_ROUNDED
import org.fossify.calendar.helpers.FONT_STYLE_BOLD_HERITAGE
import org.fossify.calendar.helpers.FONT_STYLE_SERIF
import org.fossify.calendar.models.DayMonthly
import org.fossify.calendar.tamil.models.ObservanceCategory
import org.fossify.calendar.tamil.models.TamilDayInfo
import org.fossify.calendar.tamil.models.VirathamType
import org.fossify.calendar.tamil.ui.YaazhArtworkHelper
import org.fossify.calendar.tamil.ui.YaazhOccasionArtworkRegistry
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.helpers.FontHelper
import org.fossify.commons.helpers.MEDIUM_ALPHA

internal data class MonthGridGeometry(
    val dayWidth: Float,
    val dayHeight: Float,
    val horizontalOffset: Int,
    val weekDaysLetterHeight: Int,
    val smallPadding: Int,
    val isMonthDayView: Boolean,
    val isPrintVersion: Boolean,
    val bgRectF: RectF,
)

@Suppress("TooManyFunctions", "LargeClass")
internal class MonthTamilOverlayRenderer(private val context: Context) {
    private val res = context.resources
    private val density = res.displayMetrics.density
    private val smallerTextSize = res.getDimensionPixelSize(org.fossify.commons.R.dimen.smaller_text_size)

    val tamilDatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = res.getColor(R.color.yaazh_text_gold, null)
        textSize = smallerTextSize * TAMIL_TEXT_SCALE
        textAlign = Paint.Align.CENTER
        typeface = FontHelper.getTypeface(context)
    }

    /**
     * Gets the measured height of the Tamil date text for a given day.
     * @param tamilInfo the Tamil day info for the day being rendered
     * @return the actual text height in pixels based on Paint font metrics
     */
    internal fun getTamilTextHeight(tamilInfo: TamilDayInfo?): Float {
        if (tamilInfo == null) return tamilDatePaint.textSize * 1.3f
        val label = if (tamilInfo.tamilDate.dayOfMonth == 1) {
            "${tamilInfo.tamilDate.month.ta} 1"
        } else {
            "${tamilInfo.tamilDate.dayOfMonth}"
        }
        // Apply the same text size scaling as drawTamilDayNum
        val origSize = smallerTextSize * TAMIL_TEXT_SCALE
        val effectiveSize = if (label.length > 2) origSize * MONTH_DAY1_TEXT_SCALE else origSize
        tamilDatePaint.textSize = effectiveSize
        val effectiveFm = tamilDatePaint.fontMetrics
        tamilDatePaint.textSize = origSize
        // Return actual text height: bottom - top from font metrics
        return effectiveFm.bottom - effectiveFm.top
    }

    private val goldBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density * GOLD_STROKE_DP
    }

    private val tileFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val tileBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
    }

    private val weekdayPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val illustrationPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val festivalNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        textSize = density * FESTIVAL_NAME_TEXT_DP
    }
    private val bitmapCache = HashMap<Int, Bitmap?>()

    // Monday (0) .. Sunday (6) matching design/yaazh-master-ui.png weekday pills
    // Two groups only: Mon-Fri emerald green, Sat-Sun crimson red
    private val pillColors = intArrayOf(
        Color.parseColor(WEEKDAY_PILL_HEX),
        Color.parseColor(WEEKDAY_PILL_HEX),
        Color.parseColor(WEEKDAY_PILL_HEX),
        Color.parseColor(WEEKDAY_PILL_HEX),
        Color.parseColor(WEEKDAY_PILL_HEX),
        Color.parseColor(WEEKEND_PILL_HEX),
        Color.parseColor(WEEKEND_PILL_HEX)
    )

    fun applyCustomizationStyles(textPaint: Paint) {
        val cfg = context.config
        val tf = when (cfg.yaazhFontStyle) {
            FONT_STYLE_BOLD_HERITAGE -> Typeface.create(FontHelper.getTypeface(context), Typeface.BOLD)
            FONT_STYLE_SERIF -> Typeface.SERIF
            else -> Typeface.create(FontHelper.getTypeface(context), Typeface.BOLD)
        }
        textPaint.typeface = tf
        tamilDatePaint.typeface = when (cfg.yaazhFontStyle) {
            FONT_STYLE_SERIF -> Typeface.SERIF
            else -> FontHelper.getTypeface(context)
        }
        goldBoxPaint.color = cfg.yaazhTileAccentColor
        updateWeekdayPillPalette(cfg)
        tamilDatePaint.textSize = smallerTextSize * TAMIL_TEXT_SCALE *
            (cfg.scalePercent(YAAZH_SCALE_TAMIL_TEXT) / 100f)
        festivalNamePaint.textSize = density * FESTIVAL_NAME_TEXT_DP *
            (cfg.scalePercent(YAAZH_SCALE_FESTIVAL_NAME) / 100f)
        tileBorderPaint.pathEffect = if (cfg.borderStyle == BORDER_STYLE_DASHED) {
            DashPathEffect(floatArrayOf(DASH_INTERVAL, DASH_INTERVAL), 0f)
        } else {
            null
        }
    }

    private fun updateWeekdayPillPalette(cfg: org.fossify.calendar.helpers.Config) {
        val weekdayPill = cfg.customColor(YAAZH_COLOR_WEEKDAY_PILL)
        val weekendPill = cfg.customColor(YAAZH_COLOR_WEEKEND_PILL)
        val isDark = YaazhThemeHelper.getPalette(context).isDark
        val defaultWeekend = Color.parseColor(if (isDark) WEEKEND_PILL_DARK_HEX else WEEKEND_PILL_HEX)
        val defaultWeekday = Color.parseColor(if (isDark) WEEKDAY_PILL_DARK_HEX else WEEKDAY_PILL_HEX)
        for (i in pillColors.indices) {
            pillColors[i] = when {
                i >= 5 && weekendPill != 0 -> weekendPill
                i >= 5 -> defaultWeekend
                weekdayPill != 0 -> weekdayPill
                else -> defaultWeekday
            }
        }
    }

    @Suppress("CyclomaticComplexMethod", "NestedBlockDepth")
    fun drawWeekDayHeaderPills(
        canvas: Canvas,
        geom: MonthGridGeometry,
        dayLetters: List<String>,
        currDayOfWeek: Int,
        highlightWeekends: Boolean,
        primaryColor: Int,
        weekendsTextColor: Int,
        baseTextPaint: Paint,
    ) {
        val firstDayIdx = (context.config.firstDayOfWeek - 1).mod(COLUMN_COUNT)
        val pad = density * PILL_INSET_DP
        val radius = density * PILL_RADIUS_DP
        val showPill = !geom.isPrintVersion && !geom.isMonthDayView
        for (i in 0 until COLUMN_COUNT) {
            val left = geom.horizontalOffset + i * geom.dayWidth + pad
            val right = geom.horizontalOffset + (i + 1) * geom.dayWidth - pad
            val xPos = (left + right) / 2f
            val weekdayOrdinal = (firstDayIdx + i).mod(COLUMN_COUNT)
            if (showPill) {
                weekdayPillPaint.color = pillColors[weekdayOrdinal]
                geom.bgRectF.set(left, pad * 2f, right, geom.weekDaysLetterHeight - pad * 2f)
                canvas.drawRoundRect(geom.bgRectF, radius, radius, weekdayPillPaint)
            }
            val letterPaint = Paint(baseTextPaint).apply {
                when {
                    showPill -> {
                        val headerTextColor = context.config.customColor(YAAZH_COLOR_WEEKDAY_HEADER_TEXT)
                        val fallbackPillInk = when {
                            !YaazhThemeHelper.getPalette(context).isDark -> Color.WHITE
                            weekdayOrdinal >= 5 -> Color.parseColor(WEEKEND_PILL_TEXT_DARK_HEX)
                            else -> Color.parseColor(WEEKDAY_PILL_TEXT_DARK_HEX)
                        }
                        color = if (headerTextColor != 0) headerTextColor else fallbackPillInk
                        isFakeBoldText = true
                        val weekdayScale = context.config.scalePercent(YAAZH_SCALE_WEEKDAY_TEXT) / 100f
                        textSize = minOf(
                            baseTextPaint.textSize * PILL_TEXT_SCALE * weekdayScale,
                            (right - left) * PILL_FIT_FACTOR
                        )
                    }
                    i == currDayOfWeek && !geom.isPrintVersion -> color = primaryColor
                    highlightWeekends && context.isWeekendIndex(i) -> color = weekendsTextColor
                }
            }
            canvas.drawText(dayLetters[i], xPos, geom.weekDaysLetterHeight * HEADER_TEXT_BASELINE, letterPaint)
        }
    }

    fun drawDayTileBackground(
        canvas: Canvas,
        geom: MonthGridGeometry,
        day: DayMonthly,
        x: Int,
        y: Int,
        tInfo: TamilDayInfo? = null,
    ) {
        if (geom.isMonthDayView || geom.isPrintVersion) return
        val inset = geom.smallPadding * TILE_INSET_FACTOR
        geom.bgRectF.set(
            geom.horizontalOffset + x * geom.dayWidth + inset,
            y * geom.dayHeight + geom.weekDaysLetterHeight + inset,
            geom.horizontalOffset + (x + 1) * geom.dayWidth - inset,
            (y + 1) * geom.dayHeight + geom.weekDaysLetterHeight - inset
        )
        val cfg = context.config
        val radius = if (cfg.dateBoxStyle == DATE_BOX_ROUNDED) {
            density * ROUNDED_TILE_RADIUS_DP
        } else {
            density * PILL_RADIUS_DP
        }
        val palette = YaazhThemeHelper.getPalette(context)
        val isGovtHoliday = day.isThisMonth && tInfo?.observances?.any { it.isGovtHoliday } == true
        val isFestival = day.isThisMonth && tInfo != null && pickFestivalIcon(tInfo) != null
        val isViratham = day.isThisMonth && tInfo != null && pickSecondaryIcon(tInfo) != null
        val hasPersonal = day.isThisMonth && day.dayEvents.isNotEmpty()
        val firstDayIdx = (cfg.firstDayOfWeek - 1).mod(COLUMN_COUNT)
        val weekdayOrdinal = (firstDayIdx + (day.indexOnMonthView % COLUMN_COUNT)).mod(COLUMN_COUNT)
        val isSunday = weekdayOrdinal == 6
        val isSaturday = weekdayOrdinal == 5
        val scaledRadius = radius * (cfg.scalePercent(YAAZH_SCALE_CORNER_RADIUS) / 100f)
        if (cfg.dateBoxStyle != DATE_BOX_MINIMAL) {
            tileFillPaint.color = tileFillColor(
                day, cfg, palette, isGovtHoliday, isFestival, isViratham, hasPersonal, isSunday, isSaturday
            )
            canvas.drawRoundRect(geom.bgRectF, scaledRadius, scaledRadius, tileFillPaint)
            drawFestivalAccentStripe(canvas, geom, day, palette, isGovtHoliday, isFestival)
        } else if (day.isToday) {
            tileFillPaint.color = palette.tileTodayBg.adjustAlpha(0.65f)
            canvas.drawRoundRect(geom.bgRectF, scaledRadius, scaledRadius, tileFillPaint)
        }
        if (cfg.borderStyle != BORDER_STYLE_NONE || cfg.dateBoxStyle == DATE_BOX_MINIMAL) {
            drawTileBorder(canvas, geom, day, cfg, palette, isGovtHoliday, isFestival, scaledRadius)
        }
    }

    private fun drawFestivalAccentStripe(
        canvas: Canvas,
        geom: MonthGridGeometry,
        day: DayMonthly,
        palette: YaazhThemeHelper.HeritagePalette,
        isGovtHoliday: Boolean,
        isFestival: Boolean,
    ) {
        if (!isGovtHoliday && !isFestival) return
        val stripColor = if (isGovtHoliday) Color.parseColor("#C9342B") else palette.accentColor
        val prevAlpha = tileFillPaint.alpha
        tileFillPaint.color = stripColor.adjustAlpha(if (day.isThisMonth) 0.85f else 0.35f)
        val stripH = density * 2.2f
        val insetH = density * 6f
        if (geom.bgRectF.width() > insetH * 2f) {
            canvas.drawRoundRect(
                geom.bgRectF.left + insetH,
                geom.bgRectF.top + density * 1.5f,
                geom.bgRectF.right - insetH,
                geom.bgRectF.top + density * 1.5f + stripH,
                stripH,
                stripH,
                tileFillPaint
            )
        }
        tileFillPaint.alpha = prevAlpha
    }

    @Suppress("CyclomaticComplexMethod")
    private fun tileFillColor(
        day: DayMonthly,
        cfg: org.fossify.calendar.helpers.Config,
        palette: YaazhThemeHelper.HeritagePalette,
        isGovtHoliday: Boolean,
        isFestival: Boolean,
        isViratham: Boolean,
        hasPersonal: Boolean,
        isSunday: Boolean,
        isSaturday: Boolean,
    ): Int {
        fun customTile(key: String, fallback: Int): Int =
            YaazhThemeHelper.adaptTileFillColor(cfg.customColor(key), palette, fallback)
        val defaultNormalFill = palette.tileNormalBg
        val defaultTodayFill = palette.tileTodayBg
        val defaultGovtFill = palette.tileGovtBg
        return when {
            day.isToday && cfg.dateBoxStyle == DATE_BOX_EMERALD_PILL -> defaultGovtFill
            day.isToday -> defaultTodayFill
            isGovtHoliday -> customTile(YAAZH_COLOR_CELL_BG_GOVT, defaultGovtFill)
            isFestival -> customTile(YAAZH_COLOR_CELL_BG_FESTIVAL, defaultNormalFill)
            isViratham -> customTile(YAAZH_COLOR_CELL_BG_VIRATHAM, defaultNormalFill)
            hasPersonal -> customTile(YAAZH_COLOR_CELL_BG_PERSONAL, defaultNormalFill)
            isSunday -> customTile(YAAZH_COLOR_CELL_BG_SUNDAY, defaultNormalFill)
            isSaturday -> customTile(YAAZH_COLOR_CELL_BG_SATURDAY, defaultNormalFill)
            else -> customTile(YAAZH_COLOR_CELL_BG_NORMAL, defaultNormalFill)
        }
    }

    private fun drawTileBorder(
        canvas: Canvas,
        geom: MonthGridGeometry,
        day: DayMonthly,
        cfg: org.fossify.calendar.helpers.Config,
        palette: YaazhThemeHelper.HeritagePalette,
        isGovtHoliday: Boolean,
        isFestival: Boolean,
        radius: Float,
    ) {
        val thicknessScale = cfg.scalePercent(YAAZH_SCALE_BORDER_THICKNESS) / 100f
        val minimalHairline = cfg.dateBoxStyle == DATE_BOX_MINIMAL && cfg.borderStyle == BORDER_STYLE_NONE
        tileBorderPaint.strokeWidth = density * when {
            minimalHairline -> 0.75f
            isGovtHoliday && !day.isToday -> GOVT_STROKE_DP
            else -> NORMAL_STROKE_DP
        } * thicknessScale
        val defaultBorder = if (minimalHairline) {
            palette.borderColor.adjustAlpha(0.55f)
        } else {
            palette.borderColor
        }
        tileBorderPaint.color = resolveBorderColor(day, cfg, palette, isGovtHoliday, isFestival, defaultBorder)
        canvas.drawRoundRect(geom.bgRectF, radius, radius, tileBorderPaint)
    }

    private fun resolveBorderColor(
        day: DayMonthly,
        cfg: org.fossify.calendar.helpers.Config,
        palette: YaazhThemeHelper.HeritagePalette,
        isGovtHoliday: Boolean,
        isFestival: Boolean,
        defaultBorder: Int,
    ): Int {
        val accent = if (palette.isDark) palette.accentColor else cfg.yaazhTileAccentColor
        return when {
            day.isToday -> accent
            isGovtHoliday -> cfg.customColor(YAAZH_COLOR_BORDER_HOLIDAY).takeIf { it != 0 } ?: accent
            isFestival -> cfg.customColor(YAAZH_COLOR_BORDER_FESTIVAL).takeIf { it != 0 } ?: defaultBorder
            else -> cfg.customColor(YAAZH_COLOR_BORDER_NORMAL).takeIf { it != 0 } ?: defaultBorder
        }
    }

    fun drawCellOverlay(
        canvas: Canvas,
        geom: MonthGridGeometry,
        day: DayMonthly,
        tInfo: TamilDayInfo?,
        y: Int,
        xPos: Float,
        @Suppress("UNUSED_PARAMETER") xPosCenter: Float,
        @Suppress("UNUSED_PARAMETER") textY: Float,
    ): Int {
        if (geom.isMonthDayView) return 0
        val cfg = context.config
        var extraOffset = 0
        val hasThisMonthInfo = day.isThisMonth && tInfo != null
        val wantsOverlay = cfg.showTamilInMonth || cfg.showVirathamBadges
        if (hasThisMonthInfo && wantsOverlay) {
            if (cfg.showTamilInMonth) {
                drawTamilDayNum(canvas, day, tInfo, xPos, geom)
            }
            drawCellIllustrations(canvas, geom, day, tInfo, xPos, showViratham = cfg.showVirathamBadges)
            extraOffset = (tamilDatePaint.textSize * TAMIL_OFFSET_FACTOR).toInt()
        } else if (day.isThisMonth && day.dayEvents.isNotEmpty() && !geom.isPrintVersion) {
            drawPersonalIconsOnly(canvas, geom, day, xPos, hasFestivalBelow = false)
        }
        drawTodayHighlightBox(canvas, geom, day, y, xPos)
        return extraOffset
    }

    private fun resolveTamilDayColor(
        palette: YaazhThemeHelper.HeritagePalette,
        day: DayMonthly,
        tInfo: TamilDayInfo,
        isPrintVersion: Boolean,
    ): Int {
        if (day.isToday && !isPrintVersion) {
            return if (palette.isDark) palette.accentColor else 0xFF093020.toInt()
        }
        val isFestivalDay = pickFestivalIcon(tInfo) != null
        val customKey = if (isFestivalDay) YAAZH_COLOR_TAMIL_FESTIVAL else YAAZH_COLOR_TAMIL_NORMAL
        val customTamilColor = context.config.customColor(customKey)
        val tileBg = if (day.isToday) palette.tileTodayBg else palette.tileNormalBg
        val defaultInk = if (palette.isDark) palette.accentColor else 0xFF8E6411.toInt()
        return if (customTamilColor != 0) {
            YaazhThemeHelper.adaptTileInkColor(customTamilColor, tileBg, defaultInk)
        } else {
            defaultInk
        }
    }

    private fun drawTamilDayNum(
        canvas: Canvas,
        day: DayMonthly,
        tInfo: TamilDayInfo,
        xPos: Float,
        geom: MonthGridGeometry,
    ) {
        val palette = YaazhThemeHelper.getPalette(context)
        val baseColor = resolveTamilDayColor(palette, day, tInfo, geom.isPrintVersion)
        tamilDatePaint.color = if (day.isThisMonth) baseColor else baseColor.adjustAlpha(MEDIUM_ALPHA)
        val tamilMonthLabel = org.fossify.calendar.tamil.ui.YaazhLabels.pickCompact(
            context,
            tInfo.tamilDate.month.ta,
            tInfo.tamilDate.month.en
        )
        val label = if (tInfo.tamilDate.dayOfMonth == 1) {
            "$tamilMonthLabel 1"
        } else {
            "${tInfo.tamilDate.dayOfMonth}"
        }
        val origSize = tamilDatePaint.textSize
        if (label.length > 2) {
            tamilDatePaint.textSize = origSize * MONTH_DAY1_TEXT_SCALE
        }
        // Fixed top-right anchor: never moves with festivals or personal events.
        val rowIndex = (day.indexOnMonthView / COLUMN_COUNT).coerceAtLeast(0)
        val inset = geom.smallPadding * TILE_INSET_FACTOR
        val cellTop = rowIndex * geom.dayHeight + geom.weekDaysLetterHeight
        val rightEdge = xPos + geom.dayWidth - inset - density * TAMIL_CORNER_PAD_DP
        val drawX = rightEdge - tamilDatePaint.measureText(label) / 2f
        val baseline = cellTop + inset + tamilDatePaint.textSize * TAMIL_TOP_BASELINE_FACTOR
        canvas.drawText(label, drawX, baseline, tamilDatePaint)
        tamilDatePaint.textSize = origSize
    }

    @Suppress("CyclomaticComplexMethod")
    private fun drawCellIllustrations(
        canvas: Canvas,
        geom: MonthGridGeometry,
        day: DayMonthly,
        tInfo: TamilDayInfo,
        xPos: Float,
        showViratham: Boolean = true,
    ) {
        val rowIndex = (day.indexOnMonthView / COLUMN_COUNT).coerceAtLeast(0)
        val inset = geom.smallPadding * TILE_INSET_FACTOR
        val tileTop = rowIndex * geom.dayHeight + geom.weekDaysLetterHeight + inset
        val tileBottom = (rowIndex + 1) * geom.dayHeight + geom.weekDaysLetterHeight - inset
        illustrationPaint.alpha = if (day.isThisMonth) FULL_ICON_ALPHA else MUTED_ICON_ALPHA

        val festivalPick = if (showViratham) pickFestivalIcon(tInfo) else null
        val secondaryPick = if (showViratham) pickSecondaryIcon(tInfo) else null
        val personalEvents = eligiblePersonalEvents(day, geom)
        val shownPersonal = personalEvents.take(MAX_PERSONAL_ICONS)
        val festivalBitmap = festivalPick?.let { bitmapFor(it.res) }
        val displayed = (if (secondaryPick != null) 1 else 0) +
            (if (festivalBitmap != null) 1 else 0) +
            shownPersonal.size
        val overflowCount = computeOverflowCount(tInfo, personalEvents.size, displayed)
        val rightReservePx = if (overflowCount > 0 && festivalBitmap != null) {
            festivalNamePaint.measureText("+$overflowCount") + density * OVERFLOW_GAP_DP
        } else {
            0f
        }

        // Top-left: minor viratham / muhurtham indicator (never moves the date number).
        if (secondaryPick != null) {
            drawTopLeftIcon(canvas, geom, bitmapFor(secondaryPick.res), xPos, tileTop)
        }

        // Bottom-centre: major festival illustration + name.
        if (festivalPick != null && festivalBitmap != null) {
            val widthRatio = if (personalEvents.isNotEmpty()) {
                FESTIVAL_ICON_MAX_WIDTH_RATIO_PERSONAL
            } else {
                FESTIVAL_ICON_MAX_WIDTH_RATIO
            }
            val nameLines = festivalNameLines(festivalPick, geom, rightReservePx)
            val stripDp = when (nameLines.size) {
                0 -> FESTIVAL_ICON_STRIP_NO_NAME_DP
                1 -> FESTIVAL_LABEL_STRIP_DP
                else -> FESTIVAL_LABEL_STRIP_2LINE_DP
            }
            // Intelligent layout: artwork sits middle-left; raise it by the
            // personal-icon row height when personal icons share the cell
            // so bottom-left indicators never collide with the artwork.
            val personalRaisePx = if (personalEvents.isNotEmpty()) {
                personalIconSize(geom) + density * PERSONAL_ICON_GAP_DP
            } else {
                0f
            }
            drawFestivalIcon(
                canvas, geom, festivalBitmap, xPos, tileBottom, widthRatio, stripDp,
                bottomRaisePx = personalRaisePx,
            )
            drawFestivalName(canvas, geom, xPos, tileBottom, nameLines, rightReservePx)
        }

        drawPersonalIconsOnly(canvas, geom, day, xPos, hasFestivalBelow = festivalPick != null)

        // Bottom-right: overflow for everything not displayed.
        if (overflowCount > 0) {
            drawOverflowMarker(canvas, geom, xPos, tileBottom, overflowCount)
        }
    }

    private fun drawPersonalIconsOnly(
        canvas: Canvas,
        geom: MonthGridGeometry,
        day: DayMonthly,
        xPos: Float,
        hasFestivalBelow: Boolean,
    ) {
        val personalEvents = eligiblePersonalEvents(day, geom)
        val shownPersonal = personalEvents.take(MAX_PERSONAL_ICONS)
        if (shownPersonal.isEmpty()) return
        val rowIndex = (day.indexOnMonthView / COLUMN_COUNT).coerceAtLeast(0)
        val inset = geom.smallPadding * TILE_INSET_FACTOR
        val tileBottom = (rowIndex + 1) * geom.dayHeight + geom.weekDaysLetterHeight - inset
        val bottomReserve = if (hasFestivalBelow) {
            density * FESTIVAL_LABEL_STRIP_DP
        } else {
            density * CELL_BOTTOM_PAD_DP
        }
        val bottom = tileBottom - bottomReserve
        illustrationPaint.alpha = if (day.isThisMonth) FULL_ICON_ALPHA else MUTED_ICON_ALPHA
        shownPersonal.forEachIndexed { index, event ->
            val iconSize = personalIconSize(geom)
            val left = xPos + density * CORNER_PAD_DP + index * (iconSize + density * PERSONAL_ICON_GAP_DP)
            val fallbackRes = personalIconRes(event)
            val bmp = YaazhArtworkHelper.getPersonalEventBitmap(
                context, event.yaazhEventType, event.title, fallbackRes
            ) ?: bitmapFor(fallbackRes)
            drawBitmapAt(canvas, geom, bmp, left, bottom, iconSize)
        }
    }

    private fun drawTopLeftIcon(canvas: Canvas, geom: MonthGridGeometry, bitmap: Bitmap?, xPos: Float, tileTop: Float) {
        if (bitmap == null) return
        val iconSize = minOf(density * TILE_ICON_DP, geom.dayWidth * TILE_ICON_MAX_RATIO).toInt().coerceAtLeast(1)
        val left = xPos + density * CORNER_PAD_DP
        val top = tileTop + density * TILE_ICON_TOP_DP
        geom.bgRectF.set(left, top, left + iconSize, top + iconSize)
        canvas.drawBitmap(bitmap, null, geom.bgRectF, illustrationPaint)
    }

    private fun personalIconSize(geom: MonthGridGeometry): Float {
        val scale = context.config.scalePercent(YAAZH_SCALE_PERSONAL_ICON) / 100f
        return minOf(density * PERSONAL_ICON_DP * scale, geom.dayWidth * PERSONAL_ICON_MAX_RATIO)
    }

    private fun drawBitmapAt(
        canvas: Canvas,
        geom: MonthGridGeometry,
        bitmap: Bitmap?,
        left: Float,
        bottom: Float,
        size: Float,
    ) {
        if (bitmap == null) return
        val iconSize = size.toInt().coerceAtLeast(1)
        geom.bgRectF.set(left, bottom - iconSize, left + iconSize, bottom)
        canvas.drawBitmap(bitmap, null, geom.bgRectF, illustrationPaint)
    }

    private fun eligiblePersonalEvents(
        day: DayMonthly,
        geom: MonthGridGeometry,
    ): List<org.fossify.calendar.models.Event> {
        if (!day.isThisMonth || geom.isPrintVersion) return emptyList()
        return day.dayEvents.sortedBy { it.startTS }
    }

    private fun personalIconRes(event: org.fossify.calendar.models.Event): Int {
        val categoryIconRes = org.fossify.calendar.tamil.ui.YaazhEventCategoryIcons
            .iconResForType(event.yaazhEventType)
        if (categoryIconRes != 0) return categoryIconRes
        val prefIconRes = org.fossify.calendar.tamil.ui.YaazhEventIconPrefs.iconForTitle(context, event.title)
        if (prefIconRes != 0) return prefIconRes
        if (event.title.contains("பிறந்த") || event.title.contains("birth", ignoreCase = true)) {
            return R.drawable.ic_yaazh2_birthday
        }
        return YaazhOccasionArtworkRegistry.resolveForEventOrNull(event.title, event.importId)?.illustrationRes
            ?: R.drawable.art_yaazh_bell
    }

    private fun bitmapFor(resId: Int): Bitmap? {
        val valid = runCatching { context.resources.getResourceTypeName(resId) == "drawable" }.getOrDefault(false)
        val safeId = if (valid) resId else R.drawable.art_yaazh_bell
        return bitmapCache.getOrPut(safeId) {
            YaazhArtworkHelper.getOccasionBitmap(context, safeId) ?: renderDrawableBitmap(safeId)
        }
    }

    /** Vector drawables cannot be decoded by BitmapFactory; render them manually. */
    private fun renderDrawableBitmap(resId: Int): Bitmap? {
        val drawable = androidx.core.content.ContextCompat.getDrawable(context, resId)?.mutate() ?: return null
        val targetPx = (PERSONAL_ICON_DP * density * BITMAP_RASTER_SCALE).toInt().coerceAtLeast(1)
        val width = if (drawable.intrinsicWidth > 0) targetPx else targetPx
        val height = if (drawable.intrinsicHeight > 0) {
            (targetPx * drawable.intrinsicHeight / drawable.intrinsicWidth.coerceAtLeast(1)).coerceAtLeast(1)
        } else {
            targetPx
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun drawOverflowMarker(
        canvas: Canvas,
        geom: MonthGridGeometry,
        xPos: Float,
        tileBottom: Float,
        overflowCount: Int,
    ) {
        val palette = YaazhThemeHelper.getPalette(context)
        festivalNamePaint.color = if (palette.isDark) {
            palette.accentColor
        } else {
            palette.headingColor
        }
        val label = "+$overflowCount"
        val rightEdge = xPos + geom.dayWidth - density * CORNER_PAD_DP
        val drawX = rightEdge - festivalNamePaint.measureText(label) / 2f
        val baseline = tileBottom - density * OVERFLOW_BASELINE_DP
        canvas.drawText(label, drawX, baseline, festivalNamePaint)
    }

    private fun computeOverflowCount(
        tInfo: TamilDayInfo,
        personalCount: Int,
        displayed: Int,
    ): Int {
        val festivalCount = tInfo.observances.count {
            it.isGovtHoliday || it.category == ObservanceCategory.FESTIVAL
        }
        val minorCount = tInfo.observances.filter { it.virathamType != null }
            .distinctBy { it.virathamType }.size
        val muhurthamOnly = if (festivalCount == 0 && minorCount == 0 && tInfo.isSubhaMuhurtham) 1 else 0
        return festivalCount + minorCount + personalCount + muhurthamOnly - displayed
    }

    @Suppress("CyclomaticComplexMethod")
    private fun festivalNameLines(
        pick: IconPick,
        geom: MonthGridGeometry,
        rightReservePx: Float = 0f,
    ): List<String> {
        if (!context.config.showFestivalNames || pick.titleTa.isBlank()) return emptyList()
        val availWidth = (geom.dayWidth - density * FESTIVAL_NAME_PAD_DP * 2f - rightReservePx)
            .coerceAtLeast(density * MIN_LABEL_WIDTH_DP)
        val words = pick.titleTa.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val lines = ArrayList<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (festivalNamePaint.measureText(candidate) <= availWidth || current.isEmpty() && lines.isEmpty()) {
                current = candidate
            } else {
                lines.add(current)
                current = word
                if (lines.size >= 2) break
            }
        }
        if (lines.size < 2 && current.isNotEmpty()) {
            lines.add(current)
        }
        if (lines.isEmpty()) return emptyList()
        return lines.take(2)
    }

    private fun drawFestivalName(
        canvas: Canvas,
        geom: MonthGridGeometry,
        xPos: Float,
        tileBottom: Float,
        lines: List<String>,
        rightReservePx: Float = 0f,
    ) {
        if (lines.isEmpty()) return
        val palette = YaazhThemeHelper.getPalette(context)
        val defaultFestTextInk = if (palette.isDark) palette.textColor else 0xFF093020.toInt()
        festivalNamePaint.color = defaultFestTextInk
        val availWidth = (geom.dayWidth - density * FESTIVAL_NAME_PAD_DP * 2f - rightReservePx)
            .coerceAtLeast(density * MIN_LABEL_WIDTH_DP)
        val origTextSize = festivalNamePaint.textSize
        val minTextSize = origTextSize * FESTIVAL_NAME_MIN_FIT_SCALE
        val centerX = xPos + (geom.dayWidth - rightReservePx) / 2f
        val lastBaseline = tileBottom - density * FESTIVAL_NAME_BASELINE_DP
        lines.forEachIndexed { index, rawLine ->
            var size = origTextSize
            festivalNamePaint.textSize = size
            while (size > minTextSize && festivalNamePaint.measureText(rawLine) > availWidth) {
                size = (size - density * FESTIVAL_NAME_FIT_STEP_DP).coerceAtLeast(minTextSize)
                festivalNamePaint.textSize = size
            }
            val line = ellipsizeToWidth(rawLine, availWidth)
            val baseline = lastBaseline - (lines.size - 1 - index) * (festivalNamePaint.textSize + density * 1f)
            canvas.drawText(line, centerX, baseline, festivalNamePaint)
        }
        festivalNamePaint.textSize = origTextSize
    }

    private fun ellipsizeToWidth(text: String, maxWidth: Float): String {
        if (festivalNamePaint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 0 && festivalNamePaint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return if (end <= 0) "" else text.substring(0, end) + "…"
    }

    private fun drawFestivalIcon(
        canvas: Canvas,
        geom: MonthGridGeometry,
        bitmap: Bitmap,
        xPos: Float,
        tileBottom: Float,
        maxWidthRatio: Float = MonthDateBoxGeometry.FESTIVAL_ARTWORK_WIDTH_RATIO,
        stripDp: Float = FESTIVAL_LABEL_STRIP_DP,
        bottomRaisePx: Float = 0f,
    ) {
        val festivalScale = context.config.scalePercent(YAAZH_SCALE_FESTIVAL_ICON) / 100f
        val iconSize = minOf(
            density * FESTIVAL_ICON_DP * festivalScale,
            geom.dayWidth * maxWidthRatio,
            geom.dayHeight * FESTIVAL_ICON_MAX_HEIGHT_RATIO
        ).toInt().coerceAtLeast(1)
        // Middle-left anchor (Intelligent Monthly Date Box Layout): the English
        // date is drawn in the reserved middle-right region by MonthView, so
        // artwork and numeral can never intersect.
        val left = MonthDateBoxGeometry.festivalArtworkLeft(xPos, density * CORNER_PAD_DP)
        val bottom = tileBottom - density * stripDp - bottomRaisePx
        geom.bgRectF.set(left, bottom - iconSize, left + iconSize, bottom)
        canvas.drawBitmap(bitmap, null, geom.bgRectF, illustrationPaint)
    }

    private fun drawTodayHighlightBox(
        canvas: Canvas,
        geom: MonthGridGeometry,
        day: DayMonthly,
        y: Int,
        xPos: Float,
    ) {
        val boxStyle = context.config.dateBoxStyle
        val active = day.isToday && !geom.isPrintVersion && !geom.isMonthDayView &&
            (boxStyle == DATE_BOX_GOLD_FRAME || boxStyle == DATE_BOX_ROUNDED || boxStyle == DATE_BOX_EMERALD_PILL)
        if (!active) return
        val inset = geom.smallPadding * TILE_INSET_FACTOR
        geom.bgRectF.set(
            xPos + inset,
            y * geom.dayHeight + geom.weekDaysLetterHeight + inset,
            xPos + geom.dayWidth - inset,
            (y + 1) * geom.dayHeight + geom.weekDaysLetterHeight - inset
        )
        val radius = if (boxStyle == DATE_BOX_ROUNDED) {
            density * ROUNDED_TILE_RADIUS_DP
        } else {
            density * PILL_RADIUS_DP
        }
        canvas.drawRoundRect(geom.bgRectF, radius, radius, goldBoxPaint)
    }

    fun hasOccasionIcon(info: TamilDayInfo): Boolean {
        return pickIcon(info) != null
    }

    fun isFestivalIconDay(info: TamilDayInfo): Boolean {
        return pickIcon(info)?.isFestival == true
    }

    fun hasCornerIcon(info: TamilDayInfo): Boolean {
        val pick = pickIcon(info) ?: return false
        return !pick.isFestival
    }

    private data class IconPick(
        val res: Int,
        val isFestival: Boolean,
        val titleTa: String = "",
        val isGovtHoliday: Boolean = false,
    )

    private fun pickIcon(info: TamilDayInfo): IconPick? {
        return pickFestivalIcon(info) ?: pickSecondaryIcon(info)
    }

    private fun pickFestivalIcon(info: TamilDayInfo): IconPick? {
        val govtMatch = info.observances.firstOrNull { it.isGovtHoliday }
        if (govtMatch != null) {
            val art = YaazhOccasionArtworkRegistry.resolve(govtMatch)
            val label = org.fossify.calendar.tamil.ui.YaazhLabels.pickCompact(
                context, govtMatch.title.ta, govtMatch.title.en
            )
            return IconPick(art.illustrationRes, true, label, true)
        }
        val festivalMatch = info.observances.firstOrNull {
            it.category == ObservanceCategory.FESTIVAL
        }
        if (festivalMatch != null) {
            val art = YaazhOccasionArtworkRegistry.resolve(festivalMatch)
            val label = org.fossify.calendar.tamil.ui.YaazhLabels.pickCompact(
                context, festivalMatch.title.ta, festivalMatch.title.en
            )
            return IconPick(art.illustrationRes, true, label, festivalMatch.isGovtHoliday)
        }
        return null
    }

    private fun pickSecondaryIcon(info: TamilDayInfo): IconPick? {
        val priorityOrder = listOf(
            VirathamType.AMAVASAI,
            VirathamType.POURNAMI,
            VirathamType.EKADASHI,
            VirathamType.PRADOSHAM,
            VirathamType.SANKATAHARA_CHATURTHI,
            VirathamType.SASHTI,
            VirathamType.KRITHIGAI,
            VirathamType.THIRUVONAM,
            VirathamType.SHIVARATRI,
            VirathamType.CHATURTHI
        )
        val virathamMatch = priorityOrder.firstOrNull { type ->
            info.observances.any { it.virathamType == type }
        }
        return when {
            virathamMatch != null -> {
                val obs = info.observances.first { it.virathamType == virathamMatch }
                IconPick(YaazhOccasionArtworkRegistry.resolve(obs).illustrationRes, false)
            }
            info.isSubhaMuhurtham -> {
                val isPref = info.muhurthamNote.contains("Valarpirai", ignoreCase = true) ||
                    info.muhurthamNote.contains("வளர்பிறை")
                IconPick(YaazhOccasionArtworkRegistry.resolveMuhurtham(isPref).illustrationRes, false)
            }
            else -> null
        }
    }

    companion object {
        private const val TAMIL_TEXT_SCALE = 0.78f
        private const val MONTH_DAY1_TEXT_SCALE = 0.6f
        private const val TILE_ICON_DP = 14f
        private const val TILE_ICON_MAX_RATIO = 0.28f
        private const val WEEKDAY_PILL_HEX = "#0F5132"
        private const val WEEKEND_PILL_HEX = "#C0392B"
        private const val WEEKDAY_PILL_DARK_HEX = "#16382A"
        private const val WEEKEND_PILL_DARK_HEX = "#632222"
        private const val WEEKDAY_PILL_TEXT_DARK_HEX = "#DDF2E6"
        private const val WEEKEND_PILL_TEXT_DARK_HEX = "#FFD9D4"
        private const val TAMIL_CORNER_PAD_DP = 4f
        private const val TAMIL_TOP_BASELINE_FACTOR = 1.2f
        private const val PERSONAL_ICON_DP = 18f
        private const val BITMAP_RASTER_SCALE = 3f
        private const val PERSONAL_ICON_GAP_DP = 2f
        private const val TILE_ICON_TOP_DP = 3f
        private const val PERSONAL_ICON_MAX_RATIO = 0.34f
        private const val CELL_BOTTOM_PAD_DP = 3f
        private const val MAX_PERSONAL_ICONS = 2
        private const val OVERFLOW_BASELINE_DP = 3f
        private const val FESTIVAL_ICON_MAX_WIDTH_RATIO_PERSONAL = 0.44f
        private const val FESTIVAL_ICON_DP = 28f
        private const val FESTIVAL_ICON_MAX_WIDTH_RATIO = 0.44f
        private const val FESTIVAL_ICON_MAX_HEIGHT_RATIO = 0.5f
        private const val CORNER_PAD_DP = 3f
        private const val FULL_ICON_ALPHA = 255
        private const val MUTED_ICON_ALPHA = 115
        private const val GOLD_STROKE_DP = 2.2f
        private const val GOVT_STROKE_DP = 2.2f
        private const val NORMAL_STROKE_DP = 1.15f
        private const val FESTIVAL_LABEL_STRIP_DP = 12f
        private const val FESTIVAL_LABEL_STRIP_2LINE_DP = 22f
        private const val FESTIVAL_ICON_STRIP_NO_NAME_DP = 6f
        private const val FESTIVAL_NAME_TEXT_DP = 7.5f
        private const val FESTIVAL_NAME_MIN_FIT_SCALE = 0.72f
        private const val FESTIVAL_NAME_FIT_STEP_DP = 0.4f
        private const val FESTIVAL_NAME_PAD_DP = 2f
        private const val OVERFLOW_GAP_DP = 5f
        private const val MIN_LABEL_WIDTH_DP = 24f
        private const val FESTIVAL_NAME_BASELINE_DP = 3f
        private const val TAMIL_OFFSET_FACTOR = 1.25f
        private const val PILL_INSET_DP = 2f
        private const val PILL_RADIUS_DP = 6f
        private const val ROUNDED_TILE_RADIUS_DP = 10f
        private const val PILL_TEXT_SCALE = 0.9f
        private const val PILL_FIT_FACTOR = 0.34f
        private const val DASH_INTERVAL = 10f
        private const val TILE_INSET_FACTOR = 1.5f
        private const val HEADER_TEXT_BASELINE = 0.68f
    }
}
