@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import org.fossify.calendar.tamil.ui.YaazhThemeHelper.HeritagePalette

/**
 * Reusable slider + tappable numeric badge component used across Customization, Settings, and Pocket Buddy.
 * Dragging the slider updates smoothly; tapping the numeric pill lets the user type any exact number.
 */
internal object YaazhSliderControls {
    fun buildSliderRow(
        ctx: Context,
        palette: HeritagePalette,
        title: String,
        min: Int,
        max: Int,
        initial: Int,
        unitSuffix: String,
        onValueChanged: (Int) -> Unit,
    ): LinearLayout {
        val d = ctx.resources.displayMetrics.density
        var current = initial.coerceIn(min, max)
        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((12 * d).toInt(), (9 * d).toInt(), (12 * d).toInt(), (9 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (6 * d).toInt() }
            YaazhThemeHelper.styleCard(this, palette, 12f)
        }
        val topRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleView = TextView(ctx).apply {
            text = title
            textSize = 13.5f
            setTextColor(palette.textColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val badgeView = TextView(ctx).apply {
            text = "$current$unitSuffix"
            textSize = 12.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.pillTextColor)
            gravity = Gravity.CENTER
            minWidth = (56 * d).toInt()
            setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
            background = GradientDrawable().apply {
                setColor(palette.pillBgColor)
                cornerRadius = 14 * d
                setStroke((1 * d).toInt().coerceAtLeast(1), palette.accentColor)
            }
        }
        topRow.addView(titleView)
        topRow.addView(badgeView)
        container.addView(topRow)

        val seekBar = SeekBar(ctx).apply {
            this.max = (max - min).coerceAtLeast(1)
            progress = (current - min).coerceIn(0, this.max)
            setPadding(0, (6 * d).toInt(), 0, (2 * d).toInt())
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, prog: Int, fromUser: Boolean) {
                    val v = (min + prog).coerceIn(min, max)
                    current = v
                    badgeView.text = "$v$unitSuffix"
                    if (fromUser) onValueChanged(v)
                }

                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) = Unit
            })
        }
        badgeView.setOnClickListener {
            promptExactNumber(ctx, title, min, max, current) { typed ->
                current = typed
                badgeView.text = "$typed$unitSuffix"
                seekBar.progress = (typed - min).coerceIn(0, seekBar.max)
                onValueChanged(typed)
            }
        }
        container.addView(seekBar)
        container.tag = SliderBinding(seekBar, badgeView, min, max, unitSuffix)
        return container
    }

    fun updateSliderValue(row: LinearLayout, newValue: Int) {
        val b = row.tag as? SliderBinding ?: return
        val v = newValue.coerceIn(b.min, b.max)
        b.seekBar.progress = v - b.min
        b.badgeView.text = "$v${b.unit}"
    }

    private fun promptExactNumber(
        ctx: Context,
        title: String,
        min: Int,
        max: Int,
        current: Int,
        onApplied: (Int) -> Unit,
    ) {
        val input = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(current.toString())
            selectAll()
        }
        val dlg = YaazhDialogHelper.builder(ctx)
            .setTitle("$title ($min–$max)")
            .setView(input)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val parsed = input.text?.toString()?.trim()?.toIntOrNull()
                if (parsed != null) onApplied(parsed.coerceIn(min, max))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        YaazhDialogHelper.showStyled(dlg, ctx)
    }

    private data class SliderBinding(
        val seekBar: SeekBar,
        val badgeView: TextView,
        val min: Int,
        val max: Int,
        val unit: String,
    )
}
