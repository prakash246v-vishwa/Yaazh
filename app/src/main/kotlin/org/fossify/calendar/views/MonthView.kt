@file:Suppress("MagicNumber")

package org.fossify.calendar.views

import android.content.Context
import android.graphics.*
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.util.SparseIntArray
import android.view.View
import org.fossify.calendar.R
import org.fossify.calendar.extensions.*
import org.fossify.calendar.helpers.COLUMN_COUNT
import org.fossify.calendar.helpers.YAAZH_SCALE_GREGORIAN_TEXT
import org.fossify.calendar.helpers.YAAZH_COLOR_VIRATHAM_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_TODAY_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_SELECTED_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_PERSONAL_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_MUHURTHAM_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_GOVT_DATE
import org.fossify.calendar.helpers.YAAZH_COLOR_FESTIVAL_DATE
import org.fossify.calendar.helpers.DATE_BOX_MINIMAL
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.ROW_COUNT
import org.fossify.calendar.models.DayMonthly
import org.fossify.calendar.models.Event
import org.fossify.calendar.models.MonthViewEvent
import org.fossify.calendar.tamil.models.TamilDayInfo
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.*
import org.fossify.commons.helpers.FontHelper
import org.fossify.commons.helpers.HIGHER_ALPHA
import org.fossify.commons.helpers.LOWER_ALPHA
import org.fossify.commons.helpers.MEDIUM_ALPHA
import org.joda.time.DateTime
import org.joda.time.Days
import kotlin.math.max
import kotlin.math.min

// used in the Monthly view fragment, 1 view per screen
class MonthView(context: Context, attrs: AttributeSet, defStyle: Int) : View(context, attrs, defStyle) {
    companion object {
        private const val BG_CORNER_RADIUS = 8f
        private const val EVENT_DOT_COLUMN_COUNT = 3
        private const val EVENT_DOT_ROW_COUNT = 1
        private const val DAY_NUMBER_SCALE = 1.18f
        private const val FESTIVAL_NUMBER_SCALE = 0.95f
        private const val NORMAL_NUMBER_SCALE = 1.18f
    }

    private var textPaint: Paint
    private var eventTitlePaint: TextPaint
    private var gridPaint: Paint
    private var circleStrokePaint: Paint
    private var plusTextPaint: Paint
    private var eventDotPaint: Paint
    private var config = context.config
    private var rowCount = ROW_COUNT
    private var dayWidth = 0f
    private var dayHeight = 0f
    private var primaryColor = 0
    private var textColor = 0
    private var weekendsTextColor = 0
    private var weekDaysLetterHeight = 0
    private var eventTitleHeight = 0
    private var currDayOfWeek = 0
    private var smallPadding = 0
    private var maxEventsPerDay = 0
    private var horizontalOffset = 0
    private var showWeekNumbers = false
    private var dimPastEvents = true
    private var dimCompletedTasks = true
    private var highlightWeekends = false
    private var isPrintVersion = false
    private var isMonthDayView = false
    private var allEvents = ArrayList<MonthViewEvent>()
    private var bgRectF = RectF()
    private var dayTextRect = Rect()
    private var dayLetters = ArrayList<String>()
    private var days = ArrayList<DayMonthly>()
    private var dayVerticalOffsets = SparseIntArray()
    private var selectedDayCoords = Point(-1, -1)
    private var tamilInfoMap: Map<String, TamilDayInfo> = emptyMap()
    private val tamilRenderer = MonthTamilOverlayRenderer(context)

    constructor(context: Context, attrs: AttributeSet) : this(context, attrs, 0)

    init {
        primaryColor = context.getProperPrimaryColor()
        textColor = context.getProperTextColor()
        weekendsTextColor = config.highlightWeekendsColor
        showWeekNumbers = config.showWeekNumbers
        dimPastEvents = config.dimPastEvents
        dimCompletedTasks = config.dimCompletedTasks
        highlightWeekends = config.highlightWeekends

        smallPadding = resources.displayMetrics.density.toInt()
        val normalTextSize = resources.getDimensionPixelSize(org.fossify.commons.R.dimen.normal_text_size)
        weekDaysLetterHeight = normalTextSize * 2

        textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = normalTextSize * DAY_NUMBER_SCALE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(FontHelper.getTypeface(context), Typeface.BOLD)
        }

        eventDotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        plusTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            alpha = 175
            textSize = normalTextSize.toFloat()
            textAlign = Paint.Align.CENTER
            typeface = FontHelper.getTypeface(context)
        }

        gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor.adjustAlpha(LOWER_ALPHA)
        }

        circleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = resources.getDimension(R.dimen.circle_stroke_width)
            color = primaryColor
        }

        val smallerTextSize = resources.getDimensionPixelSize(org.fossify.commons.R.dimen.smaller_text_size)
        eventTitleHeight = smallerTextSize
        eventTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = smallerTextSize.toFloat()
            textAlign = Paint.Align.LEFT
            typeface = FontHelper.getTypeface(context)
        }

        tamilRenderer.applyCustomizationStyles(textPaint)
        circleStrokePaint.color = config.yaazhTileAccentColor
        initWeekDayLetters()
        setupCurrentDayOfWeekIndex()
    }

    fun updateTamilInfo(infoMap: Map<String, TamilDayInfo>) {
        val palette = YaazhThemeHelper.getPalette(context)
        textColor = palette.textColor
        primaryColor = palette.primaryColor
        tamilRenderer.applyCustomizationStyles(textPaint)
        circleStrokePaint.color = config.yaazhTileAccentColor
        tamilInfoMap = infoMap
        invalidate()
    }

    fun updateDays(newDays: ArrayList<DayMonthly>, isMonthDayView: Boolean) {
        val palette = YaazhThemeHelper.getPalette(context)
        textColor = palette.textColor
        primaryColor = palette.primaryColor
        tamilRenderer.applyCustomizationStyles(textPaint)
        circleStrokePaint.color = config.yaazhTileAccentColor
        this.isMonthDayView = isMonthDayView
        days = newDays
        rowCount = (newDays.size / COLUMN_COUNT).coerceIn(1, ROW_COUNT)
        showWeekNumbers = config.showWeekNumbers
        horizontalOffset = context.getWeekNumberWidth()
        initWeekDayLetters()
        setupCurrentDayOfWeekIndex()
        groupAllEvents()
        invalidate()
    }

    private fun groupAllEvents() {
        days.forEach { day ->
            val dayIndexOnMonthView = day.indexOnMonthView

            day.dayEvents.forEach { event ->
                // make sure we properly handle events lasting multiple days and repeating ones
                val validDayEvent = isDayValid(event, day.code)
                val lastEvent = allEvents.lastOrNull { it.id == event.id }
                val notYetAddedOrIsRepeatingEvent = lastEvent == null || lastEvent.endTS <= event.startTS

                // handle overlapping repeating events e.g. an event that lasts 3 days, but repeats every 2 days has a one day overlap
                val canOverlap = event.endTS - event.startTS > event.repeatInterval
                val shouldAddEvent = notYetAddedOrIsRepeatingEvent || canOverlap && (lastEvent.startTS < event.startTS)

                if (shouldAddEvent && !validDayEvent) {
                    val daysCnt = getEventLastingDaysCount(event)

                    val monthViewEvent = MonthViewEvent(
                        id = event.id!!,
                        title = event.title,
                        startTS = event.startTS,
                        endTS = event.endTS,
                        color = event.color,
                        startDayIndex = dayIndexOnMonthView,
                        daysCnt = daysCnt,
                        originalStartDayIndex = dayIndexOnMonthView,
                        isAllDay = event.getIsAllDay(),
                        isPastEvent = event.isPastEvent,
                        isTask = event.isTask(),
                        isTaskCompleted = event.isTaskCompleted(),
                        isAttendeeInviteDeclined = event.isAttendeeInviteDeclined(),
                        isEventCanceled = event.isEventCanceled()
                    )
                    allEvents.add(monthViewEvent)
                }
            }
        }

        allEvents = allEvents.asSequence().sortedWith(
            compareBy({ -it.daysCnt }, { !it.isAllDay }, { it.startTS }, { it.endTS }, { it.startDayIndex }, { it.title })
        ).toMutableList() as ArrayList<MonthViewEvent>
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        dayVerticalOffsets.clear()
        measureDaySize(canvas)

        if (config.showGrid && (isMonthDayView || config.dateBoxStyle == DATE_BOX_MINIMAL)) {
            drawGrid(canvas)
        }

        addWeekDayLetters(canvas)
        if (showWeekNumbers && days.isNotEmpty()) {
            addWeekNumbers(canvas)
        }

        var curId = 0
        val gridGeom = MonthGridGeometry(
            dayWidth, dayHeight, horizontalOffset, weekDaysLetterHeight, smallPadding,
            isMonthDayView, isPrintVersion, bgRectF
        )
        for (y in 0 until rowCount) {
            for (x in 0 until COLUMN_COUNT) {
                val day = days.getOrNull(curId)
                if (day != null) {
                    tamilRenderer.drawDayTileBackground(canvas, gridGeom, day, x, y, tamilInfoMap[day.code])
                    val dayNumber = day.value.toString()
                    val textPaint = getTextPaint(day)
                    textPaint.getTextBounds(dayNumber, 0, dayNumber.length, dayTextRect)
                    dayVerticalOffsets.put(day.indexOnMonthView, dayVerticalOffsets[day.indexOnMonthView] + weekDaysLetterHeight)
                    val verticalOffset = dayVerticalOffsets[day.indexOnMonthView]
                    val xPos = x * dayWidth + horizontalOffset
                    val yPos = y * dayHeight + verticalOffset
                    val textY = yPos + textPaint.textSize
                    val xPosCenter = xPos + dayWidth / 2

                    val isDaySelected = selectedDayCoords.x != -1 &&
                        x == selectedDayCoords.x &&
                        y == selectedDayCoords.y
                    val useHeritageTodayTile =
                        !isPrintVersion && !isMonthDayView && config.dateBoxStyle != DATE_BOX_MINIMAL
                    val dayInfoForPos = if (day.isThisMonth) tamilInfoMap[day.code] else null
                    val hasEventVisualForPos =
                        dayInfoForPos != null && tamilRenderer.isFestivalIconDay(dayInfoForPos)
                    val (circleCx, circleCy, circleR) = computeDayNumberCircleBounds(
                        xPos = xPos,
                        xPosCenter = xPosCenter,
                        cellTopY = y * dayHeight + weekDaysLetterHeight,
                        textPaint = textPaint,
                        dayNumber = dayNumber,
                        hasEventVisual = hasEventVisualForPos,
                        tamilInfo = dayInfoForPos
                    )
                    if (isDaySelected) {
                        canvas.drawCircle(circleCx, circleCy, circleR, circleStrokePaint)
                        val selectedColor = config.customColor(YAAZH_COLOR_SELECTED_DATE)
                        if (day.isToday) {
                            textPaint.color = textColor
                        } else if (selectedColor != 0) {
                            textPaint.color = selectedColor
                        }
                    } else if (day.isToday && !isPrintVersion && !useHeritageTodayTile) {
                        canvas.drawCircle(circleCx, circleCy, circleR, getCirclePaint(day))
                    }

                    // mark days with a dot for each event
                    if (isMonthDayView && !isDaySelected && !day.isToday && day.dayEvents.isNotEmpty()) {
                        val height = dayTextRect.height() * 1.25f
                        val eventCount = day.dayEvents.size
                        val dotRadius = textPaint.textSize * 0.2f
                        val stepSize = dotRadius * 2.5f
                        val columnCount = EVENT_DOT_COLUMN_COUNT

                        val dayEventsSorted = day.dayEvents
                            .asSequence()
                            .sortedWith(
                                comparator = compareBy({ it.startTS }, { it.endTS }, { it.title })
                            )
                            .distinctBy { it.color }

                        var xDot: Float
                        var yDot = yPos + height + textPaint.textSize / 2
                        var indexInRow: Int

                        val dotCount = dayEventsSorted.count()
                        for ((index, event) in dayEventsSorted.withIndex()) {
                            indexInRow = index % columnCount
                            xDot = xPosCenter + stepSize * (indexInRow - (min(dotCount, columnCount)) / 2)
                            if (dotCount % 2 == 0) { // center even number of dots
                                xDot += stepSize / 2
                            }

                            if (index > 0 && indexInRow == 0) { // next row of dots
                                yDot += stepSize
                            }

                            // Always show a + sign if the event count exceeds columnCount.
                            if (eventCount - 1 != index && index >= columnCount * EVENT_DOT_ROW_COUNT - 1) {
                                plusTextPaint.textSize = stepSize * 1.5f
                                canvas.drawText("+", xDot, yDot + dotRadius * 1.2f, plusTextPaint)
                                break
                            } else {
                                val paint = eventDotPaint.apply { color = event.color }
                                canvas.drawCircle(xDot, yDot, dotRadius, paint)
                            }
                        }
                    }

                    if (day.isThisMonth) {
                        val dayInfo = tamilInfoMap[day.code]
                        // Only major festival artwork shrinks/raises the number;
                        // minor icons and personal reminders never move it.
                        val hasEventVisual = dayInfo != null && tamilRenderer.isFestivalIconDay(dayInfo)
                        drawDayNumber(canvas, dayNumber, xPosCenter, yPos, textPaint, hasEventVisual, dayInfo)
                    }
                    val extraTamilOffset = tamilRenderer.drawCellOverlay(
                        canvas, gridGeom, day, tamilInfoMap[day.code], y, xPos, xPosCenter, textY
                    )
                    dayVerticalOffsets.put(
                        day.indexOnMonthView,
                        (verticalOffset + textPaint.textSize * 2 + extraTamilOffset).toInt()
                    )
                }
                curId++
            }
        }

        // Heritage month grid renders personal events as compact icons (see
        // MonthTamilOverlayRenderer); full-width title bars are print-only now.
        if (!isMonthDayView && isPrintVersion) {
            for (event in allEvents) {
                drawEvent(event, canvas)
            }
        }
    }

    private fun drawGrid(canvas: Canvas) {
        // vertical lines
        for (i in 0 until COLUMN_COUNT) {
            var lineX = i * dayWidth
            if (showWeekNumbers) {
                lineX += horizontalOffset
            }
            canvas.drawLine(lineX, 0f, lineX, canvas.height.toFloat(), gridPaint)
        }

        // horizontal lines
        canvas.drawLine(0f, 0f, canvas.width.toFloat(), 0f, gridPaint)
        for (i in 0 until rowCount) {
            canvas.drawLine(0f, i * dayHeight + weekDaysLetterHeight, canvas.width.toFloat(), i * dayHeight + weekDaysLetterHeight, gridPaint)
        }
        canvas.drawLine(0f, canvas.height.toFloat(), canvas.width.toFloat(), canvas.height.toFloat(), gridPaint)
    }

    private fun addWeekDayLetters(canvas: Canvas) {
        val gridGeom = MonthGridGeometry(
            dayWidth, dayHeight, horizontalOffset, weekDaysLetterHeight, smallPadding,
            isMonthDayView, isPrintVersion, bgRectF
        )
        tamilRenderer.drawWeekDayHeaderPills(
            canvas, gridGeom, dayLetters, currDayOfWeek,
            highlightWeekends, primaryColor, weekendsTextColor, textPaint
        )
    }

    private fun addWeekNumbers(canvas: Canvas) {
        val weekNumberPaint = Paint(textPaint)

        for (i in 0 until rowCount) {
            if (i * 7 + 7 > days.size) continue
            val weekDays = days.subList(i * 7, i * 7 + 7)
            weekNumberPaint.color = if (weekDays.any { it.isToday && !isPrintVersion }) primaryColor else textColor

            // fourth day of the week determines the week of the year number
            val weekOfYear = days.getOrNull(i * 7 + 3)?.weekOfYear ?: 1
            val id = "$weekOfYear:"
            val horizontalMarginFactor = 0.5f
            val xPos = horizontalOffset * horizontalMarginFactor
            val yPos = i * dayHeight + weekDaysLetterHeight
            canvas.drawText(id, xPos, yPos + textPaint.textSize, weekNumberPaint)
        }
    }

    private fun measureDaySize(canvas: Canvas) {
        dayWidth = (canvas.width - horizontalOffset) / 7f
        dayHeight = (canvas.height - weekDaysLetterHeight) / rowCount.toFloat()
        val availableHeightForEvents = dayHeight.toInt() - weekDaysLetterHeight
        maxEventsPerDay = availableHeightForEvents / eventTitleHeight
    }

    private fun drawEvent(event: MonthViewEvent, canvas: Canvas) {
        var verticalOffset = 0
        for (i in 0 until min(event.daysCnt, 7 - event.startDayIndex % 7)) {
            verticalOffset = max(verticalOffset, dayVerticalOffsets[event.startDayIndex + i])
        }
        val xPos = event.startDayIndex % 7 * dayWidth + horizontalOffset
        val yPos = (event.startDayIndex / 7) * dayHeight
        val xPosCenter = xPos + dayWidth / 2

        if (verticalOffset - eventTitleHeight * 2 > dayHeight) {
            val paint = getTextPaint(days[event.startDayIndex])
            paint.color = textColor
            canvas.drawText("...", xPosCenter, yPos + verticalOffset - eventTitleHeight / 2, paint)
            return
        }

        // event background rectangle
        val backgroundY = yPos + verticalOffset
        val bgLeft = xPos + smallPadding
        val bgTop = backgroundY + smallPadding - eventTitleHeight
        var bgRight = xPos - smallPadding + dayWidth * event.daysCnt
        val bgBottom = backgroundY + smallPadding * 2
        if (bgRight > canvas.width.toFloat()) {
            bgRight = canvas.width.toFloat() - smallPadding
            val newStartDayIndex = (event.startDayIndex / 7 + 1) * 7
            if (newStartDayIndex < 42) {
                val newEvent = event.copy(startDayIndex = newStartDayIndex, daysCnt = event.daysCnt - (newStartDayIndex - event.startDayIndex))
                drawEvent(newEvent, canvas)
            }
        }

        bgRectF.set(bgLeft, bgTop, bgRight, bgBottom)
        canvas.drawRoundRect(bgRectF, BG_CORNER_RADIUS, BG_CORNER_RADIUS, getEventBackgroundColor(event))

        val specificEventTitlePaint = getEventTitlePaint(event)
        var taskIconWidth = 0
        if (event.isTask) {
            val taskIcon = resources.getColoredDrawableWithColor(R.drawable.ic_task_vector, specificEventTitlePaint.color).mutate()
            val taskIconY = yPos.toInt() + verticalOffset - eventTitleHeight + smallPadding * 2
            taskIcon.setBounds(xPos.toInt() + smallPadding * 2, taskIconY, xPos.toInt() + eventTitleHeight + smallPadding * 2, taskIconY + eventTitleHeight)
            taskIcon.draw(canvas)
            taskIconWidth += eventTitleHeight + smallPadding
        }

        drawEventTitle(event, canvas, xPos + taskIconWidth, yPos + verticalOffset, bgRight - bgLeft - smallPadding - taskIconWidth, specificEventTitlePaint)

        for (i in 0 until min(event.daysCnt, 7 - event.startDayIndex % 7)) {
            dayVerticalOffsets.put(event.startDayIndex + i, verticalOffset + eventTitleHeight + smallPadding * 2)
        }
    }

    private fun drawEventTitle(event: MonthViewEvent, canvas: Canvas, x: Float, y: Float, availableWidth: Float, paint: Paint) {
        val ellipsized = TextUtils.ellipsize(event.title, eventTitlePaint, availableWidth - smallPadding, TextUtils.TruncateAt.END)
        canvas.drawText(event.title, 0, ellipsized.length, x + smallPadding * 2, y, paint)
    }

    private fun computeDayNumberCircleBounds(
        xPos: Float,
        xPosCenter: Float,
        cellTopY: Float,
        textPaint: Paint,
        dayNumber: String,
        hasEventVisual: Boolean,
        tamilInfo: TamilDayInfo?,
    ): Triple<Float, Float, Float> {
        val scalePct = context.config.scalePercent(YAAZH_SCALE_GREGORIAN_TEXT) / 100f
        val effectiveSize = textPaint.textSize * scalePct *
            if (hasEventVisual) FESTIVAL_NUMBER_SCALE else NORMAL_NUMBER_SCALE
        val measurePaint = Paint(textPaint).apply { textSize = effectiveSize }
        val fm = measurePaint.fontMetrics
        val engHeight = fm.bottom - fm.top
        val cx: Float
        val baselineY: Float
        if (hasEventVisual && dayWidth > 0f) {
            val tamilTextHeight = tamilRenderer.getTamilTextHeight(tamilInfo)
            val tamilTopPadding = resources.getDimension(R.dimen.calendar_cell_tamil_top_padding)
            val minEnglishGap = resources.getDimension(R.dimen.calendar_cell_min_english_gap)
            baselineY = MonthDateBoxGeometry.festivalEnglishBaselineY(
                cellTopY = cellTopY,
                tamilTextHeight = tamilTextHeight,
                englishTextHeight = engHeight,
                tamilTopPadding = tamilTopPadding,
                minEnglishGap = minEnglishGap,
                cellHeight = dayHeight
            )
            cx = MonthDateBoxGeometry.festivalDateCenterX(
                cellLeft = xPos,
                cellWidth = dayWidth,
                textWidth = measurePaint.measureText(dayNumber),
                padPx = smallPadding * 2f
            )
        } else {
            baselineY = MonthDateBoxGeometry.normalEnglishBaselineY(
                cellTopY = cellTopY,
                cellHeight = dayHeight,
                englishTextHeight = engHeight,
                fontMetricsTop = fm.top
            )
            cx = xPosCenter
        }
        val cy = baselineY + (fm.ascent + fm.descent) / 2f
        val radius = minOf(effectiveSize * 0.72f, minOf(dayWidth, dayHeight) * 0.28f).coerceAtLeast(1f)
        return Triple(cx, cy, radius)
    }

    private fun drawDayNumber(
        canvas: Canvas,
        dayNumber: String,
        xPosCenter: Float,
        cellTopY: Float,
        textPaint: Paint,
        hasEventVisual: Boolean,
        tamilInfo: TamilDayInfo?,
    ) {
        val origDayTextSize = textPaint.textSize *
            (context.config.scalePercent(YAAZH_SCALE_GREGORIAN_TEXT) / 100f)
        textPaint.textSize = if (hasEventVisual) {
            origDayTextSize * FESTIVAL_NUMBER_SCALE
        } else {
            origDayTextSize * NORMAL_NUMBER_SCALE
        }
        // Robust vertical positioning using actual text metrics and cell geometry
        // Measure the English date text height using actual font metrics
        val fontMetrics = textPaint.fontMetrics
        val englishTextHeight = fontMetrics.bottom - fontMetrics.top
        // Measure the Tamil date text height using actual Paint metrics
        val tamilTextHeight = tamilRenderer.getTamilTextHeight(tamilInfo)
        // Dimension constants for cell layout
        val tamilTopPadding = resources.getDimension(R.dimen.calendar_cell_tamil_top_padding)
        val minEnglishGap = resources.getDimension(R.dimen.calendar_cell_min_english_gap)
        // For festival days: Tamil date at top-right, English date in middle-right below it.
        if (hasEventVisual) {
            val drawY = MonthDateBoxGeometry.festivalEnglishBaselineY(
                cellTopY = cellTopY,
                tamilTextHeight = tamilTextHeight,
                englishTextHeight = englishTextHeight,
                tamilTopPadding = tamilTopPadding,
                minEnglishGap = minEnglishGap,
                cellHeight = dayHeight,
            )
            // For festival days, drawX is computed by festivalDateCenterX.
            val drawX = if (dayWidth > 0f) {
                MonthDateBoxGeometry.festivalDateCenterX(
                    cellLeft = xPosCenter - dayWidth / 2f,
                    cellWidth = dayWidth,
                    textWidth = textPaint.measureText(dayNumber),
                    padPx = smallPadding * 2f,
                )
            } else {
                xPosCenter
            }
            canvas.drawText(dayNumber, drawX, drawY, textPaint)
        } else {
            // Normal days: center the English date vertically in the cell.
            val drawY = MonthDateBoxGeometry.normalEnglishBaselineY(
                cellTopY = cellTopY,
                cellHeight = dayHeight,
                englishTextHeight = englishTextHeight,
                fontMetricsTop = fontMetrics.top,
            )
            val drawX = xPosCenter
            canvas.drawText(dayNumber, drawX, drawY, textPaint)
        }
        textPaint.textSize = origDayTextSize /
            (context.config.scalePercent(YAAZH_SCALE_GREGORIAN_TEXT) / 100f)
    }

    @Suppress("CyclomaticComplexMethod", "MagicNumber")
    private fun resolveDayNumberColor(
        startDay: DayMonthly,
        creamTile: Boolean,
        palette: YaazhThemeHelper.HeritagePalette,
    ): Int {
        val info = if (startDay.isThisMonth) tamilInfoMap[startDay.code] else null
        val govtColor = config.customColor(YAAZH_COLOR_GOVT_DATE)
        val festivalColor = config.customColor(YAAZH_COLOR_FESTIVAL_DATE)
        val virathamColor = config.customColor(YAAZH_COLOR_VIRATHAM_DATE)
        val muhurthamColor = config.customColor(YAAZH_COLOR_MUHURTHAM_DATE)
        val personalColor = config.customColor(YAAZH_COLOR_PERSONAL_DATE)
        val todayColor = config.customColor(YAAZH_COLOR_TODAY_DATE)
        val isGovt = info?.observances?.any { it.isGovtHoliday } == true
        val isFestival = info?.observances?.any {
            it.category == org.fossify.calendar.tamil.models.ObservanceCategory.FESTIVAL
        } == true
        val isViratham = info?.observances?.any { it.virathamType != null } == true
        val cellBg = if (startDay.isToday) palette.tileTodayBg else palette.tileNormalBg
        val todaySurface = if (creamTile) palette.tileTodayBg else primaryColor
        val todayDefault = if (!creamTile) {
            primaryColor.getContrastColor()
        } else if (palette.isDark) {
            palette.accentColor
        } else {
            0xFF093020.toInt()
        }
        val normalDefault = if (creamTile || palette.isDark) palette.textColor else textColor
        return when {
            !isPrintVersion && startDay.isToday && todayColor != 0 ->
                YaazhThemeHelper.adaptTileInkColor(todayColor, todaySurface, todayDefault)
            !isPrintVersion && startDay.isToday && palette.isDark -> palette.accentColor
            !isPrintVersion && startDay.isToday && creamTile -> 0xFF093020.toInt()
            !isPrintVersion && startDay.isToday -> primaryColor.getContrastColor()
            isGovt && govtColor != 0 -> YaazhThemeHelper.adaptTileInkColor(govtColor, cellBg, weekendsTextColor)
            isFestival && festivalColor != 0 ->
                YaazhThemeHelper.adaptTileInkColor(festivalColor, cellBg, normalDefault)
            isViratham && virathamColor != 0 ->
                YaazhThemeHelper.adaptTileInkColor(virathamColor, cellBg, normalDefault)
            info?.isSubhaMuhurtham == true && muhurthamColor != 0 ->
                YaazhThemeHelper.adaptTileInkColor(muhurthamColor, cellBg, normalDefault)
            startDay.isThisMonth && startDay.dayEvents.isNotEmpty() && personalColor != 0 ->
                YaazhThemeHelper.adaptTileInkColor(personalColor, cellBg, normalDefault)
            highlightWeekends && startDay.isWeekend ->
                YaazhThemeHelper.ensureReadableInk(weekendsTextColor, cellBg, normalDefault)
            else -> normalDefault
        }
    }

    private fun getTextPaint(startDay: DayMonthly): Paint {
        val palette = YaazhThemeHelper.getPalette(context)
        val useHeritageTodayTile = !isPrintVersion && !isMonthDayView && config.dateBoxStyle != DATE_BOX_MINIMAL
        val creamTile = useHeritageTodayTile && !palette.isDark
        var paintColor = resolveDayNumberColor(startDay, creamTile, palette)

        if (!startDay.isThisMonth) {
            paintColor = paintColor.adjustAlpha(MEDIUM_ALPHA)
        }

        return getColoredPaint(paintColor)
    }

    private fun getColoredPaint(color: Int): Paint {
        val curPaint = Paint(textPaint)
        curPaint.color = color
        return curPaint
    }

    private fun getEventBackgroundColor(event: MonthViewEvent): Paint {
        var paintColor = event.color

        val adjustAlpha = when {
            event.isTask -> dimCompletedTasks && event.isTaskCompleted
            else -> dimPastEvents && event.isPastEvent && !isPrintVersion
        }

        if (adjustAlpha) {
            paintColor = paintColor.adjustAlpha(MEDIUM_ALPHA)
        }

        return getColoredPaint(paintColor)
    }

    private fun getEventTitlePaint(event: MonthViewEvent): Paint {
        var paintColor = event.color.getContrastColor()
        val adjustAlpha = when {
            event.isTask -> dimCompletedTasks && event.isTaskCompleted
            else -> dimPastEvents && event.isPastEvent && !isPrintVersion
        }

        if (adjustAlpha) {
            paintColor = paintColor.adjustAlpha(HIGHER_ALPHA)
        }

        val curPaint = Paint(eventTitlePaint)
        curPaint.color = paintColor
        curPaint.isStrikeThruText = event.shouldStrikeThrough()
        return curPaint
    }

    private fun getCirclePaint(day: DayMonthly): Paint {
        val curPaint = Paint(textPaint)
        var paintColor = primaryColor
        if (!day.isThisMonth) {
            paintColor = paintColor.adjustAlpha(MEDIUM_ALPHA)
        }
        curPaint.color = paintColor
        return curPaint
    }

    private fun initWeekDayLetters() {
        dayLetters = context.withFirstDayOfWeekToFront(
            context.resources.getStringArray(org.fossify.commons.R.array.week_days_short).toList()
        )
    }

    private fun setupCurrentDayOfWeekIndex() {
        if (days.firstOrNull { it.isToday && it.isThisMonth } == null) {
            currDayOfWeek = -1
            return
        }

        currDayOfWeek = context.getProperDayIndexInWeek(DateTime())
    }

    // take into account cases when an event starts on the previous screen, subtract those days
    private fun getEventLastingDaysCount(event: Event): Int {
        val startDateTime = Formatter.getDateTimeFromTS(event.startTS)
        val endDateTime = Formatter.getDateTimeFromTS(event.endTS)
        val code = days.first().code
        val screenStartDateTime = Formatter.getDateTimeFromCode(code).toLocalDate()
        var eventStartDateTime = Formatter.getDateTimeFromTS(startDateTime.seconds()).toLocalDate()
        val eventEndDateTime = Formatter.getDateTimeFromTS(endDateTime.seconds()).toLocalDate()
        val diff = Days.daysBetween(screenStartDateTime, eventStartDateTime).days
        if (diff < 0) {
            eventStartDateTime = screenStartDateTime
        }

        val isMidnight = Formatter.getDateTimeFromTS(endDateTime.seconds()) == Formatter.getDateTimeFromTS(endDateTime.seconds()).withTimeAtStartOfDay()
        val numDays = Days.daysBetween(eventStartDateTime, eventEndDateTime).days
        val daysCnt = if (numDays == 1 && isMidnight) 0 else numDays
        return daysCnt + 1
    }

    private fun isDayValid(event: Event, code: String): Boolean {
        val date = Formatter.getDateTimeFromCode(code)
        return event.startTS != event.endTS && Formatter.getDateTimeFromTS(event.endTS) == Formatter.getDateTimeFromTS(date.seconds()).withTimeAtStartOfDay()
    }

    fun togglePrintMode() {
        isPrintVersion = !isPrintVersion
        textColor = if (isPrintVersion) {
            resources.getColor(org.fossify.commons.R.color.theme_light_text_color, null)
        } else {
            context.getProperTextColor()
        }

        textPaint.color = textColor
        gridPaint.color = textColor.adjustAlpha(LOWER_ALPHA)
        invalidate()
        initWeekDayLetters()
    }

    fun updateCurrentlySelectedDay(x: Int, y: Int) {
        selectedDayCoords = Point(x, y)
        invalidate()
    }
}
