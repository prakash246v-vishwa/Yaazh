package org.fossify.calendar.fragments

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import org.fossify.calendar.R
import org.fossify.calendar.activities.MainActivity
import org.fossify.calendar.activities.SimpleActivity
import org.fossify.calendar.adapters.DayEventsAdapter
import org.fossify.calendar.databinding.FragmentDayBinding
import org.fossify.calendar.databinding.TopNavigationBinding
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.getViewBitmap
import org.fossify.calendar.extensions.printBitmap
import org.fossify.calendar.helpers.*
import org.fossify.calendar.interfaces.NavigationListener
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.*
import org.joda.time.LocalDate

class DayFragment : Fragment() {
    var mListener: NavigationListener? = null
    private var mTextColor = 0
    private var mDayCode = ""
    private var lastHash = 0

    private lateinit var binding: FragmentDayBinding
    private lateinit var topNavigationBinding: TopNavigationBinding

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentDayBinding.inflate(inflater, container, false)
        topNavigationBinding = TopNavigationBinding.bind(binding.root)
        mDayCode = requireArguments().getString(DAY_CODE)!!
        setupButtons()
        loadTamilDaySummary()
        return binding.root
    }

    private fun loadTamilDaySummary() {
        val ctx = context ?: return
        if (mDayCode.length != 8) return
        val date = LocalDate(
            mDayCode.substring(0, 4).toInt(),
            mDayCode.substring(4, 6).toInt(),
            mDayCode.substring(6, 8).toInt()
        )
        val palette = YaazhThemeHelper.getPalette(ctx)
        YaazhThemeHelper.styleCard(binding.dayTamilPanchangamCard, palette, cornerDp = 12f)
        binding.dayTamilDateHeader.setTextColor(palette.primaryColor)
        binding.dayPanchangamMoreLink.setTextColor(palette.accentColor)
        binding.dayPanchangamGridSummary.setTextColor(palette.textColor)
        binding.dayTamilSpecialLine.setTextColor(palette.primaryColor)
        binding.dayTamilPanchangamCard.setOnClickListener {
            (activity as? MainActivity)?.openPanchangamForDay(date)
        }

        ensureBackgroundThread {
            val city = CityRepository.getSelectedCity(ctx)
            val info = TamilPackRepository(ctx).getDayInfo(date, city)
            val td = info.tamilDate
            val p = info.panchangam
            val use24h = ctx.config.use24HourFormat
            val rahu = TamilFormatter.formatWindow(p.rahuKalam, use24h)
            val yama = TamilFormatter.formatWindow(p.yamagandam, use24h)
            val summary = "${getString(R.string.yaazh_tithi)}: ${p.tithi.name.ta}  •  " +
                "${getString(R.string.yaazh_nakshatra)}: ${p.nakshatra.name.ta}\n" +
                "${getString(R.string.yaazh_yogam)}: ${p.yogam.name.ta}  •  " +
                "${getString(R.string.yaazh_karanam)}: ${p.karanam.name.ta}\n" +
                "${getString(R.string.yaazh_rahu_kalam)}: $rahu  •  ${getString(R.string.yaazh_yamagandam)}: $yama"
            val specials = buildList {
                if (info.isSubhaMuhurtham) add("✦ சுப முகூர்த்தம்")
                info.observances.forEach { add("${it.virathamType?.badgeSymbol ?: "•"} ${it.title.ta}") }
            }
            activity?.runOnUiThread {
                if (isAdded) {
                    binding.dayTamilDateHeader.text =
                        "${td.tamilYear.ta} • ${td.month.ta} ${td.dayOfMonth} (${td.month.en} ${td.dayOfMonth})"
                    binding.dayPanchangamMoreLink.text = "${getString(R.string.yaazh_todays_panchangam)} →"
                    binding.dayPanchangamGridSummary.text = summary
                    binding.dayTamilSpecialLine.text = if (specials.isEmpty()) {
                        "${td.weekday.ta} • ${p.paksha.ta}"
                    } else {
                        specials.joinToString("  |  ")
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateCalendar()
    }

    private fun setupButtons() {
        mTextColor = requireContext().getProperTextColor()

        topNavigationBinding.topLeftArrow.apply {
            applyColorFilter(mTextColor)
            background = null
            setOnClickListener {
                mListener?.goLeft()
            }

            val pointerLeft = requireContext().getDrawable(org.fossify.commons.R.drawable.ic_chevron_left_vector)
            pointerLeft?.isAutoMirrored = true
            setImageDrawable(pointerLeft)
            contentDescription = getString(R.string.accessibility_previous_day)
        }

        topNavigationBinding.topRightArrow.apply {
            applyColorFilter(mTextColor)
            background = null
            setOnClickListener {
                mListener?.goRight()
            }

            val pointerRight = requireContext().getDrawable(org.fossify.commons.R.drawable.ic_chevron_right_vector)
            pointerRight?.isAutoMirrored = true
            setImageDrawable(pointerRight)
            contentDescription = getString(R.string.accessibility_next_day)
        }

        val day = Formatter.getDayTitle(requireContext(), mDayCode)
        topNavigationBinding.topValue.apply {
            text = day
            contentDescription = text
            setOnClickListener {
                (activity as MainActivity).showGoToDateDialog()
            }
            setTextColor(context.getProperTextColor())
        }
    }

    fun updateCalendar() {
        val startTS = Formatter.getDayStartTS(mDayCode)
        val endTS = Formatter.getDayEndTS(mDayCode)
        context?.eventsHelper?.getEvents(startTS, endTS) {
            receivedEvents(it)
        }
    }

    private fun receivedEvents(events: List<Event>) {
        val newHash = events.hashCode()
        if (newHash == lastHash || !isAdded) {
            return
        }
        lastHash = newHash

        val replaceDescription = requireContext().config.replaceDescription
        val sorted = ArrayList(events.sortedWith(compareBy({ !it.getIsAllDay() }, { it.startTS }, { it.endTS }, { it.title }, {
            if (replaceDescription) it.location else it.description
        })))

        activity?.runOnUiThread {
            updateEvents(sorted)
        }
    }

    private fun updateEvents(events: ArrayList<Event>) {
        if (activity == null)
            return

        DayEventsAdapter(activity as SimpleActivity, events, binding.dayEvents, mDayCode) {
            editEvent(it as Event)
        }.apply {
            binding.dayEvents.adapter = this
        }

        if (requireContext().areSystemAnimationsEnabled) {
            binding.dayEvents.scheduleLayoutAnimation()
        }
    }

    private fun editEvent(event: Event) {
        Intent(context, getActivityToOpen(event.isTask())).apply {
            putExtra(EVENT_ID, event.id)
            putExtra(EVENT_OCCURRENCE_TS, event.startTS)
            putExtra(IS_TASK_COMPLETED, event.isTaskCompleted())
            startActivity(this)
        }
    }

    fun printCurrentView() {
        topNavigationBinding.apply {
            topLeftArrow.beGone()
            topRightArrow.beGone()
            topValue.setTextColor(resources.getColor(org.fossify.commons.R.color.theme_light_text_color))
            (binding.dayEvents.adapter as? DayEventsAdapter)?.togglePrintMode()

            Handler().postDelayed({
                requireContext().printBitmap(binding.dayHolder.getViewBitmap())

                Handler().postDelayed({
                    topLeftArrow.beVisible()
                    topRightArrow.beVisible()
                    topValue.setTextColor(requireContext().getProperTextColor())
                    (binding.dayEvents.adapter as? DayEventsAdapter)?.togglePrintMode()
                }, 1000)
            }, 1000)
        }
    }
}
