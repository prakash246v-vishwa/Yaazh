package org.fossify.calendar.tamil.ui

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.DialogInterface
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.fossify.calendar.R
import org.fossify.calendar.databinding.FragmentYaazhFestivalsBinding
import org.fossify.calendar.databinding.ItemYaazhObservanceBinding
import org.fossify.calendar.databinding.ItemYaazhVirathamOccurrenceBinding
import org.fossify.calendar.databinding.ItemYaazhVirathamTypeBinding
import org.fossify.calendar.extensions.config
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.data.VirathamOccurrenceEntity
import org.fossify.calendar.tamil.data.VirathamReminderEntity
import org.fossify.calendar.tamil.data.YaazhDatabase
import org.fossify.calendar.tamil.reminders.NotificationTones
import org.fossify.calendar.tamil.reminders.VirathamAlarmScheduler
import org.fossify.calendar.tamil.reminders.VirathamOccurrencePlanner
import org.fossify.calendar.tamil.engine.PanchangamCalculator
import org.fossify.calendar.tamil.engine.TamilDateCalculator
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.engine.VirathamRulesEngine
import org.fossify.calendar.tamil.models.BilingualText
import org.fossify.calendar.tamil.models.CityLocation
import org.fossify.calendar.tamil.models.ObservanceCategory
import org.fossify.calendar.tamil.models.TamilConstants
import org.fossify.calendar.tamil.models.VirathamType
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.RadioItem
import org.joda.time.LocalDate

private object ObservanceRowsBuilder {
    private const val LAST_MONTH_DEC = 12
    private const val LAST_DAY_DEC = 31

    fun buildFestivals(
        ctx: Context,
        repo: TamilPackRepository,
        year: Int,
        city: CityLocation,
    ): List<FestivalsVirathamFragment.ObservanceRow> {
        return repo.getFestivalsForYear(year).mapNotNull { item ->
            val date = TamilFormatter.parseDayCode(item.dateCode) ?: return@mapNotNull null
            val td = TamilDateCalculator.computeTamilDate(date, city)
            val title = YaazhThemeHelper.formatBilingual(ctx, BilingualText(item.titleTa, item.titleEn))
            val cat = if (item.isGovtHoliday) ObservanceCategory.GOVT_HOLIDAY else ObservanceCategory.FESTIVAL
            val artwork = YaazhOccasionArtworkRegistry.resolveForDisplayRow(
                rawId = item.id,
                title = "${item.titleEn} ${item.titleTa}",
                category = cat,
                isGovtHoliday = item.isGovtHoliday
            )
            FestivalsVirathamFragment.ObservanceRow(
                date = date,
                badge = if (item.isGovtHoliday) "★" else "☀",
                title = title,
                dateSummary = "%02d-%02d-%04d • %s %d".format(
                    date.dayOfMonth,
                    date.monthOfYear,
                    date.year,
                    td.month.ta,
                    td.dayOfMonth
                ),
                description = "${item.descriptionTa} (${item.descriptionEn})",
                artwork = artwork,
                tamilMonthIndex = td.monthIndex
            )
        }
    }

    fun buildVirathams(
        ctx: Context,
        year: Int,
        city: CityLocation,
    ): List<FestivalsVirathamFragment.ObservanceRow> {
        val rows = ArrayList<FestivalsVirathamFragment.ObservanceRow>()
        var date = LocalDate(year, 1, 1)
        val end = LocalDate(year, LAST_MONTH_DEC, LAST_DAY_DEC)
        while (!date.isAfter(end)) {
            val td = TamilDateCalculator.computeTamilDate(date, city)
            val pan = PanchangamCalculator.computePanchangam(date, city)
            VirathamRulesEngine.detectObservances(td, pan)
                .filter { it.category == ObservanceCategory.VIRATHAM && it.virathamType != null }
                .forEach { item ->
                    val vType = item.virathamType!!
                    val artwork = YaazhOccasionArtworkRegistry.resolve(item)
                    rows.add(
                        FestivalsVirathamFragment.ObservanceRow(
                            date = date,
                            badge = vType.badgeSymbol,
                            title = YaazhThemeHelper.formatBilingual(ctx, item.title),
                            dateSummary = "%02d-%02d-%04d • %s %d • %s".format(
                                date.dayOfMonth,
                                date.monthOfYear,
                                date.year,
                                td.month.ta,
                                td.dayOfMonth,
                                td.weekdayShort.ta
                            ),
                            description = item.description.ta,
                            artwork = artwork,
                            tamilMonthIndex = td.monthIndex,
                            virathamTypeKey = vType.key
                        )
                    )
                }
            date = date.plusDays(1)
        }
        return rows
    }

    fun buildMuhurthams(
        repo: TamilPackRepository,
        year: Int,
        city: CityLocation,
    ): List<FestivalsVirathamFragment.ObservanceRow> {
        return repo.getMuhurthamsForYear(year).mapNotNull { item ->
            val date = TamilFormatter.parseDayCode(item.dateCode) ?: return@mapNotNull null
            val td = TamilDateCalculator.computeTamilDate(date, city)
            val artwork = YaazhOccasionArtworkRegistry.resolveMuhurtham(item.isPreferred)
            FestivalsVirathamFragment.ObservanceRow(
                date = date,
                badge = if (item.isPreferred) "✦" else "✧",
                title = "${item.noteTa} (${item.noteEn})",
                dateSummary = "%02d-%02d-%04d • %s %d • %s".format(
                    date.dayOfMonth,
                    date.monthOfYear,
                    date.year,
                    td.month.ta,
                    td.dayOfMonth,
                    td.weekday.ta
                ),
                description = "${td.tamilYear.ta} • ${item.paksha}",
                artwork = artwork,
                tamilMonthIndex = td.monthIndex,
                isPreferred = item.isPreferred
            )
        }
    }
}

@Suppress("TooManyFunctions")
class FestivalsVirathamFragment : Fragment() {
    data class ObservanceRow(
        val date: LocalDate,
        val badge: String,
        val title: String,
        val dateSummary: String,
        val description: String,
        val artwork: OccasionArtwork,
        val tamilMonthIndex: Int = -1,
        val isPreferred: Boolean = false,
        val virathamTypeKey: String? = null,
    )

    data class VirathamTypeRow(
        val type: VirathamType,
        val artwork: OccasionArtwork,
        val config: VirathamReminderEntity,
        val nextText: String,
        val countText: String,
    )

    private var _binding: FragmentYaazhFestivalsBinding? = null
    private val binding get() = _binding!!
    private var selectedYear = LocalDate.now().year.coerceIn(MIN_SUPPORTED_YEAR, MAX_SUPPORTED_YEAR)
    private var activeTab = TAB_FESTIVALS
    private var searchQuery = ""
    private var selectedTamilMonthFilter = -1
    private var preferredOnlyFilter = false
    private var showFullList = false
    private var cachedRows: List<ObservanceRow> = emptyList()
    private var selectedVirathamTypeKey: String? = null
    private var cachedConfigs: Map<String, VirathamReminderEntity> = emptyMap()
    private var cachedOverrides: Map<String, VirathamOccurrenceEntity> = emptyMap()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentYaazhFestivalsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        arguments?.getString(ARG_VIRATHAM_TYPE)?.let { typeKey ->
            activeTab = TAB_VIRATHAM
            selectedVirathamTypeKey = typeKey
        }
        binding.festivalsRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.virathamDetailBackBtn.setOnClickListener {
            selectedVirathamTypeKey = null
            applyFilterAndRender()
        }
        binding.virathamTimeBtn.setOnClickListener {
            selectedVirathamTypeKey?.let { showTimePicker(it) }
        }
        binding.virathamToneBtn.setOnClickListener {
            selectedVirathamTypeKey?.let { showTypeTonePicker(it) }
        }
        binding.virathamSaveNotesBtn.setOnClickListener { saveTypeNotes() }
        binding.festivalsBackBtn.setOnClickListener {
            (activity as? org.fossify.calendar.activities.MainActivity)?.returnToMonthlyView()
        }
        binding.festivalsYearBtn.text = selectedYear.toString()
        binding.festivalsYearBtn.setOnClickListener { showYearPicker() }
        binding.tabFestivals.setOnClickListener {
            activeTab = TAB_FESTIVALS
            showFullList = false
            loadData()
        }
        binding.tabViratham.setOnClickListener {
            activeTab = TAB_VIRATHAM
            showFullList = false
            loadData()
        }
        binding.tabMuhurtham.setOnClickListener {
            activeTab = TAB_MUHURTHAM
            showFullList = false
            loadData()
        }
        binding.muhurthamMonthFilterBtn.setOnClickListener { showTamilMonthFilterDialog() }
        binding.muhurthamPreferredFilterBtn.setOnClickListener {
            preferredOnlyFilter = !preferredOnlyFilter
            applyFilterAndRender()
        }
        binding.festivalsViewFullBtn.setOnClickListener {
            showFullList = !showFullList
            applyFilterAndRender()
        }
        binding.festivalsSearchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim().orEmpty()
                applyFilterAndRender()
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun showYearPicker() {
        val act = activity ?: return
        val items = SUPPORTED_YEARS.mapIndexed { idx, y -> RadioItem(idx, y.toString(), y) } as ArrayList<RadioItem>
        RadioGroupDialog(act, items, SUPPORTED_YEARS.indexOf(selectedYear).coerceAtLeast(0)) { chosen ->
            val yr = chosen as? Int ?: return@RadioGroupDialog
            selectedYear = yr
            binding.festivalsYearBtn.text = yr.toString()
            loadData()
        }
    }

    private fun showTamilMonthFilterDialog() {
        val act = activity ?: return
        val items = ArrayList<RadioItem>().apply {
            add(RadioItem(-1, getString(R.string.yaazh_muhurtham_filter_all), -1))
            TamilConstants.TAMIL_MONTHS.forEachIndexed { idx, m ->
                add(RadioItem(idx, "${m.ta} (${m.en})", idx))
            }
        }
        RadioGroupDialog(act, items, selectedTamilMonthFilter + 1) { chosen ->
            selectedTamilMonthFilter = chosen as? Int ?: -1
            applyFilterAndRender()
        }
    }

    private fun loadData() {
        val ctx = context ?: return
        val palette = YaazhThemeHelper.getPalette(ctx)
        YaazhArtworkHelper.applyWallpaperBackground(binding.festivalsRoot, palette)
        binding.festivalsHeaderBar.setBackgroundColor(palette.backgroundColor)
        val festTitle = YaazhLabels.pickCompact(
            ctx,
            "பண்டிகைகள் & விரதங்கள்",
            getString(R.string.yaazh_nav_festivals)
        )
        binding.festivalsTitle.text = festTitle
        binding.festivalsTitle.setTextColor(palette.textColor)
        binding.festivalsBackBtn.setColorFilter(palette.textColor)
        binding.tabFestivals.text = YaazhLabels.pickCompact(ctx, "பண்டிகைகள்", "Festivals")
        binding.tabViratham.text = YaazhLabels.pickCompact(ctx, "விரதங்கள்", "Viratham")
        binding.tabMuhurtham.text = YaazhLabels.pickCompact(ctx, "முகூர்த்தம்", "Muhurtham")
        binding.festivalsSearchInput.hint = YaazhLabels.pickCompact(
            ctx,
            "பண்டிகை, விரதம் தேடு...",
            "Search festival, Viratham or Tamil month..."
        )
        YaazhThemeHelper.styleCard(binding.festivalsSearchInput, palette, SEARCH_INPUT_CORNER_DP)
        binding.festivalsSearchInput.setTextColor(palette.textColor)
        binding.festivalsSearchInput.setHintTextColor(palette.mutedTextColor)
        listOf(binding.tabFestivals, binding.tabViratham, binding.tabMuhurtham).forEachIndexed { idx, btn ->
            if (idx == activeTab) {
                YaazhThemeHelper.stylePill(btn, palette, TAB_PILL_CORNER_DP)
                btn.setTextColor(palette.pillTextColor)
            } else {
                YaazhThemeHelper.styleCard(btn, palette, TAB_PILL_CORNER_DP)
                btn.setTextColor(palette.textColor)
            }
        }
        YaazhThemeHelper.styleCard(binding.festivalsYearBtn, palette, TAB_PILL_CORNER_DP)
        binding.festivalsYearBtn.setTextColor(palette.headingColor)
        if (activeTab == TAB_MUHURTHAM) binding.muhurthamFilterBar.beVisible() else binding.muhurthamFilterBar.beGone()

        val yearToLoad = selectedYear
        val tabToLoad = activeTab
        val city = CityRepository.getSelectedCity(ctx)
        ensureBackgroundThread {
            val repo = TamilPackRepository(ctx)
            repo.ensureSeeded()
            val rows = when (tabToLoad) {
                TAB_FESTIVALS -> ObservanceRowsBuilder.buildFestivals(ctx, repo, yearToLoad, city)
                TAB_VIRATHAM -> ObservanceRowsBuilder.buildVirathams(ctx, yearToLoad, city)
                else -> ObservanceRowsBuilder.buildMuhurthams(repo, yearToLoad, city)
            }
            var configs: Map<String, VirathamReminderEntity> = emptyMap()
            var overrides: Map<String, VirathamOccurrenceEntity> = emptyMap()
            if (tabToLoad == TAB_VIRATHAM) {
                val db = YaazhDatabase.getInstance(ctx)
                configs = db.virathamReminderDao().getAll().associateBy { it.typeKey }
                overrides = db.virathamOccurrenceDao().getAll()
                    .associateBy { VirathamOccurrencePlanner.overrideKey(it.typeKey, it.dateCode) }
            }
            val finalConfigs = configs
            val finalOverrides = overrides
            activity?.runOnUiThread {
                if (_binding != null) {
                    cachedRows = rows
                    if (tabToLoad == TAB_VIRATHAM) {
                        cachedConfigs = finalConfigs
                        cachedOverrides = finalOverrides
                    }
                    applyFilterAndRender()
                }
            }
        }
    }

    private fun applyFilterAndRender() {
        val ctx = context ?: return
        val palette = YaazhThemeHelper.getPalette(ctx)
        if (activeTab == TAB_VIRATHAM) {
            renderVirathamList(palette, searchQuery.lowercase())
            return
        }
        binding.virathamDetailBar.beGone()
        binding.muhurthamMonthFilterBtn.text = selectedTamilMonthFilter
            .takeIf { it in 0 until TamilConstants.MONTHS_IN_YEAR }
            ?.let { TamilConstants.TAMIL_MONTHS[it].ta }
            ?: getString(R.string.yaazh_muhurtham_filter_all)
        binding.muhurthamPreferredFilterBtn.text = if (preferredOnlyFilter) {
            "★ ${getString(R.string.yaazh_muhurtham_filter_preferred)}"
        } else {
            getString(R.string.yaazh_muhurtham_filter_preferred)
        }

        val q = searchQuery.lowercase()
        val filtered = cachedRows.filter { row -> rowMatchesFilter(row, q) }
        val collapsed = !showFullList && q.isEmpty() && filtered.size > COLLAPSED_LIMIT
        val displayList = if (collapsed) filtered.take(COLLAPSED_LIMIT) else filtered
        if (collapsed) {
            val viewFullLbl = YaazhLabels.pickCompact(ctx, "முழு பட்டியலை பார்க்க", "View full list")
            binding.festivalsViewFullBtn.text = "$viewFullLbl (${filtered.size}) →"
            YaazhThemeHelper.stylePill(binding.festivalsViewFullBtn, palette, TAB_PILL_CORNER_DP)
            binding.festivalsViewFullBtn.setTextColor(palette.pillTextColor)
            binding.festivalsViewFullBtn.beVisible()
        } else {
            binding.festivalsViewFullBtn.beGone()
        }

        binding.festivalsRecycler.adapter = ObservanceAdapter(
            items = displayList,
            palette = palette,
            onCardClick = { row ->
                activity?.let { act -> OccasionDetailDialogHelper.show(act, row, palette) }
            },
            onAddClick = { row ->
                activity?.let { act ->
                    YaazhThemeHelper.addObservanceToPersonalCalendar(act, row.date, row.title, row.description)
                }
            }
        )
    }

    private fun configFor(typeKey: String): VirathamReminderEntity {
        return cachedConfigs[typeKey] ?: VirathamReminderEntity(typeKey)
    }

    private fun toneLabel(ctx: Context, toneId: String): String {
        return when (NotificationTones.normalize(toneId)) {
            NotificationTones.TONE_SILENT -> YaazhLabels.pickCompact(ctx, "அமைதி", "Silent")
            NotificationTones.TONE_VIBRATE_ONLY -> YaazhLabels.pickCompact(ctx, "அதிர்வு மட்டும்", "Vibrate only")
            NotificationTones.TONE_ALARM -> YaazhLabels.pickCompact(ctx, "அலாரம் ஒலி", "Alarm tone")
            else -> YaazhLabels.pickCompact(ctx, "இயல்பு ஒலி", "Default tone")
        }
    }

    private fun renderVirathamList(palette: YaazhThemeHelper.HeritagePalette, query: String) {
        val ctx = context ?: return
        binding.festivalsViewFullBtn.beGone()
        val selectedKey = selectedVirathamTypeKey
        if (selectedKey == null) {
            binding.virathamDetailBar.beGone()
            val typeRows = buildVirathamTypeRows().filter { row ->
                query.isEmpty() || YaazhThemeHelper.formatBilingual(ctx, row.type.title).lowercase().contains(query) ||
                    row.type.key.contains(query)
            }
            binding.festivalsRecycler.adapter = VirathamTypeAdapter(
                items = typeRows,
                palette = palette,
                onClick = { typeKey ->
                    selectedVirathamTypeKey = typeKey
                    applyFilterAndRender()
                    binding.festivalsRecycler.scrollToPosition(0)
                },
                onToggle = { typeKey, checked -> applyAllToggle(typeKey, checked) }
            )
            return
        }
        binding.virathamDetailBar.beVisible()
        configureDetailBar(palette, selectedKey)
        val occurrenceRows = cachedRows
            .filter { it.virathamTypeKey == selectedKey }
            .filter { row ->
                query.isEmpty() || row.title.lowercase().contains(query) ||
                    row.dateSummary.lowercase().contains(query)
            }
            .sortedBy { it.date }
        binding.festivalsRecycler.adapter = VirathamOccurrenceAdapter(
            items = occurrenceRows,
            configs = cachedConfigs,
            overrides = cachedOverrides,
            palette = palette,
            callbacks = VirathamOccurrenceCallbacks(
                onOpenDay = { row ->
                    (activity as? org.fossify.calendar.activities.MainActivity)?.openPanchangamForDay(row.date)
                },
                onToggle = { row, checked -> onOccurrenceToggle(row, checked) },
                onEdit = { row -> showOccurrenceEditor(row) },
                onAdd = { row ->
                    activity?.let { act ->
                        YaazhThemeHelper.addObservanceToPersonalCalendar(act, row.date, row.title, row.description)
                    }
                }
            )
        )
    }

    private fun buildVirathamTypeRows(): List<VirathamTypeRow> {
        val ctx = context ?: return emptyList()
        val today = LocalDate.now()
        val city = CityRepository.getSelectedCity(ctx)
        val grouped = cachedRows.filter { it.virathamTypeKey != null }.groupBy { it.virathamTypeKey }
        val nextUpcomingMap = if (selectedYear == today.year) {
            findCrossYearNextVirathamDates(city, today)
        } else {
            emptyMap()
        }
        return VirathamType.entries.map { type ->
            val rowsForType = grouped[type.key].orEmpty().sortedBy { it.date }
            val config = configFor(type.key)
            val dates = rowsForType.map { it.date }
            val enabledCount = VirathamOccurrencePlanner.enabledCount(config, cachedOverrides, dates)
            val nextEnabledRow = rowsForType.firstOrNull { row ->
                !row.date.isBefore(today) &&
                    VirathamOccurrencePlanner.isEnabledForDate(config, cachedOverrides, row.date)
            }
            val nextAnyRow = rowsForType.firstOrNull { row -> !row.date.isBefore(today) }
            val nextSummary = nextEnabledRow?.dateSummary
                ?: nextAnyRow?.dateSummary
                ?: nextUpcomingMap[type.key]?.let { d ->
                    val td = TamilDateCalculator.computeTamilDate(d, city)
                    val dateStr = "%02d-%02d-%04d".format(d.dayOfMonth, d.monthOfYear, d.year)
                    val wd = YaazhLabels.pickCompact(ctx, td.weekdayShort.ta, td.weekdayShort.en)
                    val tm = YaazhLabels.pickCompact(ctx, td.month.ta, td.month.en)
                    "$dateStr • $tm ${td.dayOfMonth} • $wd"
                }
            val nextText = if (nextSummary != null) {
                YaazhLabels.pickCompact(ctx, "அடுத்தது: ", "Next: ") + nextSummary
            } else {
                YaazhLabels.pickCompact(ctx, "இந்த ஆண்டில் மேலும் இல்லை", "No remaining dates in $selectedYear")
            }
            val countText = YaazhLabels.pickCompact(
                ctx,
                "$enabledCount/${dates.size} இயக்கப்பட்டது • $selectedYear",
                "$enabledCount/${dates.size} enabled • $selectedYear"
            )
            VirathamTypeRow(
                type = type,
                artwork = YaazhOccasionArtworkRegistry.resolveVirathamType(type.key)
                    ?: YaazhOccasionArtworkRegistry.fallbackForCategory(ObservanceCategory.VIRATHAM),
                config = config,
                nextText = nextText,
                countText = countText
            )
        }
    }

    private fun findCrossYearNextVirathamDates(
        city: org.fossify.calendar.tamil.models.CityLocation,
        today: LocalDate,
    ): Map<String, LocalDate> {
        val result = HashMap<String, LocalDate>()
        val targetCount = VirathamType.entries.size
        for (offset in 0..CROSS_YEAR_LOOKAHEAD_DAYS) {
            if (result.size >= targetCount) break
            val candidate = today.plusDays(offset)
            val td = TamilDateCalculator.computeTamilDate(candidate, city)
            val pan = PanchangamCalculator.computePanchangam(candidate, city)
            VirathamRulesEngine.detectObservances(td, pan)
                .mapNotNull { it.virathamType?.key }
                .forEach { key -> result.putIfAbsent(key, candidate) }
        }
        return result
    }

    private fun configureDetailBar(palette: YaazhThemeHelper.HeritagePalette, typeKey: String) {
        val ctx = context ?: return
        val config = configFor(typeKey)
        val type = VirathamType.entries.firstOrNull { it.key == typeKey } ?: return
        YaazhThemeHelper.styleCard(binding.virathamDetailBar, palette)
        binding.virathamDetailTitle.text = YaazhThemeHelper.formatBilingual(ctx, type.title)
        binding.virathamDetailTitle.setTextColor(palette.textColor)
        binding.virathamDetailBackBtn.setTextColor(palette.headingColor)
        binding.virathamAllLabel.text = YaazhLabels.pickCompact(ctx, "அனைத்தும்", "All")
        binding.virathamAllLabel.setTextColor(palette.textColor)
        binding.virathamEveLabel.text = YaazhLabels.pickCompact(ctx, "முதல் நாள் அறிவிப்பு", "Eve reminder")
        binding.virathamEveLabel.setTextColor(palette.textColor)
        binding.virathamAllSwitch.setOnCheckedChangeListener(null)
        binding.virathamAllSwitch.isChecked = config.enabled
        binding.virathamAllSwitch.setOnCheckedChangeListener { _, checked -> applyAllToggle(typeKey, checked) }
        binding.virathamEveSwitch.setOnCheckedChangeListener(null)
        binding.virathamEveSwitch.isChecked = config.eveReminder
        binding.virathamEveSwitch.setOnCheckedChangeListener { _, checked ->
            updateConfig(config.copy(eveReminder = checked))
        }
        val timeStr = "%02d:%02d".format(config.hour, config.minute)
        binding.virathamTimeBtn.text = "🕕 $timeStr"
        binding.virathamTimeBtn.setTextColor(ctx.getColor(R.color.yaazh_emerald_dark))
        binding.virathamToneBtn.text = "🔔 " + toneLabel(ctx, config.toneId)
        binding.virathamToneBtn.setTextColor(ctx.getColor(R.color.yaazh_emerald_dark))
        if (!binding.virathamNotesInput.hasFocus()) {
            if (binding.virathamNotesInput.text.toString() != config.notes) {
                binding.virathamNotesInput.setText(config.notes)
            }
        }
        binding.virathamNotesInput.setTextColor(palette.textColor)
        binding.virathamNotesInput.setHintTextColor(palette.mutedTextColor)
        binding.virathamSaveNotesBtn.text = YaazhLabels.pickCompact(ctx, "சேமி", "Save")
        binding.virathamSaveNotesBtn.setTextColor(ctx.getColor(R.color.yaazh_emerald_dark))
    }

    private fun updateConfig(updated: VirathamReminderEntity) {
        val ctx = context?.applicationContext ?: return
        ensureBackgroundThread {
            YaazhDatabase.getInstance(ctx).virathamReminderDao().upsert(updated)
            VirathamAlarmScheduler.rescheduleAll(ctx)
            activity?.runOnUiThread {
                if (_binding != null) {
                    cachedConfigs = cachedConfigs + (updated.typeKey to updated)
                    applyFilterAndRender()
                }
            }
        }
    }

    private fun applyAllToggle(typeKey: String, checked: Boolean) {
        val updated = configFor(typeKey).copy(enabled = checked)
        val ctx = context?.applicationContext ?: return
        ensureBackgroundThread {
            val db = YaazhDatabase.getInstance(ctx)
            db.virathamReminderDao().upsert(updated)
            db.virathamOccurrenceDao().deleteByType(typeKey)
            VirathamAlarmScheduler.rescheduleAll(ctx)
            activity?.runOnUiThread {
                if (_binding != null) {
                    cachedConfigs = cachedConfigs + (typeKey to updated)
                    cachedOverrides = cachedOverrides.filterValues { it.typeKey != typeKey }
                    applyFilterAndRender()
                }
            }
        }
    }

    private fun onOccurrenceToggle(row: ObservanceRow, checked: Boolean) {
        val typeKey = row.virathamTypeKey ?: return
        val dateCode = VirathamOccurrencePlanner.dateCode(row.date)
        val key = VirathamOccurrencePlanner.overrideKey(typeKey, dateCode)
        val existing = cachedOverrides[key]
        val entity = VirathamOccurrenceEntity(
            typeKey = typeKey,
            dateCode = dateCode,
            enabled = checked,
            toneId = existing?.toneId.orEmpty(),
            notes = existing?.notes.orEmpty()
        )
        val ctx = context?.applicationContext ?: return
        ensureBackgroundThread {
            YaazhDatabase.getInstance(ctx).virathamOccurrenceDao().upsert(entity)
            VirathamAlarmScheduler.rescheduleAll(ctx)
            activity?.runOnUiThread {
                if (_binding != null) {
                    cachedOverrides = cachedOverrides + (key to entity)
                    applyFilterAndRender()
                }
            }
        }
    }

    private fun showOccurrenceEditor(row: ObservanceRow) {
        val act = activity ?: return
        val typeKey = row.virathamTypeKey ?: return
        val palette = YaazhThemeHelper.getPalette(act)
        val config = configFor(typeKey)
        val dateCode = VirathamOccurrencePlanner.dateCode(row.date)
        val existing = cachedOverrides[VirathamOccurrencePlanner.overrideKey(typeKey, dateCode)]
        val density = act.resources.displayMetrics.density
        val pad = (OCCURRENCE_EDITOR_PAD_DP * density).toInt()
        val root = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(palette.cardColor)
        }
        val notesInput = EditText(act).apply {
            hint = act.getString(R.string.yaazh_viratham_notes_hint)
            setText(existing?.notes.orEmpty())
            setTextColor(palette.textColor)
            setHintTextColor(palette.mutedTextColor)
        }
        root.addView(notesInput)
        val toneGroup = RadioGroup(act)
        val currentTone = NotificationTones.normalize(existing?.toneId?.takeIf { it.isNotBlank() } ?: config.toneId)
        NotificationTones.TONE_IDS.forEachIndexed { idx, toneId ->
            toneGroup.addView(
                RadioButton(act).apply {
                    id = idx
                    text = toneLabel(act, toneId)
                    setTextColor(palette.textColor)
                    isChecked = toneId == currentTone
                }
            )
        }
        root.addView(toneGroup)
        val effective = VirathamOccurrencePlanner.isEnabledForDate(config, cachedOverrides, row.date)
        val dialog = AlertDialog.Builder(act)
            .setTitle(row.dateSummary)
            .setView(root)
            .setPositiveButton(act.getString(R.string.yaazh_save)) { _, _ ->
                val chosenTone = NotificationTones.TONE_IDS.getOrElse(toneGroup.checkedRadioButtonId.coerceAtLeast(0)) {
                    NotificationTones.TONE_DEFAULT
                }
                val entity = VirathamOccurrenceEntity(
                    typeKey = typeKey,
                    dateCode = dateCode,
                    enabled = effective,
                    toneId = chosenTone,
                    notes = notesInput.text.toString().trim()
                )
                val appCtx = act.applicationContext
                ensureBackgroundThread {
                    YaazhDatabase.getInstance(appCtx).virathamOccurrenceDao().upsert(entity)
                    VirathamAlarmScheduler.rescheduleAll(appCtx)
                    act.runOnUiThread {
                        if (_binding != null) {
                            cachedOverrides = cachedOverrides + (entity.typeKey + "|" + entity.dateCode to entity)
                            applyFilterAndRender()
                        }
                    }
                }
            }
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(palette.cardColor))
        dialog.show()
        dialog.getButton(DialogInterface.BUTTON_POSITIVE)?.setTextColor(palette.headingColor)
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE)?.setTextColor(palette.mutedTextColor)
    }

    private fun showTimePicker(typeKey: String) {
        val act = activity ?: return
        val config = configFor(typeKey)
        TimePickerDialog(act, { _, hour, minute ->
            updateConfig(config.copy(hour = hour, minute = minute))
        }, config.hour, config.minute, act.config.use24HourFormat).show()
    }

    private fun showTypeTonePicker(typeKey: String) {
        val act = activity ?: return
        val config = configFor(typeKey)
        val items = ArrayList<RadioItem>()
        NotificationTones.TONE_IDS.forEachIndexed { idx, toneId ->
            items.add(RadioItem(idx, toneLabel(act, toneId), toneId))
        }
        val selectedIdx = NotificationTones.TONE_IDS.indexOf(NotificationTones.normalize(config.toneId))
        RadioGroupDialog(act, items, selectedIdx) { chosen ->
            val toneId = chosen as? String ?: return@RadioGroupDialog
            updateConfig(config.copy(toneId = toneId))
        }
    }

    private fun saveTypeNotes() {
        val typeKey = selectedVirathamTypeKey ?: return
        val notes = binding.virathamNotesInput.text.toString().trim()
        updateConfig(configFor(typeKey).copy(notes = notes))
        val ctx = context ?: return
        ctx.toast(YaazhLabels.pickCompact(ctx, "குறிப்பு சேமித்தது", "Notes saved"))
    }

    private fun rowMatchesFilter(row: ObservanceRow, query: String): Boolean {
        val matchQuery = query.isEmpty() ||
            row.title.lowercase().contains(query) ||
            row.dateSummary.lowercase().contains(query)
        val matchMonth = activeTab != TAB_MUHURTHAM ||
            selectedTamilMonthFilter < 0 ||
            row.tamilMonthIndex == selectedTamilMonthFilter
        val matchPreferred = activeTab != TAB_MUHURTHAM || !preferredOnlyFilter || row.isPreferred
        return matchQuery && matchMonth && matchPreferred
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class ObservanceAdapter(
        private val items: List<ObservanceRow>,
        private val palette: YaazhThemeHelper.HeritagePalette,
        private val onCardClick: (ObservanceRow) -> Unit,
        private val onAddClick: (ObservanceRow) -> Unit,
    ) : RecyclerView.Adapter<ObservanceAdapter.Holder>() {
        class Holder(val binding: ItemYaazhObservanceBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = ItemYaazhObservanceBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return Holder(binding)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val row = items[position]
            val b = holder.binding
            YaazhThemeHelper.styleCard(b.observanceCard, palette)
            YaazhArtworkHelper.applyOccasionArtwork(b.observanceIcon, row.artwork.illustrationRes)
            b.observanceBadge.text = row.badge
            b.observanceTitle.text = row.title
            b.observanceTitle.setTextColor(palette.textColor)
            b.observanceDates.text = row.dateSummary
            b.observanceDates.setTextColor(palette.headingColor)
            b.observanceDesc.text = row.description
            b.observanceDesc.setTextColor(palette.mutedTextColor)
            b.observanceAddBtn.setTextColor(palette.accentColor)
            b.observanceAddBtn.contentDescription = b.root.context.getString(R.string.yaazh_add_to_calendar)
            b.observanceAddBtn.setOnClickListener { onAddClick(row) }
            b.root.setOnClickListener { onCardClick(row) }
        }

        override fun getItemCount(): Int = items.size
    }

    private class VirathamTypeAdapter(
        private val items: List<VirathamTypeRow>,
        private val palette: YaazhThemeHelper.HeritagePalette,
        private val onClick: (String) -> Unit,
        private val onToggle: (String, Boolean) -> Unit,
    ) : RecyclerView.Adapter<VirathamTypeAdapter.Holder>() {
        class Holder(val binding: ItemYaazhVirathamTypeBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = ItemYaazhVirathamTypeBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return Holder(binding)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val row = items[position]
            val b = holder.binding
            val ctx = b.root.context
            YaazhThemeHelper.styleCard(b.virathamTypeCard, palette)
            YaazhArtworkHelper.applyOccasionArtwork(b.virathamTypeIcon, row.artwork.illustrationRes)
            b.virathamTypeTitle.text = YaazhThemeHelper.formatBilingual(ctx, row.type.title)
            b.virathamTypeTitle.setTextColor(palette.textColor)
            b.virathamTypeNext.text = row.nextText
            b.virathamTypeNext.setTextColor(palette.headingColor)
            b.virathamTypeCount.text = row.countText
            b.virathamTypeCount.setTextColor(palette.mutedTextColor)
            b.virathamTypeSwitch.setOnCheckedChangeListener(null)
            b.virathamTypeSwitch.isChecked = row.config.enabled
            b.virathamTypeSwitch.setOnCheckedChangeListener { _, checked ->
                onToggle(row.type.key, checked)
            }
            b.root.setOnClickListener { onClick(row.type.key) }
        }

        override fun getItemCount(): Int = items.size
    }

    private data class VirathamOccurrenceCallbacks(
        val onOpenDay: (ObservanceRow) -> Unit,
        val onToggle: (ObservanceRow, Boolean) -> Unit,
        val onEdit: (ObservanceRow) -> Unit,
        val onAdd: (ObservanceRow) -> Unit,
    )

    private class VirathamOccurrenceAdapter(
        private val items: List<ObservanceRow>,
        private val configs: Map<String, VirathamReminderEntity>,
        private val overrides: Map<String, VirathamOccurrenceEntity>,
        private val palette: YaazhThemeHelper.HeritagePalette,
        private val callbacks: VirathamOccurrenceCallbacks,
    ) : RecyclerView.Adapter<VirathamOccurrenceAdapter.Holder>() {
        class Holder(val binding: ItemYaazhVirathamOccurrenceBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = ItemYaazhVirathamOccurrenceBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return Holder(binding)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val row = items[position]
            val b = holder.binding
            val ctx = b.root.context
            val typeKey = row.virathamTypeKey.orEmpty()
            val config = configs[typeKey] ?: VirathamReminderEntity(typeKey)
            YaazhThemeHelper.styleCard(b.virathamOccurrenceCard, palette)
            YaazhArtworkHelper.applyOccasionArtwork(b.virathamOccurrenceIcon, row.artwork.illustrationRes)
            b.virathamOccurrenceTitle.text = row.title
            b.virathamOccurrenceTitle.setTextColor(palette.textColor)
            b.virathamOccurrenceDate.text = row.dateSummary
            b.virathamOccurrenceDate.setTextColor(palette.headingColor)
            val notes = VirathamOccurrencePlanner.resolveNotes(config, overrides, row.date)
            if (notes.isBlank()) {
                b.virathamOccurrenceNotes.visibility = View.GONE
            } else {
                b.virathamOccurrenceNotes.visibility = View.VISIBLE
                b.virathamOccurrenceNotes.text = YaazhLabels.pickCompact(ctx, "குறிப்பு: ", "Note: ") + notes
                b.virathamOccurrenceNotes.setTextColor(palette.mutedTextColor)
            }
            b.virathamOccurrenceSwitch.setOnCheckedChangeListener(null)
            b.virathamOccurrenceSwitch.isChecked =
                VirathamOccurrencePlanner.isEnabledForDate(config, overrides, row.date)
            b.virathamOccurrenceSwitch.setOnCheckedChangeListener { _, checked ->
                callbacks.onToggle(row, checked)
            }
            b.virathamOccurrenceNotesBtn.setTextColor(palette.accentColor)
            b.virathamOccurrenceNotesBtn.setOnClickListener { callbacks.onEdit(row) }
            b.virathamOccurrenceAddBtn.setTextColor(palette.accentColor)
            b.virathamOccurrenceAddBtn.contentDescription = ctx.getString(R.string.yaazh_add_to_calendar)
            b.virathamOccurrenceAddBtn.setOnClickListener { callbacks.onAdd(row) }
            b.root.setOnClickListener { callbacks.onOpenDay(row) }
        }

        override fun getItemCount(): Int = items.size
    }

    companion object {
        const val ARG_VIRATHAM_TYPE = "arg_viratham_type"
        private const val OCCURRENCE_EDITOR_PAD_DP = 16
        private const val TAB_FESTIVALS = 0
        private const val TAB_VIRATHAM = 1
        private const val TAB_MUHURTHAM = 2
        private const val MIN_SUPPORTED_YEAR = 2026
        private const val MAX_SUPPORTED_YEAR = 2028
        private const val COLLAPSED_LIMIT = 15
        private const val CROSS_YEAR_LOOKAHEAD_DAYS = 120
        private const val TAB_PILL_CORNER_DP = 20f
        private const val SEARCH_INPUT_CORNER_DP = 12f
        private val SUPPORTED_YEARS = listOf(2026, 2027, 2028)
    }
}

private object OccasionDetailDialogHelper {
    private const val HERO_SIZE_DP = 108
    private const val DIALOG_PAD_DP = 22
    private const val GAP_DP = 10
    private const val TITLE_SP = 18f
    private const val DATE_SP = 14f
    private const val DESC_SP = 13f

    fun show(
        activity: android.app.Activity,
        row: FestivalsVirathamFragment.ObservanceRow,
        palette: YaazhThemeHelper.HeritagePalette,
    ) {
        val density = activity.resources.displayMetrics.density
        val pad = (DIALOG_PAD_DP * density).toInt()
        val gap = (GAP_DP * density).toInt()
        val heroPx = (HERO_SIZE_DP * density).toInt()

        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(pad, pad, pad, gap)
            setBackgroundColor(palette.cardColor)
        }
        val heroView = ImageView(activity).apply {
            layoutParams = LinearLayout.LayoutParams(heroPx, heroPx)
            contentDescription = row.title
        }
        YaazhArtworkHelper.applyOccasionArtwork(heroView, row.artwork.illustrationRes)
        root.addView(heroView)

        val titleView = TextView(activity).apply {
            text = row.title
            textSize = TITLE_SP
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(palette.textColor)
            setPadding(0, gap, 0, 0)
        }
        root.addView(titleView)

        val dateView = TextView(activity).apply {
            text = row.dateSummary
            textSize = DATE_SP
            gravity = Gravity.CENTER
            setTextColor(palette.headingColor)
            setPadding(0, gap / 2, 0, 0)
        }
        root.addView(dateView)

        val descView = TextView(activity).apply {
            text = row.description
            textSize = DESC_SP
            gravity = Gravity.CENTER
            setTextColor(palette.mutedTextColor)
            setPadding(0, gap, 0, gap)
        }
        root.addView(descView)

        val addLabel = activity.getString(R.string.yaazh_add_to_calendar)
        val dialog = AlertDialog.Builder(activity)
            .setView(root)
            .setPositiveButton(addLabel) { _, _ ->
                YaazhThemeHelper.addObservanceToPersonalCalendar(activity, row.date, row.title, row.description)
            }
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(palette.cardColor))
        dialog.show()
        dialog.getButton(DialogInterface.BUTTON_POSITIVE)?.setTextColor(palette.headingColor)
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE)?.setTextColor(palette.mutedTextColor)
    }
}
