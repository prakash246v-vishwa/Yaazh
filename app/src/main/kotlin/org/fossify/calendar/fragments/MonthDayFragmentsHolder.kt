package org.fossify.calendar.fragments

import android.content.res.Resources
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.DatePicker
import androidx.viewpager.widget.ViewPager
import org.fossify.calendar.activities.MainActivity
import org.fossify.calendar.adapters.MyMonthDayPagerAdapter
import org.fossify.calendar.databinding.FragmentMonthsDaysHolderBinding
import org.fossify.calendar.extensions.getMonthCode
import org.fossify.calendar.helpers.DAY_CODE
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.MONTHLY_DAILY_VIEW
import org.fossify.calendar.interfaces.NavigationListener
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.calendar.tamil.ui.YaazhTransitions
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.views.MyViewPager
import org.joda.time.DateTime

class MonthDayFragmentsHolder : MyFragmentHolder(), NavigationListener {
    private val PREFILLED_MONTHS = 251

    private lateinit var binding: FragmentMonthsDaysHolderBinding
    private lateinit var viewPager: MyViewPager
    private var defaultMonthlyPage = 0
    private var todayDayCode = ""
    private var currentDayCode = ""
    private var monthCodes: List<String> = emptyList()
    private var isGoToTodayVisible = false

    override val viewType = MONTHLY_DAILY_VIEW

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentDayCode = arguments?.getString(DAY_CODE) ?: ""
        todayDayCode = Formatter.getTodayCode()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentMonthsDaysHolderBinding.inflate(inflater, container, false)
        val palette = YaazhThemeHelper.getPalette(requireContext())
        binding.root.background = ColorDrawable(palette.backgroundColor)
        binding.monthDayHeritageHeader.setBackgroundColor(palette.chromeBarColor)
        binding.monthDayHeaderTitle.text = YaazhLabels.pickUi(
            requireContext(),
            tamil = "மாதம் & நிகழ்வுகள்",
            friendly = "Month & Events",
            english = "Monthly and daily view"
        )
        binding.monthDayTodayBtn.text = YaazhLabels.pickCompact(requireContext(), "இன்று ↩", "Today ↩")
        binding.monthDayBackBtn.setOnClickListener {
            (activity as? MainActivity)?.returnToMonthlyView()
        }
        binding.monthDayTodayBtn.setOnClickListener {
            goToToday()
        }
        binding.monthDaySearchBtn.setOnClickListener {
            (activity as? MainActivity)?.openCalendarSearch()
        }
        binding.monthDayViewSwitchBtn.setOnClickListener {
            (activity as? MainActivity)?.openViewChooser()
        }
        binding.monthDayMoreBtn.setOnClickListener { view ->
            (activity as? MainActivity)?.openCalendarMenuPopup(view)
        }
        viewPager = binding.fragmentMonthsDaysViewpager
        viewPager.id = (System.currentTimeMillis() % 100000).toInt()
        setupFragment()
        return binding.root
    }

    private fun setupFragment() {
        val codes = getMonths(currentDayCode)
        monthCodes = codes
        val monthlyDailyAdapter = MyMonthDayPagerAdapter(childFragmentManager, codes, this)
        defaultMonthlyPage = codes.size / 2

        viewPager.apply {
            clearOnPageChangeListeners()
            adapter = monthlyDailyAdapter
            addOnPageChangeListener(object : ViewPager.OnPageChangeListener {
                override fun onPageScrollStateChanged(state: Int) {}

                override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {}

                override fun onPageSelected(position: Int) {
                    currentDayCode = codes[position]
                    val shouldGoToTodayBeVisible = shouldGoToTodayBeVisible()
                    binding.monthDayTodayBtn.beVisibleIf(shouldGoToTodayBeVisible)
                    if (isGoToTodayVisible != shouldGoToTodayBeVisible) {
                        (activity as? MainActivity)?.toggleGoToTodayVisibility(shouldGoToTodayBeVisible)
                        isGoToTodayVisible = shouldGoToTodayBeVisible
                    }
                }
            })
            setCurrentItem(defaultMonthlyPage, false)
        }
        binding.monthDayTodayBtn.beVisibleIf(shouldGoToTodayBeVisible())
        YaazhTransitions.attachSilkPager(viewPager, offscreenLimit = 1)
    }

    private fun getMonths(code: String): List<String> {
        val months = ArrayList<String>(PREFILLED_MONTHS)
        val today = Formatter.getDateTimeFromCode(code).withDayOfMonth(1)
        for (i in -PREFILLED_MONTHS / 2..PREFILLED_MONTHS / 2) {
            months.add(Formatter.getDayCodeFromDateTime(today.plusMonths(i)))
        }

        return months
    }

    override fun goLeft() {
        viewPager.currentItem = viewPager.currentItem - 1
    }

    override fun goRight() {
        viewPager.currentItem = viewPager.currentItem + 1
    }

    override fun goToDateTime(dateTime: DateTime) {
        val targetCode = Formatter.getDayCodeFromDateTime(dateTime)
        val targetMonth = targetCode.getMonthCode()
        val idx = monthCodes.indexOfFirst { it.getMonthCode() == targetMonth }
        if (idx >= 0) {
            currentDayCode = monthCodes[idx]
            viewPager.setCurrentItem(idx, true)
        } else {
            currentDayCode = targetCode
            viewPager.post { if (isAdded) setupFragment() }
        }
    }

    override fun goToToday() {
        val targetMonth = todayDayCode.getMonthCode()
        val idx = monthCodes.indexOfFirst { it.getMonthCode() == targetMonth }
        if (idx >= 0) {
            currentDayCode = monthCodes[idx]
            viewPager.setCurrentItem(idx, true)
        } else {
            currentDayCode = todayDayCode
            viewPager.post { if (isAdded) setupFragment() }
        }
    }

    override fun showGoToDateDialog() {
        if (activity == null) {
            return
        }

        val datePicker = getDatePickerView()
        datePicker.findViewById<View>(Resources.getSystem().getIdentifier("day", "id", "android")).beGone()

        val dateTime = getCurrentDate()!!
        datePicker.init(dateTime.year, dateTime.monthOfYear - 1, 1, null)

        activity?.getAlertDialogBuilder()!!
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .setPositiveButton(org.fossify.commons.R.string.ok) { _, _ -> datePicked(dateTime, datePicker) }
            .apply {
                activity?.setupDialogStuff(datePicker, this)
            }
    }

    private fun datePicked(dateTime: DateTime, datePicker: DatePicker) {
        val month = datePicker.month + 1
        val year = datePicker.year
        val newDateTime = dateTime.withDate(year, month, 1)
        goToDateTime(newDateTime)
    }

    override fun refreshEvents() {
        (viewPager.adapter as? MyMonthDayPagerAdapter)?.updateCalendars(viewPager.currentItem)
    }

    override fun shouldGoToTodayBeVisible() = currentDayCode.getMonthCode() != todayDayCode.getMonthCode()

    override fun getNewEventDayCode() = (viewPager.adapter as? MyMonthDayPagerAdapter)?.getNewEventDayCode(viewPager.currentItem)
        ?: if (shouldGoToTodayBeVisible()) {
            currentDayCode
        } else {
            todayDayCode
        }

    override fun printView() {}

    override fun getCurrentDate(): DateTime? {
        return if (currentDayCode != "") {
            Formatter.getLocalDateTimeFromCode(currentDayCode)
        } else {
            null
        }
    }
}
