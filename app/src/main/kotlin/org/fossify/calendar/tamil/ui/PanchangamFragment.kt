@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import org.fossify.calendar.R
import org.fossify.calendar.databinding.FragmentYaazhPanchangamBinding
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.launchNewEventIntent
import org.fossify.calendar.helpers.EVENT_ID
import org.fossify.calendar.helpers.EVENT_OCCURRENCE_TS
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_GOWRI
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_NALLA
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_KULIGAI
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_YAMA
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_RAHU
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_SUN
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_KARANAM
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_YOGAM
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_NAKSHATRA
import org.fossify.calendar.helpers.YAAZH_PANCH_SHOW_TITHI
import org.fossify.calendar.helpers.getActivityToOpen
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.data.VirathamOccurrenceEntity
import org.fossify.calendar.tamil.data.VirathamReminderEntity
import org.fossify.calendar.tamil.data.YaazhDatabase
import org.fossify.calendar.tamil.reminders.VirathamOccurrencePlanner
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.models.BilingualText
import org.fossify.calendar.tamil.models.CityLocation
import org.fossify.calendar.tamil.models.ObservanceCategory
import org.fossify.calendar.tamil.models.PanchangamInfo
import org.fossify.calendar.tamil.models.TamilDayInfo
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.LocalDate
import kotlin.math.abs

@Suppress("TooManyFunctions", "LargeClass")
class PanchangamFragment : Fragment() {
    private var _binding: FragmentYaazhPanchangamBinding? = null
    private val binding get() = _binding!!
    private var currentDate: LocalDate = LocalDate.now()
    private var lastInfo: TamilDayInfo? = null
    private var lastSwipeNavTS = 0L
    private var pendingNavDirection = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentYaazhPanchangamBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        TamilFormatter.parseDayCode(arguments?.getString(ARG_DAY_CODE))?.let {
            currentDate = it
        }

        binding.panchangamBackBtn.setOnClickListener {
            (activity as? org.fossify.calendar.activities.MainActivity)?.returnToMonthlyView()
        }
        binding.panchangamShareBtn.setOnClickListener {
            val info = lastInfo ?: return@setOnClickListener
            YaazhPanchangamShareHelper.shareDaySummary(requireContext(), currentDate, info)
        }
        binding.panchangamPrevDay.setOnClickListener {
            currentDate = currentDate.minusDays(1)
            pendingNavDirection = -1
            loadPanchangam()
        }
        binding.panchangamNextDay.setOnClickListener {
            currentDate = currentDate.plusDays(1)
            pendingNavDirection = 1
            loadPanchangam()
        }
        binding.panchangamTodayChip.setOnClickListener {
            currentDate = LocalDate.now()
            loadPanchangam()
        }
        binding.panchangamCityChip.setOnClickListener {
            activity?.let { act ->
                CityPickerDialog.show(act) { loadPanchangam() }
            }
        }
        binding.panchangamOpenConverterBtn.setOnClickListener {
            startActivity(Intent(requireContext(), DateConverterActivity::class.java))
        }
        binding.panchangamAddEventBtn.setOnClickListener {
            requireContext().launchNewEventIntent(VirathamOccurrencePlanner.dateCode(currentDate))
        }
        setupDaySwipe()
    }

    /**
     * Single horizontal-fling detector on the scroll container.
     * Vertical scrolling is untouched: the detector only claims flings that are
     * clearly horizontal-dominant, everything else falls through to the ScrollView.
     */
    // Previous/next buttons built into the hero header provide the touch-free equivalent.
    @SuppressLint("ClickableViewAccessibility")
    private fun setupDaySwipe() {
        val density = resources.displayMetrics.density
        val minDistancePx = SWIPE_MIN_DISTANCE_DP * density
        val minVelocityPx = SWIPE_MIN_VELOCITY_DP_PER_SEC * density
        val detector = GestureDetector(requireContext(), object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (e1 == null) return false
                val dx = e2.x - e1.x
                val dy = e2.y - e1.y
                val horizontal = abs(dx) >= minDistancePx &&
                    abs(dx) > abs(dy) * SWIPE_DOMINANCE_FACTOR &&
                    abs(velocityX) >= minVelocityPx
                if (!horizontal) return false
                val now = System.currentTimeMillis()
                if (now - lastSwipeNavTS < SWIPE_DEBOUNCE_MS) return true
                lastSwipeNavTS = now
                pendingNavDirection = if (dx < 0) 1 else -1
                currentDate = if (dx < 0) currentDate.plusDays(1) else currentDate.minusDays(1)
                loadPanchangam()
                return true
            }
        })
        binding.panchangamScroll.setOnTouchListener { _, event ->
            detector.onTouchEvent(event)
        }
    }

    override fun onResume() {
        super.onResume()
        loadPanchangam()
    }

    fun setDate(date: LocalDate) {
        currentDate = date
        if (_binding != null) {
            loadPanchangam()
        }
    }

    private fun loadPanchangam() {
        val ctx = context ?: return
        val city = CityRepository.getSelectedCity(ctx)
        val dateToLoad = currentDate
        ensureBackgroundThread {
            val info = TamilPackRepository(ctx).getDayInfo(dateToLoad, city)
            activity?.runOnUiThread {
                if (_binding != null && dateToLoad == currentDate) {
                    renderInfo(info, city, city.timeZoneId)
                }
            }
        }
    }

    private fun animateDayPageIn() {
        val direction = pendingNavDirection
        pendingNavDirection = 0
        if (direction == 0 || _binding == null) return
        val scale = android.provider.Settings.Global.getFloat(
            requireContext().contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        if (scale <= 0f) return
        val scroll = binding.panchangamScroll
        val cfg = requireContext().config
        if (cfg.animationStyle == org.fossify.calendar.helpers.ANIMATION_NONE) return
        val duration = when (cfg.animationDurationMode) {
            org.fossify.calendar.helpers.ANIMATION_DURATION_FAST -> 180L
            org.fossify.calendar.helpers.ANIMATION_DURATION_SLOW -> 450L
            else -> PAGE_TURN_DURATION_MS
        }
        scroll.animate().cancel()
        if (cfg.animationStyle == org.fossify.calendar.helpers.ANIMATION_FADE) {
            scroll.alpha = 0f
            scroll.animate().alpha(1f).setDuration(duration).start()
            return
        }
        val density = resources.displayMetrics.density
        scroll.translationX = direction * YaazhDesignTokens.PAGE_TURN_OFFSET_DP * density
        scroll.scaleX = 0.96f
        scroll.scaleY = 0.96f
        scroll.alpha = 0f
        scroll.animate()
            .translationX(0f)
            .scaleX(1f)
            .scaleY(1f)
            .alpha(1f)
            .setInterpolator(android.view.animation.DecelerateInterpolator(1.5f))
            .setDuration(duration)
            .start()
    }

    private fun renderInfo(info: TamilDayInfo, city: CityLocation, tzId: String) {
        animateDayPageIn()
        val ctx = requireContext()
        val palette = YaazhThemeHelper.getPalette(ctx)
        val use24h = ctx.config.use24HourFormat
        val td = info.tamilDate
        val p = info.panchangam

        lastInfo = info
        YaazhArtworkHelper.applyWallpaperBackground(binding.panchangamScroll, palette)
        binding.panchangamRoot.setBackgroundColor(palette.backgroundColor)
        binding.panchangamHeaderBar.setBackgroundColor(palette.backgroundColor)
        binding.panchangamHeaderDivider.setBackgroundColor(palette.borderColor)
        binding.panchangamBackBtn.setColorFilter(palette.textColor)
        binding.panchangamShareBtn.setColorFilter(palette.textColor)
        val headerText = YaazhLabels.pickCompact(ctx, "பஞ்சாங்கம்", getString(R.string.yaazh_nav_panchangam))
        binding.panchangamHeaderTitle.text = headerText
        binding.panchangamHeaderTitle.setTextColor(palette.textColor)
        YaazhThemeHelper.styleCard(binding.panchangamLimbsCard, palette)
        YaazhThemeHelper.styleCard(binding.panchangamTimingsCard, palette)
        listOf(
            binding.panchangamTithiBox,
            binding.panchangamNakshatraBox,
            binding.panchangamYogamBox,
            binding.panchangamKaranamBox,
            binding.panchangamRahuBox,
            binding.panchangamYamaBox
        ).forEach { YaazhThemeHelper.styleCard(it, palette, MINI_BOX_CORNER_DP) }
        YaazhThemeHelper.styleElevatedBox(binding.panchangamSunBox, palette, MINI_BOX_CORNER_DP)
        YaazhThemeHelper.styleCard(binding.panchangamCityChip, palette, CHIP_CORNER_DP)
        binding.panchangamCityChip.setTextColor(palette.textColor)
        YaazhThemeHelper.stylePill(binding.panchangamTodayChip, palette, CHIP_CORNER_DP)
        binding.panchangamTodayChip.setTextColor(palette.pillTextColor)
        YaazhThemeHelper.stylePill(binding.panchangamOpenConverterBtn, palette, CHIP_CORNER_DP)
        binding.panchangamOpenConverterBtn.setTextColor(palette.pillTextColor)
        binding.panchangamWeekdayLine.setTextColor(YaazhThemeHelper.HERO_LIGHT_TEXT)
        styleSpecialCard(ctx, palette)
        val nowForHeading = java.util.Calendar.getInstance()
        val isTodayForHeading = info.gregorianYear == nowForHeading.get(java.util.Calendar.YEAR) &&
            info.gregorianMonth == nowForHeading.get(java.util.Calendar.MONTH) + 1 &&
            info.gregorianDay == nowForHeading.get(java.util.Calendar.DAY_OF_MONTH)
        if (isTodayForHeading) {
            val advice = YaazhLiveTimeAdvisor.evaluate(ctx, p)
            binding.panchangamLiveAdvisorCard.visibility = View.VISIBLE
            YaazhThemeHelper.styleElevatedBox(binding.panchangamLiveAdvisorCard, palette, CHIP_CORNER_DP)
            val headlineInk = when (advice.kind) {
                YaazhLiveTimeAdvisor.StatusKind.CAUTION ->
                    if (palette.isDark) 0xFFFF9B91.toInt() else 0xFFB71C1C.toInt()
                YaazhLiveTimeAdvisor.StatusKind.AUSPICIOUS ->
                    if (palette.isDark) 0xFF7AE8A8.toInt() else 0xFF0F5132.toInt()
                YaazhLiveTimeAdvisor.StatusKind.NEUTRAL -> palette.headingColor
            }
            binding.panchangamLiveHeadline.text = advice.headline
            binding.panchangamLiveHeadline.setTextColor(headlineInk)
            binding.panchangamLiveDetail.text = advice.detail
            binding.panchangamLiveDetail.setTextColor(palette.mutedTextColor)
        } else {
            binding.panchangamLiveAdvisorCard.visibility = View.GONE
        }
        binding.panchangamLimbsTitle.text = if (isTodayForHeading) {
            YaazhLabels.pickCompact(
                ctx, "இன்றைய பஞ்சாங்கம்", "Today's Panchangam"
            )
        } else {
            YaazhLabels.pickCompact(
                ctx, "தேர்ந்த தேதி பஞ்சாங்கம்", "Selected Date Panchangam"
            )
        }
        binding.panchangamLimbsTitle.setTextColor(palette.headingColor)

        val gmtTitle = YaazhLabels.gregorianMonth(ctx, info.gregorianMonth)
        val weekdayStr = YaazhThemeHelper.formatBilingual(ctx, td.weekday)
        binding.panchangamGregorianTitle.text = "✦ $gmtTitle ${info.gregorianDay}, ${info.gregorianYear}"
        binding.panchangamWeekdayLine.text = weekdayStr
        binding.panchangamTamilSubtitle.text =
            "${td.tamilYear.ta} • ${td.month.ta} ${td.dayOfMonth} (${td.month.en} ${td.dayOfMonth})"
        val cityLabel = YaazhThemeHelper.formatBilingual(
            ctx,
            BilingualText(city.nameTa, city.nameEn)
        )
        binding.panchangamCityChip.text = "📍 $cityLabel"
        binding.panchangamTodayChip.text = YaazhLabels.pickCompact(ctx, "இன்று", getString(R.string.go_to_today))
        binding.panchangamOpenConverterBtn.text = YaazhLabels.pickCompact(
            ctx,
            "தமிழ் தேதி மாற்றி",
            getString(R.string.yaazh_date_converter)
        )

        renderHeroSpecialLine(info)
        applyPanchangamFieldVisibility()
        renderLimbsSection(p, palette, tzId, use24h)
        renderTimingsSection(p, palette, use24h)
        renderSpecialSection(info, palette)
        loadDayEvents(info, palette)
    }

    private fun styleSpecialCard(ctx: android.content.Context, palette: YaazhThemeHelper.HeritagePalette) {
        val density = ctx.resources.displayMetrics.density
        binding.panchangamSpecialCard.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = SPECIAL_CORNER_DP * density
            setColor(palette.specialCardFill)
            setStroke(density.toInt().coerceAtLeast(1), palette.accentColor)
        }
    }

    @Suppress("CyclomaticComplexMethod")
    private fun renderHeroSpecialLine(info: TamilDayInfo) {
        val ctx = requireContext()
        val container = binding.panchangamHeroSpecialsContainer
        container.removeAllViews()
        binding.panchangamHeroEventsContainer.visibility = View.GONE

        val primary = info.observances.firstOrNull { it.isGovtHoliday }
            ?: info.observances.firstOrNull { it.category == ObservanceCategory.FESTIVAL }
            ?: info.observances.firstOrNull { it.virathamType != null }
            ?: info.observances.firstOrNull()

        val ordered = ArrayList<org.fossify.calendar.tamil.models.DayObservance>()
        primary?.let { ordered.add(it) }
        val priorityTypes = listOf(
            org.fossify.calendar.tamil.models.VirathamType.AMAVASAI,
            org.fossify.calendar.tamil.models.VirathamType.POURNAMI,
            org.fossify.calendar.tamil.models.VirathamType.EKADASHI,
            org.fossify.calendar.tamil.models.VirathamType.PRADOSHAM,
            org.fossify.calendar.tamil.models.VirathamType.SANKATAHARA_CHATURTHI,
            org.fossify.calendar.tamil.models.VirathamType.SASHTI,
            org.fossify.calendar.tamil.models.VirathamType.KRITHIGAI,
            org.fossify.calendar.tamil.models.VirathamType.THIRUVONAM,
            org.fossify.calendar.tamil.models.VirathamType.SHIVARATRI,
            org.fossify.calendar.tamil.models.VirathamType.CHATURTHI
        )
        priorityTypes.forEach { type ->
            info.observances.firstOrNull { it.virathamType == type }?.let { obs ->
                if (obs !in ordered) ordered.add(obs)
            }
        }
        info.observances.filter { it.category == ObservanceCategory.FESTIVAL }.forEach { obs ->
            if (obs !in ordered) ordered.add(obs)
        }
        info.observances.forEach { obs ->
            if (obs !in ordered) ordered.add(obs)
        }

        val density = resources.displayMetrics.density
        ordered.take(MAX_HERO_SPECIAL_ROWS).forEach { obs ->
            val iconRes = YaazhOccasionArtworkRegistry.resolve(obs).illustrationRes
            var name = YaazhThemeHelper.formatBilingual(ctx, obs.title)
            if (obs.isGovtHoliday) {
                name += " • " + YaazhLabels.pickCompact(ctx, "அரசு விடுமுறை", "Govt Holiday")
            }
            container.addView(buildHeroIconRow(iconRes, name, density, primary = obs == primary))
        }
        val overflow = ordered.size - minOf(ordered.size, MAX_HERO_SPECIAL_ROWS)
        if (overflow > 0) {
            container.addView(TextView(ctx).apply {
                text = "+$overflow"
                textSize = 11f
                gravity = Gravity.CENTER
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(ctx.getColor(R.color.yaazh_antique_gold_soft))
            })
        }
        if (ordered.isEmpty() && info.isSubhaMuhurtham) {
            container.addView(
                buildHeroIconRow(
                    YaazhOccasionArtworkRegistry.resolveMuhurtham(true).illustrationRes,
                    YaazhLabels.pickCompact(ctx, "சுப முகூர்த்தம்", "Subha Muhurtham"),
                    density,
                    primary = true
                )
            )
        }
        container.visibility = if (container.childCount > 0) View.VISIBLE else View.GONE
    }

    private fun buildHeroIconRow(iconRes: Int, label: String, density: Float, primary: Boolean): LinearLayout {
        val ctx = requireContext()
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (2 * density).toInt() }
            addView(ImageView(ctx).apply {
                val iconPx = (YaazhDesignTokens.ICON_SIZE_MEDIUM_DP * density).toInt()
                layoutParams = LinearLayout.LayoutParams(iconPx, iconPx)
                contentDescription = label
                YaazhArtworkHelper.applyOccasionArtwork(this, iconRes)
            })
            addView(TextView(ctx).apply {
                text = label
                textSize = if (primary) 14f else 12f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(ctx.getColor(R.color.yaazh_antique_gold_bright))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = (6 * density).toInt() }
            })
        }
    }

    private fun applyPanchangamFieldVisibility() {
        val cfg = requireContext().config
        fun vis(visible: Boolean) = if (visible) View.VISIBLE else View.GONE
        binding.panchangamTithiBox.visibility = vis(cfg.panchangamFieldVisible(YAAZH_PANCH_SHOW_TITHI))
        binding.panchangamNakshatraBox.visibility = vis(cfg.panchangamFieldVisible(YAAZH_PANCH_SHOW_NAKSHATRA))
        binding.panchangamYogamBox.visibility = vis(cfg.panchangamFieldVisible(YAAZH_PANCH_SHOW_YOGAM))
        binding.panchangamKaranamBox.visibility = vis(cfg.panchangamFieldVisible(YAAZH_PANCH_SHOW_KARANAM))
        binding.panchangamSunBox.visibility = vis(cfg.panchangamFieldVisible(YAAZH_PANCH_SHOW_SUN))
        binding.panchangamRahuBox.visibility = vis(cfg.panchangamFieldVisible(YAAZH_PANCH_SHOW_RAHU))
        binding.panchangamYamaBox.visibility = vis(cfg.panchangamFieldVisible(YAAZH_PANCH_SHOW_YAMA))
        val kuligaiVis = vis(cfg.panchangamFieldVisible(YAAZH_PANCH_SHOW_KULIGAI))
        binding.panchangamKuligaiLabel.visibility = kuligaiVis
        binding.panchangamKuligaiRow.visibility = kuligaiVis
        binding.panchangamNallaNeramRow.visibility = vis(cfg.panchangamFieldVisible(YAAZH_PANCH_SHOW_NALLA))
        binding.panchangamGowriRow.visibility = vis(cfg.panchangamFieldVisible(YAAZH_PANCH_SHOW_GOWRI))
    }

    private fun renderLimbsSection(
        p: PanchangamInfo,
        palette: YaazhThemeHelper.HeritagePalette,
        tzId: String,
        use24h: Boolean,
    ) {
        val ctx = requireContext()
        YaazhArtworkHelper.applyCutoutIcon(binding.panchangamLimbsIcon, R.drawable.art_yaazh_sun)
        val tithiEnd = TamilFormatter.formatEpochTime(p.tithi.endEpochSeconds, tzId, use24h)
        val nakEnd = TamilFormatter.formatEpochTime(p.nakshatra.endEpochSeconds, tzId, use24h)
        val yogaEnd = TamilFormatter.formatEpochTime(p.yogam.endEpochSeconds, tzId, use24h)
        val karEnd = TamilFormatter.formatEpochTime(p.karanam.endEpochSeconds, tzId, use24h)

        binding.panchangamTithiLabel.text = YaazhLabels.pickCompact(ctx, "திதி", getString(R.string.yaazh_tithi))
        binding.panchangamTithiLabel.setTextColor(palette.accentColor)
        binding.panchangamTithiRow.setTextColor(palette.textColor)
        val tithiName = YaazhThemeHelper.formatBilingual(ctx, p.tithi.name)
        val pakshaName = YaazhThemeHelper.formatBilingual(ctx, p.paksha)
        binding.panchangamTithiRow.text = "$pakshaName - $tithiName ($tithiEnd)"

        val nakTitle = YaazhLabels.pickCompact(ctx, "நட்சத்திரம்", getString(R.string.yaazh_nakshatra))
        binding.panchangamNakshatraLabel.text = nakTitle
        binding.panchangamNakshatraLabel.setTextColor(palette.accentColor)
        binding.panchangamNakshatraRow.setTextColor(palette.textColor)
        val nakName = YaazhThemeHelper.formatBilingual(ctx, p.nakshatra.name)
        binding.panchangamNakshatraRow.text = "$nakName (P${p.nakshatraPadam}, $nakEnd)"

        binding.panchangamYogamLabel.text = YaazhLabels.pickCompact(ctx, "யோகம்", getString(R.string.yaazh_yogam))
        binding.panchangamYogamLabel.setTextColor(palette.accentColor)
        binding.panchangamYogamRow.setTextColor(palette.textColor)
        binding.panchangamYogamRow.text = "${YaazhThemeHelper.formatBilingual(ctx, p.yogam.name)} ($yogaEnd)"

        binding.panchangamKaranamLabel.text = YaazhLabels.pickCompact(ctx, "கரணம்", getString(R.string.yaazh_karanam))
        binding.panchangamKaranamLabel.setTextColor(palette.accentColor)
        binding.panchangamKaranamRow.setTextColor(palette.textColor)
        binding.panchangamKaranamRow.text = "${YaazhThemeHelper.formatBilingual(ctx, p.karanam.name)} ($karEnd)"

        val sunRasi = YaazhThemeHelper.formatBilingual(ctx, p.sunRasi)
        val moonRasi = YaazhThemeHelper.formatBilingual(ctx, p.moonRasi)
        val sunLbl = YaazhLabels.pickCompact(ctx, "சூரிய ராசி", "Sun")
        val moonLbl = YaazhLabels.pickCompact(ctx, "சந்திர ராசி", "Moon")
        binding.panchangamRasiRow.setTextColor(palette.mutedTextColor)
        binding.panchangamRasiRow.text = "$sunLbl: $sunRasi  |  $moonLbl: $moonRasi"
    }

    private fun renderTimingsSection(
        p: PanchangamInfo,
        palette: YaazhThemeHelper.HeritagePalette,
        use24h: Boolean,
    ) {
        val ctx = requireContext()
        val sunriseStr = TamilFormatter.formatMinutesOfDay(p.sunriseMinutes, use24h)
        val sunsetStr = TamilFormatter.formatMinutesOfDay(p.sunsetMinutes, use24h)
        val sunriseLbl = YaazhLabels.pickCompact(ctx, "சூரிய உதயம்", getString(R.string.yaazh_sunrise))
        val sunsetLbl = YaazhLabels.pickCompact(ctx, "சூரிய அஸ்தமனம்", getString(R.string.yaazh_sunset))
        YaazhArtworkHelper.applyCutoutIcon(binding.panchangamSunriseIcon, R.drawable.art_yaazh_sun)
        binding.panchangamSunriseLabel.text = sunriseLbl
        binding.panchangamSunriseLabel.setTextColor(palette.textColor)
        binding.panchangamSunriseValue.text = sunriseStr
        binding.panchangamSunriseValue.setTextColor(palette.textColor)
        binding.panchangamSunsetLabel.text = sunsetLbl
        binding.panchangamSunsetLabel.setTextColor(palette.textColor)
        binding.panchangamSunsetValue.text = sunsetStr
        binding.panchangamSunsetValue.setTextColor(palette.textColor)

        val nallaLabel = YaazhLabels.pickCompact(ctx, "நல்ல நேரம்", getString(R.string.yaazh_nalla_neram))
        val nallaM = TamilFormatter.formatWindow(p.nallaNeramMorning, use24h)
        val nallaE = TamilFormatter.formatWindow(p.nallaNeramEvening, use24h)
        binding.panchangamNallaNeramRow.setTextColor(palette.textColor)
        binding.panchangamNallaNeramRow.text = "$nallaLabel: $nallaM, $nallaE"

        val gowriLabel = YaazhLabels.pickCompact(ctx, "கௌரி நல்ல நேரம்", getString(R.string.yaazh_gowri_nalla_neram))
        val gowriM = TamilFormatter.formatWindow(p.gowriMorning, use24h)
        val gowriE = TamilFormatter.formatWindow(p.gowriEvening, use24h)
        binding.panchangamGowriRow.setTextColor(palette.textColor)
        binding.panchangamGowriRow.text = "$gowriLabel: $gowriM, $gowriE"

        val rahuLbl = YaazhLabels.pickCompact(ctx, "ராகு காலம்", getString(R.string.yaazh_rahu_kalam))
        binding.panchangamRahuLabel.text = rahuLbl
        binding.panchangamRahuLabel.setTextColor(palette.accentColor)
        binding.panchangamRahuRow.setTextColor(palette.textColor)
        binding.panchangamRahuRow.text = TamilFormatter.formatWindow(p.rahuKalam, use24h)

        val yamaLbl = YaazhLabels.pickCompact(ctx, "எமகண்டம்", getString(R.string.yaazh_yamagandam))
        binding.panchangamYamaLabel.text = yamaLbl
        binding.panchangamYamaLabel.setTextColor(palette.accentColor)
        binding.panchangamYamaRow.setTextColor(palette.textColor)
        binding.panchangamYamaRow.text = TamilFormatter.formatWindow(p.yamagandam, use24h)

        binding.panchangamKuligaiLabel.text = YaazhLabels.pickCompact(ctx, "குளிகை", getString(R.string.yaazh_kuligai))
        binding.panchangamKuligaiLabel.setTextColor(palette.mutedTextColor)
        binding.panchangamKuligaiRow.setTextColor(palette.textColor)
        binding.panchangamKuligaiRow.text = TamilFormatter.formatWindow(p.kuligai, use24h)

        val shoolamLbl = YaazhLabels.pickCompact(ctx, "சூலம்", getString(R.string.yaazh_shoolam))
        binding.panchangamShoolamRow.setTextColor(palette.mutedTextColor)
        binding.panchangamShoolamRow.text = "$shoolamLbl: ${YaazhThemeHelper.formatBilingual(ctx, p.shoolam)}"

        val chandraLbl = YaazhLabels.pickCompact(ctx, "சந்திராஷ்டமம்", getString(R.string.yaazh_chandrashtamam))
        binding.panchangamChandrashtamamRow.setTextColor(palette.mutedTextColor)
        binding.panchangamChandrashtamamRow.text =
            "$chandraLbl: ${YaazhThemeHelper.formatBilingual(ctx, p.chandrashtamamRasi)}"
    }

    private fun renderSpecialSection(info: TamilDayInfo, palette: YaazhThemeHelper.HeritagePalette) {
        val ctx = requireContext()
        binding.panchangamSpecialHeader.setTextColor(palette.headingColor)
        binding.panchangamSpecialHeader.text = YaazhLabels.pickCompact(
            ctx,
            "இன்றைய சிறப்பு",
            getString(R.string.yaazh_todays_special)
        )
        val specialObs = info.observances.firstOrNull { !it.isGovtHoliday && it.virathamType == null }
            ?: info.observances.firstOrNull()
        val specialRes = when {
            specialObs != null -> YaazhOccasionArtworkRegistry.resolve(specialObs).illustrationRes
            info.isSubhaMuhurtham -> YaazhOccasionArtworkRegistry.resolveMuhurtham(true).illustrationRes
            else -> null
        }
        if (specialRes != null) {
            YaazhArtworkHelper.applyOccasionArtwork(binding.panchangamSpecialIcon, specialRes)
        } else {
            YaazhArtworkHelper.applyCutoutIcon(binding.panchangamSpecialIcon, R.drawable.art_yaazh_peacock)
        }
        val lines = ArrayList<String>()
        if (info.isSubhaMuhurtham) {
            lines.add("✦ சுப முகூர்த்தம் (Subha Muhurtham): ${info.muhurthamNote}")
        }
        info.observances.forEach { obs ->
            val symbol = obs.virathamType?.badgeSymbol ?: "•"
            val govtTag = if (obs.isGovtHoliday) {
                " • ★ " + YaazhLabels.pickCompact(ctx, "அரசு விடுமுறை", "Govt Holiday")
            } else {
                ""
            }
            val title = YaazhThemeHelper.formatBilingual(ctx, obs.title)
            lines.add("$symbol $title$govtTag — ${obs.description.ta}")
        }
        binding.panchangamSpecialBody.setTextColor(palette.textColor)
        binding.panchangamSpecialBody.text = if (lines.isEmpty()) {
            "வழக்கமான சுப நாள் / Regular day"
        } else {
            lines.joinToString("\n")
        }
    }

    private fun loadDayEvents(info: TamilDayInfo, palette: YaazhThemeHelper.HeritagePalette) {
        val ctx = context ?: return
        val dayCode = info.dayCode
        val fromTS = Formatter.getDayStartTS(dayCode)
        val toTS = Formatter.getDayEndTS(dayCode)
        ctx.eventsHelper.getEvents(fromTS, toTS) { events ->
            ensureBackgroundThread {
                val db = YaazhDatabase.getInstance(ctx)
                val configs = db.virathamReminderDao().getAll().associateBy { it.typeKey }
                val overrides = db.virathamOccurrenceDao().getAll()
                    .associateBy { VirathamOccurrencePlanner.overrideKey(it.typeKey, it.dateCode) }
                activity?.runOnUiThread {
                    if (_binding != null && TamilFormatter.parseDayCode(info.dayCode) == currentDate) {
                        renderDaySection(info, palette, events, configs, overrides)
                    }
                }
            }
        }
    }

    @Suppress("CyclomaticComplexMethod")
    private fun renderHeroEventsLine(events: List<Event>) {
        val ctx = requireContext()
        val container = binding.panchangamHeroEventsContainer
        container.removeAllViews()
        val sorted = events.sortedBy { it.startTS }
        if (sorted.isEmpty()) {
            container.visibility = View.GONE
            return
        }
        val density = resources.displayMetrics.density
        sorted.take(MAX_HERO_EVENT_ROWS).forEach { event ->
            val timeStr = if (event.getIsAllDay()) {
                YaazhLabels.pickCompact(ctx, "முழு நாள்", "All day")
            } else {
                Formatter.getTimeFromTS(ctx, event.startTS)
            }
            val displayTitle = YaazhEventTitleFormatter.displayTitle(ctx, event)
            val categoryIconRes = YaazhEventCategoryIcons.iconResForType(event.yaazhEventType)
            val prefIconRes = YaazhEventIconPrefs.iconForTitle(ctx, event.title)
            val iconRes = when {
                categoryIconRes != 0 -> categoryIconRes
                prefIconRes != 0 -> prefIconRes
                else -> YaazhOccasionArtworkRegistry.resolveForEventOrNull(
                    event.title, event.importId
                )?.illustrationRes ?: R.drawable.art_yaazh_bell
            }
            val alertCount = YaazhEventCustomAlerts.getAlertOffsetsSec(ctx, event).size
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val hPad = (12 * density).toInt()
                val vPad = (7 * density).toInt()
                setPadding(hPad, vPad, hPad, vPad)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (5 * density).toInt() }
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(0xFFFFF6D6.toInt())
                    cornerRadius = 16f * density
                    setStroke((1.3f * density).toInt().coerceAtLeast(1), 0xFFD4A23E.toInt())
                }
                setOnClickListener {
                    Intent(ctx, getActivityToOpen(event.isTask())).apply {
                        putExtra(EVENT_ID, event.id)
                        putExtra(EVENT_OCCURRENCE_TS, event.startTS)
                        ctx.startActivity(this)
                    }
                }
                addView(ImageView(ctx).apply {
                    val iconPx = (YaazhDesignTokens.ICON_SIZE_SMALL_DP * density).toInt()
                    layoutParams = LinearLayout.LayoutParams(iconPx, iconPx)
                    contentDescription = displayTitle
                    YaazhArtworkHelper.applyPersonalCategoryArtwork(
                        this,
                        event.yaazhEventType,
                        event.title,
                        iconRes,
                        isDarkTheme = false
                    )
                })
                addView(TextView(ctx).apply {
                    val badge = if (alertCount > 0) "  •  🔔$alertCount" else ""
                    text = "$displayTitle · $timeStr$badge"
                    textSize = 13f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                    setTextColor(0xFF0A3E28.toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginStart = (7 * density).toInt() }
                })
            }
            container.addView(row)
        }
        val overflow = sorted.size - minOf(sorted.size, MAX_HERO_EVENT_ROWS)
        if (overflow > 0) {
            container.addView(TextView(ctx).apply {
                text = "+$overflow"
                textSize = 11f
                gravity = Gravity.CENTER
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(ctx.getColor(R.color.yaazh_antique_gold_soft))
            })
        }
        container.visibility = View.VISIBLE
    }

    private fun renderDaySection(
        info: TamilDayInfo,
        palette: YaazhThemeHelper.HeritagePalette,
        events: List<Event>,
        configs: Map<String, VirathamReminderEntity>,
        overrides: Map<String, VirathamOccurrenceEntity>,
    ) {
        val ctx = requireContext()
        YaazhThemeHelper.styleCard(binding.panchangamDayEventsCard, palette)
        binding.panchangamDayEventsHeader.text = YaazhLabels.pickCompact(
            ctx, "இந்த நாள் நிகழ்வுகள்", getString(R.string.yaazh_todays_events)
        )
        binding.panchangamDayEventsHeader.setTextColor(palette.headingColor)
        YaazhArtworkHelper.applyOccasionArtwork(binding.panchangamDayEventsIcon, R.drawable.art_yaazh_bell)
        binding.panchangamAddEventBtn.text = YaazhLabels.pickCompact(
            ctx, "+ புதிய நிகழ்வு சேர்", "+ " + getString(R.string.create_new_event)
        )
        val container = binding.panchangamDayEventsContainer
        container.removeAllViews()
        renderHeroEventsLine(events)
        val date = TamilFormatter.parseDayCode(info.dayCode) ?: currentDate
        val renderedReminders = renderVirathamReminderLines(info, palette, configs, overrides, date, container)
        val renderedEvents = renderDayEventRows(events, palette, container)
        val renderedAny = renderedReminders || renderedEvents
        binding.panchangamDayEventsEmpty.visibility = if (renderedAny) View.GONE else View.VISIBLE
        if (!renderedAny) {
            binding.panchangamDayEventsEmpty.text = YaazhLabels.pickCompact(
                ctx,
                "இந்த நாளில் நிகழ்வுகள் இல்லை. பஞ்சாங்கம் மட்டும் காட்டப்படுகிறது.",
                "No events on this date. Showing Panchangam only."
            )
            binding.panchangamDayEventsEmpty.setTextColor(palette.mutedTextColor)
        }
    }

    private fun renderVirathamReminderLines(
        info: TamilDayInfo,
        palette: YaazhThemeHelper.HeritagePalette,
        configs: Map<String, VirathamReminderEntity>,
        overrides: Map<String, VirathamOccurrenceEntity>,
        date: org.joda.time.LocalDate,
        container: LinearLayout,
    ): Boolean {
        val ctx = requireContext()
        var renderedAny = false
        info.observances.filter { it.virathamType != null }.forEach { obs ->
            val vType = obs.virathamType ?: return@forEach
            val config = configs[vType.key]
            val effective = VirathamOccurrencePlanner.isEnabledForDate(config, overrides, date)
            val hour = config?.hour ?: DEFAULT_REMINDER_HOUR
            val minute = config?.minute ?: DEFAULT_REMINDER_MINUTE
            val timeStr = "%02d:%02d".format(hour, minute)
            val tone = VirathamOccurrencePlanner.resolveToneId(config, overrides, date)
            val notes = VirathamOccurrencePlanner.resolveNotes(config, overrides, date)
            val stateLbl = if (effective) {
                YaazhLabels.pickCompact(ctx, "அறிவிப்பு உள்ளது", "Alert on")
            } else {
                YaazhLabels.pickCompact(ctx, "அறிவிப்பு இல்லை", "Alert off")
            }
            val baseLine = "🔔 ${YaazhThemeHelper.formatBilingual(ctx, obs.title)} • $timeStr • $tone • $stateLbl"
            val line = if (notes.isNotBlank()) "$baseLine • $notes" else baseLine
            container.addView(TextView(ctx).apply {
                text = line
                textSize = REMINDER_LINE_TEXT_SP
                setTextColor(palette.textColor)
                setPadding(ZERO_DIMENSION, REMINDER_LINE_PAD_DP, ZERO_DIMENSION, REMINDER_LINE_PAD_DP)
            })
            renderedAny = true
        }
        return renderedAny
    }

    private fun renderDayEventRows(
        events: List<Event>,
        palette: YaazhThemeHelper.HeritagePalette,
        container: LinearLayout,
    ): Boolean {
        events.sortedBy { it.startTS }.forEach { event ->
            container.addView(buildDayEventRow(event, palette))
        }
        return events.isNotEmpty()
    }

    private fun buildDayEventRow(
        event: Event,
        palette: YaazhThemeHelper.HeritagePalette,
    ): LinearLayout {
        val ctx = requireContext()
        val density = ctx.resources.displayMetrics.density
        val timeStr = if (event.getIsAllDay()) {
            YaazhLabels.pickCompact(ctx, "முழு நாள்", "All day")
        } else {
            val start = Formatter.getTimeFromTS(ctx, event.startTS)
            if (event.endTS > event.startTS) "$start – ${Formatter.getTimeFromTS(ctx, event.endTS)}" else start
        }
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val hPad = (10 * density).toInt()
            val vPad = (8 * density).toInt()
            setPadding(hPad, vPad, hPad, vPad)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (6 * density).toInt() }
            YaazhThemeHelper.styleElevatedBox(this, palette, MINI_BOX_CORNER_DP)
            setOnClickListener {
                Intent(ctx, getActivityToOpen(event.isTask())).apply {
                    putExtra(EVENT_ID, event.id)
                    putExtra(EVENT_OCCURRENCE_TS, event.startTS)
                    ctx.startActivity(this)
                }
            }
        }
        val fallbackIcon = YaazhEventCategoryIcons.iconResForType(event.yaazhEventType)
            .takeIf { it != 0 } ?: R.drawable.art_yaazh_bell
        val iconView = ImageView(ctx).apply {
            val size = (24 * density).toInt()
            layoutParams = LinearLayout.LayoutParams(size, size).apply { marginEnd = (10 * density).toInt() }
            val bmp = YaazhArtworkHelper.getPersonalEventBitmap(ctx, event.yaazhEventType, event.title, fallbackIcon)
            if (bmp != null) setImageBitmap(bmp) else setImageResource(fallbackIcon)
        }
        val textCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(ZERO_DIMENSION, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        textCol.addView(TextView(ctx).apply {
            text = YaazhEventTitleFormatter.displayTitle(ctx, event)
            textSize = EVENT_TITLE_TEXT_SP
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(palette.textColor)
        })
        val metaText = formatDayEventMeta(ctx, event, timeStr)
        textCol.addView(TextView(ctx).apply {
            text = metaText
            textSize = EVENT_TIME_TEXT_SP
            setTextColor(palette.headingColor)
        })
        row.addView(iconView)
        row.addView(textCol)
        return row
    }

    private fun formatDayEventMeta(ctx: Context, event: Event, timeStr: String): String {
        val alertCount = YaazhEventCustomAlerts.getAlertOffsetsSec(ctx, event).size
        val alertSuffix = if (alertCount > 0) " • 🔔 $alertCount" else ""
        return if (event.location.isNotBlank()) {
            "$timeStr • ${event.location.trim()}$alertSuffix"
        } else {
            "$timeStr$alertSuffix"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_DAY_CODE = "arg_day_code"
        private const val DEFAULT_REMINDER_HOUR = 6
        private const val DEFAULT_REMINDER_MINUTE = 0
        private const val REMINDER_LINE_TEXT_SP = 13f
        private const val REMINDER_LINE_PAD_DP = 4
        private const val EVENT_TIME_TEXT_SP = 12f
        private const val EVENT_TITLE_TEXT_SP = 14f
        private const val ZERO_DIMENSION = 0
        private const val MINI_BOX_CORNER_DP = 10f
        private const val CHIP_CORNER_DP = 18f
        private const val SPECIAL_CORNER_DP = 14f
        private const val SWIPE_MIN_DISTANCE_DP = 48f
        private const val SWIPE_MIN_VELOCITY_DP_PER_SEC = 120f
        private const val SWIPE_DOMINANCE_FACTOR = 2f
        private const val SWIPE_DEBOUNCE_MS = 350L
        private const val MAX_HERO_SPECIAL_ROWS = 3
        private const val MAX_HERO_EVENT_ROWS = 3
        private const val PAGE_TURN_OFFSET_DP = 36f
        private const val PAGE_TURN_DURATION_MS = 300L
    }
}
