package org.fossify.calendar.tamil.ui

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.core.content.ContextCompat
import org.fossify.calendar.R
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.helpers.FLAG_ALL_DAY
import org.fossify.calendar.helpers.HERITAGE_BG_CREAM
import org.fossify.calendar.helpers.HERITAGE_BG_DARK_FOREST
import org.fossify.calendar.helpers.HERITAGE_BG_EMERALD_MIST
import org.fossify.calendar.helpers.HERITAGE_BG_TEMPLE_GOLD
import org.fossify.calendar.helpers.LOCAL_CALENDAR_ID
import org.fossify.calendar.helpers.REMINDER_NOTIFICATION
import org.fossify.calendar.helpers.REMINDER_OFF
import org.fossify.calendar.helpers.SOURCE_SIMPLE_CALENDAR
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.models.BilingualText
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.DateTimeZone
import org.joda.time.LocalDate

object YaazhThemeHelper {
    data class HeritagePalette(
        val backgroundColor: Int,
        val cardColor: Int,
        val borderColor: Int,
        val textColor: Int,
        val mutedTextColor: Int,
        val primaryColor: Int,
        val accentColor: Int,
        val headingColor: Int = primaryColor,
        val isDark: Boolean = false,
    )

    fun getPalette(context: Context, preset: Int = context.config.heritageBgPreset): HeritagePalette {
        return when (preset) {
            HERITAGE_BG_DARK_FOREST -> HeritagePalette(
                backgroundColor = ContextCompat.getColor(context, R.color.yaazh_dark_bg),
                cardColor = ContextCompat.getColor(context, R.color.yaazh_dark_card),
                borderColor = ContextCompat.getColor(context, R.color.yaazh_dark_border),
                textColor = ContextCompat.getColor(context, R.color.yaazh_dark_text),
                mutedTextColor = ContextCompat.getColor(context, R.color.yaazh_dark_text_muted),
                primaryColor = ContextCompat.getColor(context, R.color.yaazh_emerald_light),
                accentColor = ContextCompat.getColor(context, R.color.yaazh_antique_gold_bright),
                headingColor = ContextCompat.getColor(context, R.color.yaazh_antique_gold_bright),
                isDark = true
            )

            HERITAGE_BG_EMERALD_MIST -> HeritagePalette(
                backgroundColor = ContextCompat.getColor(context, R.color.yaazh_emerald_surface),
                cardColor = Color.WHITE,
                borderColor = ContextCompat.getColor(context, R.color.yaazh_emerald_light),
                textColor = ContextCompat.getColor(context, R.color.yaazh_text_primary),
                mutedTextColor = ContextCompat.getColor(context, R.color.yaazh_text_secondary),
                primaryColor = ContextCompat.getColor(context, R.color.yaazh_emerald_primary),
                accentColor = ContextCompat.getColor(context, R.color.yaazh_antique_gold)
            )

            HERITAGE_BG_TEMPLE_GOLD -> HeritagePalette(
                backgroundColor = ContextCompat.getColor(context, R.color.yaazh_antique_gold_soft),
                cardColor = ContextCompat.getColor(context, R.color.yaazh_warm_cream_card),
                borderColor = ContextCompat.getColor(context, R.color.yaazh_antique_gold),
                textColor = ContextCompat.getColor(context, R.color.yaazh_text_primary),
                mutedTextColor = ContextCompat.getColor(context, R.color.yaazh_text_gold),
                primaryColor = ContextCompat.getColor(context, R.color.yaazh_emerald_primary),
                accentColor = ContextCompat.getColor(context, R.color.yaazh_antique_gold)
            )

            else -> HeritagePalette(
                backgroundColor = ContextCompat.getColor(context, R.color.yaazh_warm_cream),
                cardColor = ContextCompat.getColor(context, R.color.yaazh_warm_cream_card),
                borderColor = ContextCompat.getColor(context, R.color.yaazh_warm_cream_border),
                textColor = ContextCompat.getColor(context, R.color.yaazh_text_primary),
                mutedTextColor = ContextCompat.getColor(context, R.color.yaazh_text_secondary),
                primaryColor = ContextCompat.getColor(context, R.color.yaazh_emerald_primary),
                accentColor = ContextCompat.getColor(context, R.color.yaazh_antique_gold)
            )
        }
    }

    fun styleCard(view: View, palette: HeritagePalette, cornerDp: Float = 14f) {
        val density = view.resources.displayMetrics.density
        view.background = GradientDrawable().apply {
            setColor(palette.cardColor)
            setStroke((1 * density).toInt().coerceAtLeast(1), palette.borderColor)
            cornerRadius = cornerDp * density
        }
    }

    fun formatBilingual(context: Context, text: BilingualText): String {
        return text.format(context.config.tamilLanguageMode)
    }

    fun applyPresetToFossifyTheme(context: Context, preset: Int) {
        context.config.heritageBgPreset = preset
        val palette = getPalette(context)
        context.config.backgroundColor = palette.backgroundColor
        context.config.textColor = palette.textColor
        context.config.primaryColor = palette.primaryColor
        context.config.accentColor = palette.accentColor
    }

    fun addObservanceToPersonalCalendar(
        activity: Activity,
        date: LocalDate,
        title: String,
        description: String,
    ) {
        val startDT = date.toDateTimeAtStartOfDay(DateTimeZone.getDefault())
        val startTS = startDT.seconds()
        val endTS = startTS
        val event = Event(
            id = null,
            startTS = startTS,
            endTS = endTS,
            title = title,
            description = description,
            reminder1Minutes = 0,
            reminder2Minutes = REMINDER_OFF,
            reminder3Minutes = REMINDER_OFF,
            reminder1Type = REMINDER_NOTIFICATION,
            timeZone = DateTimeZone.getDefault().id,
            flags = FLAG_ALL_DAY,
            calendarId = LOCAL_CALENDAR_ID,
            source = SOURCE_SIMPLE_CALENDAR
        )
        ensureBackgroundThread {
            activity.eventsHelper.insertEvent(
                event = event,
                addToCalDAV = false,
                showToasts = false
            ) {
                activity.runOnUiThread {
                    activity.toast(R.string.yaazh_added_to_calendar)
                }
            }
        }
    }
}
