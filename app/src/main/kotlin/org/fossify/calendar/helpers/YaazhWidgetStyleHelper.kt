@file:Suppress("MagicNumber")

package org.fossify.calendar.helpers

import android.content.Context
import android.widget.RemoteViews
import org.fossify.calendar.R
import org.fossify.calendar.extensions.config
import org.fossify.calendar.tamil.ui.YaazhThemeHelper

/**
 * Shared OriginOS 7 inspired Frosted Glass & Heritage visual token resolver
 * for all 5 YAAZH home-screen widgets. Defaults to Frosted Clear Glass so user
 * wallpapers softly shine through while Tamil & English text stays high-contrast.
 */
internal object YaazhWidgetStyleHelper {
    data class WidgetStyle(
        val isDark: Boolean,
        val bgDrawableRes: Int,
        val innerCardDrawableRes: Int,
        val badgeBgDrawableRes: Int,
        val titleColor: Int,
        val primaryTextColor: Int,
        val mutedTextColor: Int,
        val goldTextColor: Int,
        val badgeTextColor: Int,
    )

    fun resolve(context: Context, explicitGlassMode: Int? = null): WidgetStyle {
        val mode = explicitGlassMode ?: context.config.widgetGlassStyle
        return when (mode) {
            WIDGET_GLASS_EMERALD -> WidgetStyle(
                isDark = true,
                bgDrawableRes = R.drawable.bg_yaazh_widget_glass_emerald,
                innerCardDrawableRes = R.drawable.bg_yaazh_widget_glass_inner_emerald,
                badgeBgDrawableRes = R.drawable.bg_yaazh_widget_badge_gold,
                titleColor = 0xFFFFE599.toInt(),
                primaryTextColor = 0xFFFFFBF2.toInt(),
                mutedTextColor = 0xFFE3ECE6.toInt(),
                goldTextColor = 0xFFF7CE68.toInt(),
                badgeTextColor = 0xFFFFF2C4.toInt()
            )
            WIDGET_GLASS_SMOKE -> WidgetStyle(
                isDark = true,
                bgDrawableRes = R.drawable.bg_yaazh_widget_glass_smoke,
                innerCardDrawableRes = R.drawable.bg_yaazh_widget_glass_inner_smoke,
                badgeBgDrawableRes = R.drawable.bg_yaazh_widget_badge_gold,
                titleColor = 0xFFF7CE68.toInt(),
                primaryTextColor = 0xFFF9F5EC.toInt(),
                mutedTextColor = 0xFFD0DBD3.toInt(),
                goldTextColor = 0xFFF5C75B.toInt(),
                badgeTextColor = 0xFFFFECB3.toInt()
            )
            WIDGET_GLASS_CREAM -> WidgetStyle(
                isDark = false,
                bgDrawableRes = R.drawable.bg_yaazh_widget_cream,
                innerCardDrawableRes = R.drawable.bg_yaazh_widget_inner_card_cream,
                badgeBgDrawableRes = R.drawable.bg_yaazh_widget_badge_emerald,
                titleColor = 0xFF0F5132.toInt(),
                primaryTextColor = 0xFF1A241E.toInt(),
                mutedTextColor = 0xFF56635A.toInt(),
                goldTextColor = 0xFF8E610B.toInt(),
                badgeTextColor = 0xFFFAF4E6.toInt()
            )
            else -> WidgetStyle(
                isDark = false,
                bgDrawableRes = R.drawable.bg_yaazh_widget_glass_frost,
                innerCardDrawableRes = R.drawable.bg_yaazh_widget_glass_inner_frost,
                badgeBgDrawableRes = R.drawable.bg_yaazh_widget_badge_emerald,
                titleColor = 0xFF0A4027.toInt(),
                primaryTextColor = 0xFF111C16.toInt(),
                mutedTextColor = 0xFF394B40.toInt(),
                goldTextColor = 0xFF7D5206.toInt(),
                badgeTextColor = 0xFFFFFBF2.toInt()
            )
        }
    }

    fun resolveForTextColor(context: Context, textColor: Int): WidgetStyle {
        val textLum = YaazhThemeHelper.relativeLuminance(textColor)
        return resolve(context, if (textLum >= 0.45) WIDGET_GLASS_SMOKE else context.config.widgetGlassStyle)
    }

    fun applyCardBackground(views: RemoteViews, bgViewId: Int, style: WidgetStyle) {
        views.setImageViewResource(bgViewId, style.bgDrawableRes)
        views.setInt(bgViewId, "setColorFilter", 0)
    }
}
