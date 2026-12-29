@file:Suppress("MagicNumber", "TooManyFunctions")

package org.fossify.calendar.buddy

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import org.fossify.calendar.R
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.toast
import kotlin.math.sin

internal object PocketBuddyStudioTabs {
    private val rasiTitles = listOf(
        "மேஷம் (Aries)", "ரிஷபம் (Taurus)", "மிதுனம் (Gemini)", "கடகம் (Cancer)",
        "சிம்மம் (Leo)", "கன்னி (Virgo)", "துலாம் (Libra)", "விருச்சிகம் (Scorpio)",
        "தனுசு (Sagittarius)", "மகரம் (Capricorn)", "கும்பம் (Aquarius)", "மீனம் (Pisces)"
    )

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
        val activeIds = BuddyStorage.activeCharmIds(ctx).toMutableList()
        val headerRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        headerRow.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(
                ctx,
                "அதிர்ஷ்டப் பதக்கங்கள் (${activeIds.size}/4)",
                "Lucky Charms (${activeIds.size}/4 hung)"
            )
            textSize = 15.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        headerRow.addView(pillBtn(ctx, palette, "+ சொந்தம்", "+ Custom") { onCreateCustomCharm() })
        root.addView(headerRow)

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
        root.addView(android.widget.HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
            addView(filterRow)
        })

        val filtered = BuddyStorage.allCharms(ctx).filter {
            selectedTheme == CharmTheme.ALL || it.theme == selectedTheme
        }
        val grid = GridLayout(ctx).apply { columnCount = 2 }
        filtered.forEach { charm ->
            grid.addView(buildCharmGridCard(ctx, palette, charm, charm.id in activeIds, onDataChanged))
        }
        root.addView(grid)
        return ScrollView(ctx).apply { addView(root) }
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
        card.setOnClickListener {
            val cur = BuddyStorage.activeCharmIds(ctx).toMutableList()
            if (charm.id in cur) {
                if (cur.size > 1) cur.remove(charm.id) else ctx.toast(
                    YaazhLabels.pickCompact(ctx, "குறைந்தது 1 charm இருக்க வேண்டும்", "Keep at least 1 charm")
                )
            } else {
                if (cur.size >= 4) cur.removeAt(0)
                cur.add(charm.id)
            }
            BuddyStorage.setActiveCharmIds(ctx, cur)
            BuddySoundPlayer.play(ctx, charm.sound)
            BuddyOverlayService.sync(ctx)
            onDataChanged()
        }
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

    fun buildBuddyTab(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        onMeetBuddy: () -> Unit,
        onCreateCustomBuddy: () -> Unit,
        onAddReminder: () -> Unit,
        onEditReminder: (BuddyReminderItem) -> Unit,
        onDataChanged: () -> Unit,
    ): View {
        val d = ctx.resources.displayMetrics.density
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt(), (20 * d).toInt())
        }
        val activeBuddy = BuddyStorage.activeBuddy(ctx)
        val headerRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        headerRow.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, "உங்கள் Screen Buddy", "Your Screen Buddy")
            textSize = 15.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        headerRow.addView(pillBtn(ctx, palette, "+ சொந்த Buddy", "+ Custom") { onCreateCustomBuddy() })
        root.addView(headerRow)

        val buddyStrip = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (8 * d).toInt(), 0, (10 * d).toInt())
        }
        BuddyStorage.allBuddies(ctx).forEach { b ->
            val sel = b.id == activeBuddy.id
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding((10 * d).toInt(), (10 * d).toInt(), (10 * d).toInt(), (10 * d).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    (124 * d).toInt(),
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (8 * d).toInt()
                }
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
            buddyStrip.addView(card)
        }
        root.addView(android.widget.HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
            addView(buddyStrip)
        })

        val streak = BuddyStorage.streakCount(ctx)
        root.addView(TextView(ctx).apply {
            text = "🔥 " + YaazhLabels.pickCompact(ctx, "தொடர் சாதனை: $streak நாள்", "Habit Streak: $streak days")
            textSize = 12.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
            setPadding((12 * d).toInt(), (8 * d).toInt(), (12 * d).toInt(), (8 * d).toInt())
            YaazhThemeHelper.styleElevatedBox(this, palette, 12f)
        })

        val remHeader = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, (14 * d).toInt(), 0, (6 * d).toInt())
        }
        remHeader.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, "நாளாந்த ஸ்மார்ட் நினைவூட்டல்கள்", "Smart Habit Reminders")
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        remHeader.addView(pillBtn(ctx, palette, "+ புதியது", "+ Add") { onAddReminder() })
        root.addView(remHeader)

        val reminders = BuddyStorage.allReminders(ctx)
        reminders.forEach { r ->
            root.addView(buildReminderCard(ctx, palette, r, onEditReminder, onDataChanged))
        }
        return ScrollView(ctx).apply { addView(root) }
    }

    private fun buildReminderCard(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        item: BuddyReminderItem,
        onEdit: (BuddyReminderItem) -> Unit,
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
        val sw = SwitchCompat(ctx).apply {
            isChecked = item.enabled
            setOnCheckedChangeListener { _, checked ->
                val list = BuddyStorage.allReminders(ctx).map {
                    if (it.id == item.id) it.copy(enabled = checked) else it
                }
                BuddyStorage.saveReminders(ctx, list)
                BuddyReminderScheduler.rescheduleAll(ctx)
            }
        }
        card.addView(sw)
        card.setOnClickListener { onEdit(item) }
        card.setOnLongClickListener {
            if (!item.isPreset) {
                val filtered = BuddyStorage.allReminders(ctx).filterNot { it.id == item.id }
                BuddyStorage.saveReminders(ctx, filtered)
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

        val toggleBtn = pillBtn(ctx, palette, "சுவாசம் தொடங்கு", "Start Calm Breath") {}
        root.addView(toggleBtn)

        val runnable = object : Runnable {
            override fun run() {
                if (!running) return
                phase += 0.045f
                val cycle = (sin(phase) + 1f) / 2f
                val scale = 0.92f + cycle * 0.24f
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

    fun buildCustomizeTab(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        onOverlaySettingsChanged: () -> Unit,
        onDataChanged: () -> Unit,
    ): View {
        val d = ctx.resources.displayMetrics.density
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt(), (24 * d).toInt())
        }

        val canOverlay = Settings.canDrawOverlays(ctx)
        if (!canOverlay) {
            val permBanner = pillBtn(
                ctx, palette,
                "திரை மேல் அனுமதி (Display over other apps) கொடு",
                "Grant Floating Overlay Permission"
            ) {
                val i = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(i)
            }
            root.addView(permBanner)
        }

        sectionTitle(root, ctx, palette, "சங்கிலி & தொங்கும் சார்ம்ஸ் அமைப்புகள்", "Hanging Charms Customization")
        addSwitchRow(root, ctx, palette, "பிற Apps மேல் Charms தொங்கவிடு", "Floating Charms Overlay",
            BuddyStorage.isOverlayCharmsEnabled(ctx)) { on ->
            BuddyStorage.setOverlayCharmsEnabled(ctx, on)
            onOverlaySettingsChanged()
        }
        addCycleRow(root, ctx, palette, "தொங்கும் பாணி", "Hang Layout", {
            val m = BuddyStorage.hangMode(ctx)
            YaazhLabels.pickCompact(ctx, m.nameTa, m.nameEn)
        }) {
            val list = HangMode.entries
            val next = list[(list.indexOf(BuddyStorage.hangMode(ctx)) + 1) % list.size]
            BuddyStorage.setHangMode(ctx, next)
            onOverlaySettingsChanged()
        }
        addCycleRow(root, ctx, palette, "சங்கிலி / கயிறு வகை", "Chain / Sacred Cord", {
            val c = BuddyStorage.chainStyle(ctx)
            YaazhLabels.pickCompact(ctx, c.nameTa, c.nameEn)
        }) {
            val list = ChainStyle.entries
            val next = list[(list.indexOf(BuddyStorage.chainStyle(ctx)) + 1) % list.size]
            BuddyStorage.setChainStyle(ctx, next)
            onOverlaySettingsChanged()
        }
        addCycleRow(root, ctx, palette, "Charm அளவு", "Charm Size", { "${BuddyStorage.charmSizePercent(ctx)}%" }) {
            val opts = listOf(75, 90, 100, 115, 130, 140)
            val cur = BuddyStorage.charmSizePercent(ctx)
            BuddyStorage.setCharmSizePercent(ctx, opts[(opts.indexOf(cur) + 1) % opts.size])
            onOverlaySettingsChanged()
        }
        addCycleRow(
            root, ctx, palette,
            "சங்கிலி நீளம்", "Chain Length",
            { "${BuddyStorage.chainLengthPercent(ctx)}%" }
        ) {
            val opts = listOf(75, 90, 100, 120, 135)
            val cur = BuddyStorage.chainLengthPercent(ctx)
            BuddyStorage.setChainLengthPercent(ctx, opts[(opts.indexOf(cur) + 1) % opts.size])
            onOverlaySettingsChanged()
        }
        addCycleRow(
            root, ctx, palette,
            "ஒளிர்வு (Opacity)", "Charm Opacity",
            { "${BuddyStorage.charmOpacityPercent(ctx)}%" }
        ) {
            val opts = listOf(60, 75, 90, 100)
            val cur = BuddyStorage.charmOpacityPercent(ctx)
            BuddyStorage.setCharmOpacityPercent(ctx, opts[(opts.indexOf(cur) + 1) % opts.size])
            onOverlaySettingsChanged()
        }
        addSwitchRow(root, ctx, palette, "Phone சாய்த்தால் ஆடும் (Gyro Sway)", "Gravity Tilt Sway",
            BuddyStorage.isGyroSwayEnabled(ctx)) { on ->
            BuddyStorage.setGyroSwayEnabled(ctx, on)
            onOverlaySettingsChanged()
        }
        addSwitchRow(root, ctx, palette, "இடம் மாறாமல் பூட்டு", "Lock Charms Position",
            BuddyStorage.isCharmsLocked(ctx)) { on ->
            BuddyStorage.setCharmsLocked(ctx, on)
            onOverlaySettingsChanged()
        }
        addCycleRow(root, ctx, palette, "தட்டும் ஒலி", "Tap Sound", {
            val g = BuddyStorage.globalSound(ctx)
            if (g == "auto") YaazhLabels.pickCompact(ctx, "தானியங்கி", "Per Charm")
            else {
                val s = CharmSound.fromId(g)
                YaazhLabels.pickCompact(ctx, s.nameTa, s.nameEn)
            }
        }) {
            val keys = listOf("auto") + CharmSound.entries.map { it.id }
            val cur = BuddyStorage.globalSound(ctx)
            BuddyStorage.setGlobalSound(ctx, keys[(keys.indexOf(cur) + 1) % keys.size])
        }

        sectionTitle(root, ctx, palette, "Screen Buddy அமைப்புகள்", "Buddy Appearance & Motion")
        addSwitchRow(root, ctx, palette, "நினைவூட்டலில் Buddy திரை மேல் வருவார்", "Floating Buddy Pop-in",
            BuddyStorage.isOverlayBuddyEnabled(ctx)) { on -> BuddyStorage.setOverlayBuddyEnabled(ctx, on) }
        addCycleRow(root, ctx, palette, "Buddy அளவு", "Buddy Size", { "${BuddyStorage.buddySizePercent(ctx)}%" }) {
            val opts = listOf(75, 100, 120, 135)
            val cur = BuddyStorage.buddySizePercent(ctx)
            BuddyStorage.setBuddySizePercent(ctx, opts[(opts.indexOf(cur) + 1) % opts.size])
        }
        addCycleRow(root, ctx, palette, "வேகம்", "Walk / Fly Speed", {
            when (BuddyStorage.buddySpeedMode(ctx)) {
                0 -> YaazhLabels.pickCompact(ctx, "மெதுவாக", "Calm")
                2 -> YaazhLabels.pickCompact(ctx, "வேகம்", "Lively")
                else -> YaazhLabels.pickCompact(ctx, "இயல்பு", "Normal")
            }
        }) { BuddyStorage.setBuddySpeedMode(ctx, (BuddyStorage.buddySpeedMode(ctx) + 1) % 3) }
        addCycleRow(root, ctx, palette, "பேச்சு அட்டை வடிவம்", "Speech Bubble Theme", {
            when (BuddyStorage.buddyBubbleStyle(ctx)) {
                1 -> YaazhLabels.pickCompact(ctx, "கோவில் மரகதம்", "Temple Emerald")
                2 -> YaazhLabels.pickCompact(ctx, "கிரீம் பாரம்பரியம்", "Heritage Cream")
                else -> YaazhLabels.pickCompact(ctx, "கண்ணாடி (Glass)", "Frosted Glass")
            }
        }) { BuddyStorage.setBuddyBubbleStyle(ctx, (BuddyStorage.buddyBubbleStyle(ctx) + 1) % 3) }
        addSwitchRow(root, ctx, palette, "ஓரத்தில் எட்டி மட்டும் பார்க்க", "Edge Peek Mode Only",
            BuddyStorage.isBuddyPeekOnly(ctx)) { on -> BuddyStorage.setBuddyPeekOnly(ctx, on) }

        sectionTitle(root, ctx, palette, "பஞ்சாங்கம் Sync & Extra", "Panchangam Smart Sync")
        addSwitchRow(root, ctx, palette, "காலண்டர் முகப்பில் ✨ Shortcut காட்டு", "Show Header Buddy Icon",
            BuddyStorage.showHomeShortcut(ctx)) { on -> BuddyStorage.setShowHomeShortcut(ctx, on) }
        addSwitchRow(root, ctx, palette, "ராகு கால Caution ஒளி வட்டம்", "Rahu Kalam Caution Glow",
            BuddyStorage.isRahuAlertEnabled(ctx)) { on ->
            BuddyStorage.setRahuAlertEnabled(ctx, on)
            onOverlaySettingsChanged()
        }
        addSwitchRow(root, ctx, palette, "நல்ல நேரம் பொன் துகள்கள்", "Nalla Neram Sparkle",
            BuddyStorage.isNallaSparkleEnabled(ctx)) { on -> BuddyStorage.setNallaSparkleEnabled(ctx, on) }
        addSwitchRow(root, ctx, palette, "காலை பஞ்சாங்க வாழ்த்து", "Morning Panchangam Brief",
            BuddyStorage.isPanchBriefEnabled(ctx)) { on -> BuddyStorage.setPanchBriefEnabled(ctx, on) }
        addCycleRow(root, ctx, palette, "உங்கள் ராசி", "Your Rasi / Zodiac", {
            val idx = BuddyStorage.userRasiIndex(ctx)
            if (idx in rasiTitles.indices) rasiTitles[idx] else YaazhLabels.pickCompact(ctx, "தேர்வு இல்லை", "Not set")
        }) {
            val cur = BuddyStorage.userRasiIndex(ctx)
            val next = if (cur >= rasiTitles.lastIndex) -1 else cur + 1
            BuddyStorage.setUserRasiIndex(ctx, next)
        }

        val resetBtn = pillBtn(ctx, palette, "இயல்புநிலைக்கு மீட்டு", "Reset Buddy & Charm Defaults") {
            BuddyStorage.resetDefaults(ctx)
            onOverlaySettingsChanged()
            onDataChanged()
        }
        root.addView(resetBtn)
        return ScrollView(ctx).apply { addView(root) }
    }

    private fun sectionTitle(
        parent: LinearLayout,
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        ta: String,
        en: String,
    ) {
        val d = ctx.resources.displayMetrics.density
        parent.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, ta, en)
            textSize = 14.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
            setPadding(0, (14 * d).toInt(), 0, (6 * d).toInt())
        })
    }

    private fun addSwitchRow(
        parent: LinearLayout,
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        ta: String,
        en: String,
        initial: Boolean,
        onToggle: (Boolean) -> Unit,
    ) {
        val d = ctx.resources.displayMetrics.density
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((12 * d).toInt(), (8 * d).toInt(), (8 * d).toInt(), (8 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (6 * d).toInt() }
            YaazhThemeHelper.styleCard(this, palette, 12f)
        }
        row.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, ta, en)
            textSize = 13.5f
            setTextColor(palette.textColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val sw = SwitchCompat(ctx).apply {
            isChecked = initial
            setOnCheckedChangeListener { _, checked -> onToggle(checked) }
        }
        row.addView(sw)
        row.setOnClickListener { sw.toggle() }
        parent.addView(row)
    }

    private fun addCycleRow(
        parent: LinearLayout,
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        ta: String,
        en: String,
        labelProvider: () -> String,
        onCycle: () -> Unit,
    ) {
        val d = ctx.resources.displayMetrics.density
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((12 * d).toInt(), (11 * d).toInt(), (12 * d).toInt(), (11 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (6 * d).toInt() }
            YaazhThemeHelper.styleCard(this, palette, 12f)
        }
        row.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, ta, en)
            textSize = 13.5f
            setTextColor(palette.textColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val valView = TextView(ctx).apply {
            text = labelProvider()
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
        }
        row.addView(valView)
        row.setOnClickListener {
            onCycle()
            valView.text = labelProvider()
        }
        parent.addView(row)
    }

    private fun pillBtn(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        ta: String,
        en: String,
        onClick: () -> Unit,
    ): TextView {
        val d = ctx.resources.displayMetrics.density
        return TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, ta, en)
            textSize = 12.5f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.pillTextColor)
            setPadding((14 * d).toInt(), (8 * d).toInt(), (14 * d).toInt(), (8 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (6 * d).toInt() }
            YaazhThemeHelper.stylePill(this, palette, 18f)
            setOnClickListener { onClick() }
        }
    }
}
