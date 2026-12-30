@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.toast
import kotlin.math.sin

@Suppress("TooManyFunctions")
internal object PocketBuddyStudioTabs {
    fun buildCollectionTab(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        selectedTheme: CharmTheme,
        onFilterChanged: (CharmTheme) -> Unit,
        onCreateCustomCharm: () -> Unit,
        onDataChanged: () -> Unit,
    ): View {
        val d = ctx.resources.displayMetrics.density
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt(), (16 * d).toInt())
        }
        appendCollectionSection(root, ctx, palette, selectedTheme, onFilterChanged, onCreateCustomCharm, onDataChanged)
        return ScrollView(ctx).apply { addView(root) }
    }

    @Suppress("LongParameterList")
    fun appendCollectionSection(
        root: LinearLayout,
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        selectedTheme: CharmTheme,
        onFilterChanged: (CharmTheme) -> Unit,
        onCreateCustomCharm: () -> Unit,
        onDataChanged: () -> Unit,
    ) {
        val d = ctx.resources.displayMetrics.density
        val activeIds = BuddyStorage.activeCharmIds(ctx)
        root.addView(
            buildSectionHeaderRow(
                ctx, palette,
                "அதிர்ஷ்டப் பதக்கங்கள் (${activeIds.size}/4)",
                "Lucky Charms (${activeIds.size}/4 hung)",
                "+ சொந்தம்", "+ Custom", 12, onCreateCustomCharm
            )
        )
        root.addView(buildThemeFilterScroller(ctx, palette, selectedTheme, d, onFilterChanged))

        val filtered = BuddyStorage.allCharms(ctx).filter {
            selectedTheme == CharmTheme.ALL || it.theme == selectedTheme
        }
        val grid = GridLayout(ctx).apply { columnCount = 2 }
        filtered.forEach { charm ->
            grid.addView(buildCharmGridCard(ctx, palette, charm, charm.id in activeIds, onDataChanged))
        }
        root.addView(grid)
    }

    private fun buildThemeFilterScroller(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        selectedTheme: CharmTheme,
        d: Float,
        onFilterChanged: (CharmTheme) -> Unit,
    ): android.widget.HorizontalScrollView {
        val filterRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (8 * d).toInt(), 0, (10 * d).toInt())
        }
        CharmTheme.entries.forEach { t ->
            val sel = t == selectedTheme
            filterRow.addView(TextView(ctx).apply {
                text = YaazhLabels.pickCompact(ctx, t.nameTa, t.nameEn)
                textSize = 11.5f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (sel) palette.pillTextColor else palette.textColor)
                setPadding((11 * d).toInt(), (6 * d).toInt(), (11 * d).toInt(), (6 * d).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = (6 * d).toInt() }
                if (sel) {
                    YaazhThemeHelper.stylePill(this, palette, 16f)
                } else {
                    YaazhThemeHelper.styleCard(this, palette, 16f)
                }
                setOnClickListener { onFilterChanged(t) }
            })
        }
        return android.widget.HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
            addView(filterRow)
        }
    }

    private fun buildCharmGridCard(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        charm: CharmItem,
        equipped: Boolean,
        onDataChanged: () -> Unit,
    ): LinearLayout {
        val d = ctx.resources.displayMetrics.density
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding((10 * d).toInt(), (12 * d).toInt(), (10 * d).toInt(), (10 * d).toInt())
            layoutParams = GridLayout.LayoutParams().apply {
                width = 0
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins((5 * d).toInt(), (5 * d).toInt(), (5 * d).toInt(), (5 * d).toInt())
            }
            background = GradientDrawable().apply {
                setColor(if (equipped) palette.pillBgColor else palette.cardColor)
                cornerRadius = 14 * d
                val strokeColor = if (equipped) palette.accentColor else palette.borderColor
                setStroke(((if (equipped) 2f else 1f) * d).toInt().coerceAtLeast(1), strokeColor)
            }
        }
        card.addView(ImageView(ctx).apply {
            val s = (68 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(s, s)
            setImageBitmap(BuddyArtworkEngine.loadCharmBitmap(ctx, charm, 160))
        })
        card.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, charm.nameTa, charm.nameEn)
            textSize = 13f
            gravity = Gravity.CENTER
            maxLines = 1
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.textColor)
            setPadding(0, (6 * d).toInt(), 0, (2 * d).toInt())
        })
        card.addView(TextView(ctx).apply {
            text = if (equipped) {
                YaazhLabels.pickCompact(ctx, "திரையில் ✓", "Equipped ✓")
            } else {
                YaazhLabels.pickCompact(ctx, "+ தொங்கவிடு", "+ Hang")
            }
            textSize = 11.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (equipped) palette.headingColor else palette.mutedTextColor)
        })
        card.setOnClickListener { toggleEquipCharm(ctx, charm, onDataChanged) }
        if (charm.isCustom) {
            card.setOnLongClickListener {
                BuddyStorage.deleteCustomCharm(ctx, charm.id)
                BuddyOverlayService.sync(ctx)
                onDataChanged()
                true
            }
        }
        return card
    }

    private fun toggleEquipCharm(ctx: Context, charm: CharmItem, onDataChanged: () -> Unit) {
        val cur = BuddyStorage.activeCharmIds(ctx).toMutableList()
        if (charm.id in cur) {
            if (cur.size > 1) {
                cur.remove(charm.id)
            } else {
                ctx.toast(YaazhLabels.pickCompact(ctx, "குறைந்தது 1 charm இருக்க வேண்டும்", "Keep at least 1 charm"))
            }
        } else {
            if (cur.size >= 4) cur.removeAt(0)
            cur.add(charm.id)
        }
        BuddyStorage.setActiveCharmIds(ctx, cur)
        BuddySoundPlayer.play(ctx, charm.sound)
        BuddyOverlayService.sync(ctx)
        onDataChanged()
    }

    @Suppress("LongParameterList")
    fun buildBuddyTab(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        onCreateCustomBuddy: () -> Unit,
        onPreviewBuddyHome: () -> Unit,
        onAddReminder: () -> Unit,
        onEditReminder: (BuddyReminderItem) -> Unit,
        onDataChanged: () -> Unit,
    ): View {
        val d = ctx.resources.displayMetrics.density
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt(), (24 * d).toInt())
        }
        val previewBox = android.widget.FrameLayout(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (220 * d).toInt()
            ).apply { bottomMargin = (10 * d).toInt() }
            YaazhThemeHelper.styleCard(this, palette, 18f)
        }
        val stage = ScreenBuddyStageView(ctx).apply {
            onReminderComplete = {
                ctx.toast(YaazhLabels.pickSettings(ctx, "சூப்பர் Buddy! ✨", "Completed! ✨"))
            }
        }
        previewBox.addView(
            stage,
            android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        root.addView(previewBox)
        root.addView(
            buildSectionHeaderRow(
                ctx, palette,
                "உங்கள் Screen Buddy", "Your Screen Buddy",
                "+ சொந்த Buddy", "+ Custom Buddy", 0, onCreateCustomBuddy
            )
        )
        val buddyStrip = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (8 * d).toInt(), 0, (10 * d).toInt())
        }
        val activeBuddy = BuddyStorage.activeBuddy(ctx)
        BuddyStorage.allBuddies(ctx).forEach { b ->
            val sel = b.id == activeBuddy.id
            buddyStrip.addView(buildSingleBuddyCard(ctx, palette, b, sel, d, {
                stage.showGreetingEntrance()
            }, onDataChanged))
        }
        root.addView(android.widget.HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
            addView(buddyStrip)
        })
        root.addView(
            BuddyCustomCreatorDialogs.buildOutfitAndColorStrip(ctx, palette, d, {
                stage.showGreetingEntrance()
            }, onDataChanged)
        )
        root.addView(TextView(ctx).apply {
            text = YaazhLabels.pickSettings(ctx, "👁️ Home Screen-ல் Buddy-ஐப் பார்", "👁️ Preview Buddy on Phone Home")
            textSize = 13f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.pillTextColor)
            setPadding(0, (10 * d).toInt(), 0, (10 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (8 * d).toInt() }
            YaazhThemeHelper.stylePill(this, palette, 16f)
            setOnClickListener { onPreviewBuddyHome() }
        })
        root.addView(
            org.fossify.calendar.tamil.ui.YaazhSliderControls.buildSliderRow(
                ctx,
                palette,
                YaazhLabels.pickSettings(ctx, "Buddy அசைவு வேகம்", "Animation Speed"),
                30,
                150,
                BuddyStorage.buddySpeedPercent(ctx),
                "%"
            ) { v ->
                BuddyStorage.setBuddySpeedPercent(ctx, v)
                stage.reloadFromStorage()
            }
        )
        val streak = BuddyStorage.streakCount(ctx)
        root.addView(TextView(ctx).apply {
            text = "🔥 " + YaazhLabels.pickSettings(ctx, "தொடர் சாதனை: $streak நாள்", "Habit Streak: $streak days")
            textSize = 12.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
            setPadding((12 * d).toInt(), (8 * d).toInt(), (12 * d).toInt(), (8 * d).toInt())
            YaazhThemeHelper.styleElevatedBox(this, palette, 12f)
        })
        root.addView(
            PocketBuddyCustomizeBuilder.pillBtn(
                ctx, palette,
                "🤖 சொந்த Buddy உருவாக்குவது எப்படி? (Guide)",
                "🤖 Custom Buddy Guide & Copy Prompts"
            ) { BuddyCustomAiCreatorHelper.showCreatorGuide(ctx) }
        )
        root.addView(
            buildSectionHeaderRow(
                ctx, palette,
                "நாளாந்த ஸ்மார்ட் நினைவூட்டல்கள்", "Smart Habit Reminders",
                "+ புதியது", "+ Add", 14, onAddReminder
            )
        )
        BuddyStorage.allReminders(ctx).forEach { r ->
            root.addView(buildReminderCard(ctx, palette, r, onEditReminder, { rem ->
                val title = YaazhLabels.pickCompact(ctx, rem.titleTa, rem.titleEn)
                val msg = YaazhLabels.pickCompact(ctx, rem.messageTa, rem.messageEn)
                stage.presentReminder(rem.id, title, msg, showSnooze = true)
            }, onDataChanged))
        }
        return ScrollView(ctx).apply { addView(root) }
    }

    private fun buildSectionHeaderRow(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        titleTa: String,
        titleEn: String,
        btnTa: String,
        btnEn: String,
        topPadDp: Int,
        onAction: () -> Unit,
    ): LinearLayout {
        val d = ctx.resources.displayMetrics.density
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            if (topPadDp > 0) setPadding(0, (topPadDp * d).toInt(), 0, (6 * d).toInt())
            addView(TextView(ctx).apply {
                text = YaazhLabels.pickCompact(ctx, titleTa, titleEn)
                textSize = 15.5f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(palette.headingColor)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(PocketBuddyCustomizeBuilder.pillBtn(ctx, palette, btnTa, btnEn) { onAction() })
        }
    }

    private fun buildSingleBuddyCard(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        b: BuddyProfile,
        sel: Boolean,
        d: Float,
        onMeetBuddy: () -> Unit,
        onDataChanged: () -> Unit,
    ): LinearLayout {
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding((10 * d).toInt(), (10 * d).toInt(), (10 * d).toInt(), (10 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                (124 * d).toInt(), LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = (8 * d).toInt() }
            background = GradientDrawable().apply {
                setColor(if (sel) palette.pillBgColor else palette.cardColor)
                cornerRadius = 14 * d
                setStroke(
                    ((if (sel) 2f else 1f) * d).toInt().coerceAtLeast(1),
                    if (sel) palette.accentColor else palette.borderColor
                )
            }
        }
        card.addView(ImageView(ctx).apply {
            val s = (74 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(s, s)
            setImageBitmap(BuddyArtworkEngine.loadBuddyBitmap(ctx, b, 200))
        })
        card.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, b.nameTa, b.nameEn)
            textSize = 12f
            maxLines = 2
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.textColor)
            setPadding(0, (6 * d).toInt(), 0, 0)
        })
        card.setOnClickListener {
            BuddyStorage.setActiveBuddyId(ctx, b.id)
            BuddySoundPlayer.play(ctx, CharmSound.CHIME)
            onMeetBuddy()
            onDataChanged()
        }
        if (b.isCustom) {
            card.setOnLongClickListener {
                BuddyStorage.deleteCustomBuddy(ctx, b.id)
                onDataChanged()
                true
            }
        }
        return card
    }

    @Suppress("LongParameterList")
    private fun buildReminderCard(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        item: BuddyReminderItem,
        onEdit: (BuddyReminderItem) -> Unit,
        onPreview: (BuddyReminderItem) -> Unit,
        onChanged: () -> Unit,
    ): LinearLayout {
        val d = ctx.resources.displayMetrics.density
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((12 * d).toInt(), (10 * d).toInt(), (10 * d).toInt(), (10 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (8 * d).toInt() }
            YaazhThemeHelper.styleCard(this, palette, 14f)
        }
        card.addView(TextView(ctx).apply {
            text = item.emoji
            textSize = 22f
            setPadding(0, 0, (10 * d).toInt(), 0)
        })
        val infoCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        infoCol.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, item.titleTa, item.titleEn)
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.textColor)
        })
        val timeText = if (item.repeatIntervalMinutes > 0) {
            YaazhLabels.pickCompact(
                ctx,
                "ஒவ்வொரு ${item.repeatIntervalMinutes / 60} மணிக்கும் • ${item.messageTa}",
                "Every ${item.repeatIntervalMinutes / 60}h • ${item.messageEn}"
            )
        } else {
            "%02d:%02d • %s".format(
                item.hour,
                item.minute,
                YaazhLabels.pickCompact(ctx, item.messageTa, item.messageEn)
            )
        }
        infoCol.addView(TextView(ctx).apply {
            text = timeText
            textSize = 11.5f
            maxLines = 2
            setTextColor(palette.mutedTextColor)
        })
        card.addView(infoCol)
        card.addView(SwitchCompat(ctx).apply {
            isChecked = item.enabled
            setOnCheckedChangeListener { _, checked ->
                val list = BuddyStorage.allReminders(ctx).map {
                    if (it.id == item.id) it.copy(enabled = checked) else it
                }
                BuddyStorage.saveReminders(ctx, list)
                BuddyReminderScheduler.rescheduleAll(ctx)
            }
        })
        card.addView(TextView(ctx).apply {
            text = "▶"
            textSize = 14f
            gravity = Gravity.CENTER
            minWidth = (38 * d).toInt()
            minHeight = (38 * d).toInt()
            setTextColor(palette.headingColor)
            setOnClickListener { onPreview(item) }
        })
        card.addView(TextView(ctx).apply {
            text = "🗑️"
            textSize = 17f
            gravity = Gravity.CENTER
            minWidth = (42 * d).toInt()
            minHeight = (42 * d).toInt()
            setPadding((6 * d).toInt(), 0, (4 * d).toInt(), 0)
            setOnClickListener {
                android.app.AlertDialog.Builder(ctx)
                    .setTitle(YaazhLabels.pickSettings(ctx, "நினைவூட்டலை நீக்கவா?", "Delete Reminder?"))
                    .setMessage(YaazhLabels.pickCompact(ctx, item.titleTa, item.titleEn))
                    .setPositiveButton(YaazhLabels.pickSettings(ctx, "நீக்கு", "Delete")) { _, _ ->
                        BuddyStorage.deleteReminder(ctx, item.id)
                        BuddyReminderScheduler.rescheduleAll(ctx)
                        onChanged()
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
        })
        card.setOnClickListener { onEdit(item) }
        card.setOnLongClickListener {
            if (!item.isPreset) {
                BuddyStorage.saveReminders(ctx, BuddyStorage.allReminders(ctx).filterNot { it.id == item.id })
                BuddyReminderScheduler.rescheduleAll(ctx)
                onChanged()
            }
            true
        }
        return card
    }

    fun buildUnwindTab(ctx: Context, palette: YaazhThemeHelper.HeritagePalette): View {
        val d = ctx.resources.displayMetrics.density
        val activeCharm = BuddyStorage.activeCharms(ctx).first()
        var running = false
        var phase = 0f
        val handler = Handler(Looper.getMainLooper())
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding((20 * d).toInt(), (24 * d).toInt(), (20 * d).toInt(), (24 * d).toInt())
        }
        root.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, "அமைதி சுவாசம் • Unwind", "Calm Breath • Unwind")
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
        })
        root.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, activeCharm.quoteTa, activeCharm.quoteEn)
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(palette.mutedTextColor)
            setPadding(0, (6 * d).toInt(), 0, (22 * d).toInt())
        })
        val glowOrb = ImageView(ctx).apply {
            val s = (156 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(s, s)
            setPadding((20 * d).toInt(), (20 * d).toInt(), (20 * d).toInt(), (20 * d).toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(palette.pillBgColor)
                setStroke((2 * d).toInt().coerceAtLeast(1), palette.accentColor)
            }
            setImageBitmap(BuddyArtworkEngine.loadCharmBitmap(ctx, activeCharm, 220))
        }
        root.addView(glowOrb)
        val breathLabel = TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, "தொடங்க கீழே அழுத்தவும்", "Tap Start to breathe gently")
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
            setPadding(0, (20 * d).toInt(), 0, (16 * d).toInt())
        }
        root.addView(breathLabel)
        val toggleBtn = PocketBuddyCustomizeBuilder.pillBtn(ctx, palette, "சுவாசம் தொடங்கு", "Start Calm Breath") {}
        root.addView(toggleBtn)
        val runnable = object : Runnable {
            override fun run() {
                if (!running) return
                phase += 0.045f
                val scale = 0.92f + ((sin(phase) + 1f) / 2f) * 0.24f
                glowOrb.scaleX = scale
                glowOrb.scaleY = scale
                breathLabel.text = if (sin(phase + 0.5f) >= 0f) {
                    YaazhLabels.pickCompact(ctx, "மெதுவாக மூச்சு உள்ளிழுக்கவும்...", "Inhale calmly...")
                } else {
                    YaazhLabels.pickCompact(ctx, "அமைதியாக மூச்சு வெளியே விடவும்...", "Exhale softly...")
                }
                handler.postDelayed(this, 24L)
            }
        }
        toggleBtn.setOnClickListener {
            running = !running
            if (running) {
                toggleBtn.text = YaazhLabels.pickCompact(ctx, "நிறுத்து", "Stop")
                BuddySoundPlayer.play(ctx, CharmSound.BELL)
                handler.post(runnable)
            } else {
                handler.removeCallbacks(runnable)
                glowOrb.scaleX = 1f
                glowOrb.scaleY = 1f
                toggleBtn.text = YaazhLabels.pickCompact(ctx, "சுவாசம் தொடங்கு", "Start Calm Breath")
                breathLabel.text = YaazhLabels.pickCompact(ctx, "மனம் அமைதி அடைந்தது ✨", "Feeling centered ✨")
            }
        }
        root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) {
                running = false
                handler.removeCallbacks(runnable)
            }
        })
        return ScrollView(ctx).apply { addView(root) }
    }
}
