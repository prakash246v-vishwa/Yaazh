@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.ui

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.fossify.calendar.R
import org.fossify.calendar.extensions.config
import org.fossify.calendar.helpers.EVENT_ID
import org.fossify.calendar.helpers.EVENT_OCCURRENCE_TS
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.HERO_PILL_AUTO_CATEGORY
import org.fossify.calendar.helpers.HERO_PILL_CREAM_GOLD
import org.fossify.calendar.helpers.HERO_PILL_EMERALD_MINT
import org.fossify.calendar.helpers.HERO_PILL_FROST_GLASS
import org.fossify.calendar.helpers.getActivityToOpen
import org.fossify.calendar.models.Event

/**
 * Renders user-customizable Day View / Panchangam hero event highlight pills
 * with configurable details (icon, time, alerts, location, stack mode) & colors.
 */
internal object YaazhHeroHighlightHelper {

    data class PillAppearance(
        val style: Int,
        val bgOverride: Int,
        val borderOverride: Int,
        val textOverride: Int,
        val showIcon: Boolean,
        val showTime: Boolean,
        val showAlerts: Boolean,
        val showLocation: Boolean,
        val stackAll: Boolean,
        val radiusPercent: Int,
        val textPercent: Int,
        val opacityPercent: Int,
    )

    fun fromConfig(ctx: Context): PillAppearance {
        val c = ctx.config
        return PillAppearance(
            style = c.heroPillStyle,
            bgOverride = c.heroPillBgColor,
            borderOverride = c.heroPillBorderColor,
            textOverride = c.heroPillTextColor,
            showIcon = c.heroPillShowIcon,
            showTime = c.heroPillShowTime,
            showAlerts = c.heroPillShowAlerts,
            showLocation = c.heroPillShowLocation,
            stackAll = c.heroPillStackAll,
            radiusPercent = c.heroPillRadiusPercent,
            textPercent = c.heroPillTextPercent,
            opacityPercent = c.heroPillOpacityPercent
        )
    }

    fun renderPills(ctx: Context, container: LinearLayout, events: List<Event>) {
        container.removeAllViews()
        val sorted = events.sortedBy { it.startTS }
        if (sorted.isEmpty()) {
            container.visibility = View.GONE
            return
        }
        val app = fromConfig(ctx)
        val density = ctx.resources.displayMetrics.density
        val visibleLimit = if (app.stackAll) 3 else 1
        sorted.take(visibleLimit).forEach { event ->
            container.addView(buildEventPill(ctx, event, app, density))
        }
        val overflow = sorted.size - visibleLimit.coerceAtMost(sorted.size)
        if (overflow > 0) {
            container.addView(TextView(ctx).apply {
                text = "+$overflow " + YaazhLabels.pickCompact(ctx, "மேலும்", "more")
                textSize = 11f * (app.textPercent / 100f).coerceIn(0.75f, 1.4f)
                gravity = Gravity.CENTER
                setPadding(0, (3 * density).toInt(), 0, 0)
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(ctx.getColor(R.color.yaazh_antique_gold_soft))
            })
        }
        container.visibility = View.VISIBLE
    }

    fun buildSamplePill(
        ctx: Context,
        title: String,
        timeStr: String,
        alertCount: Int,
        location: String,
        app: PillAppearance,
    ): LinearLayout = buildPillView(
        ctx = ctx,
        eventType = "birthday",
        rawTitle = title,
        importId = "",
        timeStr = timeStr,
        alertCount = alertCount,
        location = location,
        app = app,
        density = ctx.resources.displayMetrics.density,
        onClick = null
    )

    private fun buildEventPill(
        ctx: Context,
        event: Event,
        app: PillAppearance,
        density: Float,
    ): LinearLayout {
        val timeStr = if (event.getIsAllDay()) {
            YaazhLabels.pickCompact(ctx, "முழு நாள்", "All day")
        } else {
            Formatter.getTimeFromTS(ctx, event.startTS)
        }
        val alertCount = YaazhEventCustomAlerts.getAlertOffsetsSec(ctx, event).size
        val displayTitle = YaazhEventTitleFormatter.displayTitle(ctx, event)
        return buildPillView(
            ctx = ctx,
            eventType = event.yaazhEventType,
            rawTitle = displayTitle,
            importId = event.importId,
            timeStr = timeStr,
            alertCount = alertCount,
            location = event.location.trim(),
            app = app,
            density = density
        ) {
            Intent(ctx, getActivityToOpen(event.isTask())).apply {
                putExtra(EVENT_ID, event.id)
                putExtra(EVENT_OCCURRENCE_TS, event.startTS)
                ctx.startActivity(this)
            }
        }
    }

    @Suppress("LongParameterList")
    private fun buildPillView(
        ctx: Context,
        eventType: String,
        rawTitle: String,
        importId: String,
        timeStr: String,
        alertCount: Int,
        location: String,
        app: PillAppearance,
        density: Float,
        onClick: (() -> Unit)?,
    ): LinearLayout {
        val (bgColor, borderColor, textColor) = resolvePillColors(eventType, app)
        val iconRes = resolveIconRes(ctx, eventType, rawTitle, importId)
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((12 * density).toInt(), (7 * density).toInt(), (12 * density).toInt(), (7 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (5 * density).toInt() }
            background = GradientDrawable().apply {
                setColor(applyOpacity(bgColor, app.opacityPercent))
                cornerRadius = 16f * density * (app.radiusPercent / 100f).coerceIn(0.25f, 1.8f)
                setStroke((1.3f * density).toInt().coerceAtLeast(1), borderColor)
            }
            if (onClick != null) setOnClickListener { onClick() }
        }
        if (app.showIcon) {
            row.addView(ImageView(ctx).apply {
                val iconPx = (YaazhDesignTokens.ICON_SIZE_SMALL_DP * density).toInt()
                layoutParams = LinearLayout.LayoutParams(iconPx, iconPx).apply { marginEnd = (7 * density).toInt() }
                contentDescription = rawTitle
                YaazhArtworkHelper.applyPersonalCategoryArtwork(
                    this, eventType, rawTitle, iconRes, isDarkTheme = false
                )
            })
        }
        row.addView(TextView(ctx).apply {
            text = formatSummaryText(rawTitle, timeStr, alertCount, location, app)
            textSize = 13f * (app.textPercent / 100f).coerceIn(0.75f, 1.45f)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
        })
        return row
    }

    private fun resolveIconRes(ctx: Context, eventType: String, title: String, importId: String): Int {
        val cat = YaazhEventCategoryIcons.iconResForType(eventType)
        val pref = YaazhEventIconPrefs.iconForTitle(ctx, title)
        return when {
            cat != 0 -> cat
            pref != 0 -> pref
            else -> YaazhOccasionArtworkRegistry.resolveForEventOrNull(title, importId)
                ?.illustrationRes ?: R.drawable.art_yaazh_bell
        }
    }

    private fun formatSummaryText(
        title: String,
        timeStr: String,
        alertCount: Int,
        location: String,
        app: PillAppearance,
    ): String {
        val parts = mutableListOf(title)
        if (app.showTime && timeStr.isNotBlank()) parts.add(timeStr)
        if (app.showLocation && location.isNotBlank()) parts.add("📍 $location")
        if (app.showAlerts && alertCount > 0) parts.add("🔔 $alertCount")
        return parts.joinToString(" · ")
    }

    private fun resolvePillColors(eventType: String, app: PillAppearance): Triple<Int, Int, Int> {
        val base = when (app.style) {
            HERO_PILL_FROST_GLASS -> Triple(0x47FFFFFF, 0xCCFAF4E6.toInt(), 0xFFFFFDF7.toInt())
            HERO_PILL_EMERALD_MINT -> Triple(0xFFE1F5EB.toInt(), 0xFF3FA674.toInt(), 0xFF0A3E28.toInt())
            HERO_PILL_AUTO_CATEGORY -> autoCategoryColors(eventType)
            else -> Triple(0xFFFFF6D6.toInt(), 0xFFD4A23E.toInt(), 0xFF0A3E28.toInt())
        }
        return Triple(
            app.bgOverride.takeIf { it != 0 } ?: base.first,
            app.borderOverride.takeIf { it != 0 } ?: base.second,
            app.textOverride.takeIf { it != 0 } ?: base.third
        )
    }

    private fun autoCategoryColors(eventType: String): Triple<Int, Int, Int> = when (eventType) {
        "birthday", "wedding", "wedding_anniversary", "anniversary" ->
            Triple(0xFFFFECF2.toInt(), 0xFFE26D95.toInt(), 0xFF6B1035.toInt())
        "temple_visit", "housewarming" ->
            Triple(0xFFFFF4D4.toInt(), 0xFFD4A23E.toInt(), 0xFF6B4204.toInt())
        "medical", "work", "meeting", "appointment" ->
            Triple(0xFFE8F4FF.toInt(), 0xFF3B82F6.toInt(), 0xFF10316B.toInt())
        else ->
            Triple(0xFFFFF6D6.toInt(), 0xFFD4A23E.toInt(), 0xFF0A3E28.toInt())
    }

    private fun applyOpacity(color: Int, opacityPercent: Int): Int {
        val baseAlpha = (color ushr 24) and 0xFF
        val scaled = (baseAlpha * (opacityPercent.coerceIn(20, 100) / 100f)).toInt().coerceIn(0, 255)
        return (scaled shl 24) or (color and 0x00FFFFFF)
    }
}
