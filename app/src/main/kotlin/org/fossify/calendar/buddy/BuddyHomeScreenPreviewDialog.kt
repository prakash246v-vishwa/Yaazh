@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.fossify.calendar.R
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.joda.time.LocalDate

/**
 * Interactive full-screen Phone Home Screen Live Preview allowing the user
 * to inspect Hanging Charms + 3D Animated Buddy on a simulated wallpaper & dock,
 * tweak touch/replay live, and confirm before applying to their real home screen.
 */
internal object BuddyHomeScreenPreviewDialog {
    enum class PreviewTarget { CHARMS_ONLY, BUDDY_ONLY }

    fun show(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        target: PreviewTarget = PreviewTarget.CHARMS_ONLY,
        onConfirmApply: () -> Unit,
    ) {
        val d = ctx.resources.displayMetrics.density
        val dialog = Dialog(ctx, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen)
        val root = FrameLayout(ctx).apply {
            setBackgroundColor(palette.backgroundColor)
        }
        val bgImg = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.art_yaazh_year_courtyard)
            alpha = 0.30f
        }
        root.addView(bgImg, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))

        root.addView(buildSimulatedHomeContent(ctx, palette, d), FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))

        var charms: PhysicsCharmsCanvasView? = null
        var stage: ScreenBuddyStageView? = null
        if (target == PreviewTarget.CHARMS_ONLY) {
            charms = PhysicsCharmsCanvasView(ctx).apply { isOverlayMode = false }
            root.addView(charms, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, (230 * d).toInt()
            ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL })
        } else {
            stage = ScreenBuddyStageView(ctx).apply { onReminderComplete = { } }
            root.addView(stage, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, (265 * d).toInt()
            ).apply {
                gravity = Gravity.BOTTOM
                bottomMargin = (92 * d).toInt()
            })
        }

        val bottomBar = buildBottomConfirmBar(ctx, palette, d, target, dialog, stage, charms, onConfirmApply)
        root.addView(bottomBar, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.BOTTOM
            setMargins((14 * d).toInt(), 0, (14 * d).toInt(), (18 * d).toInt())
        })

        dialog.setContentView(root)
        dialog.show()
        stage?.postDelayed({ stage.showGreetingEntrance() }, 250L)
    }

    private fun buildSimulatedHomeContent(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        d: Float,
    ): LinearLayout {
        val info = runCatching {
            TamilPackRepository(ctx).getDayInfo(LocalDate.now(), CityRepository.getSelectedCity(ctx))
        }.getOrNull()
        val tamilDateText = if (info != null) {
            "${info.tamilDate.month.ta} ${info.tamilDate.dayOfMonth}"
        } else {
            "யாழ் தமிழ் நாட்காட்டி"
        }

        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding((20 * d).toInt(), (170 * d).toInt(), (20 * d).toInt(), (180 * d).toInt())
        }
        val frostedCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * d).toInt(), (14 * d).toInt(), (16 * d).toInt(), (14 * d).toInt())
            background = GradientDrawable().apply {
                setColor(0xC8FAF6EC.toInt())
                cornerRadius = 22 * d
                setStroke((1.2f * d).toInt().coerceAtLeast(1), 0xFFD4A23E.toInt())
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        frostedCard.addView(TextView(ctx).apply {
            text = YaazhLabels.pickSettings(ctx, "முகப்புத் திரை முன்னோட்டம்", "Live Home Screen Preview")
            textSize = 11.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.mutedTextColor)
        })
        frostedCard.addView(TextView(ctx).apply {
            text = tamilDateText
            textSize = 21f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
            setPadding(0, (4 * d).toInt(), 0, (4 * d).toInt())
        })
        frostedCard.addView(TextView(ctx).apply {
            text = YaazhLabels.pickSettings(
                ctx,
                "மேலே உங்கள் சார்ம்ஸ் • கீழே உங்கள் Buddy — தொட்டு & நகர்த்திப் பாருங்கள்",
                "Touch charms above & watch your Buddy animate below before confirming"
            )
            textSize = 12f
            setTextColor(palette.textColor)
        })
        col.addView(frostedCard)

        val dock = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding((12 * d).toInt(), (18 * d).toInt(), (12 * d).toInt(), 0)
        }
        val icons = listOf("📞", "💬", "🌐", "📷", "🗓️")
        icons.forEach { glyph ->
            dock.addView(TextView(ctx).apply {
                text = glyph
                textSize = 22f
                gravity = Gravity.CENTER
                val s = (46 * d).toInt()
                layoutParams = LinearLayout.LayoutParams(s, s).apply {
                    marginStart = (6 * d).toInt()
                    marginEnd = (6 * d).toInt()
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(0xDDF4EFE4.toInt())
                    setStroke((1 * d).toInt().coerceAtLeast(1), 0xFFD6C7A3.toInt())
                }
            })
        }
        col.addView(dock)
        return col
    }

    @Suppress("LongParameterList")
    private fun buildBottomConfirmBar(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        d: Float,
        target: PreviewTarget,
        dialog: Dialog,
        stage: ScreenBuddyStageView?,
        charms: PhysicsCharmsCanvasView?,
        onConfirmApply: () -> Unit,
    ): LinearLayout {
        val bar = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((12 * d).toInt(), (10 * d).toInt(), (12 * d).toInt(), (10 * d).toInt())
            background = GradientDrawable().apply {
                setColor(0xF5FFF9EE.toInt())
                cornerRadius = 20 * d
                setStroke((1.3f * d).toInt().coerceAtLeast(1), palette.accentColor)
            }
        }
        val toolsRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, (8 * d).toInt())
        }
        if (target == PreviewTarget.BUDDY_ONLY) {
            toolsRow.addView(actionPill(ctx, palette, d, "▶ Replay Walk", filled = false) {
                stage?.showGreetingEntrance()
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
        } else {
            toolsRow.addView(actionPill(ctx, palette, d, "✨ Flick Charms", filled = false) {
                charms?.giveFlick()
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
        }
        toolsRow.addView(actionPill(ctx, palette, d, "✕ Close", filled = false) {
            dialog.dismiss()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = (8 * d).toInt() }
        })
        bar.addView(toolsRow)

        bar.addView(actionPill(
            ctx,
            palette,
            d,
            YaazhLabels.pickCompact(
                ctx,
                "✓ நன்றாக உள்ளது — Phone Screen-ல் பொருத்து",
                "✓ Confirm & Hang on Phone Screen"
            ),
            filled = true
        ) {
            dialog.dismiss()
            onConfirmApply()
        })
        return bar
    }

    private fun actionPill(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        d: Float,
        label: String,
        filled: Boolean,
        onClick: () -> Unit,
    ): TextView {
        return TextView(ctx).apply {
            text = label
            textSize = if (filled) 14f else 12f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (filled) 0xFF093020.toInt() else palette.headingColor)
            setPadding((12 * d).toInt(), (10 * d).toInt(), (12 * d).toInt(), (10 * d).toInt())
            background = GradientDrawable().apply {
                setColor(if (filled) 0xFFEBC86C.toInt() else Color.WHITE)
                cornerRadius = 18 * d
                setStroke((1 * d).toInt().coerceAtLeast(1), palette.accentColor)
            }
            setOnClickListener { onClick() }
        }
    }
}
