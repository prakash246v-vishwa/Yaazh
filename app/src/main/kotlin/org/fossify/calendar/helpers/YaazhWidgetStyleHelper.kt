@file:Suppress("MagicNumber")

package org.fossify.calendar.helpers

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import org.fossify.calendar.R
import org.fossify.calendar.extensions.config
import org.fossify.calendar.tamil.ui.YaazhThemeHelper

/**
 * Shared Heritage theme & visual token resolver for YAAZH home-screen widgets.
 * Replaces flat white Fossify defaults with deep obsidian-emerald / warm cream
 * cards, gold accents, and crisp legible text over any phone wallpaper.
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

    fun resolve(context: Context, explicitBgMode: Int? = null): WidgetStyle {
        val useDark = when (explicitBgMode) {
            1 -> true
            2 -> false
            3 -> true
            else -> {
                val cfgBg = context.config.widgetBgColor
                val isUntouchedDefaultWhite = (cfgBg and 0x00FFFFFF) == 0x00FFFFFF
                if (isUntouchedDefaultWhite) {
                    YaazhThemeHelper.isDarkActive(context)
                } else {
                    YaazhThemeHelper.relativeLuminance(cfgBg) < 0.45
                }
            }
        }
        val isTranslucent = explicitBgMode == 3
        return when {
            isTranslucent -> WidgetStyle(
                isDark = true,
                bgDrawableRes = R.drawable.bg_yaazh_widget_translucent,
                innerCardDrawableRes = R.drawable.bg_yaazh_widget_inner_card_dark,
                badgeBgDrawableRes = R.drawable.bg_yaazh_widget_badge_gold,
                titleColor = 0xFFF5C75B.toInt(),
                primaryTextColor = 0xFFF8F3E8.toInt(),
                mutedTextColor = 0xFFD0DBD3.toInt(),
                goldTextColor = 0xFFF5C75B.toInt(),
                badgeTextColor = 0xFFFFE599.toInt()
            )
            useDark -> WidgetStyle(
                isDark = true,
                bgDrawableRes = R.drawable.bg_yaazh_widget_dark,
                innerCardDrawableRes = R.drawable.bg_yaazh_widget_inner_card_dark,
                badgeBgDrawableRes = R.drawable.bg_yaazh_widget_badge_gold,
                titleColor = 0xFFF5C75B.toInt(),
                primaryTextColor = 0xFFF7F1E3.toInt(),
                mutedTextColor = 0xFFB8C7BE.toInt(),
                goldTextColor = 0xFFF2C55A.toInt(),
                badgeTextColor = 0xFFFFE499.toInt()
            )
            else -> WidgetStyle(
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
        }
    }

    fun resolveForTextColor(context: Context, textColor: Int): WidgetStyle {
        val textLum = YaazhThemeHelper.relativeLuminance(textColor)
        return resolve(context, if (textLum < 0.45) 2 else 1)
    }

    fun applyCardBackground(views: RemoteViews, bgViewId: Int, style: WidgetStyle) {
        views.setImageViewResource(bgViewId, style.bgDrawableRes)
        views.setInt(bgViewId, "setColorFilter", Color.TRANSPARENT)
        views.setViewVisibility(bgViewId, View.VISIBLE)
    }
}
