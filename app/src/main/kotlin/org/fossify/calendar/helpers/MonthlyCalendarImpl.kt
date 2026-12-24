package org.fossify.calendar.helpers

import android.content.Context
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.getProperDayIndexInWeek
import org.fossify.calendar.extensions.isWeekendIndex
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.interfaces.MonthlyCalendar
import org.fossify.calendar.models.DayMonthly
import org.fossify.calendar.models.Event
import org.joda.time.DateTime
import org.joda.time.DateTimeZone
import org.joda.time.LocalDate
import kotlin.math.min

class MonthlyCalendarImpl(val callback: MonthlyCalendar, val context: Context) {
    private val DAYS_CNT = 42

    private companion object {
        const val SECONDS_PER_MINUTE = 60
        const val DAYS_PER_WEEK = 7
    }
    private val YEAR_PATTERN = "YYYY"

    private val mToday: String = DateTime().toString(Formatter.DAYCODE_PATTERN)
    private var mEvents = ArrayList<Event>()

    lateinit var mTargetDate: DateTime

    fun updateMonthlyCalendar(targetDate: DateTime) {
        mTargetDate = targetDate
        val tz = DateTimeZone.getDefault()
        val monthStart = LocalDate(mTargetDate.year, mTargetDate.monthOfYear, 1).toDateTimeAtStartOfDay(tz)
        val startTS = monthStart.seconds()
        val endTS = monthStart.plusMonths(1).minusSeconds(SECONDS_PER_MINUTE).seconds()
        context.eventsHelper.getEvents(startTS, endTS) {
            gotEvents(it)
        }
    }

    fun getMonth(targetDate: DateTime) {
        updateMonthlyCalendar(targetDate)
    }

    fun getDays(markDaysWithEvents: Boolean) {
        val days = ArrayList<DayMonthly>(DAYS_CNT)
        val firstDayOfMonth = mTargetDate.withDayOfMonth(1)
        val firstDayIndex = context.getProperDayIndexInWeek(firstDayOfMonth)

        val currMonthDays = mTargetDate.dayOfMonth().maximumValue
        val prevMonthDays = mTargetDate.minusMonths(1).dayOfMonth().maximumValue

        var isThisMonth = false
        var isToday: Boolean
        var value = prevMonthDays - firstDayIndex + 1
        var curDay = mTargetDate

        for (i in 0 until DAYS_CNT) {
            when {
                i < firstDayIndex -> {
                    isThisMonth = false
                    curDay = mTargetDate.withDayOfMonth(1).minusMonths(1)
                }

                i == firstDayIndex -> {
                    value = 1
                    isThisMonth = true
                    curDay = mTargetDate
                }

                value == currMonthDays + 1 -> {
                    value = 1
                    isThisMonth = false
                    curDay = mTargetDate.withDayOfMonth(1).plusMonths(1)
                }
            }

            isToday = isToday(curDay, value)

            val newDay = curDay.withDayOfMonth(value)
            val dayCode = Formatter.getDayCodeFromDateTime(newDay)
            val day = DayMonthly(value, isThisMonth, isToday, dayCode, newDay.weekOfWeekyear, ArrayList(), i, context.isWeekendIndex(i))
            days.add(day)
            value++
        }

        val neededDays = ((firstDayIndex + currMonthDays + DAYS_PER_WEEK - 1) / DAYS_PER_WEEK) * DAYS_PER_WEEK
        var displayDays = ArrayList(days.subList(0, min(neededDays, days.size)))
        if (neededDays == 42 && context.config.calendarRowMode != ROW_MODE_STANDARD) {
            displayDays = applySmartFiveRowMeasure(displayDays, firstDayIndex, currMonthDays)
        }
        if (markDaysWithEvents) {
            markDaysWithEvents(displayDays)
        } else {
            callback.updateMonthlyCalendar(context, monthName, displayDays, false, mTargetDate)
        }
    }

    /**
     * Smart five-row measure: when the month needs a sixth row only because of
     * one or two trailing dates whose weekday columns are empty in the first
     * row, those dates are shown in their empty first-row cells instead of a
     * whole extra row. Weekday alignment, dates and events stay correct;
     * tapping a wrapped date opens that date. Falls back to six rows otherwise.
     */
    private fun applySmartFiveRowMeasure(
        displayDays: ArrayList<DayMonthly>,
        firstDayIndex: Int,
        currMonthDays: Int,
    ): ArrayList<DayMonthly> {
        val totalCells = firstDayIndex + currMonthDays
        val overflowCount = totalCells - SMART_ROW_CELLS
        if (overflowCount <= 0 || firstDayIndex == 0) return displayDays

        val overflowDays = (currMonthDays - overflowCount + 1..currMonthDays).toList()
        val overflowCols = overflowDays.map { day -> (firstDayIndex + day - 1) % DAYS_PER_WEEK }
        if (overflowCols.any { it >= firstDayIndex }) {
            return displayDays
        }

        val result = ArrayList(displayDays.subList(0, SMART_ROW_CELLS))
        overflowDays.forEachIndexed { index, dayOfMonth ->
            val sourceIndex = firstDayIndex + dayOfMonth - 1
            val source = displayDays.getOrNull(sourceIndex) ?: return displayDays
            val col = overflowCols[index]
            result[col] = source.copy(
                indexOnMonthView = col,
                isWeekend = context.isWeekendIndex(col)
            )
        }
        return result
    }

    // it works more often than not, don't touch
    private fun markDaysWithEvents(days: ArrayList<DayMonthly>) {
        val dayEvents = HashMap<String, ArrayList<Event>>()
        mEvents.forEach { event ->
            val startDateTime = Formatter.getDateTimeFromTS(event.startTS)
            val endDateTime = Formatter.getDateTimeFromTS(event.endTS)
            val endCode = Formatter.getDayCodeFromDateTime(endDateTime)

            var currDay = startDateTime
            var dayCode = Formatter.getDayCodeFromDateTime(currDay)
            var currDayEvents = dayEvents[dayCode] ?: ArrayList()
            currDayEvents.add(event)
            dayEvents[dayCode] = currDayEvents

            while (Formatter.getDayCodeFromDateTime(currDay) != endCode) {
                currDay = currDay.plusDays(1)
                dayCode = Formatter.getDayCodeFromDateTime(currDay)
                currDayEvents = dayEvents[dayCode] ?: ArrayList()
                currDayEvents.add(event)
                dayEvents[dayCode] = currDayEvents
            }
        }

        days.filter { it.isThisMonth && dayEvents.keys.contains(it.code) }.forEach {
            it.dayEvents = dayEvents[it.code]!!
        }
        callback.updateMonthlyCalendar(context, monthName, days, true, mTargetDate)
    }

    private fun isToday(targetDate: DateTime, curDayInMonth: Int): Boolean {
        val targetMonthDays = targetDate.dayOfMonth().maximumValue
        return targetDate.withDayOfMonth(min(curDayInMonth, targetMonthDays)).toString(Formatter.DAYCODE_PATTERN) == mToday
    }

    private val monthName: String
        get() {
            var month = Formatter.getMonthName(context, mTargetDate.monthOfYear)
            val targetYear = mTargetDate.toString(YEAR_PATTERN)
            if (targetYear != DateTime().toString(YEAR_PATTERN)) {
                month += " $targetYear"
            }
            return month
        }

    private fun gotEvents(events: ArrayList<Event>) {
        mEvents = events
        getDays(true)
    }
}
