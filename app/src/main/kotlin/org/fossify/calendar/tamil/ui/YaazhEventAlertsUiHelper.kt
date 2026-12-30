@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.ui

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import org.fossify.calendar.helpers.Formatter
import org.joda.time.DateTime

/** Builds the simple unlimited (Date + Time) reminder picker UI inside EventActivity. */
internal object YaazhEventAlertsUiHelper {

    @Suppress("LongParameterList")
    fun pickDateAndTimeAlert(
        activity: Activity,
        eventStartDt: DateTime,
        initialAlertDt: DateTime?,
        use24Hour: Boolean,
        onPickedOffsetAfterStartSec: (Long) -> Unit,
    ) {
        val base = initialAlertDt ?: eventStartDt.withHourOfDay(9).withMinuteOfHour(0).withSecondOfMinute(0)
        DatePickerDialog(
            activity,
            { _, year, month0, dayOfMonth ->
                TimePickerDialog(
                    activity,
                    { _, hourOfDay, minute ->
                        val picked = DateTime(
                            year, month0 + 1, dayOfMonth, hourOfDay, minute, 0, eventStartDt.zone
                        )
                        val offsetSec = (picked.millis - eventStartDt.millis) / 1000L
                        onPickedOffsetAfterStartSec(offsetSec)
                    },
                    base.hourOfDay,
                    base.minuteOfHour,
                    use24Hour
                ).show()
            },
            base.year,
            base.monthOfYear - 1,
            base.dayOfMonth
        ).show()
    }

    @Suppress("LongParameterList")
    fun renderAlertRows(
        activity: Activity,
        container: LinearLayout,
        offsetsAfterStartSec: List<Long>,
        eventStartDt: DateTime,
        use24Hour: Boolean,
        onEditIndex: (Int) -> Unit,
        onDeleteIndex: (Int) -> Unit,
    ) {
        container.removeAllViews()
        val d = activity.resources.displayMetrics.density
        val palette = YaazhThemeHelper.getPalette(activity)
        if (offsetsAfterStartSec.isEmpty()) {
            container.addView(TextView(activity).apply {
                text = YaazhLabels.pickCompact(
                    activity,
                    "நினைவூட்டல் இல்லை — கீழே '+ நினைவூட்டல் சேர்' தட்டவும்",
                    "No reminders set — tap '+ Add Reminder' below"
                )
                textSize = 12.5f
                setTextColor(palette.mutedTextColor)
                setPadding((4 * d).toInt(), (4 * d).toInt(), (4 * d).toInt(), (6 * d).toInt())
            })
            return
        }
        offsetsAfterStartSec.forEachIndexed { idx, offsetSec ->
            val fireDt = eventStartDt.plusSeconds(offsetSec.toInt())
            val dateStr = Formatter.getDate(activity, fireDt, showYear = false)
            val timeStr = Formatter.getTime(activity, fireDt)
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding((12 * d).toInt(), (7 * d).toInt(), (8 * d).toInt(), (7 * d).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (6 * d).toInt() }
                background = GradientDrawable().apply {
                    setColor(palette.elevatedCardColor)
                    cornerRadius = 12 * d
                    setStroke((1 * d).toInt().coerceAtLeast(1), palette.borderColor)
                }
            }
            val labelTv = TextView(activity).apply {
                text = "🔔  $dateStr · $timeStr"
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(palette.textColor)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { onEditIndex(idx) }
            }
            val delBtn = TextView(activity).apply {
                text = "✕"
                textSize = 14f
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(0xFFB91C1C.toInt())
                val s = (38 * d).toInt()
                layoutParams = LinearLayout.LayoutParams(s, s)
                setOnClickListener { onDeleteIndex(idx) }
            }
            row.addView(labelTv)
            row.addView(delBtn)
            container.addView(row)
        }
    }
}
