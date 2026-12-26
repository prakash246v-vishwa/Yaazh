package org.fossify.calendar.views

import org.junit.Assert.assertTrue
import org.junit.Test

class MonthDateBoxGeometryTest {

    @Test
    fun `festival date stays clear of artwork region for two digit dates`() {
        val cellLeft = 100f
        val cellWidth = 280f
        val pad = 6f
        val textWidth = 64f // representative two-digit bold numeral at month sizes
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
}
