@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import org.fossify.calendar.tamil.ui.YaazhLabels

/**
 * Compact floating control pill shown on top of the user's real Android Home Screen
 * during [BuddyOverlayService] real-launcher preview (either Charms-only or Buddy-only).
 */
internal object AuraHomePreviewPillHelper {

    fun createPreviewBar(
        ctx: Context,
        isBuddyMode: Boolean,
        onBackToAura: () -> Unit,
        onSecondaryAction: () -> Unit,
    ): Pair<LinearLayout, WindowManager.LayoutParams> {
        val d = ctx.resources.displayMetrics.density
        val bar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((10 * d).toInt(), (7 * d).toInt(), (10 * d).toInt(), (7 * d).toInt())
            background = GradientDrawable().apply {
                setColor(0xEB0F422C.toInt())
                cornerRadius = 24 * d
                setStroke((1.5f * d).toInt().coerceAtLeast(1), 0xFFD4A23E.toInt())
            }
        }
        val backBtn = pillChip(ctx, d, YaazhLabels.pickCompact(ctx, "← Aura திரும்பு", "← Back to Aura"), false) {
            onBackToAura()
        }
        val actionLabel = if (isBuddyMode) {
            YaazhLabels.pickCompact(ctx, "▶ மீண்டும் நடி", "▶ Replay")
        } else {
            YaazhLabels.pickCompact(ctx, "✓ திரையில் வை", "✓ Keep Hanging")
        }
        val actionBtn = pillChip(ctx, d, actionLabel, true) {
            onSecondaryAction()
        }.apply {
            (layoutParams as LinearLayout.LayoutParams).marginStart = (8 * d).toInt()
        }
        bar.addView(backBtn)
        bar.addView(actionBtn)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
            y = (16 * d).toInt()
        }
        return bar to lp
    }

    private fun pillChip(
        ctx: Context,
        d: Float,
        label: String,
        goldFilled: Boolean,
        onClick: () -> Unit,
    ): TextView = TextView(ctx).apply {
        text = label
        textSize = 12.5f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(if (goldFilled) 0xFF0A3E28.toInt() else 0xFFFFFDF7.toInt())
        setPadding((12 * d).toInt(), (7 * d).toInt(), (12 * d).toInt(), (7 * d).toInt())
        background = GradientDrawable().apply {
            setColor(if (goldFilled) 0xFFF5C75B.toInt() else 0x29FFFFFF)
            cornerRadius = 18 * d
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        setOnClickListener { onClick() }
    }

    fun launchRealPhoneHomeScreen(ctx: Context) {
        runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            ctx.startActivity(homeIntent)
        }
    }

    fun returnToAuraStudio(ctx: Context, tabIndex: Int) {
        runCatching {
            val studio = Intent(ctx, PocketBuddyActivity::class.java).apply {
                putExtra(PocketBuddyActivity.EXTRA_OPEN_TAB, tabIndex)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            ctx.startActivity(studio)
        }
    }
}
