package org.fossify.calendar.fragments

import android.os.Bundle
import android.util.SparseArray
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import org.fossify.calendar.R
import org.fossify.calendar.activities.MainActivity
import org.fossify.calendar.databinding.FragmentYearBinding
import org.fossify.calendar.databinding.SmallMonthViewHolderBinding
import org.fossify.calendar.databinding.TopNavigationBinding
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.getProperDayIndexInWeek
import org.fossify.calendar.extensions.getViewBitmap
import org.fossify.calendar.extensions.printBitmap
import org.fossify.calendar.helpers.YEAR_LABEL
import org.fossify.calendar.helpers.YEAR_MODE_MINI_GRIDS
import org.fossify.calendar.helpers.YEAR_MODE_TAMIL_CARDS
import org.fossify.calendar.helpers.YearlyCalendarImpl
import org.fossify.calendar.interfaces.NavigationListener
import org.fossify.calendar.interfaces.YearlyCalendar
import org.fossify.calendar.models.DayYearly
import org.fossify.calendar.tamil.ui.YearTamilCardsRenderer
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.updateTextColors
import org.joda.time.DateTime

class YearFragment : Fragment(), YearlyCalendar {
    private var mYear = 0
    private var mFirstDayOfWeek = 0
    private var isPrintVersion = false
    private var lastHash = 0
    private var mCalendar: YearlyCalendarImpl? = null

    var listener: NavigationListener? = null

    private lateinit var binding: FragmentYearBinding
    private lateinit var topNavigationBinding: TopNavigationBinding
    private lateinit var monthHolders: List<SmallMonthViewHolderBinding>

    private val monthResIds = arrayOf(
        org.fossify.commons.R.string.january,
        org.fossify.commons.R.string.february,
        org.fossify.commons.R.string.march,
        org.fossify.commons.R.string.april,
        org.fossify.commons.R.string.may,
        org.fossify.commons.R.string.june,
        org.fossify.commons.R.string.july,
        org.fossify.commons.R.string.august,
        org.fossify.commons.R.string.september,
        org.fossify.commons.R.string.october,
        org.fossify.commons.R.string.november,
        org.fossify.commons.R.string.december
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentYearBinding.inflate(inflater, container, false)
        topNavigationBinding = TopNavigationBinding.bind(binding.root)
        monthHolders = arrayListOf(
            binding.month1Holder, binding.month2Holder, binding.month3Holder, binding.month4Holder, binding.month5Holder, binding.month6Holder,
            binding.month7Holder, binding.month8Holder, binding.month9Holder, binding.month10Holder, binding.month11Holder, binding.month12Holder
        ).apply {
            val tamilHints = arrayOf(
                "மார்கழி-தை", "தை-மாசி", "மாசி-பங்குனி", "பங்குனி-சித்திரை",
                "சித்திரை-வைகாசி", "வைகாசி-ஆனி", "ஆனி-ஆடி", "ஆடி-ஆவணி",
                "ஆவணி-புரட்டாசி", "புரட்டாசி-ஐப்பசி", "ஐப்பசி-கார்த்திகை", "கார்த்திகை-மார்கழி"
            )
            forEachIndexed { index, holder ->
                holder.monthLabel.text = "${getString(monthResIds[index])}\n${tamilHints[index]}"
            }
        }

        mYear = requireArguments().getInt(YEAR_LABEL)
        requireContext().updateTextColors(binding.calendarWrapper)
        setupMonths()
        setupButtons()
        setupTamilYearCards()
        applyYearMode()

        mCalendar = YearlyCalendarImpl(this, requireContext(), mYear)
        return binding.root
    }

    private fun setupTamilYearCards() {
        val ctx = context ?: return
        val palette = YaazhThemeHelper.getPalette(ctx)
        binding.calendarHolder.setBackgroundColor(palette.backgroundColor)
        topNavigationBinding.topValue.setTextColor(palette.textColor)
        topNavigationBinding.topLeftArrow.applyColorFilter(palette.textColor)
        topNavigationBinding.topRightArrow.applyColorFilter(palette.textColor)
        binding.yearHeaderTitle?.text = YaazhLabels.pickCompact(ctx, "ஆண்டு காலண்டர்", "Year View")
        binding.yearBackBtn?.setOnClickListener {
            (activity as? MainActivity)?.returnToMonthlyView()
        }
        binding.yearViewSwitchBtn?.setOnClickListener {
            (activity as? MainActivity)?.openViewChooser()
        }
        binding.yearModeHeaderBtn?.setOnClickListener {
            ctx.config.yaazhYearViewMode = if (ctx.config.yaazhYearViewMode == YEAR_MODE_TAMIL_CARDS) {
                YEAR_MODE_MINI_GRIDS
            } else {
                YEAR_MODE_TAMIL_CARDS
            }
            applyYearMode()
        }
        binding.yearTempleFooter?.let { footer ->
            org.fossify.calendar.tamil.ui.YaazhArtworkHelper.applyBannerBackground(
                view = footer,
                resId = R.drawable.art_yaazh_year_courtyard,
                bottomCornerDp = COURTYARD_CORNER_DP,
                fadeTopToCream = true
            )
        }
        binding.yearModeTamilBtn?.text = YaazhLabels.pickCompact(ctx, "தமிழ் 12 மாதங்கள்", "Tamil 12 Months")
        binding.yearModeGridBtn?.text = YaazhLabels.pickCompact(ctx, "சிறிய கட்டம்", "Mini Grid")
        binding.yearModeTamilBtn?.setOnClickListener {
            ctx.config.yaazhYearViewMode = YEAR_MODE_TAMIL_CARDS
            applyYearMode()
        }
        binding.yearModeGridBtn?.setOnClickListener {
            ctx.config.yaazhYearViewMode = YEAR_MODE_MINI_GRIDS
            applyYearMode()
        }
        binding.yearTamilGrid?.let { grid ->
            YearTamilCardsRenderer.render(ctx, grid, mYear) { gregMonth ->
                (activity as? MainActivity)?.openMonthFromYearly(
                    DateTime().withDate(mYear, gregMonth, 1)
                )
            }
        }
    }

    private fun applyYearMode() {
        val ctx = context ?: return
        val palette = YaazhThemeHelper.getPalette(ctx)
        val tamilScroll = binding.yearTamilScroll
        if (tamilScroll == null) {
            binding.calendarWrapper.beVisible()
            return
        }
        val isTamilCards = ctx.config.yaazhYearViewMode == YEAR_MODE_TAMIL_CARDS
        if (isTamilCards) {
            tamilScroll.beVisible()
            binding.calendarWrapper.beGone()
        } else {
            tamilScroll.beGone()
            binding.calendarWrapper.beVisible()
        }
        binding.yearModeTamilBtn?.setBackgroundColor(if (isTamilCards) palette.primaryColor else palette.cardColor)
        binding.yearModeTamilBtn?.setTextColor(if (isTamilCards) android.graphics.Color.WHITE else palette.textColor)
        binding.yearModeGridBtn?.setBackgroundColor(if (isTamilCards) palette.cardColor else palette.primaryColor)
        binding.yearModeGridBtn?.setTextColor(if (isTamilCards) palette.textColor else android.graphics.Color.WHITE)
    }

    override fun onPause() {
        super.onPause()
        mFirstDayOfWeek = requireContext().config.firstDayOfWeek
    }

    override fun onResume() {
        super.onResume()
        val firstDayOfWeek = requireContext().config.firstDayOfWeek
        if (firstDayOfWeek != mFirstDayOfWeek) {
            mFirstDayOfWeek = firstDayOfWeek
            setupMonths()
        }
        updateCalendar()
    }

    fun updateCalendar() {
        mCalendar?.getEvents(mYear)
    }

    private fun setupMonths() {
        val dateTime = DateTime().withYear(mYear).withHourOfDay(12)
        monthHolders.forEachIndexed { index, monthHolder ->
            val monthOfYear = index + 1
            val monthView = monthHolder.smallMonthView
            val curTextColor = when {
                isPrintVersion -> resources.getColor(org.fossify.commons.R.color.theme_light_text_color)
                else -> requireContext().getProperTextColor()
            }

            monthHolder.monthLabel.setTextColor(curTextColor)
            val firstDayOfMonth = dateTime.withMonthOfYear(monthOfYear).withDayOfMonth(1)
            monthView.firstDay = requireContext().getProperDayIndexInWeek(firstDayOfMonth)
            val numberOfDays = dateTime.withMonthOfYear(monthOfYear).dayOfMonth().maximumValue
            monthView.setDays(numberOfDays)
            monthView.setOnClickListener {
                (activity as MainActivity).openMonthFromYearly(DateTime().withDate(mYear, monthOfYear, 1))
            }
        }

        if (!isPrintVersion) {
            val now = DateTime()
            if (now.year == mYear) {
                val monthHolder = monthHolders[now.monthOfYear - 1]
                monthHolder.monthLabel.setTextColor(requireContext().getProperPrimaryColor())
                monthHolder.smallMonthView.todaysId = now.dayOfMonth
            }
        }
    }

    private fun setupButtons() {
        val textColor = requireContext().getProperTextColor()
        topNavigationBinding.topLeftArrow.apply {
            applyColorFilter(textColor)
            background = null
            setOnClickListener {
                listener?.goLeft()
            }

            val pointerLeft = requireContext().getDrawable(org.fossify.commons.R.drawable.ic_chevron_left_vector)
            pointerLeft?.isAutoMirrored = true
            setImageDrawable(pointerLeft)
        }

        topNavigationBinding.topRightArrow.apply {
            applyColorFilter(textColor)
            background = null
            setOnClickListener {
                listener?.goRight()
            }

            val pointerRight = requireContext().getDrawable(org.fossify.commons.R.drawable.ic_chevron_right_vector)
            pointerRight?.isAutoMirrored = true
            setImageDrawable(pointerRight)
        }

        topNavigationBinding.topValue.apply {
            setTextColor(requireContext().getProperTextColor())
            setOnClickListener {
                (activity as MainActivity).showGoToDateDialog()
            }
        }
    }

    override fun updateYearlyCalendar(events: SparseArray<ArrayList<DayYearly>>, hashCode: Int) {
        if (!isAdded) {
            return
        }

        if (hashCode == lastHash) {
            return
        }

        lastHash = hashCode
        monthHolders.forEachIndexed { index, monthHolder ->
            val monthView = monthHolder.smallMonthView
            val monthOfYear = index + 1
            monthView.setEvents(events.get(monthOfYear))
        }

        topNavigationBinding.topValue.post {
            topNavigationBinding.topValue.text = mYear.toString()
        }
    }

    fun printCurrentView() {
        isPrintVersion = true
        setupMonths()
        monthHolders.forEach { it.smallMonthView.togglePrintMode() }

        requireContext().printBitmap(binding.calendarWrapper.getViewBitmap())

        isPrintVersion = false
        setupMonths()
        monthHolders.forEach { it.smallMonthView.togglePrintMode() }
    }

    companion object {
        private const val COURTYARD_CORNER_DP = 14f
    }
}
