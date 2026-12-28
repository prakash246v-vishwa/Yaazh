package org.fossify.calendar.tamil.ui

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import org.fossify.calendar.R
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.engine.TamilDateCalculator
import org.fossify.calendar.tamil.models.TamilConstants
import org.joda.time.LocalDate

internal object YearTamilCardsRenderer {
    private const val CARD_H_PAD_DP = 8
    private const val CARD_V_PAD_DP = 18
    private const val CARD_CORNER_DP = 12f
    private const val CARD_MARGIN_DP = 5
    private const val TITLE_SP = 15f
    private const val SUBTITLE_SP = 12f

    private data class TamilMonthEntry(
        val tamilMonthIndex: Int,
        val gregorianSpanLabel: String,
        val gregorianMonth: Int,
    )

    private val ORDERED_MONTHS = listOf(
        TamilMonthEntry(tamilMonthIndex = 9, gregorianSpanLabel = "Jan - Feb", gregorianMonth = 1),
        TamilMonthEntry(tamilMonthIndex = 10, gregorianSpanLabel = "Feb - Mar", gregorianMonth = 2),
        TamilMonthEntry(tamilMonthIndex = 11, gregorianSpanLabel = "Mar - Apr", gregorianMonth = 3),
        TamilMonthEntry(tamilMonthIndex = 0, gregorianSpanLabel = "Apr - May", gregorianMonth = 4),
        TamilMonthEntry(tamilMonthIndex = 1, gregorianSpanLabel = "May - Jun", gregorianMonth = 5),
        TamilMonthEntry(tamilMonthIndex = 2, gregorianSpanLabel = "Jun - Jul", gregorianMonth = 6),
        TamilMonthEntry(tamilMonthIndex = 3, gregorianSpanLabel = "Jul - Aug", gregorianMonth = 7),
        TamilMonthEntry(tamilMonthIndex = 4, gregorianSpanLabel = "Aug - Sep", gregorianMonth = 8),
        TamilMonthEntry(tamilMonthIndex = 5, gregorianSpanLabel = "Sep - Oct", gregorianMonth = 9),
        TamilMonthEntry(tamilMonthIndex = 6, gregorianSpanLabel = "Oct - Nov", gregorianMonth = 10),
        TamilMonthEntry(tamilMonthIndex = 7, gregorianSpanLabel = "Nov - Dec", gregorianMonth = 11),
        TamilMonthEntry(tamilMonthIndex = 8, gregorianSpanLabel = "Dec - Jan", gregorianMonth = 12)
    )

    fun render(
        context: Context,
        grid: GridLayout,
        year: Int,
        onMonthClick: (gregorianMonth: Int) -> Unit,
    ) {
        val palette = YaazhThemeHelper.getPalette(context)
        val today = LocalDate.now()
        val currentTamilMonth = TamilDateCalculator.computeTamilDate(
            today,
            CityRepository.getSelectedCity(context)
        ).monthIndex
        val density = context.resources.displayMetrics.density
        grid.removeAllViews()

        for (entry in ORDERED_MONTHS) {
            val tamilMonth = TamilConstants.TAMIL_MONTHS[entry.tamilMonthIndex]
            val isActive = (year == today.year && entry.tamilMonthIndex == currentTamilMonth)
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(
                    (CARD_H_PAD_DP * density).toInt(),
                    (CARD_V_PAD_DP * density).toInt(),
                    (CARD_H_PAD_DP * density).toInt(),
                    (CARD_V_PAD_DP * density).toInt()
                )
                if (isActive) {
                    setBackgroundResource(R.drawable.bg_yaazh_gold_pill)
                } else {
                    YaazhThemeHelper.styleCard(this, palette, CARD_CORNER_DP)
                }
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = GridLayout.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    val margin = (CARD_MARGIN_DP * density).toInt()
                    setMargins(margin, margin, margin, margin)
                }
                setOnClickListener { onMonthClick(entry.gregorianMonth) }
            }
            val titleColor = if (isActive) {
                ContextCompat.getColor(context, R.color.yaazh_emerald_dark)
            } else {
                palette.headingColor
            }
            val subColor = if (isActive) {
                ContextCompat.getColor(context, R.color.yaazh_text_secondary)
            } else {
                palette.mutedTextColor
            }
            card.addView(
                TextView(context).apply {
                    text = YaazhLabels.pickCompact(context, tamilMonth.ta, tamilMonth.en)
                    textSize = TITLE_SP
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(titleColor)
                    gravity = Gravity.CENTER
                }
            )
            card.addView(
                TextView(context).apply {
                    text = entry.gregorianSpanLabel
                    textSize = SUBTITLE_SP
                    setTextColor(subColor)
                    gravity = Gravity.CENTER
                }
            )
            grid.addView(card)
        }
    }
}
