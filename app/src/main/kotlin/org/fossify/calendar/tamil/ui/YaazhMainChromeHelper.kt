package org.fossify.calendar.tamil.ui

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import android.widget.PopupMenu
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

internal object YaazhMainChromeHelper {
    private const val TAB_CALENDAR = 0
    private const val ORDER_CHANGE_VIEW = 0
    private const val ORDER_TODAY = 1
    private const val ORDER_DATE = 2
    private const val ORDER_FILTER = 3
    private const val ORDER_SYNC = 4
    private const val ORDER_SETTINGS = 5
    private const val ORDER_ABOUT = 6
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
        val popup = PopupMenu(activity, anchor)
        val menu = popup.menu
        val changeTitle = YaazhLabels.pickCompact(activity, "காட்சி மாற்று", "Change view")
        menu.add(0, R.id.change_view, ORDER_CHANGE_VIEW, changeTitle)
        menu.add(0, R.id.go_to_today, ORDER_TODAY, YaazhLabels.pickCompact(activity, "இன்று செல்", "Go to today"))
        if (activity.config.storedView != EVENTS_LIST_VIEW) {
            val goDateTitle = YaazhLabels.pickCompact(activity, "தேதிக்குச் செல்", "Go to date")
            menu.add(0, R.id.go_to_date, ORDER_DATE, goDateTitle)
        }
        val filterTitle = YaazhLabels.pickCompact(activity, "காலண்டர் வடிகட்டி", "Filter calendars")
        menu.add(0, R.id.filter, ORDER_FILTER, filterTitle)
        val syncTitle = YaazhLabels.pickCompact(activity, "ஒத்திசை", "Sync calendars")
        menu.add(0, R.id.refresh_caldav_calendars, ORDER_SYNC, syncTitle)
        menu.add(0, R.id.settings, ORDER_SETTINGS, YaazhLabels.pickCompact(activity, "அமைப்புகள்", "Settings"))
        menu.add(0, R.id.about, ORDER_ABOUT, YaazhLabels.pickCompact(activity, "செயலி பற்றி", "About"))
        popup.setOnMenuItemClickListener {
            onAction(it.itemId)
            true
        }
        popup.show()
    }
}
