package org.fossify.calendar.tamil.ui

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import org.fossify.calendar.R
import org.fossify.calendar.activities.EventActivity
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.helpers.EVENT_ID
import org.fossify.calendar.helpers.EVENT_OCCURRENCE_TS
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.models.DayObservance
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.DateTime
import org.joda.time.DateTimeConstants
import org.joda.time.LocalDate

private const val DEFAULT_WEEK_DAYS = 7
private const val DAY_COL_WIDTH_DP = 54
private const val ROW_MIN_HEIGHT_DP = 56
private const val ROW_PAD_H_DP = 12
private const val ROW_PAD_V_DP = 10
private const val COL_GAP_DP = 10
private const val LINE_PAD_V_DP = 3
private const val ICON_GAP_DP = 8
private const val WEEKDAY_SP = 13f
private const val DAY_NUM_SP = 19f
private const val ITEM_TEXT_SP = 14f
private const val ICON_SIZE_DP = 18
private const val DIVIDER_HEIGHT_PX = 2
private const val TODAY_ROW_CORNER_DP = 12f

internal object WeekHeritageRenderer {

    fun renderWeek(
        context: Context,
        container: LinearLayout,
        startTimestamp: Long,
        onDayClick: (DateTime) -> Unit
    ) {
        val startDt = Formatter.getDateTimeFromTS(startTimestamp).withTimeAtStartOfDay()
        val daysCount = context.config.weeklyViewDays.coerceIn(1, DEFAULT_WEEK_DAYS)
        val endDt = startDt.plusDays(daysCount)
        val todayCode = Formatter.getTodayCode()

        context.eventsHelper.getEvents(startDt.seconds(), endDt.seconds()) { events ->
            ensureBackgroundThread {
                val city = CityRepository.getSelectedCity(context)
                val repo = TamilPackRepository(context)
                val rows = ArrayList<WeekDayModel>(daysCount)
                for (offset in 0 until daysCount) {
                    val dt = startDt.plusDays(offset)
                    val code = Formatter.getDayCodeFromDateTime(dt)
                    val jodaDate = LocalDate(dt.year, dt.monthOfYear, dt.dayOfMonth)
                    val observances = repo.getDayInfo(jodaDate, city).observances
                    val dayEvents = filterEventsForDay(events, dt)
                    rows.add(
                        WeekDayModel(
                            dateTime = dt,
                            isToday = code == todayCode,
                            observances = observances,
                            events = dayEvents
                        )
                    )
                }
                container.post {
                    if (container.isAttachedToWindow) {
                        populateRows(context, container, rows, onDayClick)
                    }
                }
            }
        }
    }

    private fun filterEventsForDay(events: List<Event>, dt: DateTime): List<Event> {
        val dayStart = dt.withTimeAtStartOfDay().seconds()
        val dayEnd = dt.plusDays(1).withTimeAtStartOfDay().seconds() - 1
        return events.filter { it.startTS <= dayEnd && it.endTS >= dayStart }
            .distinctBy { "${it.id}_${it.startTS}" }
    }

    private fun populateRows(
        context: Context,
        container: LinearLayout,
        rows: List<WeekDayModel>,
        onDayClick: (DateTime) -> Unit
    ) {
        val palette = YaazhThemeHelper.getPalette(context)
        container.removeAllViews()
        rows.forEachIndexed { index, row ->
            container.addView(buildRowView(context, row, palette, onDayClick))
            if (index < rows.lastIndex) {
                container.addView(buildDivider(context, palette))
            }
        }
    }

    private fun buildRowView(
        context: Context,
        row: WeekDayModel,
        palette: YaazhThemeHelper.HeritagePalette,
        onDayClick: (DateTime) -> Unit
    ): View {
        val rowLayout = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(context, ROW_MIN_HEIGHT_DP)
            val padH = dp(context, ROW_PAD_H_DP)
            val padV = dp(context, ROW_PAD_V_DP)
            setPadding(padH, padV, padH, padV)
            if (row.isToday) {
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(palette.tileTodayBg)
                    cornerRadius = TODAY_ROW_CORNER_DP * context.resources.displayMetrics.density
                    setStroke(dp(context, 1), palette.accentColor)
                }
            } else {
                val outValue = TypedValue()
                context.theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)
                setBackgroundResource(outValue.resourceId)
            }
            setOnClickListener { onDayClick(row.dateTime) }
        }

        rowLayout.addView(buildLeftDateColumn(context, row, palette))
        rowLayout.addView(buildRightContentColumn(context, row, palette))
        return rowLayout
    }

    private fun buildLeftDateColumn(
        context: Context,
        row: WeekDayModel,
        palette: YaazhThemeHelper.HeritagePalette,
    ): LinearLayout {
        val sunBased = if (row.dateTime.dayOfWeek == DateTimeConstants.SUNDAY) 0 else row.dateTime.dayOfWeek
        val weekdayLabel = YaazhLabels.weekdayShort(context, sunBased)
        val isSunday = sunBased == 0
        val defaultText = palette.textColor
        val defaultMuted = palette.mutedTextColor
        val dayColor = if (isSunday) {
            ContextCompat.getColor(context, R.color.yaazh_festival_crimson)
        } else {
            defaultText
        }
        val weekColor = if (isSunday) {
            ContextCompat.getColor(context, R.color.yaazh_festival_crimson)
        } else {
            defaultMuted
        }

        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            val colWidth = dp(context, DAY_COL_WIDTH_DP)
            layoutParams = LinearLayout.LayoutParams(colWidth, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(
                TextView(context).apply {
                    text = weekdayLabel
                    textSize = WEEKDAY_SP
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(weekColor)
                }
            )
            addView(
                TextView(context).apply {
                    text = row.dateTime.dayOfMonth.toString()
                    textSize = DAY_NUM_SP
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(dayColor)
                }
            )
        }
    }

    private fun buildRightContentColumn(
        context: Context,
        row: WeekDayModel,
        palette: YaazhThemeHelper.HeritagePalette,
    ): LinearLayout {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(context, COL_GAP_DP)
            }
        }
        val itemColor = palette.textColor
        val mode = context.config.tamilLanguageMode
        row.observances.forEach { obs ->
            val iconRes = YaazhOccasionArtworkRegistry.resolve(obs).illustrationRes
            column.addView(buildItemLine(context, iconRes, obs.title.format(mode), itemColor, onClick = null))
        }
        row.events.forEach { event ->
            val label = YaazhEventTitleFormatter.displayTitle(context, event)
            val categoryIconRes = YaazhEventCategoryIcons.iconResForType(event.yaazhEventType)
            val prefIconRes = YaazhEventIconPrefs.iconForTitle(context, event.title)
            val iconRes = when {
                categoryIconRes != 0 -> categoryIconRes
                prefIconRes != 0 -> prefIconRes
                else -> YaazhOccasionArtworkRegistry.resolveForEventOrNull(event.title, event.importId)
                    ?.illustrationRes ?: R.drawable.art_yaazh_bell
            }
            column.addView(
                buildItemLine(
                    context = context,
                    iconRes = iconRes,
                    label = label,
                    textColor = itemColor,
                    typeId = event.yaazhEventType,
                    rawTitle = event.title
                ) {
                    Intent(context, EventActivity::class.java).apply {
                        putExtra(EVENT_ID, event.id)
                        putExtra(EVENT_OCCURRENCE_TS, event.startTS)
                        context.startActivity(this)
                    }
                }
            )
        }
        return column
    }

    private fun buildItemLine(
        context: Context,
        iconRes: Int,
        label: String,
        textColor: Int,
        typeId: String = "",
        rawTitle: String = "",
        onClick: (() -> Unit)?
    ): View {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(context, LINE_PAD_V_DP), 0, dp(context, LINE_PAD_V_DP))
            if (onClick != null) {
                setOnClickListener { onClick() }
            }
            addView(
                ImageView(context).apply {
                    if (typeId.isNotBlank() || rawTitle.isNotBlank()) {
                        YaazhArtworkHelper.applyPersonalCategoryArtwork(this, typeId, rawTitle, iconRes)
                    } else {
                        YaazhArtworkHelper.applyOccasionArtwork(this, iconRes)
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(context, ICON_SIZE_DP), dp(context, ICON_SIZE_DP))
                }
            )
            addView(
                TextView(context).apply {
                    text = label
                    textSize = ITEM_TEXT_SP
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(textColor)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginStart = dp(context, ICON_GAP_DP) }
                }
            )
        }
    }

    private fun buildDivider(context: Context, palette: YaazhThemeHelper.HeritagePalette): View {
        return View(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, DIVIDER_HEIGHT_PX)
            setBackgroundColor(palette.borderColor)
        }
    }

    private fun dp(context: Context, value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    private data class WeekDayModel(
        val dateTime: DateTime,
        val isToday: Boolean,
        val observances: List<DayObservance>,
        val events: List<Event>
    )
}
