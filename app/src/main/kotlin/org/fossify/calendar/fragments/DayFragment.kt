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
import org.fossify.calendar.extensions.launchNewEventIntent
import org.fossify.calendar.extensions.printBitmap
import org.fossify.calendar.helpers.*
import org.fossify.calendar.interfaces.NavigationListener
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.models.TamilDayInfo
import org.fossify.calendar.tamil.ui.YaazhArtworkHelper
import org.fossify.calendar.tamil.ui.YaazhCustomAssets
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhOccasionArtworkRegistry
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.*
import org.fossify.commons.helpers.ensureBackgroundThread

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
        binding.dayBackBtn.setOnClickListener {
            (activity as? MainActivity)?.returnToMonthlyView()
        }
        binding.dayViewSwitchBtn.setOnClickListener {
            (activity as? MainActivity)?.openViewChooser()
        }
        binding.daySettingsBtn.setOnClickListener {
            startActivity(Intent(requireContext(), org.fossify.calendar.activities.SettingsActivity::class.java))
        }
        binding.dayAddEventCta.setOnClickListener {
            requireContext().launchNewEventIntent(mDayCode)
        }
        return binding.root
    }

    private fun panchangamLinkText(ctx: android.content.Context, info: TamilDayInfo): String {
        val now = java.util.Calendar.getInstance()
        val isToday = info.gregorianYear == now.get(java.util.Calendar.YEAR) &&
            info.gregorianMonth == now.get(java.util.Calendar.MONTH) + 1 &&
            info.gregorianDay == now.get(java.util.Calendar.DAY_OF_MONTH)
        return if (isToday) {
            YaazhLabels.pickCompact(ctx, "இன்றைய பஞ்சாங்கம் →", "Today's Panchangam →")
        } else {
            YaazhLabels.pickCompact(ctx, "தேர்ந்த தேதி பஞ்சாங்கம் →", "Selected Date Panchangam →")
        }
    }

    private fun loadTamilDaySummary() {
        val ctx = context ?: return
        val date = TamilFormatter.parseDayCode(mDayCode) ?: return
        val palette = YaazhThemeHelper.getPalette(ctx)
        val now = java.util.Calendar.getInstance()
        val isToday = date.year == now.get(java.util.Calendar.YEAR) &&
            date.monthOfYear == now.get(java.util.Calendar.MONTH) + 1 &&
            date.dayOfMonth == now.get(java.util.Calendar.DAY_OF_MONTH)
        applyDayStaticHeaders(ctx, binding, isToday, date, this)
        styleDayViewCards(ctx, binding, palette, DAY_BANNER_CORNER_DP, DAY_BOX_CORNER_DP)

        ensureBackgroundThread {
            val city = CityRepository.getSelectedCity(ctx)
            val info = TamilPackRepository(ctx).getDayInfo(date, city)
            val td = info.tamilDate
            val p = info.panchangam
            val use24h = ctx.config.use24HourFormat
            val rahu = TamilFormatter.formatWindow(p.rahuKalam, use24h)
            val yama = TamilFormatter.formatWindow(p.yamagandam, use24h)
            val liveBanner = if (isToday) {
                val advice = org.fossify.calendar.tamil.ui.YaazhLiveTimeAdvisor.evaluate(ctx, p)
                "${advice.headline} (${advice.detail})"
            } else {
                ""
            }
            val extraLine = buildString {
                if (liveBanner.isNotBlank()) {
                    appendLine(liveBanner)
                }
                append(formatDayExtraLine(ctx, p, use24h))
            }
            val specials = buildList {
                if (info.isSubhaMuhurtham) {
                    add(YaazhLabels.pickCompact(ctx, "✦ சுப முகூர்த்தம்", "✦ Subha Muhurtham"))
                }
                info.observances.forEach { add(it.title.format(ctx.config.tamilLanguageMode)) }
            }
            val specialIconRes = specialIconResFor(info)
            val gregLabel = "${YaazhLabels.gregorianMonth(ctx, date.monthOfYear)} ${date.dayOfMonth}, ${date.year}"
            val panLink = panchangamLinkText(ctx, info)
            activity?.runOnUiThread {
                if (isAdded) {
                    bindDaySummaryUi(
                        ctx, binding, info, specialIconRes, gregLabel, panLink, rahu, yama, extraLine, specials
                    )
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

        val eventCount = events.size
        binding.dayEventsCount.text = if (eventCount == 0) {
            YaazhLabels.pickCompact(
                requireContext(),
                "நிகழ்வுகள் இல்லை",
                "No events"
            )
        } else {
            eventCount.toString()
        }
        binding.dayEventsEmptyState.text = YaazhLabels.pickCompact(
            requireContext(),
            "இந்த நாளில் நிகழ்வுகள் இல்லை",
            "No events on this day"
        )
        binding.dayEventsEmptyState.beVisibleIf(events.isEmpty())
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

    companion object {
        private const val DAY_BANNER_CORNER_DP = 12f
        private const val DAY_BOX_CORNER_DP = 10f
    }
}

private const val DAY_TOP_BANNER_CORNER_DP = 12f
private const val DAY_PEACOCK_MAX_PX = 240

private fun applyDayStaticHeaders(
    ctx: android.content.Context,
    binding: FragmentDayBinding,
    isToday: Boolean,
    date: org.joda.time.LocalDate,
    fragment: DayFragment,
) {
    binding.dayHeaderTitle.text = YaazhLabels.pickCompact(ctx, "நாள் விவரம்", "Day View")
    binding.daySpecialHeading.text = if (isToday) {
        YaazhLabels.pickCompact(ctx, "இன்றைய சிறப்பு", "Today's Special")
    } else {
        YaazhLabels.pickCompact(ctx, "அந்த நாளின் சிறப்பு", "Day's Special")
    }
    binding.dayEventsHeading.text = if (isToday) {
        YaazhLabels.pickCompact(ctx, "இன்றைய நிகழ்வுகள்", "Today's Events")
    } else {
        YaazhLabels.pickCompact(ctx, "நிகழ்வுகள்", "Events")
    }
    binding.dayAddEventCta.text = YaazhLabels.pickCompact(ctx, "+ புதிய நிகழ்வு சேர்க்க", "+ Add New Event")
    YaazhArtworkHelper.applyBannerBackground(
        binding.dayHeroCard,
        R.drawable.art_yaazh_day_banner,
        topCornerDp = DAY_TOP_BANNER_CORNER_DP,
        bottomCornerDp = DAY_TOP_BANNER_CORNER_DP,
        customSlot = YaazhCustomAssets.SLOT_DAY_BANNER
    )
    YaazhArtworkHelper.applyCutoutIcon(binding.dayPanchangamSunIcon, R.drawable.art_yaazh_sun)
    YaazhArtworkHelper.applyCutoutIcon(binding.daySpecialIcon, R.drawable.art_yaazh_peacock, DAY_PEACOCK_MAX_PX)
    binding.dayCellTithiLabel.text = YaazhLabels.pickCompact(ctx, "திதி", ctx.getString(R.string.yaazh_tithi))
    binding.dayCellNakshatraLabel.text = YaazhLabels.pickCompact(ctx, "நட்சத்திரம்", "Nakshatra")
    binding.dayCellYogamLabel.text = YaazhLabels.pickCompact(ctx, "யோகம்", ctx.getString(R.string.yaazh_yogam))
    binding.dayCellKaranamLabel.text = YaazhLabels.pickCompact(ctx, "கரணம்", ctx.getString(R.string.yaazh_karanam))
    binding.dayCellRahuLabel.text = YaazhLabels.pickCompact(ctx, "ராகு காலம்", "Rahu Kalam")
    binding.dayCellYamaLabel.text = YaazhLabels.pickCompact(ctx, "எமகண்டம்", "Yamagandam")
    binding.dayShareBtn.setOnClickListener {
        org.fossify.commons.helpers.ensureBackgroundThread {
            val city = org.fossify.calendar.tamil.data.CityRepository.getSelectedCity(ctx)
            val info = org.fossify.calendar.tamil.data.TamilPackRepository(ctx).getDayInfo(date, city)
            fragment.activity?.runOnUiThread {
                if (fragment.isAdded) {
                    org.fossify.calendar.tamil.ui.YaazhPanchangamShareHelper.shareDaySummary(ctx, date, info)
                }
            }
        }
    }
    binding.dayHeroCard.setOnClickListener {
        (fragment.activity as? MainActivity)?.showGoToDateDialog()
    }
    binding.dayTamilPanchangamCard.setOnClickListener {
        (fragment.activity as? MainActivity)?.openPanchangamForDay(date)
    }
    binding.dayPanchangamMoreLink.setOnClickListener {
        (fragment.activity as? MainActivity)?.openPanchangamForDay(date)
    }
}

private fun styleDayViewCards(
    ctx: android.content.Context,
    binding: FragmentDayBinding,
    palette: YaazhThemeHelper.HeritagePalette,
    bannerCornerDp: Float,
    boxCornerDp: Float,
) {
    YaazhArtworkHelper.applyWallpaperBackground(binding.dayHolder, palette)
    binding.dayHeritageHeader.setBackgroundColor(palette.chromeBarColor)
    listOf(
        binding.dayCellTithiLabel, binding.dayCellNakshatraLabel, binding.dayCellYogamLabel,
        binding.dayCellKaranamLabel, binding.dayCellRahuLabel, binding.dayCellYamaLabel
    ).forEach { it.setTextColor(palette.accentColor) }
    val valueViews = listOf(
        binding.dayCellTithi, binding.dayCellNakshatra, binding.dayCellYogam,
        binding.dayCellKaranam, binding.dayCellRahu, binding.dayCellYama
    )
    valueViews.forEach { it.setTextColor(palette.textColor) }
    valueViews.mapNotNull { it.parent as? android.view.View }.forEach { box ->
        YaazhThemeHelper.styleCard(box, palette, boxCornerDp)
    }
    binding.dayPanchangamExtraLine.setTextColor(palette.mutedTextColor)
    binding.dayPanchangamMoreLink.setTextColor(palette.headingColor)
    YaazhThemeHelper.styleCard(binding.dayTamilPanchangamCard, palette)
    val density = ctx.resources.displayMetrics.density
    if (palette.isDark) {
        binding.daySpecialCard.background = android.graphics.drawable.GradientDrawable().apply {
            setColor(palette.specialCardFill)
            setStroke(density.toInt().coerceAtLeast(1), palette.accentColor)
            cornerRadius = bannerCornerDp * density
        }
        binding.daySpecialHeading.setTextColor(palette.accentColor)
        binding.dayTamilSpecialLine.setTextColor(palette.textColor)
    } else {
        binding.daySpecialCard.background = android.graphics.drawable.GradientDrawable().apply {
            setColor(palette.specialCardFill)
            setStroke(density.toInt().coerceAtLeast(1), palette.accentColor)
            cornerRadius = bannerCornerDp * density
        }
        binding.daySpecialHeading.setTextColor(palette.headingColor)
        binding.dayTamilSpecialLine.setTextColor(palette.textColor)
    }
    binding.dayEventsHeading.setTextColor(palette.headingColor)
    binding.dayEventsCount.setTextColor(palette.headingColor)
    binding.dayEventsEmptyState.setTextColor(palette.mutedTextColor)
}

private fun formatDayExtraLine(
    ctx: android.content.Context,
    p: org.fossify.calendar.tamil.models.PanchangamInfo,
    use24h: Boolean,
): String {
    val kuligai = TamilFormatter.formatWindow(p.kuligai, use24h)
    val sunriseStr = TamilFormatter.formatMinutesOfDay(p.sunriseMinutes, use24h)
    val sunsetStr = TamilFormatter.formatMinutesOfDay(p.sunsetMinutes, use24h)
    val nallaM = TamilFormatter.formatWindow(p.nallaNeramMorning, use24h)
    val nallaE = TamilFormatter.formatWindow(p.nallaNeramEvening, use24h)
    return buildString {
        append(YaazhLabels.pickCompact(ctx, "உதயம்", "Sunrise"))
        append(" $sunriseStr • ")
        append(YaazhLabels.pickCompact(ctx, "அஸ்தமனம்", "Sunset"))
        append(" $sunsetStr\n")
        append(YaazhLabels.pickCompact(ctx, "குளிகை", "Kuligai"))
        append(": $kuligai • ")
        append(YaazhLabels.pickCompact(ctx, "நல்ல நேரம்", "Nalla Neram"))
        append(": $nallaM, $nallaE")
    }
}

@Suppress("LongParameterList")
private fun bindDaySummaryUi(
    ctx: android.content.Context,
    binding: FragmentDayBinding,
    info: TamilDayInfo,
    specialIconRes: Int?,
    gregLabel: String,
    panLink: String,
    rahu: String,
    yama: String,
    extraLine: String,
    specials: List<String>,
) {
    if (specialIconRes != null) {
        YaazhArtworkHelper.applyOccasionArtwork(binding.daySpecialIcon, specialIconRes)
    } else {
        YaazhArtworkHelper.applyCutoutIcon(binding.daySpecialIcon, R.drawable.art_yaazh_peacock, DAY_PEACOCK_MAX_PX)
    }
    val td = info.tamilDate
    val p = info.panchangam
    binding.dayHeroGregorian.text = gregLabel
    binding.dayTamilWeekdaySub.text = YaazhThemeHelper.formatBilingual(ctx, td.weekday)
    val monthStr = YaazhThemeHelper.formatBilingual(ctx, td.month)
    val yearStr = YaazhThemeHelper.formatBilingual(ctx, td.tamilYear)
    binding.dayTamilDateHeader.text = "$monthStr ${td.dayOfMonth} • $yearStr"
    binding.dayPanchangamMoreLink.text = panLink
    binding.dayCellTithi.text = YaazhThemeHelper.formatBilingual(ctx, p.tithi.name)
    binding.dayCellNakshatra.text = YaazhThemeHelper.formatBilingual(ctx, p.nakshatra.name)
    binding.dayCellYogam.text = YaazhThemeHelper.formatBilingual(ctx, p.yogam.name)
    binding.dayCellKaranam.text = YaazhThemeHelper.formatBilingual(ctx, p.karanam.name)
    binding.dayCellRahu.text = rahu
    binding.dayCellYama.text = yama
    binding.dayPanchangamExtraLine.text = extraLine
    binding.dayTamilSpecialLine.text = if (specials.isEmpty()) {
        val wd = YaazhThemeHelper.formatBilingual(ctx, td.weekday)
        val pk = YaazhThemeHelper.formatBilingual(ctx, p.paksha)
        "$wd • $pk"
    } else {
        specials.joinToString("  |  ")
    }
}

private fun specialIconResFor(info: TamilDayInfo): Int? {
    return when {
        info.observances.isNotEmpty() -> {
            val primary = info.observances.firstOrNull { !it.isGovtHoliday && it.virathamType == null }
                ?: info.observances.first()
            YaazhOccasionArtworkRegistry.resolve(primary).illustrationRes
        }
        info.isSubhaMuhurtham -> YaazhOccasionArtworkRegistry.resolveMuhurtham(true).illustrationRes
        else -> null
    }
}
