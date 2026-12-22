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
import org.fossify.calendar.databinding.FragmentYaazhRemindersBinding
import org.fossify.calendar.databinding.ItemYaazhReminderBinding
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.launchNewEventIntent
import org.fossify.calendar.extensions.rescheduleReminder
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.extensions.updateTaskCompletion
import org.fossify.calendar.extensions.updateWidgets
import org.fossify.calendar.helpers.EVENT_ID
import org.fossify.calendar.helpers.EVENT_OCCURRENCE_TS
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.getActivityToOpen
import org.fossify.calendar.helpers.getNowSeconds
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.data.ReminderStateEntity
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.data.VirathamReminderEntity
import org.fossify.calendar.tamil.data.YaazhDatabase
import org.fossify.calendar.tamil.models.VirathamType
import org.fossify.calendar.tamil.reminders.VirathamAlarmScheduler
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.DateTime

private object ReminderEventFilter {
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
        val filtered = when (tab) {
            ReminderManagerFragment.TAB_UPCOMING -> upcomingBase
            ReminderManagerFragment.TAB_SNOOZED -> events.filter { ev ->
                val st = stateMap["ev_${ev.id ?: ev.startTS}_${ev.startTS}"]
                st != null && st.snoozedUntilTs > now && !st.isCompleted
            }

            else -> events.filter { ev ->
                val st = stateMap["ev_${ev.id ?: ev.startTS}_${ev.startTS}"]
                ev.isTaskCompleted() || ev.endTS < now || st?.isCompleted == true
            }
        }.sortedBy { it.startTS }

        val rows = filtered.map { ev -> toRow(ctx, ev, stateMap["ev_${ev.id ?: ev.startTS}_${ev.startTS}"], now) }
        return upcomingBase.size to rows
    }

    private fun toRow(
        ctx: Context,
        ev: Event,
        state: ReminderStateEntity?,
        now: Long,
    ): ReminderManagerFragment.ReminderRow.EventRow {
        val dateStr = Formatter.getDateFromCode(ctx, Formatter.getDayCodeFromTS(ev.startTS))
        val timeStr = if (ev.getIsAllDay()) "All-day" else Formatter.getTimeFromTS(ctx, ev.startTS)
        val remCount = ev.getReminders().size
        val remText = if (remCount > 0) " • 🔔 $remCount" else ""
        val snoozeTag = if (state != null && state.snoozedUntilTs > now) {
            " • ⏰ ${Formatter.getTimeFromTS(ctx, state.snoozedUntilTs)}"
        } else {
            ""
        }
        return ReminderManagerFragment.ReminderRow.EventRow(
            event = ev,
            subtitle = "$dateStr • $timeStr$remText$snoozeTag",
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
        binding.remindersRecycler.layoutManager = LinearLayoutManager(requireContext())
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
        binding.remindersBackBtn.setOnClickListener {
            (activity as? org.fossify.calendar.activities.MainActivity)?.returnToMonthlyView()
        }
        binding.remindersAddNewBtn.setOnClickListener { requireContext().launchNewEventIntent() }
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        val ctx = context ?: return
        val palette = YaazhThemeHelper.getPalette(ctx)
        binding.remindersRoot.setBackgroundColor(palette.backgroundColor)
        binding.remindersTitle.text = YaazhLabels.pickCompact(ctx, "நினைவூட்டல்கள்", getString(R.string.reminders))
        val addLabel = YaazhLabels.pickCompact(ctx, "+ புதிய நினைவூட்டல்", getString(R.string.yaazh_add_reminder))
        binding.remindersAddNewBtn.text = addLabel
        binding.remindersTabUpcoming.text = YaazhLabels.pickCompact(ctx, "வரவிருக்கும்", "Upcoming")
        binding.remindersTabCompleted.text = YaazhLabels.pickCompact(ctx, "முடிந்தது", "Completed")
        binding.remindersTabSnoozed.text = YaazhLabels.pickCompact(ctx, "ஒத்திவை", "Snoozed")
        binding.remindersTabViratham.text = YaazhLabels.pickCompact(ctx, "விரதம்", "Viratham")
        binding.remindersEmptyHint.text = YaazhLabels.pickCompact(
            ctx,
            "இந்தப் பிரிவில் நினைவூட்டல்கள் இல்லை. '+ புதிய நினைவூட்டல்' அழுத்தி சேர்க்கலாம்.",
            "No reminders in this tab yet. Tap + New Reminder to schedule one."
        )

        val buttons = listOf(
            binding.remindersTabUpcoming,
            binding.remindersTabCompleted,
            binding.remindersTabSnoozed,
            binding.remindersTabViratham
        )
        val activeInk = ctx.getColor(R.color.yaazh_emerald_dark)
        buttons.forEachIndexed { idx, btn ->
            if (idx == activeTab) {
                btn.setBackgroundResource(R.drawable.bg_yaazh_gold_pill)
                btn.setTextColor(activeInk)
            } else {
                YaazhThemeHelper.styleCard(btn, palette, TAB_PILL_CORNER_DP)
                btn.setTextColor(palette.textColor)
            }
        }

        if (activeTab == TAB_VIRATHAM) {
            loadVirathamReminders(palette)
        } else {
            loadEventReminders(activeTab, palette)
        }
    }

    private fun loadVirathamReminders(palette: YaazhThemeHelper.HeritagePalette) {
        val ctx = context ?: return
        ensureBackgroundThread {
            TamilPackRepository(ctx).ensureSeeded()
            val rows = YaazhDatabase.getInstance(ctx).virathamReminderDao().getAll().map { entity ->
                val type = VirathamType.entries.firstOrNull { it.key == entity.typeKey }
                val title = type?.let { YaazhThemeHelper.formatBilingual(ctx, it.title) } ?: entity.typeKey
                val timeStr = "%02d:%02d".format(entity.hour, entity.minute)
                val eveSuffix = if (entity.eveReminder) " • Eve reminder" else ""
                ReminderRow.VirathamRow(entity, title, "Daily alert at $timeStr$eveSuffix")
            }
            bindAdapter(rows, palette)
        }
    }

    private fun loadEventReminders(tab: Int, palette: YaazhThemeHelper.HeritagePalette) {
        val ctx = context ?: return
        val now = getNowSeconds()
        val fromTS = if (tab == TAB_COMPLETED) DateTime().minusMonths(PAST_MONTHS_WINDOW).seconds() else now
        val toTS = DateTime().plusMonths(FUTURE_MONTHS_WINDOW).seconds()

        ctx.eventsHelper.getEvents(fromTS, toTS) { events ->
            ensureBackgroundThread {
                val repo = TamilPackRepository(ctx)
                repo.ensureSeeded()
                val stateMap = YaazhDatabase.getInstance(ctx).reminderStateDao()
                    .getAll()
                    .associateBy { it.reminderKey }
                val (eventUpCount, rows) = ReminderEventFilter.buildRows(ctx, tab, events, stateMap, now)
                val allVirathams = YaazhDatabase.getInstance(ctx).virathamReminderDao().getAll()
                val enabledVirathams = allVirathams.filter { it.enabled }
                val shownVirathams = enabledVirathams.ifEmpty {
                    if (rows.isEmpty()) allVirathams.take(UPCOMING_DEFAULT_VIRATHAM_PREVIEW) else emptyList()
                }
                val virathamRows = if (tab == TAB_UPCOMING) {
                    shownVirathams.map { entity ->
                        val type = VirathamType.entries.firstOrNull { it.key == entity.typeKey }
                        val title = type?.let { YaazhThemeHelper.formatBilingual(ctx, it.title) } ?: entity.typeKey
                        val timeStr = "%02d:%02d".format(entity.hour, entity.minute)
                        val subLbl = YaazhLabels.pickCompact(ctx, "விரத நினைவூட்டல்", "Viratham alert")
                        ReminderRow.VirathamRow(entity, title, "$subLbl • $timeStr")
                    }
                } else {
                    emptyList()
                }
                val combined = rows + virathamRows
                val totalUpcoming = if (tab == TAB_UPCOMING) {
                    combined.size
                } else {
                    eventUpCount + enabledVirathams.size
                }
                activity?.runOnUiThread {
                    if (_binding != null) {
                        val upLbl = YaazhLabels.pickCompact(ctx, "வரவிருக்கும்", "Upcoming")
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
                        }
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
                        updateReminderState(ev, getNowSeconds() + SNOOZE_ONE_HOUR_SEC, false, "Snoozed 1 hour")
                    },
                    onCompleteEvent = { ev ->
                        updateReminderState(ev, 0L, true, "Marked completed")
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
            val b = holder.binding
            YaazhThemeHelper.styleCard(b.reminderCard, palette)
            when (val item = items[position]) {
                is ReminderRow.EventRow -> {
                    val eventIconRes = YaazhOccasionArtworkRegistry.resolveForEventOrNull(
                        item.event.title,
                        item.event.importId
                    )?.illustrationRes ?: R.drawable.art_yaazh_bell
                    YaazhArtworkHelper.applyOccasionArtwork(b.reminderItemIcon, eventIconRes)
                    b.reminderItemTitle.text = item.event.title
                    b.reminderItemTitle.setTextColor(palette.textColor)
                    b.reminderItemSubtitle.text = item.subtitle
                    b.reminderItemSubtitle.setTextColor(palette.mutedTextColor)
                    b.reminderItemSwitch.visibility = View.GONE
                    b.reminderActionsRow.visibility = if (item.isCompleted) View.GONE else View.VISIBLE
                    b.reminderSnoozeBtn.setOnClickListener { onSnoozeEvent(item.event) }
                    b.reminderCompleteBtn.setOnClickListener { onCompleteEvent(item.event) }
                    b.root.setOnClickListener { onEventClick(item.event) }
                }

                is ReminderRow.VirathamRow -> {
                    val iconRes = YaazhOccasionArtworkRegistry.resolveVirathamType(item.entity.typeKey)
                        ?.illustrationRes
                        ?: R.drawable.ic_occ_fallback_viratham
                    YaazhArtworkHelper.applyOccasionArtwork(b.reminderItemIcon, iconRes)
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
                    b.root.setOnClickListener { b.reminderItemSwitch.toggle() }
                }
            }
        }

        override fun getItemCount(): Int = items.size
    }

    companion object {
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
