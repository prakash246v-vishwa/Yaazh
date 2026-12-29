package org.fossify.calendar.tamil.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.fossify.calendar.R
import org.fossify.calendar.buddy.BuddyStorage
import org.fossify.calendar.buddy.PocketBuddyActivity
import org.fossify.calendar.databinding.FragmentYaazhRemindersBinding
import org.fossify.calendar.databinding.ItemYaazhReminderBinding
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.launchNewEventIntent
import org.fossify.calendar.extensions.rescheduleReminder
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.extensions.updateTaskCompletion
import org.fossify.calendar.extensions.updateWidgets
import org.fossify.calendar.helpers.EVENT_ID
import org.fossify.calendar.helpers.HOLIDAY_EVENT
import org.fossify.calendar.helpers.EVENT_OCCURRENCE_TS
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.getActivityToOpen
import org.fossify.calendar.helpers.getNowSeconds
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.ReminderStateEntity
import org.fossify.calendar.tamil.data.VirathamOccurrenceEntity
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.data.VirathamReminderEntity
import org.fossify.calendar.tamil.data.YaazhDatabase
import org.fossify.calendar.tamil.models.VirathamType
import org.fossify.calendar.tamil.engine.PanchangamCalculator
import org.fossify.calendar.tamil.engine.TamilDateCalculator
import org.fossify.calendar.tamil.engine.VirathamRulesEngine
import org.fossify.calendar.tamil.reminders.NotificationTones
import org.fossify.calendar.tamil.reminders.VirathamAlarmScheduler
import org.fossify.calendar.tamil.reminders.VirathamOccurrencePlanner
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.DateTime
import org.joda.time.Days
import org.joda.time.LocalDate

private const val MILLIS_PER_SEC = 1000L

private object VirathamNextOccurrence {
    private const val LOOKAHEAD_DAYS = 400

    fun buildNextMap(
        ctx: Context,
        configs: List<VirathamReminderEntity>,
        includeDisabledFallback: Boolean = false,
    ): Map<String, LocalDate> {
        if (configs.isEmpty()) return emptyMap()
        val db = YaazhDatabase.getInstance(ctx)
        val overrides = db.virathamOccurrenceDao().getAll()
            .associateBy { VirathamOccurrencePlanner.overrideKey(it.typeKey, it.dateCode) }
        val configsByKey = configs.associateBy { it.typeKey }
        val result = HashMap<String, LocalDate>()
        val fallbackDates = HashMap<String, LocalDate>()
        val city = CityRepository.getSelectedCity(ctx)
        val today = LocalDate.now()
        for (offset in 0..LOOKAHEAD_DAYS) {
            if (result.size >= configsByKey.size) break
            val candidate = today.plusDays(offset)
            val td = TamilDateCalculator.computeTamilDate(candidate, city)
            val pan = PanchangamCalculator.computePanchangam(candidate, city)
            VirathamRulesEngine.detectObservances(td, pan)
                .filter { it.virathamType != null }
                .forEach { obs ->
                    val typeKey = obs.virathamType!!.key
                    if (typeKey in result) return@forEach
                    val config = configsByKey[typeKey] ?: return@forEach
                    if (includeDisabledFallback && typeKey !in fallbackDates) {
                        fallbackDates[typeKey] = candidate
                    }
                    if (VirathamOccurrencePlanner.isEnabledForDate(config, overrides, candidate)) {
                        result[typeKey] = candidate
                    }
                }
        }
        if (includeDisabledFallback) {
            fallbackDates.forEach { (key, date) ->
                result.putIfAbsent(key, date)
            }
        }
        return result
    }

    fun subtitle(
        ctx: Context,
        entity: VirathamReminderEntity,
        nextDates: Map<String, LocalDate>,
        overrides: Map<String, VirathamOccurrenceEntity>,
    ): String {
        val timeStr = "%02d:%02d".format(entity.hour, entity.minute)
        val nextDateForTone = nextDates[entity.typeKey] ?: LocalDate.now()
        val tone = VirathamOccurrencePlanner.resolveToneId(entity, overrides, nextDateForTone)
        val notes = entity.notes
        val nextDate = nextDates[entity.typeKey]
        val base = if (nextDate != null) {
            val dayCode = VirathamOccurrencePlanner.dateCode(nextDate)
            val dateStr = Formatter.getDateFromCode(ctx, dayCode)
            val daysUntil = Days.daysBetween(LocalDate.now(), nextDate).days
            val relative = when {
                daysUntil == 0 -> YaazhLabels.pickCompact(ctx, "இன்று", "Today")
                daysUntil == 1 -> YaazhLabels.pickCompact(ctx, "நாளை", "Tomorrow")
                else -> YaazhLabels.pickCompact(ctx, "இன்னும் $daysUntil நாட்கள்", "In $daysUntil days")
            }
            "$relative • $dateStr • $timeStr"
        } else {
            YaazhLabels.pickCompact(ctx, "வரவிருக்கும் தேதி இல்லை", "No upcoming date") + " • $timeStr"
        }
        val toneLbl = when (NotificationTones.normalize(tone)) {
            NotificationTones.TONE_SILENT -> YaazhLabels.pickCompact(ctx, "அமைதி", "Silent")
            NotificationTones.TONE_VIBRATE_ONLY -> YaazhLabels.pickCompact(ctx, "அதிர்வு", "Vibrate")
            NotificationTones.TONE_ALARM -> YaazhLabels.pickCompact(ctx, "அலாரம்", "Alarm")
            else -> YaazhLabels.pickCompact(ctx, "இயல்பு ஒலி", "Default tone")
        }
        return if (notes.isNotBlank()) "$base • $toneLbl • $notes" else "$base • $toneLbl"
    }
}

private object ReminderEventFilter {
    private fun filterByTab(
        tab: Int,
        events: List<Event>,
        stateMap: Map<String, ReminderStateEntity>,
        now: Long,
        upcomingBase: List<Event>,
    ): List<Event> {
        fun stateOf(ev: Event) = stateMap["ev_${ev.id ?: ev.startTS}_${ev.startTS}"]
        return when (tab) {
            ReminderManagerFragment.TAB_PERSONAL -> events.sortedBy { it.startTS }
            ReminderManagerFragment.TAB_UPCOMING -> upcomingBase
            ReminderManagerFragment.TAB_SNOOZED -> events.filter { ev ->
                val st = stateOf(ev)
                st != null && st.snoozedUntilTs > now && !st.isCompleted
            }
            else -> events.filter { ev ->
                val st = stateOf(ev)
                ev.isTaskCompleted() || ev.endTS < now || st?.isCompleted == true
            }
        }.sortedBy { it.startTS }
    }

    fun buildRows(
        ctx: Context,
        tab: Int,
        events: List<Event>,
        stateMap: Map<String, ReminderStateEntity>,
        now: Long,
    ): Pair<Int, List<ReminderManagerFragment.ReminderRow.EventRow>> {
        val upcomingBase = events.filter { ev ->
            val completed = stateMap["ev_${ev.id ?: ev.startTS}_${ev.startTS}"]?.isCompleted == true
            !ev.isTaskCompleted() && ev.endTS >= now && !completed
        }
        val filtered = filterByTab(tab, events, stateMap, now, upcomingBase)

        val rows = filtered.mapNotNull { ev ->
            runCatching {
                toRow(ctx, ev, stateMap["ev_${ev.id ?: ev.startTS}_${ev.startTS}"], now)
            }.getOrNull()
        }
        return upcomingBase.size to rows
    }

    private fun toRow(
        ctx: Context,
        ev: Event,
        state: ReminderStateEntity?,
        now: Long,
    ): ReminderManagerFragment.ReminderRow.EventRow {
        val dateStr = Formatter.getDateFromCode(ctx, Formatter.getDayCodeFromTS(ev.startTS))
        val timeStr = if (ev.getIsAllDay()) {
            YaazhLabels.pickCompact(ctx, "முழு நாள்", "All-day")
        } else {
            Formatter.getTimeFromTS(ctx, ev.startTS)
        }
        val remCount = ev.getReminders().size
        val remText = if (remCount > 0) " • 🔔 $remCount" else ""
        val snoozeTag = if (state != null && state.snoozedUntilTs > now) {
            " • ⏰ ${Formatter.getTimeFromTS(ctx, state.snoozedUntilTs)}"
        } else {
            ""
        }
        val eventDate = DateTime(ev.startTS * MILLIS_PER_SEC).toLocalDate()
        val daysUntil = Days.daysBetween(LocalDate.now(), eventDate).days
        val relative = when {
            daysUntil == 0 -> YaazhLabels.pickCompact(ctx, "இன்று", "Today")
            daysUntil == 1 -> YaazhLabels.pickCompact(ctx, "நாளை", "Tomorrow")
            daysUntil > 1 -> YaazhLabels.pickCompact(ctx, "இன்னும் $daysUntil நாட்கள்", "In $daysUntil days")
            else -> YaazhLabels.pickCompact(ctx, "கடந்தது", "Past")
        }
        return ReminderManagerFragment.ReminderRow.EventRow(
            event = ev,
            subtitle = "$relative • $dateStr • $timeStr$remText$snoozeTag",
            isCompleted = state?.isCompleted == true
        )
    }
}

class ReminderManagerFragment : Fragment() {
    sealed class ReminderRow {
        data class EventRow(val event: Event, val subtitle: String, val isCompleted: Boolean) : ReminderRow()
        data class VirathamRow(
            val entity: VirathamReminderEntity,
            val title: String,
            val subtitle: String,
        ) : ReminderRow()
    }

    private var _binding: FragmentYaazhRemindersBinding? = null
    private val binding get() = _binding!!
    private var activeTab = TAB_UPCOMING

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentYaazhRemindersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        runCatching {
            binding.remindersRecycler.layoutManager = LinearLayoutManager(view.context)
            binding.remindersTabUpcoming.setOnClickListener {
                activeTab = TAB_UPCOMING
                loadData()
            }
            binding.remindersTabCompleted.setOnClickListener {
                activeTab = TAB_COMPLETED
                loadData()
            }
            binding.remindersTabSnoozed.setOnClickListener {
                activeTab = TAB_SNOOZED
                loadData()
            }
            binding.remindersTabViratham.setOnClickListener {
                activeTab = TAB_VIRATHAM
                loadData()
            }
            binding.remindersTabPersonal.setOnClickListener {
                activeTab = TAB_PERSONAL
                loadData()
            }
            binding.remindersBackBtn.setOnClickListener {
                (activity as? org.fossify.calendar.activities.MainActivity)?.returnToMonthlyView()
            }
            binding.remindersBuddyCard.setOnClickListener {
                context?.let { ctx ->
                    startActivity(Intent(ctx, PocketBuddyActivity::class.java))
                }
            }
            binding.remindersAddNewBtn.setOnClickListener { context?.launchNewEventIntent() }
        }.onFailure { err ->
            context?.let { YaazhCrashLogger.record(it, "Reminders.onViewCreated", err) }
        }
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        val ctx = context ?: return
        runCatching {
            loadDataInternal(ctx)
        }.onFailure { err ->
            YaazhCrashLogger.record(ctx, "Reminders.loadData", err)
            if (_binding != null) {
                binding.remindersEmptyHint.visibility = View.VISIBLE
            }
        }
    }

    private fun loadDataInternal(ctx: Context) {
        val palette = YaazhThemeHelper.getPalette(ctx)
        YaazhArtworkHelper.applyWallpaperBackground(binding.remindersRoot, palette)
        binding.remindersTitle.text = YaazhLabels.pickCompact(ctx, "நினைவூட்டல்கள்", getString(R.string.reminders))
        binding.remindersTitle.setTextColor(palette.textColor)
        binding.remindersBackBtn.setColorFilter(palette.textColor)
        binding.remindersHeaderBar.setBackgroundColor(palette.backgroundColor)
        binding.remindersHeaderDivider.setBackgroundColor(palette.borderColor)
        YaazhThemeHelper.styleCard(binding.remindersBuddyCard, palette)
        binding.remindersBuddyTitle.text = YaazhLabels.pickCompact(
            ctx,
            "பாக்கெட் பட்டி & சார்ம்ஸ் ஸ்டுடியோ",
            "Pocket Buddy & Charms Studio"
        )
        binding.remindersBuddyTitle.setTextColor(palette.headingColor)
        val buddyName = BuddyStorage.activeBuddy(ctx).let {
            YaazhLabels.pickCompact(ctx, it.nameTa, it.nameEn)
        }
        val charmCount = BuddyStorage.activeCharms(ctx).size
        binding.remindersBuddySubtitle.text = YaazhLabels.pickCompact(
            ctx,
            "பட்டி: $buddyName • $charmCount சார்ம்ஸ் • பழக்க நினைவூட்டல்கள்",
            "Buddy: $buddyName • $charmCount Charms • Smart Habit Alerts"
        )
        binding.remindersBuddySubtitle.setTextColor(palette.mutedTextColor)
        binding.remindersBuddyChevron.setColorFilter(palette.accentColor)
        val addLabel = YaazhLabels.pickCompact(ctx, "+ புதிய நினைவூட்டல்", getString(R.string.yaazh_add_reminder))
        binding.remindersAddNewBtn.text = addLabel
        binding.remindersTabUpcoming.text = YaazhLabels.pickCompact(ctx, "வரவிருக்கும்", "Upcoming")
        binding.remindersTabCompleted.text = YaazhLabels.pickCompact(ctx, "முடிந்தது", "Completed")
        binding.remindersTabSnoozed.text = YaazhLabels.pickCompact(ctx, "ஒத்திவை", "Snoozed")
        binding.remindersTabViratham.text = YaazhLabels.pickCompact(ctx, "விரதம்", "Viratham")
        binding.remindersTabPersonal.text = if (YaazhLabels.isEnglishOnly(ctx)) {
            "Personal"
        } else {
            "தனிப்பட்ட நிகழ்வுகள்"
        }
        binding.remindersEmptyHint.text = YaazhLabels.pickCompact(
            ctx,
            "இந்தப் பிரிவில் நினைவூட்டல்கள் இல்லை. '+ புதிய நினைவூட்டல்' அழுத்தி சேர்க்கலாம்.",
            "No reminders in this tab yet. Tap + New Reminder to schedule one."
        )

        val buttons = listOf(
            binding.remindersTabUpcoming,
            binding.remindersTabCompleted,
            binding.remindersTabSnoozed,
            binding.remindersTabViratham,
            binding.remindersTabPersonal
        )
        buttons.forEachIndexed { idx, btn ->
            if (idx == activeTab) {
                YaazhThemeHelper.stylePill(btn, palette, TAB_PILL_CORNER_DP)
                btn.setTextColor(palette.pillTextColor)
            } else {
                YaazhThemeHelper.styleCard(btn, palette, TAB_PILL_CORNER_DP)
                btn.setTextColor(palette.textColor)
            }
        }
        binding.remindersAddNewBtn.background = android.graphics.drawable.GradientDrawable().apply {
            setColor(palette.chromeBarColor)
            cornerRadius = TAB_PILL_CORNER_DP * resources.displayMetrics.density
            setStroke((1 * resources.displayMetrics.density).toInt().coerceAtLeast(1), palette.accentColor)
        }
        binding.remindersAddNewBtn.setTextColor(YaazhThemeHelper.HERO_GOLD_TEXT)

        if (activeTab == TAB_VIRATHAM) {
            loadVirathamReminders(palette)
        } else {
            loadEventReminders(activeTab, palette)
        }
    }

    private fun loadVirathamReminders(palette: YaazhThemeHelper.HeritagePalette) {
        val ctx = context?.applicationContext ?: return
        val uiCtx = context ?: return
        ensureBackgroundThread {
            runCatching {
                TamilPackRepository(ctx).ensureSeeded()
                val db = YaazhDatabase.getInstance(ctx)
                val entities = db.virathamReminderDao().getAll()
                val overrides = db.virathamOccurrenceDao().getAll()
                    .associateBy { VirathamOccurrencePlanner.overrideKey(it.typeKey, it.dateCode) }
                val nextDates = VirathamNextOccurrence.buildNextMap(ctx, entities, includeDisabledFallback = true)
                entities.map { entity ->
                    val type = VirathamType.entries.firstOrNull { it.key == entity.typeKey }
                    val title = type?.let { YaazhThemeHelper.formatBilingual(uiCtx, it.title) } ?: entity.typeKey
                    ReminderRow.VirathamRow(
                        entity,
                        title,
                        VirathamNextOccurrence.subtitle(uiCtx, entity, nextDates, overrides)
                    )
                }
            }.onSuccess { rows ->
                bindAdapter(rows, palette)
            }.onFailure { err ->
                android.util.Log.w("YaazhReminders", "Failed loading viratham reminders", err)
                bindAdapter(emptyList(), palette)
            }
        }
    }

    private fun loadEventReminders(tab: Int, palette: YaazhThemeHelper.HeritagePalette) {
        val ctx = context?.applicationContext ?: return
        val uiCtx = context ?: return
        val now = getNowSeconds()
        val fromTS = if (tab == TAB_COMPLETED || tab == TAB_PERSONAL) {
            DateTime().minusMonths(PAST_MONTHS_WINDOW).seconds()
        } else {
            now
        }
        val toTS = DateTime().plusMonths(FUTURE_MONTHS_WINDOW).seconds()

        ctx.eventsHelper.getEvents(fromTS, toTS) { events ->
            ensureBackgroundThread {
                val result = runCatching {
                    val repo = TamilPackRepository(ctx)
                    repo.ensureSeeded()
                    val db = YaazhDatabase.getInstance(ctx)
                    val stateMap = db.reminderStateDao().getAll().associateBy { it.reminderKey }
                    val personalEvents = if (tab == TAB_PERSONAL) {
                        val typeByCalendarId = ctx.eventsHelper.getCalendarsSync()
                            .associate { (it.id ?: -1L) to it.type }
                        events.filter { typeByCalendarId[it.calendarId] != HOLIDAY_EVENT }
                    } else {
                        events
                    }
                    val (eventUpCount, rows) = ReminderEventFilter.buildRows(uiCtx, tab, personalEvents, stateMap, now)
                    val allVirathams = db.virathamReminderDao().getAll()
                    val enabledVirathams = allVirathams.filter { it.enabled }
                    val shownVirathams = enabledVirathams.ifEmpty {
                        if (rows.isEmpty()) allVirathams.take(UPCOMING_DEFAULT_VIRATHAM_PREVIEW) else emptyList()
                    }
                    val virathamRows = if (tab == TAB_UPCOMING) {
                        val overrides = db.virathamOccurrenceDao().getAll()
                            .associateBy { VirathamOccurrencePlanner.overrideKey(it.typeKey, it.dateCode) }
                        val nextDates = VirathamNextOccurrence.buildNextMap(
                            ctx, shownVirathams, includeDisabledFallback = true
                        )
                        shownVirathams.map { entity ->
                            val type = VirathamType.entries.firstOrNull { it.key == entity.typeKey }
                            val title = type?.let {
                                YaazhThemeHelper.formatBilingual(uiCtx, it.title)
                            } ?: entity.typeKey
                            ReminderRow.VirathamRow(
                                entity,
                                title,
                                VirathamNextOccurrence.subtitle(uiCtx, entity, nextDates, overrides)
                            )
                        }
                    } else {
                        emptyList()
                    }
                    val combined = rows + virathamRows
                    val totalUpcoming = if (tab == TAB_UPCOMING) combined.size else eventUpCount + enabledVirathams.size
                    totalUpcoming to combined
                }
                val (totalUpcoming, combined) = result.getOrElse { err ->
                    android.util.Log.w("YaazhReminders", "Failed loading event reminders", err)
                    0 to emptyList()
                }
                activity?.runOnUiThread {
                    if (_binding != null && isAdded) {
                        val upLbl = YaazhLabels.pickCompact(uiCtx, "வரவிருக்கும்", "Upcoming")
                        binding.remindersTabUpcoming.text = "$upLbl ($totalUpcoming)"
                        bindAdapter(combined, palette)
                    }
                }
            }
        }
    }

    private fun bindAdapter(rows: List<ReminderRow>, palette: YaazhThemeHelper.HeritagePalette) {
        activity?.runOnUiThread {
            if (_binding != null) {
                if (rows.isEmpty()) {
                    binding.remindersEmptyHint.visibility = View.VISIBLE
                    binding.remindersEmptyHint.setTextColor(palette.mutedTextColor)
                    YaazhThemeHelper.styleCard(binding.remindersEmptyHint, palette)
                } else {
                    binding.remindersEmptyHint.visibility = View.GONE
                }
                binding.remindersRecycler.adapter = ReminderAdapter(
                    items = rows,
                    palette = palette,
                    onVirathamToggle = { entity, checked ->
                        val ctx = context?.applicationContext ?: return@ReminderAdapter
                        ensureBackgroundThread {
                            YaazhDatabase.getInstance(ctx).virathamReminderDao().upsert(entity.copy(enabled = checked))
                            VirathamAlarmScheduler.rescheduleAll(ctx)
                            activity?.runOnUiThread {
                                if (_binding != null) loadData()
                            }
                        }
                    },
                    onVirathamClick = { typeKey ->
                        (context as? org.fossify.calendar.activities.MainActivity)?.openVirathamType(typeKey)
                    },
                    onEventClick = { event ->
                        val ctx = context ?: return@ReminderAdapter
                        Intent(ctx, getActivityToOpen(event.isTask())).apply {
                            putExtra(EVENT_ID, event.id)
                            putExtra(EVENT_OCCURRENCE_TS, event.startTS)
                            startActivity(this)
                        }
                    },
                    onSnoozeEvent = { ev ->
                        val uiCtx = context ?: return@ReminderAdapter
                        updateReminderState(
                            ev,
                            getNowSeconds() + SNOOZE_ONE_HOUR_SEC,
                            false,
                            YaazhLabels.pickCompact(
                                uiCtx,
                                "1 மணி நேரம் ஒத்திவைக்கப்பட்டது",
                                "Snoozed 1 hour"
                            )
                        )
                    },
                    onCompleteEvent = { ev ->
                        val uiCtx = context ?: return@ReminderAdapter
                        updateReminderState(
                            ev,
                            0L,
                            true,
                            YaazhLabels.pickCompact(
                                uiCtx,
                                "முடிந்ததாக குறிக்கப்பட்டது",
                                "Marked completed"
                            )
                        )
                    }
                )
            }
        }
    }

    private fun updateReminderState(
        event: Event,
        snoozedUntilTs: Long,
        completed: Boolean,
        feedback: String,
    ) {
        val ctx = context ?: return
        ensureBackgroundThread {
            if (!completed && snoozedUntilTs > 0L) {
                ctx.rescheduleReminder(event, SNOOZE_ONE_HOUR_MINUTES)
            } else if (completed && event.isTask()) {
                ctx.updateTaskCompletion(event, completed = true)
            }
            YaazhDatabase.getInstance(ctx).reminderStateDao().upsert(
                ReminderStateEntity(
                    reminderKey = "ev_${event.id ?: event.startTS}_${event.startTS}",
                    snoozedUntilTs = snoozedUntilTs,
                    isCompleted = completed,
                    updatedAt = getNowSeconds()
                )
            )
            ctx.updateWidgets()
            activity?.runOnUiThread {
                ctx.toast(feedback)
                loadData()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class ReminderAdapter(
        private val items: List<ReminderRow>,
        private val palette: YaazhThemeHelper.HeritagePalette,
        private val onVirathamToggle: (VirathamReminderEntity, Boolean) -> Unit,
        private val onVirathamClick: (String) -> Unit,
        private val onEventClick: (Event) -> Unit,
        private val onSnoozeEvent: (Event) -> Unit,
        private val onCompleteEvent: (Event) -> Unit,
    ) : RecyclerView.Adapter<ReminderAdapter.Holder>() {
        class Holder(val binding: ItemYaazhReminderBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = ItemYaazhReminderBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return Holder(binding)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            runCatching {
                bindItem(holder, position)
            }.onFailure { err ->
                YaazhCrashLogger.record(holder.binding.root.context, "Reminders.onBindViewHolder", err)
            }
        }

        private fun bindItem(holder: Holder, position: Int) {
            val b = holder.binding
            YaazhThemeHelper.styleCard(b.reminderCard, palette)
            when (val item = items[position]) {
                is ReminderRow.EventRow -> {
                    b.reminderItemTitle.text = YaazhEventTitleFormatter.displayTitle(b.root.context, item.event)
                    b.reminderItemTitle.setTextColor(palette.textColor)
                    b.reminderItemSubtitle.text = item.subtitle
                    b.reminderItemSubtitle.setTextColor(palette.mutedTextColor)
                    b.reminderItemSwitch.visibility = View.GONE
                    b.reminderActionsRow.visibility = if (item.isCompleted) View.GONE else View.VISIBLE
                    b.reminderSnoozeBtn.setOnClickListener { onSnoozeEvent(item.event) }
                    b.reminderCompleteBtn.setOnClickListener { onCompleteEvent(item.event) }
                    b.root.setOnClickListener { onEventClick(item.event) }

                    val categoryIconRes = YaazhEventCategoryIcons.iconResForType(item.event.yaazhEventType)
                    val prefIconRes = YaazhEventIconPrefs.iconForTitle(b.root.context, item.event.title)
                    val eventIconRes = when {
                        categoryIconRes != 0 -> categoryIconRes
                        prefIconRes != 0 -> prefIconRes
                        else -> YaazhOccasionArtworkRegistry.resolveForEventOrNull(
                            item.event.title,
                            item.event.importId
                        )?.illustrationRes ?: R.drawable.art_yaazh_bell
                    }
                    runCatching {
                        YaazhArtworkHelper.applyPersonalCategoryArtwork(
                            b.reminderItemIcon,
                            item.event.yaazhEventType,
                            item.event.title,
                            eventIconRes,
                            palette.isDark
                        )
                    }.onFailure {
                        runCatching { b.reminderItemIcon.setImageResource(R.drawable.art_yaazh_bell) }
                    }
                }

                is ReminderRow.VirathamRow -> {
                    b.reminderItemTitle.text = item.title
                    b.reminderItemTitle.setTextColor(palette.textColor)
                    b.reminderItemSubtitle.text = item.subtitle
                    b.reminderItemSubtitle.setTextColor(palette.mutedTextColor)
                    b.reminderActionsRow.visibility = View.GONE
                    b.reminderItemSwitch.visibility = View.VISIBLE
                    b.reminderItemSwitch.setOnCheckedChangeListener(null)
                    b.reminderItemSwitch.isChecked = item.entity.enabled
                    b.reminderItemSwitch.setOnCheckedChangeListener { _, isChecked ->
                        onVirathamToggle(item.entity, isChecked)
                    }
                    b.root.setOnClickListener { onVirathamClick(item.entity.typeKey) }

                    val iconRes = YaazhOccasionArtworkRegistry.resolveVirathamType(item.entity.typeKey)
                        ?.illustrationRes
                        ?: R.drawable.ic_occ_fallback_viratham
                    runCatching {
                        YaazhArtworkHelper.applyOccasionArtwork(b.reminderItemIcon, iconRes)
                    }.onFailure {
                        runCatching { b.reminderItemIcon.setImageResource(R.drawable.ic_occ_fallback_viratham) }
                    }
                }
            }
        }

        override fun getItemCount(): Int = items.size
    }

    companion object {
        const val TAB_PERSONAL = 4
        const val TAB_UPCOMING = 0
        const val TAB_COMPLETED = 1
        const val TAB_SNOOZED = 2
        private const val TAB_VIRATHAM = 3
        private const val PAST_MONTHS_WINDOW = 2
        private const val FUTURE_MONTHS_WINDOW = 3
        private const val SNOOZE_ONE_HOUR_SEC = 3600L
        private const val SNOOZE_ONE_HOUR_MINUTES = 60
        private const val UPCOMING_DEFAULT_VIRATHAM_PREVIEW = 3
        private const val TAB_PILL_CORNER_DP = 20f
    }
}
