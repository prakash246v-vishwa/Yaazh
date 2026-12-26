package org.fossify.calendar.views

/**
 * Pure geometry for the Intelligent Monthly Date Box Layout.
 *
 * NORMAL_MODE: English date centred (handled by caller using the cell centre).
 * FESTIVAL_MODE: major festival artwork occupies the middle-left region and the
 * English date is centred inside the reserved middle-right region, so the two
 * never intersect. All values derive from the actual cell width, the measured
 * date-text width and density-based padding — no device-specific pixels.
 */
internal object MonthDateBoxGeometry {

    /** Fraction of the cell width reserved for major festival artwork (left). */
    const val FESTIVAL_ARTWORK_WIDTH_RATIO = 0.44f

    /** Preferred centre of the English date inside the right region (cell fraction). */
    const val FESTIVAL_DATE_CENTER_RATIO = 0.76f

    fun festivalArtworkLeft(cellLeft: Float, padPx: Float): Float = cellLeft + padPx

    fun festivalArtworkMaxWidth(cellWidth: Float): Float =
        cellWidth * FESTIVAL_ARTWORK_WIDTH_RATIO

    /**
     * Centre-x for the English date in FESTIVAL_MODE. The text span
     * [center - textWidth/2, center + textWidth/2] is kept at or after the
     * artwork region end and inside the cell's right padding.
     */
    fun festivalDateCenterX(
        cellLeft: Float,
        cellWidth: Float,
        textWidth: Float,
        padPx: Float,
    ): Float {
        val halfText = textWidth / 2f
        val artworkRight = cellLeft + cellWidth * FESTIVAL_ARTWORK_WIDTH_RATIO + padPx
        val minCenter = artworkRight + halfText
        val maxCenter = cellLeft + cellWidth - padPx - halfText
        val desired = cellLeft + cellWidth * FESTIVAL_DATE_CENTER_RATIO
        return desired.coerceIn(minCenter, maxOf(maxCenter, minCenter))
    }
}
