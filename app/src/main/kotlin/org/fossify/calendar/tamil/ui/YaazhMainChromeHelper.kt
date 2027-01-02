package org.fossify.calendar.tamil.ui

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.widget.TextViewCompat
import org.fossify.calendar.R
import org.fossify.calendar.activities.MainActivity
import org.fossify.calendar.databinding.ActivityMainBinding
import org.fossify.calendar.extensions.config
import org.fossify.calendar.helpers.DAILY_VIEW
import org.fossify.calendar.helpers.EVENTS_LIST_VIEW
import org.fossify.calendar.helpers.MONTHLY_DAILY_VIEW
import org.fossify.calendar.helpers.MONTHLY_VIEW
import org.fossify.calendar.helpers.WEEKLY_VIEW
import org.fossify.calendar.helpers.YEARLY_VIEW
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.beVisibleIf

@Suppress("MagicNumber")
internal object YaazhMainChromeHelper {
    private const val TAB_CALENDAR = 0
    private const val INACTIVE_NAV_ALPHA = 0.85f
    private const val ACTIVE_PILL_ALPHA = 0.18f
    private const val ACTIVE_PILL_CORNER_DP = 12f
    private const val ACTIVE_PILL_STROKE_DP = 1f
    private const val LIGHT_NAV_TOP_BORDER_ALPHA = 0.35f

    private val CUSTOM_HEADER_CALENDAR_VIEWS = setOf(
        MONTHLY_VIEW,
        MONTHLY_DAILY_VIEW,
        DAILY_VIEW,
        WEEKLY_VIEW,
        YEARLY_VIEW
    )

    fun syncTopChrome(
        activity: MainActivity,
        binding: ActivityMainBinding,
        activeBottomTab: Int,
        statusBarTopPx: Int,
    ) {
        val isCalendar = activeBottomTab == TAB_CALENDAR
        val isSearchOpen = binding.mainMenu.isSearchOpen
        val hasCustomCalendarHeader = activity.config.storedView in CUSTOM_HEADER_CALENDAR_VIEWS
        val showSearchToolbar = isSearchOpen || (isCalendar && !hasCustomCalendarHeader)

        binding.mainMenu.beVisibleIf(showSearchToolbar)
        val palette = YaazhThemeHelper.getPalette(activity)
        val emeraldDark = palette.chromeBarColor
        if (showSearchToolbar) {
            binding.mainMenu.setBackgroundColor(emeraldDark)
            binding.mainMenu.requireToolbar().apply {
                setBackgroundColor(emeraldDark)
                setTitleTextColor(YaazhThemeHelper.HERO_GOLD_TEXT)
                navigationIcon?.mutate()?.setTint(YaazhThemeHelper.HERO_GOLD_TEXT)
                overflowIcon?.mutate()?.setTint(YaazhThemeHelper.HERO_GOLD_TEXT)
                for (i in 0 until menu.size()) {
                    menu.getItem(i).icon?.mutate()?.setTint(YaazhThemeHelper.HERO_GOLD_TEXT)
                }
            }
        }
        val useEmeraldStatusBg = !showSearchToolbar && isCalendar

        // Event-list keeps the dark emerald chrome so the quick calendar
        // filter (light text) stays readable over its dark Fossify theme.
        val useEmeraldBg = useEmeraldStatusBg ||
            activity.config.storedView == EVENTS_LIST_VIEW
        val topBg = if (useEmeraldBg) emeraldDark else palette.backgroundColor
        binding.mainCoordinator.setBackgroundColor(topBg)
        binding.calendarCoordinator.setBackgroundColor(topBg)
        binding.swipeRefreshLayout.setBackgroundColor(topBg)
        binding.yaazhTabContainer.setBackgroundColor(topBg)

        // Pad only the container that is actually visible for the active tab.
        // Padding both siblings made the status inset apply twice after
        // returning from Event List, shifting Month/Week content downward.
        binding.swipeRefreshLayout.setPadding(
            0,
            if (!showSearchToolbar && isCalendar) statusBarTopPx else 0,
            0,
            0
        )
        binding.yaazhTabContainer.setPadding(
            0,
            if (isCalendar) 0 else statusBarTopPx,
            0,
            0
        )

        val isDarkStatusBg = useEmeraldBg || palette.isDark
        WindowInsetsControllerCompat(activity.window, activity.window.decorView).isAppearanceLightStatusBars =
            !isDarkStatusBg

        // Give the bottom quick-calendar strip a clean themed surface with top divider
        // so account labels never render dark ink directly over the dark emerald chrome.
        val barLayers = LayerDrawable(
            arrayOf(
                ColorDrawable(palette.borderColor),
                ColorDrawable(palette.cardColor)
            )
        )
        barLayers.setLayerInset(1, 0, activity.resources.displayMetrics.density.toInt().coerceAtLeast(1), 0, 0)
        binding.quickCalendarFilter.background = barLayers
    }

    fun updateBottomNav(
        activity: MainActivity,
        binding: ActivityMainBinding,
        activeBottomTab: Int,
    ) {
        val palette = YaazhThemeHelper.getPalette(activity)
        val gold = YaazhThemeHelper.HERO_GOLD_TEXT
        val goldBorder = activity.resources.getColor(R.color.yaazh_antique_gold, null)
        val creamInactive = YaazhThemeHelper.HERO_LIGHT_TEXT
            .adjustAlpha(INACTIVE_NAV_ALPHA)
        val density = activity.resources.displayMetrics.density

        binding.navCalendar.text = YaazhLabels.pickCompact(activity, "காலண்டர்", "Calendar")
        binding.navPanchangam.text = YaazhLabels.pickCompact(activity, "பஞ்சாங்கம்", "Panchangam")
        binding.navFestivals.text = YaazhLabels.pickCompact(activity, "பண்டிகைகள்", "Festivals")
        binding.navReminders.text = YaazhLabels.pickCompact(activity, "நினைவு", "Reminders")
        binding.navMore.text = YaazhLabels.pickCompact(activity, "மேலும்", "More")

        val tabs = listOf(
            binding.navCalendar,
            binding.navPanchangam,
            binding.navFestivals,
            binding.navReminders,
            binding.navMore
        )
        tabs.forEachIndexed { idx, tv ->
            val wasSelected = tv.background != null
            val selected = idx == activeBottomTab
            val tint = if (selected) gold else creamInactive
            tv.setTextColor(tint)
            TextViewCompat.setCompoundDrawableTintList(tv, ColorStateList.valueOf(tint))
            tv.setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
            tv.background = if (selected) {
                GradientDrawable().apply {
                    setColor(gold.adjustAlpha(ACTIVE_PILL_ALPHA))
                    setStroke((ACTIVE_PILL_STROKE_DP * density).toInt().coerceAtLeast(1), goldBorder)
                    cornerRadius = ACTIVE_PILL_CORNER_DP * density
                }
            } else {
                null
            }
            if (selected && !wasSelected) {
                YaazhTransitions.animatePillPop(tv)
            }
        }
        val topBorderColor = if (palette.isDark) {
            palette.borderColor
        } else {
            goldBorder.adjustAlpha(LIGHT_NAV_TOP_BORDER_ALPHA)
        }
        val navLayers = LayerDrawable(
            arrayOf(
                ColorDrawable(topBorderColor),
                ColorDrawable(palette.chromeBarColor)
            )
        )
        navLayers.setLayerInset(1, 0, density.toInt().coerceAtLeast(1), 0, 0)
        binding.yaazhBottomNav.background = navLayers
    }

    fun showOverflowMenu(
        activity: MainActivity,
        anchor: View,
        onAction: (Int) -> Unit,
    ) {
        val d = activity.resources.displayMetrics.density
        val items = mutableListOf(
            R.id.change_view to YaazhLabels.pickUi(
                activity, "காட்சி மாற்று", "View மாற்று (Change View)", "Change view"
            ),
            R.id.go_to_today to YaazhLabels.pickUi(
                activity, "இன்று செல்", "இன்று செல் (Today)", "Go to today"
            )
        )
        if (activity.config.storedView != EVENTS_LIST_VIEW) {
            items.add(
                R.id.go_to_date to YaazhLabels.pickUi(
                    activity, "தேதிக்குச் செல்", "தேதி தேர்வு (Go to Date)", "Go to date"
                )
            )
        }
        items.add(
            R.id.filter to YaazhLabels.pickUi(
                activity, "காலண்டர் தேர்வு", "Filter Calendars", "Filter calendars"
            )
        )
        items.add(
            R.id.refresh_caldav_calendars to YaazhLabels.pickUi(
                activity, "காலண்டர் புதுப்பி", "Calendar Sync", "Sync calendars"
            )
        )
        items.add(
            R.id.settings to YaazhLabels.pickUi(
                activity, "அமைப்புகள்", "Settings", "Settings"
            )
        )
        items.add(
            R.id.about to YaazhLabels.pickUi(
                activity, "செயலி பற்றி", "About YAAZH", "About"
            )
        )

        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((6 * d).toInt(), (8 * d).toInt(), (6 * d).toInt(), (8 * d).toInt())
            background = GradientDrawable().apply {
                setColor(0xFFFFFDF7.toInt())
                cornerRadius = 16 * d
                setStroke((1.3f * d).toInt().coerceAtLeast(1), 0xFFD4A23E.toInt())
            }
            elevation = 12f * d
        }
        val popup = PopupWindow(
            container,
            (218 * d).toInt(),
            LinearLayout.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            isOutsideTouchable = true
            elevation = 14f * d
        }
        items.forEach { (id, title) ->
            container.addView(TextView(activity).apply {
                text = title
                textSize = 14.5f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(0xFF133A26.toInt())
                gravity = Gravity.CENTER_VERTICAL
                minHeight = (46 * d).toInt()
                setPadding((14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt(), (10 * d).toInt())
                setOnClickListener {
                    popup.dismiss()
                    onAction(id)
                }
            })
        }
        popup.showAsDropDown(anchor, (-168 * d).toInt(), (4 * d).toInt())
    }
}
