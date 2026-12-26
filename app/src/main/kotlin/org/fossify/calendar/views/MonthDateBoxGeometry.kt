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

    private const val GEOMETRY_EPSILON = 0.01f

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

    /**
     * English date baseline Y for FESTIVAL_MODE. Positions the English date below
     * the Tamil date (top-right) with minimum vertical gap, ensuring no overlap.
     * @param cellTopY top edge of the cell
     * @param tamilTextHeight measured height of the Tamil date text
     * @param englishTextHeight measured height of the English date text
     * @param tamilTopPadding padding above Tamil date
     * @param minEnglishGap minimum gap between Tamil bottom and English baseline
     * @return baseline Y coordinate for the English date
     */
    fun festivalEnglishBaselineY(
        cellTopY: Float,
        tamilTextHeight: Float,
        englishTextHeight: Float,
        tamilTopPadding: Float = 6f,
        minEnglishGap: Float = 8f,
        cellHeight: Float = Float.MAX_VALUE,
    ): Float {
        val tamilBottom = cellTopY + tamilTopPadding + tamilTextHeight
        val preferred = tamilBottom + minEnglishGap + englishTextHeight / 2f
        val cellBottom = cellTopY + cellHeight
        val maxBaseline = cellBottom - englishTextHeight / 2f
        val minBaselineNoOverlap = tamilBottom + englishTextHeight / 2f
        return if (maxBaseline >= minBaselineNoOverlap) {
            preferred.coerceIn(minBaselineNoOverlap, maxBaseline)
        } else {
            // Narrow-cell fallback: keep date inside cell.
            maxBaseline.coerceAtLeast(cellTopY + englishTextHeight / 2f)
        }
    }

    /**
     * English date baseline Y for NORMAL_MODE. Centers the English date vertically in the cell.
     * @param cellTopY top edge of the cell
     * @param cellHeight cell height
     * @param fontMetricsTop fontMetrics.top (negative, text extends above baseline)
     * @param englishTextHeight measured height of the English date text
     * @return baseline Y coordinate for the English date
     */
    fun normalEnglishBaselineY(
        cellTopY: Float,
        cellHeight: Float,
        englishTextHeight: Float,
        fontMetricsTop: Float,
    ): Float {
        return cellTopY + (cellHeight - englishTextHeight) / 2f - fontMetricsTop
    }

    /**
     * Tamil date bottom edge Y. The Tamil date baseline is at cellTopY + tamilTopPadding +
     * tamilTextSize * TAMIL_TOP_BASELINE_FACTOR. Its bottom extends below baseline by descent.
     * Approximated here as cellTopY + tamilTopPadding + tamilTextHeight.
     * @param cellTopY top edge of the cell
     * @param tamilTextHeight measured height of the Tamil date text
     * @param tamilTopPadding padding above Tamil date
     * @return bottom edge Y of the Tamil date text
     */
    fun tamilDateBottomY(
        cellTopY: Float,
        tamilTextHeight: Float,
        tamilTopPadding: Float = 6f,
    ): Float {
        return cellTopY + tamilTopPadding + tamilTextHeight
    }

    /**
     * Checks whether English date vertically overlaps Tamil date on festival days.
     * English date top edge must be at or below Tamil date bottom + gap.
     * @param tamilBottomY bottom edge of Tamil date text
     * @param englishBaselineY baseline of English date text
     * @param englishTextHeight measured height of English date text
     * @return true if English date is vertically separated from Tamil date
     */
    fun isVerticallySeparatedFromTamil(
        tamilBottomY: Float,
        englishBaselineY: Float,
        englishTextHeight: Float,
    ): Boolean {
        val englishTop = englishBaselineY - englishTextHeight / 2f
        return englishTop >= tamilBottomY - GEOMETRY_EPSILON
    }

    /**
     * Checks whether English date stays inside cell bounds vertically.
     * @param englishBaselineY baseline of English date text
     * @param englishTextHeight measured height of English date text
     * @param cellTopY top edge of cell
     * @param cellBottomY bottom edge of cell
     * @return true if English date is inside cell vertical bounds
     */
    fun isEnglishInsideCell(
        englishBaselineY: Float,
        englishTextHeight: Float,
        cellTopY: Float,
        cellBottomY: Float,
    ): Boolean {
        val englishTop = englishBaselineY - englishTextHeight / 2f
        val englishBottom = englishBaselineY + englishTextHeight / 2f
        return englishTop >= cellTopY - GEOMETRY_EPSILON && englishBottom <= cellBottomY + GEOMETRY_EPSILON
    }
}
