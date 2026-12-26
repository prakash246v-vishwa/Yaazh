package org.fossify.calendar.views

import org.junit.Assert.assertTrue
import org.junit.Test

class MonthDateBoxGeometryTest {

    @Test
    fun `festival date stays clear of artwork region for two digit dates`() {
        val cellLeft = 100f
        val cellWidth = 280f
        val pad = 6f
        val textWidth = 64f
        val center = MonthDateBoxGeometry.festivalDateCenterX(cellLeft, cellWidth, textWidth, pad)
        val artworkRight = cellLeft + cellWidth * MonthDateBoxGeometry.FESTIVAL_ARTWORK_WIDTH_RATIO + pad
        val dateLeft = center - textWidth / 2f
        val dateRight = center + textWidth / 2f
        assertTrue("date left $dateLeft must be >= artwork right $artworkRight", dateLeft >= artworkRight - 0.01f)
        assertTrue("date right $dateRight must stay inside cell", dateRight <= cellLeft + cellWidth - pad + 0.01f)
    }

    @Test
    fun `festival date stays clear of artwork region for one digit dates`() {
        val cellLeft = 0f
        val cellWidth = 220f
        val pad = 4f
        val textWidth = 36f
        val center = MonthDateBoxGeometry.festivalDateCenterX(cellLeft, cellWidth, textWidth, pad)
        val artworkRight = cellLeft + cellWidth * MonthDateBoxGeometry.FESTIVAL_ARTWORK_WIDTH_RATIO + pad
        assertTrue(center - textWidth / 2f >= artworkRight - 0.01f)
        assertTrue(center + textWidth / 2f <= cellLeft + cellWidth - pad + 0.01f)
    }

    @Test
    fun `festival date center moves right of cell center`() {
        val center = MonthDateBoxGeometry.festivalDateCenterX(0f, 280f, 64f, 6f)
        assertTrue(center > 140f)
    }

    @Test
    fun `artwork left is anchored at cell left plus padding`() {
        val left = MonthDateBoxGeometry.festivalArtworkLeft(50f, 8f)
        assertTrue(left == 58f)
    }

    // --- Vertical separation tests ---

    @Test
    fun `english date baseline is below tamil date bottom on festival days`() {
        val cellTopY = 0f
        val tamilTextHeight = 20f
        val englishTextHeight = 34f
        val baseline = MonthDateBoxGeometry.festivalEnglishBaselineY(cellTopY, tamilTextHeight, englishTextHeight)
        val tamilBottom = cellTopY + 6f + tamilTextHeight // tamilTopPadding=6dp
        assertTrue(
            "english baseline $baseline must be >= tamil bottom $tamilBottom + gap",
            baseline >= tamilBottom + 8f - 0.01f
        )
    }

    @Test
    fun `english date does not vertically overlap tamil date on festival days`() {
        val cellTopY = 0f
        val tamilTextHeight = 20f
        val englishTextHeight = 34f
        val baseline = MonthDateBoxGeometry.festivalEnglishBaselineY(cellTopY, tamilTextHeight, englishTextHeight)
        val tamilBottom = cellTopY + 6f + tamilTextHeight
        assertTrue(MonthDateBoxGeometry.isVerticallySeparatedFromTamil(tamilBottom, baseline, englishTextHeight))
    }

    @Test
    fun `english date stays inside cell vertically on festival days`() {
        val cellTopY = 0f
        val cellHeight = 100f
        val cellBottomY = cellTopY + cellHeight
        val tamilTextHeight = 18f
        val englishTextHeight = 30f
        val baseline = MonthDateBoxGeometry.festivalEnglishBaselineY(cellTopY, tamilTextHeight, englishTextHeight)
        assertTrue(MonthDateBoxGeometry.isEnglishInsideCell(baseline, englishTextHeight, cellTopY, cellBottomY))
    }

    @Test
    fun `english date stays inside cell vertically on festival days with small cell`() {
        val cellTopY = 0f
        val cellHeight = 60f // small narrow cell
        val cellBottomY = cellTopY + cellHeight
        val tamilTextHeight = 16f
        val englishTextHeight = 24f
        val baseline = MonthDateBoxGeometry.festivalEnglishBaselineY(cellTopY, tamilTextHeight, englishTextHeight)
        assertTrue(MonthDateBoxGeometry.isEnglishInsideCell(baseline, englishTextHeight, cellTopY, cellBottomY))
    }

    @Test
    fun `normal english date is vertically centered in cell`() {
        val cellTopY = 0f
        val cellHeight = 100f
        val englishTextHeight = 34f
        val fontMetricsTop = -26f
        val fontMetricsBottom = 8f
        val baseline = MonthDateBoxGeometry.normalEnglishBaselineY(
            cellTopY, cellHeight, englishTextHeight, fontMetricsTop
        )
        // Visual center of text = baseline + (top + bottom) / 2
        val textCenterY = baseline + (fontMetricsTop + fontMetricsBottom) / 2f
        val cellCenterY = cellTopY + cellHeight / 2f
        assertTrue(
            "text center $textCenterY should be near cell center $cellCenterY",
            kotlin.math.abs(textCenterY - cellCenterY) < 0.01f
        )
    }

    @Test
    fun `english date does not intersect tamil date across realistic cell sizes`() {
        val cellSizes = listOf(80f, 100f, 120f, 140f)
        val tamilHeights = listOf(14f, 18f, 22f)
        val englishHeights = listOf(24f, 30f, 34f)

        for (cellHeight in cellSizes) {
            for (tamilHeight in tamilHeights) {
                for (englishHeight in englishHeights) {
                    val cellTopY = 0f
                    val baseline = MonthDateBoxGeometry.festivalEnglishBaselineY(
                        cellTopY, tamilHeight, englishHeight, cellHeight = cellHeight
                    )
                    val tamilBottom = cellTopY + 6f + tamilHeight
                    assertTrue(
                        "No Tamil overlap: cellHeight=$cellHeight, " +
                            "tamilHeight=$tamilHeight, englishHeight=$englishHeight",
                        MonthDateBoxGeometry.isVerticallySeparatedFromTamil(
                            tamilBottom, baseline, englishHeight
                        )
                    )
                    val inside = MonthDateBoxGeometry.isEnglishInsideCell(
                        baseline, englishHeight, cellTopY, cellTopY + cellHeight
                    )
                    assertTrue(
                        "Inside cell: cellHeight=$cellHeight, " +
                            "tamilHeight=$tamilHeight, englishHeight=$englishHeight",
                        inside
                    )
                }
            }
        }
    }

    @Test
    fun `festival english date stays inside small narrow cell with adaptive fallback`() {
        val cellTopY = 0f
        val cellHeight = 72f
        val tamilHeight = 20f
        val englishHeight = 30f
        val baseline = MonthDateBoxGeometry.festivalEnglishBaselineY(
            cellTopY, tamilHeight, englishHeight, cellHeight = cellHeight
        )
        val inside = MonthDateBoxGeometry.isEnglishInsideCell(
            baseline, englishHeight, cellTopY, cellTopY + cellHeight
        )
        assertTrue("English date should remain inside small cell", inside)
    }

    @Test
    fun `festival date horizontal and vertical separation combined`() {
        val cellLeft = 0f
        val cellWidth = 280f
        val pad = 6f
        val textWidth = 64f
        val center = MonthDateBoxGeometry.festivalDateCenterX(cellLeft, cellWidth, textWidth, pad)
        val artworkRight = cellLeft + cellWidth * MonthDateBoxGeometry.FESTIVAL_ARTWORK_WIDTH_RATIO + pad
        val dateLeft = center - textWidth / 2f
        val dateRight = center + textWidth / 2f

        // Horizontal: no overlap with artwork
        assertTrue("date left must be >= artwork right", dateLeft >= artworkRight - 0.01f)
        assertTrue("date right must stay inside cell", dateRight <= cellLeft + cellWidth - pad + 0.01f)

        // Vertical: no overlap with tamil date
        val cellTopY = 0f
        val cellHeight = 100f
        val tamilTextHeight = 18f
        val englishTextHeight = 30f
        val baseline = MonthDateBoxGeometry.festivalEnglishBaselineY(cellTopY, tamilTextHeight, englishTextHeight)
        val tamilBottom = cellTopY + 6f + tamilTextHeight
        assertTrue(MonthDateBoxGeometry.isVerticallySeparatedFromTamil(tamilBottom, baseline, englishTextHeight))
        val inside = MonthDateBoxGeometry.isEnglishInsideCell(
            baseline, englishTextHeight, cellTopY, cellTopY + cellHeight
        )
        assertTrue(inside)
    }
}
