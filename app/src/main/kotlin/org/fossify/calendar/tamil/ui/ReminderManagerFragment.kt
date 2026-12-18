package org.fossify.calendar.tamil.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.fossify.calendar.databinding.FragmentYaazhRemindersBinding
import org.fossify.calendar.databinding.ItemYaazhReminderBinding
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.launchNewEventIntent
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.helpers.EVENT_ID
import org.fossify.calendar.helpers.EVENT_OCCURRENCE_TS
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.getActivityToOpen
import org.fossify.calendar.helpers.getNowSeconds
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.data.VirathamReminderEntity
import org.fossify.calendar.tamil.data.YaazhDatabase
import org.fossify.calendar.tamil.models.VirathamType
import org.fossify.calendar.tamil.reminders.VirathamAlarmScheduler
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.DateTime

class ReminderManagerFragment : Fragment() {
    sealed class ReminderRow {
        data class EventRow(val event: Event, val subtitle: String) : ReminderRow()
        data class VirathamRow(val entity: VirathamReminderEntity, val title: String, val subtitle: String) : ReminderRow()
    }

    private var _binding: FragmentYaazhRemindersBinding? = null
    private val binding get() = _binding!!
    private var activeTab = 0 // 0=Upcoming, 1=Completed/Past, 2=Viratham toggles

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
            activeTab = 0
            loadData()
        }
        binding.remindersTabCompleted.setOnClickListener {
            activeTab = 1
            loadData()
        }
        binding.remindersTabViratham.setOnClickListener {
            activeTab = 2
            loadData()
        }
        binding.remindersAddNewBtn.setOnClickListener {
            requireContext().launchNewEventIntent()
        }
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        val ctx = context ?: return
        val palette = YaazhThemeHelper.getPalette(ctx)
        binding.remindersRoot.setBackgroundColor(palette.backgroundColor)
        binding.remindersTitle.setTextColor(palette.primaryColor)
        binding.remindersAddNewBtn.setBackgroundColor(palette.primaryColor)
        binding.remindersAddNewBtn.setTextColor(android.graphics.Color.WHITE)
        updateTabButtons(palette)

        val tab = activeTab
        if (tab == 2) {
            ensureBackgroundThread {
                TamilPackRepository(ctx).ensureSeeded()
                val entities = YaazhDatabase.getInstance(ctx).virathamReminderDao().getAll()
                val rows = entities.map { entity ->
                    val type = VirathamType.entries.firstOrNull { it.key == entity.typeKey }
                    val title = type?.let { YaazhThemeHelper.formatBilingual(ctx, it.title) } ?: entity.typeKey
                    val timeStr = "%02d:%02d".format(entity.hour, entity.minute)
                    val eveSuffix = if (entity.eveReminder) " • Eve reminder" else ""
                    ReminderRow.VirathamRow(entity, title, "Daily alert at $timeStr$eveSuffix")
                }
                activity?.runOnUiThread {
                    if (_binding != null) {
                        binding.remindersRecycler.adapter = ReminderAdapter(rows, palette, ::onVirathamToggle, ::openEvent)
                    }
                }
            }
        } else {
            val now = getNowSeconds()
            val fromTS = if (tab == 0) now else DateTime().minusMonths(2).seconds()
            val toTS = if (tab == 0) DateTime().plusMonths(3).seconds() else now
            ctx.eventsHelper.getEvents(fromTS, toTS) { events ->
                val filtered = events.filter { ev ->
                    if (tab == 0) {
                        !ev.isTaskCompleted() && ev.endTS >= now
                    } else {
                        ev.isTaskCompleted() || ev.endTS < now
                    }
                }.sortedBy { it.startTS }

                val rows = filtered.map { ev ->
                    val dateStr = Formatter.getDateFromCode(ctx, Formatter.getDayCodeFromTS(ev.startTS))
                    val timeStr = if (ev.getIsAllDay()) "All-day" else Formatter.getTimeFromTS(ctx, ev.startTS)
                    val remCount = ev.getReminders().size
                    val remText = if (remCount > 0) " • 🔔 $remCount" else ""
                    ReminderRow.EventRow(ev, "$dateStr • $timeStr$remText")
                }
                activity?.runOnUiThread {
                    if (_binding != null) {
                        binding.remindersRecycler.adapter = ReminderAdapter(rows, palette, ::onVirathamToggle, ::openEvent)
                    }
                }
            }
        }
    }

    private fun onVirathamToggle(entity: VirathamReminderEntity, checked: Boolean) {
        val ctx = context?.applicationContext ?: return
        ensureBackgroundThread {
            YaazhDatabase.getInstance(ctx).virathamReminderDao().upsert(entity.copy(enabled = checked))
            VirathamAlarmScheduler.rescheduleAll(ctx)
        }
    }

    private fun openEvent(event: Event) {
        val ctx = context ?: return
        Intent(ctx, getActivityToOpen(event.isTask())).apply {
            putExtra(EVENT_ID, event.id)
            putExtra(EVENT_OCCURRENCE_TS, event.startTS)
            startActivity(this)
        }
    }

    private fun updateTabButtons(palette: YaazhThemeHelper.HeritagePalette) {
        val buttons = listOf(binding.remindersTabUpcoming, binding.remindersTabCompleted, binding.remindersTabViratham)
        buttons.forEachIndexed { idx, btn ->
            if (idx == activeTab) {
                btn.setBackgroundColor(palette.primaryColor)
                btn.setTextColor(android.graphics.Color.WHITE)
            } else {
                btn.setBackgroundColor(palette.cardColor)
                btn.setTextColor(palette.textColor)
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
                    b.reminderItemTitle.text = item.event.title
                    b.reminderItemTitle.setTextColor(palette.textColor)
                    b.reminderItemSubtitle.text = item.subtitle
                    b.reminderItemSubtitle.setTextColor(palette.mutedTextColor)
                    b.reminderItemSwitch.visibility = View.GONE
                    b.root.setOnClickListener { onEventClick(item.event) }
                }

                is ReminderRow.VirathamRow -> {
                    b.reminderItemTitle.text = item.title
                    b.reminderItemTitle.setTextColor(palette.textColor)
                    b.reminderItemSubtitle.text = item.subtitle
                    b.reminderItemSubtitle.setTextColor(palette.mutedTextColor)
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
}
