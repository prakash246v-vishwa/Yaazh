package org.fossify.calendar.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import org.fossify.calendar.R
import org.fossify.calendar.extensions.config
import org.fossify.calendar.helpers.BORDER_STYLE_DASHED
import org.fossify.calendar.helpers.BORDER_STYLE_NONE
import org.fossify.calendar.helpers.COLUMN_COUNT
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
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.isWeekendIndex
import org.fossify.commons.helpers.FontHelper
import org.fossify.commons.helpers.MEDIUM_ALPHA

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

    private val virathamBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = res.getColor(R.color.yaazh_viratham_purple, null)
        textSize = smallerTextSize * VIRATHAM_TEXT_SCALE
        textAlign = Paint.Align.RIGHT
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

    private val pillColors = intArrayOf(
        Color.parseColor("#D97706"),
        Color.parseColor("#15803D"),
        Color.parseColor("#0F766E"),
        Color.parseColor("#1D4ED8"),
        Color.parseColor("#4F46E5"),
        Color.parseColor("#6B2D90"),
        Color.parseColor("#B22222")
    )

    fun applyCustomizationStyles(textPaint: Paint) {
        val cfg = context.config
        val tf = when (cfg.yaazhFontStyle) {
            FONT_STYLE_BOLD_HERITAGE -> Typeface.create(FontHelper.getTypeface(context), Typeface.BOLD)
            FONT_STYLE_SERIF -> Typeface.SERIF
            else -> FontHelper.getTypeface(context)
        }
        textPaint.typeface = tf
        tamilDatePaint.typeface = tf
        goldBoxPaint.color = cfg.yaazhTileAccentColor
        tileBorderPaint.pathEffect = if (cfg.borderStyle == BORDER_STYLE_DASHED) {
            DashPathEffect(floatArrayOf(DASH_INTERVAL, DASH_INTERVAL), 0f)
        } else {
            null
        }
    }

    fun drawWeekDayHeaderPills(
        canvas: Canvas,
        dayLetters: List<String>,
        horizontalOffset: Int,
        dayWidth: Float,
        weekDaysLetterHeight: Int,
        currDayOfWeek: Int,
        isPrintVersion: Boolean,
        isMonthDayView: Boolean,
        highlightWeekends: Boolean,
        primaryColor: Int,
        weekendsTextColor: Int,
        baseTextPaint: Paint,
        bgRectF: RectF,
    ) {
        val firstDayIdx = (context.config.firstDayOfWeek - 1).mod(COLUMN_COUNT)
        val pad = density * PILL_INSET_DP
        val radius = density * PILL_RADIUS_DP
        for (i in 0 until COLUMN_COUNT) {
            val left = horizontalOffset + i * dayWidth + pad
            val right = horizontalOffset + (i + 1) * dayWidth - pad
            val xPos = (left + right) / 2f
            val weekdayOrdinal = (firstDayIdx + i).mod(COLUMN_COUNT)
            val showPill = !isPrintVersion && !isMonthDayView
            if (showPill) {
                weekdayPillPaint.color = pillColors[weekdayOrdinal]
                bgRectF.set(left, pad * 2f, right, weekDaysLetterHeight - pad * 2f)
                canvas.drawRoundRect(bgRectF, radius, radius, weekdayPillPaint)
            }
            val letterPaint = Paint(baseTextPaint).apply {
                when {
                    showPill -> {
                        color = Color.WHITE
                        isFakeBoldText = true
                    }
                    i == currDayOfWeek && !isPrintVersion -> color = primaryColor
                    highlightWeekends && context.isWeekendIndex(i) -> color = weekendsTextColor
                }
            }
            canvas.drawText(dayLetters[i], xPos, weekDaysLetterHeight * HEADER_TEXT_BASELINE, letterPaint)
        }
    }

    fun drawDayTileBackground(
        canvas: Canvas,
        day: DayMonthly,
        x: Int,
        y: Int,
        dayWidth: Float,
        dayHeight: Float,
        horizontalOffset: Int,
        weekDaysLetterHeight: Int,
        smallPadding: Int,
        isMonthDayView: Boolean,
        isPrintVersion: Boolean,
        bgRectF: RectF,
    ) {
        if (isMonthDayView || isPrintVersion) return
        val inset = smallPadding * TILE_INSET_FACTOR
        bgRectF.set(
            horizontalOffset + x * dayWidth + inset,
            y * dayHeight + weekDaysLetterHeight + inset,
            horizontalOffset + (x + 1) * dayWidth - inset,
            (y + 1) * dayHeight + weekDaysLetterHeight - inset
        )
        val radius = density * PILL_RADIUS_DP
        val cfg = context.config
        if (cfg.dateBoxStyle != DATE_BOX_MINIMAL) {
            tileFillPaint.color = if (day.isToday && cfg.dateBoxStyle == DATE_BOX_EMERALD_PILL) {
                res.getColor(R.color.yaazh_emerald_surface, null)
            } else {
                res.getColor(R.color.yaazh_warm_cream_card, null).adjustAlpha(TILE_FILL_ALPHA)
            }
            canvas.drawRoundRect(bgRectF, radius, radius, tileFillPaint)
        }
        if (cfg.borderStyle != BORDER_STYLE_NONE) {
            tileBorderPaint.color = if (day.isToday) {
                cfg.yaazhTileAccentColor
            } else {
                res.getColor(R.color.yaazh_warm_cream_border, null)
            }
            canvas.drawRoundRect(bgRectF, radius, radius, tileBorderPaint)
        }
    }

    fun drawCellOverlay(
        canvas: Canvas,
        day: DayMonthly,
        tInfo: TamilDayInfo?,
        y: Int,
        xPos: Float,
        xPosCenter: Float,
        textY: Float,
        dayWidth: Float,
        dayHeight: Float,
        weekDaysLetterHeight: Int,
        smallPadding: Int,
        isMonthDayView: Boolean,
        isPrintVersion: Boolean,
        bgRectF: RectF,
    ): Int {
        if (isMonthDayView) return 0
        val cfg = context.config
        var extraOffset = 0
        if (tInfo != null && (cfg.showTamilInMonth || cfg.showVirathamBadges)) {
            if (cfg.showTamilInMonth) {
                val baseColor = if (day.isToday && !isPrintVersion) {
                    res.getColor(R.color.yaazh_emerald_primary, null)
                } else {
                    res.getColor(R.color.yaazh_text_gold, null)
                }
                tamilDatePaint.color = if (day.isThisMonth) baseColor else baseColor.adjustAlpha(MEDIUM_ALPHA)
                val tamilLineY = textY + tamilDatePaint.textSize * TAMIL_LINE_Y_FACTOR
                canvas.drawText("${tInfo.tamilDate.dayOfMonth}", xPosCenter, tamilLineY, tamilDatePaint)
            }
            if (cfg.showVirathamBadges) {
                pickCellBadge(tInfo)?.let { badge ->
                    val badgeColor = if (tInfo.isSubhaMuhurtham) {
                        res.getColor(R.color.yaazh_muhurtham_teal, null)
                    } else {
                        res.getColor(R.color.yaazh_viratham_purple, null)
                    }
                    virathamBadgePaint.color = if (day.isThisMonth) {
                        badgeColor
                    } else {
                        badgeColor.adjustAlpha(MEDIUM_ALPHA)
                    }
                    val badgeX = xPos + dayWidth - smallPadding * BADGE_RIGHT_PAD_MULT
                    canvas.drawText(badge, badgeX, textY, virathamBadgePaint)
                }
            }
            extraOffset = (tamilDatePaint.textSize * TAMIL_OFFSET_FACTOR).toInt()
        }
        drawTodayHighlightBox(
            canvas,
            day,
            y,
            xPos,
            dayWidth,
            dayHeight,
            weekDaysLetterHeight,
            smallPadding,
            isPrintVersion,
            bgRectF
        )
        return extraOffset
    }

    private fun drawTodayHighlightBox(
        canvas: Canvas,
        day: DayMonthly,
        y: Int,
        xPos: Float,
        dayWidth: Float,
        dayHeight: Float,
        weekDaysLetterHeight: Int,
        smallPadding: Int,
        isPrintVersion: Boolean,
        bgRectF: RectF,
    ) {
        val boxStyle = context.config.dateBoxStyle
        val active = day.isToday && !isPrintVersion &&
            (boxStyle == DATE_BOX_GOLD_FRAME || boxStyle == DATE_BOX_ROUNDED)
        if (!active) return
        val inset = smallPadding * 2f
        bgRectF.set(
            xPos + inset,
            y * dayHeight + weekDaysLetterHeight + inset,
            xPos + dayWidth - inset,
            (y + 1) * dayHeight + weekDaysLetterHeight - inset
        )
        val radius = if (boxStyle == DATE_BOX_ROUNDED) ROUNDED_CORNER_RADIUS else GOLD_CORNER_RADIUS
        canvas.drawRoundRect(bgRectF, radius, radius, goldBoxPaint)
    }

    private fun pickCellBadge(info: TamilDayInfo): String? {
        val priorityOrder = listOf(
            VirathamType.AMAVASAI,
            VirathamType.POURNAMI,
            VirathamType.EKADASHI,
            VirathamType.PRADOSHAM,
            VirathamType.SANKATAHARA_CHATURTHI,
            VirathamType.SASHTI,
            VirathamType.KRITHIGAI
        )
        val virathamMatch = priorityOrder.firstOrNull { type ->
            info.observances.any { it.virathamType == type }
        }
        return when {
            virathamMatch != null -> virathamMatch.badgeSymbol
            info.observances.any { it.category == ObservanceCategory.FESTIVAL || it.isGovtHoliday } -> "★"
            info.isSubhaMuhurtham -> "✦"
            else -> null
        }
    }

    companion object {
        private const val TAMIL_TEXT_SCALE = 0.85f
        private const val VIRATHAM_TEXT_SCALE = 0.9f
        private const val GOLD_STROKE_DP = 1.5f
        private const val TAMIL_LINE_Y_FACTOR = 1.15f
        private const val TAMIL_OFFSET_FACTOR = 1.25f
        private const val BADGE_RIGHT_PAD_MULT = 3f
        private const val PILL_INSET_DP = 2f
        private const val PILL_RADIUS_DP = 6f
        private const val DASH_INTERVAL = 10f
        private const val TILE_FILL_ALPHA = 0.72f
        private const val TILE_INSET_FACTOR = 1.5f
        private const val HEADER_TEXT_BASELINE = 0.68f
        private const val ROUNDED_CORNER_RADIUS = 16f
        private const val GOLD_CORNER_RADIUS = 8f
    }
}
