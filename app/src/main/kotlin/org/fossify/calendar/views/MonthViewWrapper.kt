package org.fossify.calendar.views

import android.content.Context
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.LayoutInflater
import android.widget.FrameLayout
import org.fossify.calendar.R
import org.fossify.calendar.databinding.MonthViewBackgroundBinding
import org.fossify.calendar.databinding.MonthViewBinding
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.getWeekNumberWidth
import org.fossify.calendar.extensions.launchNewEventIntent
import org.fossify.calendar.extensions.launchNewTaskIntent
import org.fossify.calendar.helpers.COLUMN_COUNT
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.ROW_COUNT
import org.fossify.calendar.helpers.TYPE_EVENT
import org.fossify.calendar.helpers.TYPE_TASK
import kotlin.math.abs
import org.fossify.calendar.models.DayMonthly
import org.fossify.calendar.tamil.models.TamilDayInfo
import org.fossify.commons.compose.extensions.getActivity
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.onGlobalLayout
import org.fossify.commons.models.RadioItem

// used in the Monthly view fragment, 1 view per screen
class MonthViewWrapper(
    context: Context,
    attrs: AttributeSet,
    defStyle: Int
) : FrameLayout(context, attrs, defStyle) {
    private var dayWidth = 0f
    private var dayHeight = 0f
    private var weekDaysLetterHeight = 0
    private var horizontalOffset = 0
    private var wereViewsAdded = false
    private var isMonthDayView = true
    private var days = ArrayList<DayMonthly>()
    private var tamilInfoMap: Map<String, TamilDayInfo> = emptyMap()
    private var inflater: LayoutInflater
    private var binding: MonthViewBinding
    private var dayClickCallback: ((day: DayMonthly) -> Unit)? = null

    /** Month swipe callback: +1 = next month (swipe left), -1 = previous month (swipe right). */
    var monthSwipeCallback: ((direction: Int) -> Unit)? = null

    private val monthGestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
            if (e1 == null || monthSwipeCallback == null) return false
            val dx = e2.x - e1.x
            val dy = e2.y - e1.y
            val density = resources.displayMetrics.density
            val horizontal = abs(dx) >= SWIPE_MIN_DISTANCE_DP * density &&
                abs(dx) > abs(dy) * SWIPE_DOMINANCE_FACTOR &&
                abs(velocityX) >= SWIPE_MIN_VELOCITY_DP_PER_SEC * density
            if (!horizontal) return false
            monthSwipeCallback?.invoke(if (dx < 0) 1 else -1)
            return true
        }
    })

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (monthSwipeCallback == null) {
            return super.onInterceptTouchEvent(ev)
        }
        // Only claim the UP of a horizontal fling; vertical scrolling and taps pass through.
        val handled = monthGestureDetector.onTouchEvent(ev)
        return handled && ev.actionMasked == MotionEvent.ACTION_UP
    }

    constructor(context: Context, attrs: AttributeSet) : this(context, attrs, 0)

    init {
        val normalTextSize =
            resources.getDimensionPixelSize(org.fossify.commons.R.dimen.normal_text_size).toFloat()
        weekDaysLetterHeight = 2 * normalTextSize.toInt()

        inflater = LayoutInflater.from(context)
        binding = MonthViewBinding.inflate(inflater, this, true)
        setupHorizontalOffset()

        onGlobalLayout {
            if (!wereViewsAdded && days.isNotEmpty()) {
                measureSizes()
                addClickableBackgrounds()
                binding.monthView.updateDays(days, isMonthDayView)
                if (tamilInfoMap.isNotEmpty()) {
                    binding.monthView.updateTamilInfo(tamilInfoMap)
                }
            }
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        measureSizes()
        var y = 0
        var x = 0
        var curLeft = dayWidth.toInt()
        val end = right + paddingRight

        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child is MonthView) {
                //ignore the MonthView layout
                continue
            }

            child.measure(
                MeasureSpec.makeMeasureSpec(dayWidth.toInt(), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(dayHeight.toInt(), MeasureSpec.EXACTLY)
            )

            val childLeft = x * dayWidth + horizontalOffset - child.translationX
            val childTop = y * dayHeight + weekDaysLetterHeight - child.translationY
            val childWidth = child.measuredWidth
            val childHeight = child.measuredHeight
            val childRight = childLeft + childWidth
            val childBottom = childTop + childHeight

            child.layout(
                childLeft.toInt(),
                childTop.toInt(),
                childRight.toInt(),
                childBottom.toInt()
            )

            if (curLeft + childWidth <= end) {
                curLeft += childWidth
                x++
            } else {
                y++
                x = 0
                curLeft = childWidth
            }
        }
    }

    fun updateDays(
        newDays: ArrayList<DayMonthly>,
        addEvents: Boolean,
        callback: ((DayMonthly) -> Unit)? = null
    ) {
        setupHorizontalOffset()
        days = newDays
        measureSizes()
        dayClickCallback = callback
        if (dayWidth != 0f && dayHeight != 0f) {
            addClickableBackgrounds()
        }

        isMonthDayView = !addEvents
        binding.monthView.updateDays(days, isMonthDayView)
        if (tamilInfoMap.isNotEmpty()) {
            binding.monthView.updateTamilInfo(tamilInfoMap)
        }
    }

    fun updateTamilInfo(infoMap: Map<String, TamilDayInfo>) {
        tamilInfoMap = infoMap
        binding.monthView.updateTamilInfo(infoMap)
    }

    private fun setupHorizontalOffset() {
        horizontalOffset = context.getWeekNumberWidth()
    }

    private fun measureSizes() {
        dayWidth = (width - horizontalOffset) / COLUMN_COUNT.toFloat()
        val currentRowCount = (days.size / COLUMN_COUNT).coerceIn(1, ROW_COUNT)
        dayHeight = (height - weekDaysLetterHeight) / currentRowCount.toFloat()
    }

    private fun addClickableBackgrounds() {
        removeAllViews()
        binding = MonthViewBinding.inflate(inflater, this, true)
        if (tamilInfoMap.isNotEmpty()) {
            binding.monthView.updateTamilInfo(tamilInfoMap)
        }
        wereViewsAdded = true
        days.forEachIndexed { index, day ->
            addViewBackground(index % COLUMN_COUNT, index / COLUMN_COUNT, day)
        }

    }

    private fun addViewBackground(viewX: Int, viewY: Int, day: DayMonthly) {

        MonthViewBackgroundBinding.inflate(inflater, this, false).root.apply {
            if (isMonthDayView) {
                background = null
            }
            //Accessible label composed by day and month
            contentDescription = "${day.value} ${
                Formatter.getMonthName(
                    context,
                    Formatter.getDateTimeFromCode(day.code).monthOfYear
                )
            }"

            setOnClickListener {
                dayClickCallback?.invoke(day)

                if (isMonthDayView) {
                    binding.monthView.updateCurrentlySelectedDay(viewX, viewY)
                }
            }

            setOnLongClickListener {
                if (context.config.allowCreatingTasks) {
                    val items = arrayListOf(
                        RadioItem(TYPE_EVENT, context.getString(R.string.event)),
                        RadioItem(TYPE_TASK, context.getString(R.string.task))
                    )

                    RadioGroupDialog(context.getActivity(), items) {
                        if (it == TYPE_EVENT) {
                            context.launchNewEventIntent(day.code)
                        } else {
                            context.launchNewTaskIntent(day.code)
                        }
                    }
                } else {
                    context.launchNewEventIntent(day.code)
                }
                true
            }

            addView(this)
        }
    }

    fun togglePrintMode() {
        binding.monthView.togglePrintMode()
    }

    companion object {
        private const val SWIPE_MIN_DISTANCE_DP = 48f
        private const val SWIPE_MIN_VELOCITY_DP_PER_SEC = 120f
        private const val SWIPE_DOMINANCE_FACTOR = 2f
    }
}
