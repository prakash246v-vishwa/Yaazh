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
import org.fossify.calendar.helpers.DATE_BOX_EMERALD_PILL
import org.fossify.calendar.helpers.DATE_BOX_GOLD_FRAME
import org.fossify.calendar.helpers.DATE_BOX_MINIMAL
import org.fossify.calendar.helpers.DATE_BOX_ROUNDED
import org.fossify.calendar.helpers.FONT_STYLE_BOLD_HERITAGE
import org.fossify.calendar.helpers.FONT_STYLE_SERIF
import org.fossify.calendar.helpers.HERITAGE_BG_DARK_FOREST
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

@Suppress("TooManyFunctions")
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
        tileBorderPaint.pathEffect = if (cfg.borderStyle == BORDER_STYLE_DASHED) {
            DashPathEffect(floatArrayOf(DASH_INTERVAL, DASH_INTERVAL), 0f)
        } else {
            null
        }
    }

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
                        color = Color.WHITE
                        isFakeBoldText = true
                        textSize = minOf(baseTextPaint.textSize * PILL_TEXT_SCALE, (right - left) * PILL_FIT_FACTOR)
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
        val govtRed = Color.parseColor(GOVT_RED_HEX)
        if (cfg.dateBoxStyle != DATE_BOX_MINIMAL) {
            tileFillPaint.color = tileFillColor(day, cfg, isGovtHoliday)
            canvas.drawRoundRect(geom.bgRectF, radius, radius, tileFillPaint)
        }
        if (cfg.borderStyle != BORDER_STYLE_NONE) {
            drawTileBorder(canvas, geom, day, cfg, isGovtHoliday, govtRed, radius)
        }
        if (isGovtHoliday && cfg.dateBoxStyle != DATE_BOX_MINIMAL) {
            drawGovtBar(canvas, geom, govtRed)
        }
    }

    private fun tileFillColor(
        day: DayMonthly,
        cfg: org.fossify.calendar.helpers.Config,
        isGovtHoliday: Boolean,
    ): Int {
        return when {
            day.isToday && cfg.dateBoxStyle == DATE_BOX_EMERALD_PILL ->
                res.getColor(R.color.yaazh_emerald_surface, null)
            day.isToday ->
                Color.parseColor(LIGHT_TODAY_FILL_HEX)
            isGovtHoliday ->
                Color.parseColor(GOVT_FILL_LIGHT_HEX)
            else ->
                Color.parseColor(CREAM_FILL_HEX)
        }
    }

    private fun drawTileBorder(
        canvas: Canvas,
        geom: MonthGridGeometry,
        day: DayMonthly,
        cfg: org.fossify.calendar.helpers.Config,
        isGovtHoliday: Boolean,
        govtRed: Int,
        radius: Float,
    ) {
        tileBorderPaint.strokeWidth = density * if (isGovtHoliday && !day.isToday) {
            GOVT_STROKE_DP
        } else {
            NORMAL_STROKE_DP
        }
        tileBorderPaint.color = when {
            day.isToday -> cfg.yaazhTileAccentColor
            isGovtHoliday -> govtRed
            else -> res.getColor(R.color.yaazh_antique_gold_border, null)
        }
        canvas.drawRoundRect(geom.bgRectF, radius, radius, tileBorderPaint)
    }

    private fun drawGovtBar(canvas: Canvas, geom: MonthGridGeometry, govtRed: Int) {
        tileFillPaint.color = govtRed
        val barInset = density * GOVT_BAR_HEIGHT_DP * 2f
        val barHeight = density * GOVT_BAR_HEIGHT_DP
        val barRadius = density * GOVT_BAR_RADIUS_DP
        val bottom = geom.bgRectF.bottom - density * GOVT_BAR_BOTTOM_DP
        val barRect = RectF(
            geom.bgRectF.left + barInset,
            bottom - barHeight,
            geom.bgRectF.right - barInset,
            bottom
        )
        canvas.drawRoundRect(barRect, barRadius, barRadius, tileFillPaint)
    }

    fun drawCellOverlay(
        canvas: Canvas,
        geom: MonthGridGeometry,
        day: DayMonthly,
        tInfo: TamilDayInfo?,
        y: Int,
        xPos: Float,
        xPosCenter: Float,
        textY: Float,
    ): Int {
        if (geom.isMonthDayView) return 0
        val cfg = context.config
        var extraOffset = 0
        val hasThisMonthInfo = day.isThisMonth && tInfo != null
        val wantsOverlay = cfg.showTamilInMonth || cfg.showVirathamBadges
        if (hasThisMonthInfo && wantsOverlay) {
            if (cfg.showTamilInMonth) {
                drawTamilDayNum(
                    canvas, day, tInfo, xPosCenter, textY,
                    geom.isPrintVersion, geom.dayHeight, geom.weekDaysLetterHeight
                )
            }
            if (cfg.showVirathamBadges) {
                drawVirathamBadge(canvas, geom, day, tInfo, xPos, textY)
            }
            extraOffset = (tamilDatePaint.textSize * TAMIL_OFFSET_FACTOR).toInt()
        }
        drawTodayHighlightBox(canvas, geom, day, y, xPos)
        return extraOffset
    }

    private fun drawTamilDayNum(
        canvas: Canvas,
        day: DayMonthly,
        tInfo: TamilDayInfo,
        xPosCenter: Float,
        textY: Float,
        isPrintVersion: Boolean,
        geomDayHeight: Float,
        weekDaysLetterHeight: Int,
    ) {
        val palette = YaazhThemeHelper.getPalette(context)
        val minimalStyle = context.config.dateBoxStyle == DATE_BOX_MINIMAL
        val baseColor = when {
            day.isToday && !isPrintVersion -> res.getColor(R.color.yaazh_emerald_dark, null)
            minimalStyle && context.config.heritageBgPreset == HERITAGE_BG_DARK_FOREST -> palette.accentColor
            else -> res.getColor(R.color.yaazh_text_gold, null)
        }
        tamilDatePaint.color = if (day.isThisMonth) baseColor else baseColor.adjustAlpha(MEDIUM_ALPHA)
        val label = if (tInfo.tamilDate.dayOfMonth == 1) {
            "${tInfo.tamilDate.month.ta} 1"
        } else {
            "${tInfo.tamilDate.dayOfMonth}"
        }
        val origSize = tamilDatePaint.textSize
        if (label.length > 2) {
            tamilDatePaint.textSize = origSize * MONTH_DAY1_TEXT_SCALE
        }
        val rowIndex = if (geomDayHeight > 0f) {
            ((textY - weekDaysLetterHeight) / geomDayHeight).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val cellTop = rowIndex * geomDayHeight + weekDaysLetterHeight
        val isFestivalDay = pickIcon(tInfo)?.isFestival == true
        val ratio = if (isFestivalDay) FESTIVAL_TAMIL_BASELINE_RATIO else NORMAL_TAMIL_BASELINE_RATIO
        val tamilLineY = cellTop + geomDayHeight * ratio
        canvas.drawText(label, xPosCenter, tamilLineY, tamilDatePaint)
        tamilDatePaint.textSize = origSize
    }

    private fun drawVirathamBadge(
        canvas: Canvas,
        geom: MonthGridGeometry,
        day: DayMonthly,
        tInfo: TamilDayInfo,
        xPos: Float,
        textY: Float,
    ) {
        val pick = pickIcon(tInfo) ?: return
        val bitmap = bitmapCache.getOrPut(pick.res) { YaazhArtworkHelper.getOccasionBitmap(context, pick.res) }
            ?: return
        val rowIndex = if (geom.dayHeight > 0f) {
            ((textY - geom.weekDaysLetterHeight) / geom.dayHeight).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val inset = geom.smallPadding * TILE_INSET_FACTOR
        val tileTop = rowIndex * geom.dayHeight + geom.weekDaysLetterHeight + inset
        val tileBottom = (rowIndex + 1) * geom.dayHeight + geom.weekDaysLetterHeight - inset
        illustrationPaint.alpha = if (day.isThisMonth) FULL_ICON_ALPHA else MUTED_ICON_ALPHA
        if (pick.isFestival) {
            drawFestivalIcon(canvas, geom, bitmap, xPos, tileBottom)
            drawFestivalName(canvas, geom, pick, xPos, tileBottom)
        } else {
            drawCornerIcon(canvas, geom, bitmap, xPos, tileTop)
        }
    }

    private fun drawFestivalName(
        canvas: Canvas,
        geom: MonthGridGeometry,
        pick: IconPick,
        xPos: Float,
        tileBottom: Float,
    ) {
        if (pick.titleTa.isBlank()) return
        festivalNamePaint.color = if (pick.isGovtHoliday) {
            Color.parseColor(GOVT_RED_HEX)
        } else {
            res.getColor(R.color.yaazh_emerald_dark, null)
        }
        val availWidth = geom.dayWidth - density * FESTIVAL_NAME_PAD_DP * 2f
        val shortTitle = pick.titleTa.substringBefore(" ")
        val ellipsized = ellipsizeToWidth(shortTitle, availWidth)
        val baseline = tileBottom - density * FESTIVAL_NAME_BASELINE_DP
        canvas.drawText(ellipsized, xPos + geom.dayWidth / 2f, baseline, festivalNamePaint)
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
    ) {
        val iconSize = minOf(
            density * FESTIVAL_ICON_DP,
            geom.dayWidth * FESTIVAL_ICON_MAX_WIDTH_RATIO,
            geom.dayHeight * FESTIVAL_ICON_MAX_HEIGHT_RATIO
        ).toInt().coerceAtLeast(1)
        val left = xPos + density * CORNER_PAD_DP
        val bottom = tileBottom - density * FESTIVAL_LABEL_STRIP_DP
        geom.bgRectF.set(left, bottom - iconSize, left + iconSize, bottom)
        canvas.drawBitmap(bitmap, null, geom.bgRectF, illustrationPaint)
    }

    private fun drawCornerIcon(canvas: Canvas, geom: MonthGridGeometry, bitmap: Bitmap, xPos: Float, tileTop: Float) {
        val iconSize = minOf(density * TILE_ICON_DP, geom.dayWidth * TILE_ICON_MAX_RATIO).toInt().coerceAtLeast(1)
        val rightEdge = xPos + geom.dayWidth - density * CORNER_PAD_DP
        val top = tileTop + density * TILE_ICON_TOP_DP
        geom.bgRectF.set(rightEdge - iconSize, top, rightEdge, top + iconSize)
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
        val govtMatch = info.observances.firstOrNull { it.isGovtHoliday }
        if (govtMatch != null) {
            val art = YaazhOccasionArtworkRegistry.resolve(govtMatch)
            return IconPick(art.illustrationRes, true, govtMatch.title.ta, true)
        }
        val festivalMatch = info.observances.firstOrNull {
            it.category == ObservanceCategory.FESTIVAL
        }
        if (festivalMatch != null) {
            val art = YaazhOccasionArtworkRegistry.resolve(festivalMatch)
            return IconPick(art.illustrationRes, true, festivalMatch.title.ta, festivalMatch.isGovtHoliday)
        }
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
        private const val TILE_ICON_TOP_DP = 3.0f
        private const val FESTIVAL_ICON_DP = 28f
        private const val FESTIVAL_ICON_MAX_WIDTH_RATIO = 0.56f
        private const val FESTIVAL_ICON_MAX_HEIGHT_RATIO = 0.5f
        private const val CORNER_PAD_DP = 3f
        private const val FULL_ICON_ALPHA = 255
        private const val MUTED_ICON_ALPHA = 115
        private const val GOLD_STROKE_DP = 2.2f
        private const val GOVT_STROKE_DP = 2.4f
        private const val GOVT_BAR_HEIGHT_DP = 3f
        private const val GOVT_BAR_RADIUS_DP = 1.5f
        private const val NORMAL_STROKE_DP = 1f
        private const val GOVT_RED_HEX = "#C0392B"
        private const val GOVT_FILL_LIGHT_HEX = "#FDECEC"
        private const val CREAM_FILL_HEX = "#FFFDF7"
        private const val FESTIVAL_LABEL_STRIP_DP = 12f
        private const val FESTIVAL_NAME_TEXT_DP = 7.5f
        private const val FESTIVAL_NAME_PAD_DP = 2f
        private const val FESTIVAL_NAME_BASELINE_DP = 3f
        private const val GOVT_BAR_BOTTOM_DP = 15f
        private const val TAMIL_OFFSET_FACTOR = 1.25f
        private const val NORMAL_TAMIL_BASELINE_RATIO = 0.64f
        private const val FESTIVAL_TAMIL_BASELINE_RATIO = 0.54f
        private const val PILL_INSET_DP = 2f
        private const val PILL_RADIUS_DP = 6f
        private const val ROUNDED_TILE_RADIUS_DP = 10f
        private const val PILL_TEXT_SCALE = 0.9f
        private const val PILL_FIT_FACTOR = 0.34f
        private const val DASH_INTERVAL = 10f
        private const val TILE_INSET_FACTOR = 1.5f
        private const val HEADER_TEXT_BASELINE = 0.68f
        private const val LIGHT_TODAY_FILL_HEX = "#FFE8A3"
    }
}
