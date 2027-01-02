@file:Suppress("MagicNumber")

package org.fossify.calendar.fragments

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialog
import androidx.fragment.app.Fragment
import org.fossify.calendar.R
import org.fossify.calendar.activities.EventActivity
import org.fossify.calendar.activities.MainActivity
import org.fossify.calendar.activities.SettingsActivity
import org.fossify.calendar.databinding.FragmentMonthBinding
import org.fossify.calendar.databinding.TopNavigationBinding
import org.fossify.calendar.dialogs.DeleteEventDialog
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.updateWidgets
import org.fossify.calendar.extensions.getViewBitmap
import org.fossify.calendar.extensions.printBitmap
import org.fossify.calendar.helpers.Config
import org.fossify.calendar.helpers.DAY_CODE
import org.fossify.calendar.helpers.EVENT_ID
import org.fossify.calendar.helpers.DAY
import org.fossify.calendar.helpers.EVENT_OCCURRENCE_TS
import org.fossify.calendar.helpers.MONTH
import org.fossify.calendar.helpers.WEEK
import org.fossify.calendar.helpers.YEAR
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.ANIMATION_NONE
import org.fossify.calendar.helpers.ANIMATION_FADE
import org.fossify.calendar.helpers.ANIMATION_DURATION_SLOW
import org.fossify.calendar.helpers.ANIMATION_DURATION_FAST
import org.fossify.calendar.helpers.MONTH_CELL_HEIGHT_BASE_REBASE
import org.fossify.calendar.helpers.YAAZH_SCALE_CELL_HEIGHT
import org.fossify.calendar.helpers.YAAZH_SCALE_HEADER_BANNER
import org.fossify.calendar.helpers.MonthlyCalendarImpl
import org.fossify.calendar.interfaces.MonthlyCalendar
import org.fossify.calendar.interfaces.NavigationListener
import org.fossify.calendar.models.DayMonthly
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.engine.TamilDateCalculator
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.models.ObservanceCategory
import org.fossify.calendar.tamil.models.TamilDayInfo
import org.fossify.calendar.tamil.ui.YaazhArtworkHelper
import org.fossify.calendar.tamil.ui.YaazhCustomAssets
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhEventCategoryIcons
import org.fossify.calendar.tamil.ui.YaazhEventIconPrefs
import org.fossify.calendar.tamil.ui.YaazhEventTitleFormatter
import org.fossify.calendar.tamil.ui.YaazhOccasionArtworkRegistry
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.getFormattedMinutes
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.DateTime

@Suppress("TooManyFunctions")
class MonthFragment : Fragment(), MonthlyCalendar {
    private var mTextColor = 0
    private var mShowWeekNumbers = false
    private var mDayCode = ""
    private var mPackageName = ""
    private var mLastHash = 0L
    private var lastMonthIndex = Int.MIN_VALUE
    private var mCalendar: MonthlyCalendarImpl? = null

    var listener: NavigationListener? = null

    private lateinit var mRes: Resources
    private lateinit var mConfig: Config
    private lateinit var binding: FragmentMonthBinding
    private lateinit var topNavigationBinding: TopNavigationBinding

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentMonthBinding.inflate(inflater, container, false)
        topNavigationBinding = TopNavigationBinding.bind(binding.root)
        listener = listener ?: (parentFragment as? NavigationListener)
        mRes = resources
        mPackageName = requireActivity().packageName
        mDayCode = requireArguments().getString(DAY_CODE)!!
        mConfig = requireContext().config
        storeStateVariables()

        setupButtons()
        mCalendar = MonthlyCalendarImpl(this, requireContext())

        return binding.root
    }

    override fun onPause() {
        super.onPause()
        storeStateVariables()
    }

    override fun onResume() {
        super.onResume()
        if (mConfig.showWeekNumbers != mShowWeekNumbers) {
            mLastHash = -1L
        }

        mCalendar!!.apply {
            mTargetDate = Formatter.getDateTimeFromCode(mDayCode)
            getDays(false)    // prefill the screen asap, even if without events
        }
        MonthTamilChrome.applyHeaderAndCards(
            this,
            binding,
            topNavigationBinding,
            Formatter.getDateTimeFromCode(mDayCode)
        )

        storeStateVariables()
        updateCalendar()
    }

    private fun storeStateVariables() {
        mConfig.apply {
            mShowWeekNumbers = showWeekNumbers
        }
    }

    fun updateCalendar() {
        mCalendar?.updateMonthlyCalendar(Formatter.getDateTimeFromCode(mDayCode))
    }

    override fun updateMonthlyCalendar(context: Context, month: String, days: ArrayList<DayMonthly>, checkedEvents: Boolean, currTargetDate: DateTime) {
        val newHash = month.hashCode() + days.hashCode().toLong()
        if ((mLastHash != 0L && !checkedEvents) || mLastHash == newHash) {
            return
        }

        mLastHash = newHash

        activity?.runOnUiThread {
            val ctx = context ?: return@runOnUiThread
            if (!isAdded || view == null) return@runOnUiThread
            topNavigationBinding.topValue.apply {
                val monthLabel = YaazhLabels.gregorianMonth(ctx, currTargetDate.monthOfYear)
                text = "$monthLabel ${currTargetDate.year}"
                contentDescription = text
                setTextColor(YaazhThemeHelper.HERO_LIGHT_TEXT)
            }
            val monthIndex = currTargetDate.year * 12 + currTargetDate.monthOfYear
            val direction = when {
                lastMonthIndex == Int.MIN_VALUE || monthIndex == lastMonthIndex -> 0
                monthIndex > lastMonthIndex -> 1
                else -> -1
            }
            lastMonthIndex = monthIndex
            updateDays(days, direction)
        }
    }

    private fun setupButtons() {
        mTextColor = requireContext().getProperTextColor()

        val headerArrowTint = YaazhThemeHelper.HERO_GOLD_TEXT
        topNavigationBinding.topLeftArrow.apply {
            applyColorFilter(headerArrowTint)
            background = null
            setOnClickListener {
                listener?.goLeft()
            }

            val pointerLeft = requireContext().getDrawable(org.fossify.commons.R.drawable.ic_chevron_left_vector)
            pointerLeft?.isAutoMirrored = true
            setImageDrawable(pointerLeft)
            contentDescription = getString(R.string.accessibility_previous_month)
        }

        topNavigationBinding.topRightArrow.apply {
            applyColorFilter(headerArrowTint)
            background = null
            setOnClickListener {
                listener?.goRight()
            }

            val pointerRight = requireContext().getDrawable(org.fossify.commons.R.drawable.ic_chevron_right_vector)
            pointerRight?.isAutoMirrored = true
            setImageDrawable(pointerRight)
            contentDescription = getString(R.string.accessibility_next_month)
        }

        topNavigationBinding.topValue.apply {
            setTextColor(YaazhThemeHelper.HERO_LIGHT_TEXT)
            setOnClickListener {
                (activity as MainActivity).showGoToDateDialog()
            }
        }

        binding.monthSearchBtn.setOnClickListener {
            (activity as? MainActivity)?.openCalendarSearch()
        }
        binding.monthViewBtn.setOnClickListener {
            (activity as? MainActivity)?.openViewChooser()
        }
        binding.monthTodayPillBtn.setOnClickListener {
            (activity as? MainActivity)?.jumpToToday()
        }
        binding.monthMoreMenuBtn.setOnClickListener { view ->
            (activity as? MainActivity)?.openCalendarMenuPopup(view)
        }
        binding.monthReminderStrip.setOnClickListener {
            val date = binding.monthReminderStrip.tag as? org.joda.time.LocalDate
                ?: org.joda.time.LocalDate.now()
            (activity as? MainActivity)?.openPanchangamForDay(date)
        }
        binding.monthViewWrapper.monthSwipeCallback = { direction ->
            if (direction > 0) {
                listener?.goRight()
            } else {
                listener?.goLeft()
            }
        }
    }

    private fun updateDays(days: ArrayList<DayMonthly>, direction: Int = 0) {
        if (!isAdded || context == null || view == null) return
        binding.monthViewWrapper.updateDays(days, true) {
            (activity as? MainActivity)?.openDayFromMonthly(Formatter.getDateTimeFromCode(it.code))
        }
        binding.monthViewWrapper.post {
            if (!isAdded || context == null || view == null) return@post
            applyStableGridHeight(days)
            if (direction != 0) {
                animateMonthPage(direction)
            }
        }
        loadTamilMonthOverlay(days)
    }

    /**
     * The grid height depends only on the month's row count and the wrapper width,
     * never on how many personal events the lower section contains.
     */
    private fun applyStableGridHeight(days: List<DayMonthly>) {
        val ctx = context ?: return
        val wrapper = binding.monthViewWrapper
        val width = wrapper.width
        if (width <= 0) return
        val cfg = ctx.config
        cfg.ensureCellHeightRebased()
        val rows = ((days.size + 6) / 7).coerceIn(5, 6)
        val cellScale = cfg.scalePercent(YAAZH_SCALE_CELL_HEIGHT) / 100f
        val effectiveScale = (cellScale * MONTH_CELL_HEIGHT_BASE_REBASE).coerceIn(0.55f, 1.50f)
        val rowRatio = GRID_ROW_RATIO * effectiveScale
        val targetHeight = (width * (GRID_HEADER_RATIO + rows * rowRatio)).toInt()
        if (wrapper.layoutParams.height != targetHeight) {
            wrapper.layoutParams = wrapper.layoutParams.apply { height = targetHeight }
            wrapper.requestLayout()
        }
    }

    private fun animateMonthPage(direction: Int) {
        val ctx = context ?: return
        val wrapper = binding.monthViewWrapper
        if (!animationsEnabled(ctx)) return
        val cfg = ctx.config
        if (cfg.animationStyle == ANIMATION_NONE) return
        val duration = animationDurationMs(cfg.animationDurationMode)
        wrapper.animate().cancel()
        if (cfg.animationStyle == ANIMATION_FADE) {
            wrapper.alpha = 0f
            wrapper.animate().alpha(1f).setDuration(duration).start()
            return
        }
        val offset = wrapper.width * PAGE_TURN_OFFSET_RATIO * direction
        wrapper.translationX = offset
        wrapper.alpha = 0f
        wrapper.animate()
            .translationX(0f)
            .alpha(1f)
            .setDuration(duration)
            .start()
    }

    private fun animationDurationMs(mode: Int): Long = when (mode) {
        ANIMATION_DURATION_FAST -> 180L
        ANIMATION_DURATION_SLOW -> 450L
        else -> PAGE_TURN_DURATION_MS
    }

    private fun animationsEnabled(ctx: Context): Boolean {
        val scale = android.provider.Settings.Global.getFloat(
            ctx.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        return scale > 0f
    }

    private fun loadTamilMonthOverlay(days: ArrayList<DayMonthly>) {
        val ctx = context ?: return
        val targetDate = Formatter.getDateTimeFromCode(mDayCode)
        MonthTamilChrome.applyHeaderAndCards(this, binding, topNavigationBinding, targetDate)

        ensureBackgroundThread {
            val city = CityRepository.getSelectedCity(ctx)
            val repo = TamilPackRepository(ctx)
            val infoMap = HashMap<String, TamilDayInfo>(days.size)
            for (day in days) {
                TamilFormatter.parseDayCode(day.code)?.let { ld ->
                    infoMap[day.code] = repo.getDayInfo(ld, city)
                }
            }

            val thisMonthInfos = infoMap.values
                .filter { it.gregorianYear == targetDate.year && it.gregorianMonth == targetDate.monthOfYear }
                .sortedBy { it.dayCode }

            val heroLabel = MonthTamilChrome.buildHeroLabel(ctx, thisMonthInfos, targetDate.year)
            val subtitle = MonthTamilChrome.buildSubtitleLabel(ctx, thisMonthInfos)
            val todayPanchangamSummary = MonthTamilChrome.buildTodayPanchangamSummary(ctx, repo, city)
            val highlights = MonthTamilChrome.buildMonthHighlights(ctx, thisMonthInfos)
            val nextReminderObs = MonthTamilChrome.findNextReminderObservance(thisMonthInfos)
            val nextReminderHighlight = MonthTamilChrome.findNextReminderHighlight(ctx, thisMonthInfos)
            val nextReminderDate = MonthTamilChrome.findNextReminderDate(thisMonthInfos)
            val topFestivalObs = thisMonthInfos
                .flatMap { it.observances }
                .firstOrNull { it.category == ObservanceCategory.FESTIVAL || it.isGovtHoliday }

            activity?.runOnUiThread {
                if (isAdded) {
                    binding.monthViewWrapper.updateTamilInfo(infoMap)
                    binding.monthTamilHero.text = heroLabel
                    binding.monthTamilSubtitle.text = subtitle
                    binding.monthTamilSubtitle.beVisible()
                    val vidhiLabel = YaazhLabels.pickCompact(ctx, "விரத நினைவூட்டல்", "Viratham reminder")
                    binding.monthReminderText.text = if (nextReminderHighlight != null) {
                        "$vidhiLabel • $nextReminderHighlight"
                    } else {
                        YaazhLabels.pickCompact(
                            ctx,
                            "இந்த மாதத்தில் விரத நினைவூட்டல் இல்லை",
                            "No viratham reminder this month"
                        )
                    }
                    val remIconRes = nextReminderObs?.let {
                        YaazhOccasionArtworkRegistry.resolve(it).illustrationRes
                    } ?: R.drawable.art_yaazh_bell
                    YaazhArtworkHelper.applyOccasionArtwork(binding.monthReminderIcon, remIconRes)
                    val festIconRes = topFestivalObs?.let {
                        YaazhOccasionArtworkRegistry.resolve(it).illustrationRes
                    } ?: R.drawable.art_yaazh_sun
                    YaazhArtworkHelper.applyOccasionArtwork(binding.monthImportantSunIcon, festIconRes)
                    binding.monthTodayPanchangamLine.text = todayPanchangamSummary
                    binding.monthReminderStrip.tag = nextReminderDate
                    binding.monthImportantSummary.text = if (highlights.isEmpty()) {
                        YaazhLabels.pickCompact(
                            ctx,
                            "இந்த மாதத்தில் முக்கிய நாட்கள் இல்லை",
                            "No major observances this month"
                        )
                    } else {
                        highlights.joinToString("  •  ")
                    }
                    populatePersonalSection(days, infoMap)
                }
            }
        }
    }

    @Suppress("CyclomaticComplexMethod")
    private fun showEventDetailSheet(
        event: org.fossify.calendar.models.Event,
        info: TamilDayInfo?,
        iconRes: Int,
        dateLabel: String,
    ) {
        val ctx = requireContext()
        val palette = YaazhThemeHelper.getPalette(ctx)
        val density = resources.displayMetrics.density
        val title = YaazhEventTitleFormatter.displayTitle(ctx, event)
        val dialog = BottomSheetDialog(ctx)
        val content = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                (20 * density).toInt(), (16 * density).toInt(),
                (20 * density).toInt(), (24 * density).toInt()
            )
            setBackgroundColor(palette.backgroundColor)
        }

        fun addLine(text: String, bold: Boolean = false, size: Float = 13f) {
            if (text.isBlank()) return
            content.addView(TextView(ctx).apply {
                this.text = text
                textSize = size
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(if (bold) palette.textColor else palette.mutedTextColor)
                setPadding(0, (3 * density).toInt(), 0, 0)
            })
        }

        val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams((48 * density).toInt(), (48 * density).toInt())
            contentDescription = title
            YaazhArtworkHelper.applyOccasionArtwork(this, iconRes)
        })
        header.addView(TextView(ctx).apply {
            text = title
            textSize = 16f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(palette.textColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = (12 * density).toInt()
            }
        })
        content.addView(header)

        addLine(dateLabel)
        info?.let { addLine("${it.tamilDate.month.ta} ${it.tamilDate.dayOfMonth}") }
        addLine(repeatLabel(ctx, event.repeatInterval))
        val remindersText = event.getReminders()
            .filter { it.minutes != org.fossify.calendar.helpers.REMINDER_OFF }
            .joinToString(" • ") { ctx.getFormattedMinutes(it.minutes, true) }
        if (remindersText.isNotBlank()) {
            addLine(
                YaazhLabels.pickCompact(ctx, "நினைவூட்டல்", "Reminders") + ": " + remindersText
            )
        }
        addLine(event.location)
        addLine(event.description)

        val actions = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (14 * density).toInt(), 0, 0)
        }
        actions.addView(android.widget.Button(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, "திருத்து", "Edit")
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                dialog.dismiss()
                Intent(ctx, EventActivity::class.java).apply {
                    putExtra(EVENT_ID, event.id)
                    putExtra(EVENT_OCCURRENCE_TS, event.startTS)
                    ctx.startActivity(this)
                }
            }
        })
        actions.addView(android.widget.Button(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, "நீக்கு", "Delete")
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = (10 * density).toInt()
            }
            setOnClickListener {
                val eventId = event.id ?: return@setOnClickListener
                DeleteEventDialog(requireActivity(), arrayListOf(eventId), event.repeatInterval > 0) {
                    ensureBackgroundThread {
                        ctx.eventsHelper.deleteEvent(eventId, true)
                        activity?.runOnUiThread {
                            dialog.dismiss()
                            ctx.updateWidgets()
                            updateCalendar()
                        }
                    }
                }
            }
        })
        if (isWishableEvent(event)) {
            actions.addView(android.widget.Button(ctx).apply {
                text = YaazhLabels.pickCompact(ctx, "வாழ்த்து", "Wish")
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = (10 * density).toInt()
                }
                setOnClickListener {
                    dialog.dismiss()
                    shareGreetingForEvent(ctx, event)
                }
            })
        }
        content.addView(actions)

        dialog.setContentView(content)
        dialog.show()
    }

    private fun isWishableEvent(event: org.fossify.calendar.models.Event): Boolean =
        event.yaazhEventType in setOf("birthday", "wedding_anniversary", "anniversary")

    private fun shareGreetingForEvent(ctx: Context, event: org.fossify.calendar.models.Event) {
        val person = event.personName.ifBlank { YaazhEventTitleFormatter.displayTitle(ctx, event) }
        val wishText = if (event.yaazhEventType == "birthday") {
            YaazhLabels.pickCompact(
                ctx,
                "இனிய பிறந்தநாள் நல்வாழ்த்துக்கள் $person! 🎉🎂 என்றும் நலமும் வளமும் பெருக வாழ்த்துக்கள் ✨",
                "Happy Birthday $person! 🎉🎂 Wishing you joy, health & blessings always ✨"
            )
        } else {
            YaazhLabels.pickCompact(
                ctx,
                "இனிய திருமண நாள் நல்வாழ்த்துக்கள் $person! 💐💍 என்றும் அன்பும் மகிழ்ச்சியும் நிலைக்கட்டும் ✨",
                "Happy Anniversary $person! 💐💍 Wishing you endless love & happiness ✨"
            )
        }
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, wishText)
        }
        ctx.startActivity(Intent.createChooser(share, YaazhLabels.pickCompact(ctx, "வாழ்த்து அனுப்பு", "Send Wish")))
    }

    private fun repeatLabel(ctx: Context, interval: Int): String {
        val taEn = when {
            interval == 0 -> "மீண்டும் இல்லை" to "Does not repeat"
            YEAR != 0 && interval % YEAR == 0 -> "ஆண்டுதோறும்" to "Yearly"
            MONTH != 0 && interval % MONTH == 0 -> "மாதந்தோறும்" to "Monthly"
            WEEK != 0 && interval % WEEK == 0 -> "வாரந்தோறும்" to "Weekly"
            DAY != 0 && interval % DAY == 0 -> "தினமும்" to "Daily"
            else -> "தனிப்பயன் மீள்நிகழ்வு" to "Custom repeat"
        }
        return YaazhLabels.pickCompact(ctx, taEn.first, taEn.second)
    }

    @Suppress("CyclomaticComplexMethod")
    private fun populatePersonalSection(days: List<DayMonthly>, infoMap: Map<String, TamilDayInfo>) {
        val ctx = context ?: return
        val palette = YaazhThemeHelper.getPalette(ctx)
        val container = binding.monthPersonalContainer
        container.removeAllViews()

        val seen = HashSet<Pair<Long, Long>>()
        val items = ArrayList<Pair<DayMonthly, org.fossify.calendar.models.Event>>()
        for (day in days) {
            if (!day.isThisMonth) continue
            for (event in day.dayEvents.sortedBy { it.startTS }) {
                val key = (event.id ?: 0L) to event.startTS
                if (seen.add(key)) {
                    items.add(day to event)
                }
            }
        }
        if (!ctx.config.showPersonalSection) {
            binding.monthPersonalCard.beGone()
            return
        }
        binding.monthPersonalCard.beVisible()
        binding.monthPersonalHeader.text = YaazhLabels.pickCompact(
            ctx, "இந்த மாத தனிப்பட்ட நிகழ்வுகள்", getString(R.string.yaazh_this_month_personal_events)
        )
        binding.monthPersonalHeader.setTextColor(palette.headingColor)
        val density = resources.displayMetrics.density
        val today = org.joda.time.LocalDate.now()
        val maxItems = ctx.config.personalSectionMaxItems.coerceIn(1, 10)
        if (items.isEmpty()) {
            container.addView(TextView(ctx).apply {
                text = YaazhLabels.pickCompact(
                    ctx,
                    "இந்த மாதத்தில் தனிப்பட்ட நிகழ்வுகள் இல்லை",
                    "No personal events this month"
                )
                textSize = 12f
                setTextColor(palette.mutedTextColor)
                setPadding(0, (6 * density).toInt(), 0, (4 * density).toInt())
            })
            return
        }
        items.take(maxItems).forEach { (day, event) ->
            container.addView(buildPersonalEventRow(ctx, palette, today, day, event, infoMap))
        }
        binding.monthPersonalCard.beVisible()
    }

    @Suppress("LongParameterList")
    private fun buildPersonalEventRow(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        today: org.joda.time.LocalDate,
        day: DayMonthly,
        event: org.fossify.calendar.models.Event,
        infoMap: Map<String, TamilDayInfo>,
    ): View {
        val density = resources.displayMetrics.density
        val dateLabel = formatPersonalDateLabel(ctx, today, day, event, infoMap)
        val iconRes = resolvePersonalIconRes(ctx, event)
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = (48 * density).toInt()
            setPadding(0, (6 * density).toInt(), 0, (6 * density).toInt())
            setOnClickListener {
                showEventDetailSheet(event, infoMap[day.code], iconRes, dateLabel)
            }
        }
        val iconView = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                (28 * density).toInt(), (28 * density).toInt()
            )
            contentDescription = event.title
        }
        YaazhArtworkHelper.applyPersonalCategoryArtwork(
            iconView, event.yaazhEventType, event.title, iconRes, palette.isDark
        )
        val textColumn = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = (10 * density).toInt()
            }
        }
        textColumn.addView(TextView(ctx).apply {
            text = YaazhEventTitleFormatter.displayTitle(ctx, event)
            textSize = 13f
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setTextColor(palette.textColor)
        })
        textColumn.addView(TextView(ctx).apply {
            text = dateLabel
            textSize = 11f
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setTextColor(palette.mutedTextColor)
        })
        row.addView(iconView)
        row.addView(textColumn)
        if (isWishableEvent(event)) {
            row.addView(buildWishPillView(ctx, palette, density, event))
        }
        return row
    }

    private fun formatPersonalDateLabel(
        ctx: Context,
        today: org.joda.time.LocalDate,
        day: DayMonthly,
        event: org.fossify.calendar.models.Event,
        infoMap: Map<String, TamilDayInfo>,
    ): String {
        val date = TamilFormatter.parseDayCode(day.code) ?: return ""
        val monthLabel = YaazhLabels.gregorianMonth(ctx, date.monthOfYear)
        val weekdayLabel = infoMap[day.code]?.let {
            YaazhThemeHelper.formatBilingual(ctx, it.tamilDate.weekday)
        } ?: ""
        val daysLeft = org.joda.time.Days.daysBetween(today, date).days
        val remaining = if (daysLeft >= 0) YaazhLabels.countdownLabel(ctx, daysLeft) else ""
        val timeLabel = if (event.getIsAllDay()) "" else " • " + Formatter.getTimeFromTS(ctx, event.startTS)
        return "$monthLabel ${date.dayOfMonth} • $weekdayLabel$timeLabel" +
            if (remaining.isNotEmpty()) " • $remaining" else ""
    }

    private fun resolvePersonalIconRes(ctx: Context, event: org.fossify.calendar.models.Event): Int {
        val categoryIconRes = YaazhEventCategoryIcons.iconResForType(event.yaazhEventType)
        val prefIconRes = YaazhEventIconPrefs.iconForTitle(ctx, event.title)
        return when {
            categoryIconRes != 0 -> categoryIconRes
            prefIconRes != 0 -> prefIconRes
            else -> YaazhOccasionArtworkRegistry.resolveForEventOrNull(
                event.title, event.importId
            )?.illustrationRes ?: R.drawable.art_yaazh_bell
        }
    }

    private fun buildWishPillView(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        density: Float,
        event: org.fossify.calendar.models.Event,
    ): TextView = TextView(ctx).apply {
        text = YaazhLabels.pickCompact(ctx, "வாழ்த்து 🎂", "Wish 🎂")
        textSize = 11f
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        setTextColor(palette.headingColor)
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(palette.pillBgColor)
            cornerRadius = 12f * density
            setStroke((1f * density).toInt().coerceAtLeast(1), palette.borderColor)
        }
        setPadding(
            (8 * density).toInt(), (4 * density).toInt(),
            (8 * density).toInt(), (4 * density).toInt()
        )
        setOnClickListener { shareGreetingForEvent(ctx, event) }
    }

    fun printCurrentView() {
        topNavigationBinding.apply {
            topLeftArrow.beGone()
            topRightArrow.beGone()
            binding.monthHeritageBanner.beGone()
            binding.monthReminderStrip.beGone()
            binding.monthImportantDaysCard.beGone()
            binding.monthPersonalCard.beGone()
            binding.monthLowerScroll.beGone()
            topValue.setTextColor(resources.getColor(org.fossify.commons.R.color.theme_light_text_color))
            binding.monthViewWrapper.togglePrintMode()

            requireContext().printBitmap(binding.monthCalendarHolder.getViewBitmap())

            topLeftArrow.beVisible()
            topRightArrow.beVisible()
            binding.monthHeritageBanner.beVisible()
            binding.monthReminderStrip.beVisible()
            binding.monthImportantDaysCard.beVisible()
            binding.monthLowerScroll.beVisible()
            topValue.setTextColor(requireContext().getProperTextColor())
            binding.monthViewWrapper.togglePrintMode()
        }
    }

    companion object {
        private const val MAX_MONTH_HIGHLIGHTS = 4
        private const val GRID_HEADER_RATIO = 0.05f
        private const val GRID_ROW_RATIO = 0.192f
        private const val PAGE_TURN_OFFSET_RATIO = 0.08f
        private const val PAGE_TURN_DURATION_MS = 300L
        private const val REMINDER_STRIP_CORNER_DP = 10f
    }
}

private object MonthTamilChrome {
    private const val REMINDER_STRIP_CORNER_DP = 10f
    private const val HEADER_CORNER_DP = 16f
    private const val MAX_MONTH_HIGHLIGHTS = 4

    fun buildHeroLabel(ctx: Context, infos: List<TamilDayInfo>, year: Int): String {
        val lastTamil = infos.lastOrNull()?.tamilDate ?: return "$year"
        return "${YaazhThemeHelper.formatBilingual(ctx, lastTamil.month)} - $year"
    }

    fun buildSubtitleLabel(ctx: Context, infos: List<TamilDayInfo>): String {
        val firstTamil = infos.firstOrNull()?.tamilDate ?: return ""
        val lastTamil = infos.lastOrNull()?.tamilDate ?: return ""
        val monthsLabel = if (firstTamil.monthIndex == lastTamil.monthIndex) {
            YaazhThemeHelper.formatBilingual(ctx, firstTamil.month)
        } else {
            "${firstTamil.month.ta} – ${lastTamil.month.ta}"
        }
        return "$monthsLabel • ${YaazhThemeHelper.formatBilingual(ctx, lastTamil.tamilYear)}"
    }

    fun buildTodayPanchangamSummary(
        ctx: Context,
        repo: TamilPackRepository,
        city: org.fossify.calendar.tamil.models.CityLocation,
    ): String {
        val todayInfo = repo.getDayInfo(org.joda.time.LocalDate.now(), city)
        val todayPan = todayInfo.panchangam
        val use24 = ctx.config.use24HourFormat
        val rahu = TamilFormatter.formatWindow(todayPan.rahuKalam, use24)
        val yama = TamilFormatter.formatWindow(todayPan.yamagandam, use24)
        val kuligai = TamilFormatter.formatWindow(todayPan.kuligai, use24)
        val todayLabel = YaazhLabels.pickCompact(ctx, "இன்று", "Today")
        val rahuLabel = YaazhLabels.pickCompact(ctx, "ராகு", "Rahu")
        val yamaLabel = YaazhLabels.pickCompact(ctx, "எமகண்டம்", "Yamagandam")
        val kuligaiLabel = YaazhLabels.pickCompact(ctx, "குளிகை", "Kuligai")
        val monthName = YaazhLabels.pickCompact(ctx, todayInfo.tamilDate.month.ta, todayInfo.tamilDate.month.en)
        val tithiName = YaazhLabels.pickCompact(ctx, todayPan.tithi.name.ta, todayPan.tithi.name.en)
        val nakName = YaazhLabels.pickCompact(ctx, todayPan.nakshatra.name.ta, todayPan.nakshatra.name.en)
        return "$todayLabel: $monthName ${todayInfo.tamilDate.dayOfMonth} • " +
            "$tithiName • $nakName\n" +
            "$rahuLabel $rahu • $yamaLabel $yama • $kuligaiLabel $kuligai"
    }

    fun buildMonthHighlights(ctx: Context, infos: List<TamilDayInfo>): List<String> {
        return infos.flatMap { info ->
            info.observances
                .filter {
                    it.category == ObservanceCategory.FESTIVAL ||
                        it.isGovtHoliday ||
                        it.virathamType != null
                }
                .take(1)
                .map { obs ->
                    val titleStr = obs.title.format(ctx.config.tamilLanguageMode)
                    "$titleStr (${info.gregorianDay}/${info.gregorianMonth})"
                }
        }.distinct().take(MAX_MONTH_HIGHLIGHTS)
    }

    private fun upcomingOrFirstInfo(infos: List<TamilDayInfo>): List<TamilDayInfo> {
        val today = org.joda.time.LocalDate.now()
        val upcoming = infos.filter { info ->
            val d = org.joda.time.LocalDate(info.gregorianYear, info.gregorianMonth, info.gregorianDay)
            !d.isBefore(today) && info.observances.any { it.virathamType != null || it.isGovtHoliday }
        }
        return upcoming.ifEmpty { infos }
    }

    fun findNextReminderObservance(infos: List<TamilDayInfo>): org.fossify.calendar.tamil.models.DayObservance? {
        return upcomingOrFirstInfo(infos).flatMap { it.observances }
            .firstOrNull { it.virathamType != null || it.isGovtHoliday }
    }

    fun findNextReminderHighlight(ctx: Context, infos: List<TamilDayInfo>): String? {
        return upcomingOrFirstInfo(infos).flatMap { info ->
            info.observances
                .filter { it.virathamType != null || it.isGovtHoliday }
                .map { obs ->
                    val label = YaazhLabels.pickCompact(ctx, obs.title.ta, obs.title.en)
                    "$label (${info.gregorianDay}/${info.gregorianMonth})"
                }
        }.firstOrNull()
    }

    fun findNextReminderDate(infos: List<TamilDayInfo>): org.joda.time.LocalDate? {
        return upcomingOrFirstInfo(infos).firstOrNull { info ->
            info.observances.any { it.virathamType != null || it.isGovtHoliday }
        }?.let { info ->
            org.joda.time.LocalDate(info.gregorianYear, info.gregorianMonth, info.gregorianDay)
        }
    }

    fun applyHeaderAndCards(
        fragment: MonthFragment,
        binding: FragmentMonthBinding,
        topNavigationBinding: TopNavigationBinding,
        targetDate: DateTime,
    ) {
        val ctx = fragment.context ?: return
        val palette = YaazhThemeHelper.getPalette(ctx)
        val headerGold = YaazhThemeHelper.HERO_GOLD_TEXT
        val headerCream = YaazhThemeHelper.HERO_LIGHT_TEXT
        YaazhArtworkHelper.applyWallpaperBackground(binding.monthCalendarHolder, palette)
        YaazhArtworkHelper.applyBannerBackground(
            binding.monthHeritageBanner,
            R.drawable.art_yaazh_month_header,
            bottomCornerDp = HEADER_CORNER_DP,
            customSlot = YaazhCustomAssets.SLOT_MONTH_BANNER
        )
        YaazhArtworkHelper.applyCrest(binding.monthBrandCrest, R.drawable.art_yaazh_crest)
        YaazhArtworkHelper.applyCutoutIcon(binding.monthReminderIcon, R.drawable.art_yaazh_bell)
        YaazhArtworkHelper.applyCutoutIcon(binding.monthImportantSunIcon, R.drawable.art_yaazh_sun)
        binding.monthTamilHero.setTextColor(headerGold)
        binding.monthTamilSubtitle.setTextColor(headerCream)
        val headerScale = (ctx.config.scalePercent(YAAZH_SCALE_HEADER_BANNER) / 100f).coerceIn(0.75f, 1.25f)
        val d = ctx.resources.displayMetrics.density
        binding.monthBrandCrest.layoutParams = binding.monthBrandCrest.layoutParams.apply {
            height = (32f * d * headerScale).toInt()
        }
        binding.monthTamilHero.textSize = 20f * headerScale
        binding.monthHeritageBanner.setPadding(
            (12f * d).toInt(),
            (2f * d * headerScale).toInt(),
            (12f * d).toInt(),
            (4f * d * headerScale).toInt()
        )
        val today = org.joda.time.LocalDate.now()
        val isDifferentMonth = targetDate.year != today.year || targetDate.monthOfYear != today.monthOfYear
        binding.monthTodayPillBtn.text = YaazhLabels.pickCompact(ctx, "இன்று ↩", "Today ↩")
        binding.monthTodayPillBtn.visibility = if (isDifferentMonth) View.VISIBLE else View.GONE
        topNavigationBinding.topValue.setTextColor(headerCream)
        topNavigationBinding.topLeftArrow.applyColorFilter(headerGold)
        topNavigationBinding.topRightArrow.applyColorFilter(headerGold)
        topNavigationBinding.topLeftArrow.setBackgroundResource(R.drawable.bg_yaazh_header_arrow_pill)
        topNavigationBinding.topRightArrow.setBackgroundResource(R.drawable.bg_yaazh_header_arrow_pill)
        YaazhThemeHelper.styleCard(binding.monthReminderStrip, palette, REMINDER_STRIP_CORNER_DP)
        YaazhThemeHelper.styleCard(binding.monthImportantDaysCard, palette)
        YaazhThemeHelper.styleCard(binding.monthPersonalCard, palette)
        binding.monthReminderText.setTextColor(palette.headingColor)
        binding.monthTodayPanchangamLine.setTextColor(palette.mutedTextColor)
        binding.monthReminderChevron.setTextColor(palette.accentColor)
        binding.monthImportantHeader.text =
            YaazhLabels.pickCompact(ctx, "இந்த மாத முக்கிய நாட்கள்", "Important Days This Month")
        binding.monthImportantViewAll.text =
            YaazhLabels.pickCompact(ctx, "அனைத்தும் >", "View All >")
        binding.monthImportantHeader.setTextColor(palette.headingColor)
        binding.monthImportantViewAll.setTextColor(palette.accentColor)
        binding.monthImportantSummary.setTextColor(palette.textColor)
        binding.monthImportantDaysCard.setOnClickListener {
            (fragment.activity as? MainActivity)?.openFestivalsTab()
        }
        binding.monthImportantViewAll.setOnClickListener {
            (fragment.activity as? MainActivity)?.openFestivalsTab()
        }
        if (binding.monthTamilSubtitle.text.isNullOrBlank()) {
            val initialTd = TamilDateCalculator.computeTamilDate(
                targetDate.toLocalDate(),
                CityRepository.getSelectedCity(ctx)
            )
            binding.monthTamilHero.text = "${initialTd.month.ta} - ${targetDate.year}"
            binding.monthTamilSubtitle.text =
                "${initialTd.month.ta} • ${initialTd.tamilYear.ta} (${initialTd.tamilYear.en})"
            binding.monthTamilSubtitle.beVisible()
        }
    }
}
