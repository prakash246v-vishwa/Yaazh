@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhThemeHelper

/** Builds the Charms hero stage, mode selector panel, and Home CTA buttons for PocketBuddyActivity. */
internal object PocketBuddyCharmsPanelHelper {

    data class TopStageCallbacks(
        val checkRahuCaution: () -> Boolean,
        val onCanvasReady: (PhysicsCharmsCanvasView) -> Unit,
        val onCharmSelected: (String) -> Unit,
        val onReordered: () -> Unit,
        val onOpenPreview: () -> Unit,
        val onOpenCustomCharm: () -> Unit,
    )

    data class StudioPanelCallbacks(
        val selectedCharm: CharmItem,
        val activeCharms: List<CharmItem>,
        val onSelectCharm: (String) -> Unit,
        val onScrollToCollection: () -> Unit,
        val onGiveFlick: () -> Unit,
        val onRemoveCharm: (String) -> Unit,
        val onOpenPreview: () -> Unit,
        val onToggleHang: (Boolean) -> Unit,
        val onModeChanged: () -> Unit,
    )

    fun buildHomeTopStage(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        d: Float,
        cb: TopStageCallbacks,
    ): LinearLayout {
        val topStage = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (238 * d).toInt()
            )
        }
        var canvasRef: PhysicsCharmsCanvasView? = null
        val actionCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.44f)
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(ctx).apply {
                text = YaazhLabels.pickSettings(ctx, "யாழ் சார்ம்ஸ்", "Lucky Charms")
                textSize = 20f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(palette.headingColor)
            })
            addView(TextView(ctx).apply {
                text = YaazhLabels.pickSettings(ctx, "திரை மேல் பதக்கங்கள்", "Pendant Collection")
                textSize = 11.5f
                setTextColor(palette.mutedTextColor)
                setPadding(0, 0, 0, (10 * d).toInt())
            })
            addView(studioHeroBtn(ctx, palette, "✨ லேசாகத் தட்டு", "✨ Give Flick", filled = false) {
                canvasRef?.giveFlick()
            })
            addView(studioHeroBtn(ctx, palette, "👁️ Home Preview", "👁️ Home Preview", filled = false) {
                cb.onOpenPreview()
            })
            addView(studioHeroBtn(ctx, palette, "✦ சொந்த Charm", "✦ Custom Charm", filled = true) {
                cb.onOpenCustomCharm()
            })
        }
        val charms = PhysicsCharmsCanvasView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.56f)
            isRahuCaution = cb.checkRahuCaution()
            onCharmSelected = { charm -> cb.onCharmSelected(charm.id) }
            onCharmsReordered = { ids ->
                BuddyStorage.setActiveCharmIds(ctx, ids)
                cb.onReordered()
            }
        }
        canvasRef = charms
        cb.onCanvasReady(charms)
        topStage.addView(actionCol)
        topStage.addView(charms)
        return topStage
    }

    fun buildDragHintView(ctx: Context, palette: YaazhThemeHelper.HeritagePalette, d: Float): TextView {
        return TextView(ctx).apply {
            text = YaazhLabels.pickCompact(
                ctx,
                "பதக்கத்தை அழுத்தி இழுத்து வரிசை மாற்றலாம் • தட்டினால் ஆடும்",
                "Hold a charm, drag to swing or reorder • Tap for ritual"
            )
            textSize = 11.5f
            gravity = Gravity.CENTER
            setTextColor(palette.mutedTextColor)
            setPadding(0, (4 * d).toInt(), 0, (8 * d).toInt())
        }
    }

    fun buildHomeStudioPanel(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        d: Float,
        cb: StudioPanelCallbacks,
    ): LinearLayout {
        val selectedCharm = cb.selectedCharm
        val activeCharms = cb.activeCharms
        val panel = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (14 * d).toInt())
            YaazhThemeHelper.styleCard(this, palette, 20f)
        }
        panel.addView(buildThumbRow(ctx, palette, activeCharms, selectedCharm, d, cb))
        panel.addView(buildHangModesRow(ctx, palette, d, cb.onModeChanged))
        panel.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, selectedCharm.nameTa, selectedCharm.nameEn)
            textSize = 19f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
            setPadding(0, (10 * d).toInt(), 0, (4 * d).toInt())
        })
        panel.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, selectedCharm.storyTa, selectedCharm.storyEn)
            textSize = 12.5f
            setTextColor(palette.mutedTextColor)
        })
        panel.addView(TextView(ctx).apply {
            val q = YaazhLabels.pickCompact(ctx, selectedCharm.quoteTa, selectedCharm.quoteEn)
            text = "“$q”"
            textSize = 13.5f
            setTypeface(typeface, Typeface.ITALIC)
            setTextColor(palette.textColor)
            setPadding(0, (6 * d).toInt(), 0, (10 * d).toInt())
        })
        val subActions = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        subActions.addView(smallPanelBtn(ctx, palette, "லேசாகத் தட்டு ✨", "Give it a flick", cb.onGiveFlick))
        if (activeCharms.size > 1) {
            subActions.addView(smallPanelBtn(ctx, palette, "நீக்கு", "Take off") {
                cb.onRemoveCharm(selectedCharm.id)
            }.apply { (layoutParams as LinearLayout.LayoutParams).marginStart = (8 * d).toInt() })
        }
        panel.addView(subActions)
        panel.addView(buildHomePreviewButton(ctx, palette, d, cb.onOpenPreview))
        panel.addView(buildHangCtaButton(ctx, palette, d, cb.onToggleHang))
        return panel
    }

    private fun buildThumbRow(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        activeCharms: List<CharmItem>,
        selected: CharmItem,
        d: Float,
        cb: StudioPanelCallbacks,
    ): LinearLayout {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, (8 * d).toInt())
        }
        activeCharms.forEach { charm ->
            val sel = charm.id == selected.id
            row.addView(ImageView(ctx).apply {
                val s = (44 * d).toInt()
                layoutParams = LinearLayout.LayoutParams(s, s).apply { marginEnd = (6 * d).toInt() }
                setPadding((4 * d).toInt(), (4 * d).toInt(), (4 * d).toInt(), (4 * d).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (sel) palette.pillBgColor else palette.elevatedCardColor)
                    setStroke(
                        ((if (sel) 2f else 1f) * d).toInt().coerceAtLeast(1),
                        if (sel) palette.accentColor else palette.borderColor
                    )
                }
                setImageBitmap(BuddyArtworkEngine.loadCharmBitmap(ctx, charm, 120))
                setOnClickListener { cb.onSelectCharm(charm.id) }
            })
        }
        row.addView(View(ctx).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        row.addView(smallPanelBtn(ctx, palette, "+ சேர்க்க", "+ Add", cb.onScrollToCollection))
        return row
    }

    private fun buildHangModesRow(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        d: Float,
        onModeChanged: () -> Unit,
    ): LinearLayout {
        val cur = BuddyStorage.hangMode(ctx)
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        HangMode.entries.forEachIndexed { idx, mode ->
            val sel = mode == cur
            row.addView(TextView(ctx).apply {
                text = YaazhLabels.pickCompact(ctx, mode.nameTa, mode.nameEn)
                textSize = 11f
                maxLines = 1
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (sel) palette.pillTextColor else palette.textColor)
                setPadding((8 * d).toInt(), (7 * d).toInt(), (8 * d).toInt(), (7 * d).toInt())
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) marginStart = (6 * d).toInt()
                }
                if (sel) {
                    YaazhThemeHelper.stylePill(this, palette, 16f)
                } else {
                    YaazhThemeHelper.styleCard(this, palette, 16f)
                }
                setOnClickListener {
                    BuddyStorage.setHangMode(ctx, mode)
                    onModeChanged()
                }
            })
        }
        return row
    }

    private fun buildHomePreviewButton(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        d: Float,
        onOpenPreview: () -> Unit,
    ): TextView = TextView(ctx).apply {
        text = YaazhLabels.pickSettings(ctx, "👁️ Home Screen-ல் முன்னோட்டம் பார்", "👁️ Preview on Home Screen")
        textSize = 13.5f
        gravity = Gravity.CENTER
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(palette.headingColor)
        YaazhThemeHelper.styleCard(this, palette, 22f)
        setPadding(0, (11 * d).toInt(), 0, (11 * d).toInt())
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = (12 * d).toInt() }
        setOnClickListener { onOpenPreview() }
    }

    private fun buildHangCtaButton(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        d: Float,
        onToggleHang: (Boolean) -> Unit,
    ): TextView {
        val overlayActive = BuddyStorage.isOverlayCharmsEnabled(ctx) && Settings.canDrawOverlays(ctx)
        return TextView(ctx).apply {
            text = if (overlayActive) {
                YaazhLabels.pickSettings(
                    ctx, "✓ திரையில் தொங்குகிறது (மறைக்க அழுத்தவும்)", "✓ Hanging on Screen (Tap to Hide)"
                )
            } else {
                YaazhLabels.pickSettings(ctx, "திரையில் தொங்கவிடு ✨", "Hang on my screen ✨")
            }
            textSize = 15f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFF093020.toInt())
            background = GradientDrawable().apply {
                setColor(0xFFEBC86C.toInt())
                cornerRadius = 24 * d
                setStroke((1.5f * d).toInt().coerceAtLeast(1), palette.accentColor)
            }
            setPadding(0, (13 * d).toInt(), 0, (13 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (12 * d).toInt() }
            setOnClickListener { onToggleHang(overlayActive) }
        }
    }

    private fun studioHeroBtn(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        ta: String,
        en: String,
        filled: Boolean,
        onTap: () -> Unit,
    ): TextView {
        val d = ctx.resources.displayMetrics.density
        return TextView(ctx).apply {
            text = YaazhLabels.pickSettings(ctx, ta, en)
            textSize = 11.5f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (filled) 0xFF093020.toInt() else palette.textColor)
            setPadding((8 * d).toInt(), (8 * d).toInt(), (8 * d).toInt(), (8 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (6 * d).toInt() }
            if (filled) {
                background = GradientDrawable().apply {
                    setColor(0xFFEBC86C.toInt())
                    cornerRadius = 16 * d
                    setStroke((1 * d).toInt().coerceAtLeast(1), palette.accentColor)
                }
            } else {
                YaazhThemeHelper.styleCard(this, palette, 16f)
            }
            setOnClickListener { onTap() }
        }
    }

    private fun smallPanelBtn(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        ta: String,
        en: String,
        onTap: () -> Unit,
    ): TextView {
        val d = ctx.resources.displayMetrics.density
        return TextView(ctx).apply {
            text = YaazhLabels.pickSettings(ctx, ta, en)
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.textColor)
            setPadding((14 * d).toInt(), (7 * d).toInt(), (14 * d).toInt(), (7 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
            YaazhThemeHelper.styleElevatedBox(this, palette, 16f)
            setOnClickListener { onTap() }
        }
    }
}
