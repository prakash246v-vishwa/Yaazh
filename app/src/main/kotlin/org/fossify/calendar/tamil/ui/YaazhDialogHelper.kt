package org.fossify.calendar.tamil.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import org.fossify.calendar.R

/**
 * Provides consistently high-contrast Heritage-themed AlertDialogs so titles, messages,
 * and action buttons never render washed-out light text on a white dialog surface.
 */
internal object YaazhDialogHelper {
    private const val DIALOG_CORNER_DP = 18f
    private const val DIALOG_STROKE_DP = 1.2f

    fun builder(ctx: Context): AlertDialog.Builder =
        AlertDialog.Builder(ctx, R.style.YaazhLightAlertDialogTheme)

    fun showStyled(dialog: AlertDialog, ctx: Context): AlertDialog {
        dialog.show()
        styleShownDialog(dialog, ctx)
        return dialog
    }

    fun styleShownDialog(dialog: AlertDialog, ctx: Context) {
        val palette = YaazhThemeHelper.getPalette(ctx)
        val density = ctx.resources.displayMetrics.density
        dialog.window?.setBackgroundDrawable(
            GradientDrawable().apply {
                setColor(palette.cardColor)
                cornerRadius = DIALOG_CORNER_DP * density
                setStroke((DIALOG_STROKE_DP * density).toInt().coerceAtLeast(1), palette.borderColor)
            }
        )
        val titleId = ctx.resources.getIdentifier("alertTitle", "id", ctx.packageName)
            .takeIf { it != 0 } ?: androidx.appcompat.R.id.alertTitle
        dialog.findViewById<TextView>(titleId)?.apply {
            setTextColor(palette.headingColor)
            setTypeface(typeface, Typeface.BOLD)
        }
        dialog.findViewById<TextView>(android.R.id.message)?.setTextColor(palette.textColor)
        listOf(
            AlertDialog.BUTTON_POSITIVE to palette.primaryColor,
            AlertDialog.BUTTON_NEGATIVE to palette.mutedTextColor,
            AlertDialog.BUTTON_NEUTRAL to palette.accentColor
        ).forEach { (which, ink) ->
            dialog.getButton(which)?.let { btn: Button ->
                btn.setTextColor(YaazhThemeHelper.ensureReadableInk(ink, palette.cardColor, palette.textColor))
                btn.setTypeface(btn.typeface, Typeface.BOLD)
            }
        }
    }
}
