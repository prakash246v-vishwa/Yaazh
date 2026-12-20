package org.fossify.calendar.tamil.ui

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.fossify.calendar.R
import org.fossify.calendar.databinding.FragmentYaazhFestivalsBinding
import org.fossify.calendar.databinding.ItemYaazhObservanceBinding
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.engine.PanchangamCalculator
import org.fossify.calendar.tamil.engine.TamilDateCalculator
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.engine.VirathamRulesEngine
import org.fossify.calendar.tamil.models.BilingualText
import org.fossify.calendar.tamil.models.CityLocation
import org.fossify.calendar.tamil.models.ObservanceCategory
import org.fossify.calendar.tamil.models.TamilConstants
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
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
                .filterNot { it.virathamType?.key == "ashtami" || it.virathamType?.key == "navami" }
                .forEach { item ->
                    val vType = item.virathamType!!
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
                            tamilMonthIndex = td.monthIndex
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
                tamilMonthIndex = td.monthIndex,
                isPreferred = item.isPreferred
            )
        }
    }
}

class FestivalsVirathamFragment : Fragment() {
    data class ObservanceRow(
        val date: LocalDate,
        val badge: String,
        val title: String,
        val dateSummary: String,
        val description: String,
        val tamilMonthIndex: Int = -1,
        val isPreferred: Boolean = false,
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
        binding.festivalsRecycler.layoutManager = LinearLayoutManager(requireContext())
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
        binding.festivalsRoot.setBackgroundColor(palette.backgroundColor)
        val festTitle = YaazhLabels.pickCompact(
            ctx,
            "பண்டிகைகள் & விரதங்கள்",
            getString(R.string.yaazh_nav_festivals)
        )
        binding.festivalsTitle.text = festTitle
        binding.tabFestivals.text = YaazhLabels.pickCompact(ctx, "பண்டிகைகள்", "Festivals")
        binding.tabViratham.text = YaazhLabels.pickCompact(ctx, "விரதங்கள்", "Viratham")
        binding.tabMuhurtham.text = YaazhLabels.pickCompact(ctx, "முகூர்த்தம்", "Muhurtham")
        binding.festivalsSearchInput.hint = YaazhLabels.pickCompact(
            ctx,
            "பண்டிகை, விரதம் தேடு...",
            "Search festival, Viratham or Tamil month..."
        )
        listOf(binding.tabFestivals, binding.tabViratham, binding.tabMuhurtham).forEachIndexed { idx, btn ->
            btn.setBackgroundResource(if (idx == activeTab) R.drawable.bg_yaazh_gold_pill else R.drawable.bg_yaazh_card)
            btn.setTextColor(palette.textColor)
        }
        if (activeTab == TAB_MUHURTHAM) binding.muhurthamFilterBar.beVisible() else binding.muhurthamFilterBar.beGone()

        val yearToLoad = selectedYear
        val tabToLoad = activeTab
        val city = CityRepository.getSelectedCity(ctx)
        ensureBackgroundThread {
            val repo = TamilPackRepository(ctx)
            val rows = when (tabToLoad) {
                TAB_FESTIVALS -> ObservanceRowsBuilder.buildFestivals(ctx, repo, yearToLoad, city)
                TAB_VIRATHAM -> ObservanceRowsBuilder.buildVirathams(ctx, yearToLoad, city)
                else -> ObservanceRowsBuilder.buildMuhurthams(repo, yearToLoad, city)
            }
            activity?.runOnUiThread {
                if (_binding != null) {
                    cachedRows = rows
                    applyFilterAndRender()
                }
            }
        }
    }

    private fun applyFilterAndRender() {
        val ctx = context ?: return
        val palette = YaazhThemeHelper.getPalette(ctx)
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
            binding.festivalsViewFullBtn.beVisible()
        } else {
            binding.festivalsViewFullBtn.beGone()
        }

        binding.festivalsRecycler.adapter = ObservanceAdapter(displayList, palette) { row ->
            activity?.let { act ->
                YaazhThemeHelper.addObservanceToPersonalCalendar(act, row.date, row.title, row.description)
            }
        }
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
            val title = row.title
            val iconRes = when {
                title.contains("பொங்கல்") || title.contains("Pongal", ignoreCase = true) ->
                    R.drawable.art_yaazh_sun
                title.contains("கார்த்திகை") || title.contains("தீபம்") ||
                    title.contains("Deepavali", ignoreCase = true) -> R.drawable.art_yaazh_lamp
                row.badge.contains("🪷") || title.contains("விரதம்") || title.contains("சஷ்டி") ->
                    R.drawable.art_yaazh_lotus
                else -> R.drawable.art_yaazh_kalash
            }
            YaazhArtworkHelper.applyCutoutIcon(b.observanceIcon, iconRes)
            b.observanceBadge.text = row.badge
            b.observanceTitle.text = row.title
            b.observanceTitle.setTextColor(palette.textColor)
            b.observanceDates.text = row.dateSummary
            b.observanceDates.setTextColor(palette.primaryColor)
            b.observanceDesc.text = row.description
            b.observanceDesc.setTextColor(palette.mutedTextColor)
            b.observanceAddBtn.setTextColor(palette.accentColor)
            b.observanceAddBtn.contentDescription = b.root.context.getString(R.string.yaazh_add_to_calendar)
            b.observanceAddBtn.setOnClickListener { onAddClick(row) }
        }

        override fun getItemCount(): Int = items.size
    }

    companion object {
        private const val TAB_FESTIVALS = 0
        private const val TAB_VIRATHAM = 1
        private const val TAB_MUHURTHAM = 2
        private const val MIN_SUPPORTED_YEAR = 2026
        private const val MAX_SUPPORTED_YEAR = 2028
        private const val COLLAPSED_LIMIT = 15
        private val SUPPORTED_YEARS = listOf(2026, 2027, 2028)
    }
}
