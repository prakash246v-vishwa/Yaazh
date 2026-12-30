@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import org.fossify.calendar.extensions.config
import org.fossify.calendar.helpers.SETTINGS_LANG_EASY_HYBRID
import org.fossify.calendar.helpers.SETTINGS_LANG_ENGLISH
import org.fossify.calendar.helpers.SETTINGS_LANG_PURE_TAMIL
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhSliderControls
import org.fossify.calendar.tamil.ui.YaazhThemeHelper

internal object PocketBuddyCustomizeBuilder {
    private val rasiTitles = listOf(
        "மேஷம் (Aries)", "ரிஷபம் (Taurus)", "மிதுனம் (Gemini)", "கடகம் (Cancer)",
        "சிம்மம் (Leo)", "கன்னி (Virgo)", "துலாம் (Libra)", "விருச்சிகம் (Scorpio)",
        "தனுசு (Sagittarius)", "மகரம் (Capricorn)", "கும்பம் (Aquarius)", "மீனம் (Pisces)"
    )

    fun build(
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
        if (!Settings.canDrawOverlays(ctx)) {
            root.addView(buildOverlayPermissionBanner(ctx, palette))
        }
        sectionTitle(root, ctx, palette, "மொழி & பொது அமைப்புகள்", "Language & Studio Preferences")
        addCycleRow(root, ctx, palette, "Studio & மெனு மொழி", "Studio & Menu Language", {
            when (ctx.config.settingsLangStyle) {
                SETTINGS_LANG_PURE_TAMIL -> "தமிழ் (Tamil)"
                SETTINGS_LANG_ENGLISH -> "English"
                else -> "English • தமிழ்"
            }
        }) {
            val next = when (ctx.config.settingsLangStyle) {
                SETTINGS_LANG_EASY_HYBRID -> SETTINGS_LANG_ENGLISH
                SETTINGS_LANG_ENGLISH -> SETTINGS_LANG_PURE_TAMIL
                else -> SETTINGS_LANG_EASY_HYBRID
            }
            ctx.config.settingsLangStyle = next
            onDataChanged()
        }
        appendCharmsSection(root, ctx, palette, onOverlaySettingsChanged)
        appendBuddySection(root, ctx, palette, onDataChanged)
        appendPanchangamSection(root, ctx, palette, onOverlaySettingsChanged)
        root.addView(pillBtn(ctx, palette, "இயல்புநிலைக்கு மீட்டு", "Reset Buddy & Charm Defaults") {
            BuddyStorage.resetDefaults(ctx)
            BuddyArtworkEngine.clearCache()
            onOverlaySettingsChanged()
            onDataChanged()
        })
        return ScrollView(ctx).apply { addView(root) }
    }

    private fun buildOverlayPermissionBanner(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
    ): TextView {
        return pillBtn(
            ctx,
            palette,
            "திரை மேல் அனுமதி (Display over other apps) கொடு",
            "Grant Floating Overlay Permission"
        ) {
            val i = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
        }
    }

    private fun appendCharmsSection(
        root: LinearLayout,
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        onChanged: () -> Unit,
    ) {
        sectionTitle(root, ctx, palette, "சங்கிலி & தொங்கும் சார்ம்ஸ்", "Hanging Charms Customization")
        addSwitchRow(
            root, ctx, palette, "பிற Apps மேல் Charms தொங்கவிடு", "Floating Charms Overlay",
            BuddyStorage.isOverlayCharmsEnabled(ctx)
        ) { on ->
            BuddyStorage.setOverlayCharmsEnabled(ctx, on)
            onChanged()
        }
        addSwitchRow(
            root, ctx, palette,
            "பின் திரை தொடுதல் (Touch-Through)",
            "Touch-Through Mode (Tap passes behind charms)",
            BuddyStorage.isCharmsTouchThrough(ctx)
        ) { on ->
            BuddyStorage.setCharmsTouchThrough(ctx, on)
            onChanged()
        }
        addCycleRow(root, ctx, palette, "தொங்கும் பாணி", "Hang Layout", {
            val m = BuddyStorage.hangMode(ctx)
            YaazhLabels.pickCompact(ctx, m.nameTa, m.nameEn)
        }) {
            val list = HangMode.entries
            BuddyStorage.setHangMode(ctx, list[(list.indexOf(BuddyStorage.hangMode(ctx)) + 1) % list.size])
            onChanged()
        }
        addCycleRow(root, ctx, palette, "சங்கிலி / கயிறு வகை", "Chain / Sacred Cord", {
            val c = BuddyStorage.chainStyle(ctx)
            YaazhLabels.pickCompact(ctx, c.nameTa, c.nameEn)
        }) {
            val list = ChainStyle.entries
            BuddyStorage.setChainStyle(ctx, list[(list.indexOf(BuddyStorage.chainStyle(ctx)) + 1) % list.size])
            onChanged()
        }
        appendCharmSlidersAndSound(root, ctx, palette, onChanged)
    }

    private fun appendCharmSlidersAndSound(
        root: LinearLayout,
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        onChanged: () -> Unit,
    ) {
        root.addView(
            YaazhSliderControls.buildSliderRow(
                ctx, palette, YaazhLabels.pickSettings(ctx, "Charm அளவு", "Charm Size"),
                60, 150, BuddyStorage.charmSizePercent(ctx), "%"
            ) { v ->
                BuddyStorage.setCharmSizePercent(ctx, v)
                onChanged()
            }
        )
        root.addView(
            YaazhSliderControls.buildSliderRow(
                ctx, palette, YaazhLabels.pickSettings(ctx, "சங்கிலி நீளம்", "Chain Length"),
                40, 180, BuddyStorage.chainLengthPercent(ctx), "%"
            ) { v ->
                BuddyStorage.setChainLengthPercent(ctx, v)
                onChanged()
            }
        )
        root.addView(
            YaazhSliderControls.buildSliderRow(
                ctx, palette, YaazhLabels.pickSettings(ctx, "Charms ஒளிர்வு / Transparency", "Charms Opacity"),
                20, 100, BuddyStorage.charmOpacityPercent(ctx), "%"
            ) { v ->
                BuddyStorage.setCharmOpacityPercent(ctx, v)
                onChanged()
            }
        )
        addSwitchRow(
            root, ctx, palette, "Phone சாய்த்தால் ஆடும் (Gyro Sway)", "Gravity Tilt Sway",
            BuddyStorage.isGyroSwayEnabled(ctx)
        ) { on ->
            BuddyStorage.setGyroSwayEnabled(ctx, on)
            onChanged()
        }
        addSwitchRow(
            root, ctx, palette, "இடம் மாறாமல் பூட்டு", "Lock Charms Position",
            BuddyStorage.isCharmsLocked(ctx)
        ) { on ->
            BuddyStorage.setCharmsLocked(ctx, on)
            onChanged()
        }
        addCycleRow(root, ctx, palette, "தட்டும் ஒலி", "Tap Sound", {
            val g = BuddyStorage.globalSound(ctx)
            if (g == "auto") {
                YaazhLabels.pickCompact(ctx, "தானியங்கி", "Per Charm")
            } else {
                val s = CharmSound.fromId(g)
                YaazhLabels.pickCompact(ctx, s.nameTa, s.nameEn)
            }
        }) {
            val keys = listOf("auto") + CharmSound.entries.map { it.id }
            val cur = BuddyStorage.globalSound(ctx)
            BuddyStorage.setGlobalSound(ctx, keys[(keys.indexOf(cur) + 1) % keys.size])
        }
    }

    private fun appendBuddySection(
        root: LinearLayout,
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        onDataChanged: () -> Unit,
    ) {
        sectionTitle(root, ctx, palette, "Screen Buddy அமைப்புகள்", "Buddy Appearance & Motion")
        addSwitchRow(
            root, ctx, palette, "நினைவூட்டலில் Buddy திரை மேல் வருவார்", "Floating Buddy Pop-in",
            BuddyStorage.isOverlayBuddyEnabled(ctx)
        ) { on -> BuddyStorage.setOverlayBuddyEnabled(ctx, on) }
        addSwitchRow(
            root, ctx, palette,
            "எல்லா Calendar Events-க்கும் Buddy நினைவூட்ட",
            "Announce All Calendar Events with Buddy",
            BuddyStorage.isCalendarEventsBuddyEnabled(ctx)
        ) { on -> BuddyStorage.setCalendarEventsBuddyEnabled(ctx, on) }
        addCycleRow(root, ctx, palette, "Buddy வரும் பக்கம்", "Buddy Entry Side", {
            val s = BuddyStorage.buddyEntrySide(ctx)
            YaazhLabels.pickCompact(ctx, s.nameTa, s.nameEn)
        }) {
            val sides = BuddyEntrySide.entries
            val next = sides[(sides.indexOf(BuddyStorage.buddyEntrySide(ctx)) + 1) % sides.size]
            BuddyStorage.setBuddyEntrySide(ctx, next)
            onDataChanged()
        }
        root.addView(
            YaazhSliderControls.buildSliderRow(
                ctx, palette, YaazhLabels.pickSettings(ctx, "Buddy அளவு", "Buddy Size"),
                60, 150, BuddyStorage.buddySizePercent(ctx), "%"
            ) { v -> BuddyStorage.setBuddySizePercent(ctx, v) }
        )
        root.addView(
            YaazhSliderControls.buildSliderRow(
                ctx, palette, YaazhLabels.pickSettings(ctx, "Buddy ஒளிர்வு / Transparency", "Buddy Opacity"),
                25, 100, BuddyStorage.buddyOpacityPercent(ctx), "%"
            ) { v -> BuddyStorage.setBuddyOpacityPercent(ctx, v) }
        )
        root.addView(
            YaazhSliderControls.buildSliderRow(
                ctx, palette, YaazhLabels.pickSettings(ctx, "Buddy அசைவு வேகம்", "Buddy Animation Speed"),
                30, 150, BuddyStorage.buddySpeedPercent(ctx), "%"
            ) { v -> BuddyStorage.setBuddySpeedPercent(ctx, v) }
        )
        addCycleRow(root, ctx, palette, "பேச்சு அட்டை வடிவம்", "Speech Bubble Theme", {
            when (BuddyStorage.buddyBubbleStyle(ctx)) {
                1 -> YaazhLabels.pickCompact(ctx, "கோவில் மரகதம்", "Temple Emerald")
                2 -> YaazhLabels.pickCompact(ctx, "கிரீம் பாரம்பரியம்", "Heritage Cream")
                else -> YaazhLabels.pickCompact(ctx, "கண்ணாடி (Glass)", "Frosted Glass")
            }
        }) { BuddyStorage.setBuddyBubbleStyle(ctx, (BuddyStorage.buddyBubbleStyle(ctx) + 1) % 3) }
        addSwitchRow(
            root, ctx, palette, "ஓரத்தில் எட்டி மட்டும் பார்க்க", "Edge Peek Mode Only",
            BuddyStorage.isBuddyPeekOnly(ctx)
        ) { on -> BuddyStorage.setBuddyPeekOnly(ctx, on) }
        addSwitchRow(
            root, ctx, palette,
            "Buddy தட்டினால் பஞ்சாங்கம் & நேரம் காட்டு",
            "1-Tap Quick Panchangam Glance on Buddy",
            BuddyStorage.isQuickPanchGlanceEnabled(ctx)
        ) { on -> BuddyStorage.setQuickPanchGlanceEnabled(ctx, on) }
    }

    private fun appendPanchangamSection(
        root: LinearLayout,
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        onOverlayChanged: () -> Unit,
    ) {
        sectionTitle(root, ctx, palette, "பஞ்சாங்கம் Sync & Extra", "Panchangam Smart Sync")
        addSwitchRow(
            root, ctx, palette, "காலண்டர் முகப்பில் ✨ Shortcut காட்டு", "Show Header Buddy Icon",
            BuddyStorage.showHomeShortcut(ctx)
        ) { on -> BuddyStorage.setShowHomeShortcut(ctx, on) }
        addSwitchRow(
            root, ctx, palette, "ராகு கால Caution ஒளி வட்டம்", "Rahu Kalam Caution Glow",
            BuddyStorage.isRahuAlertEnabled(ctx)
        ) { on ->
            BuddyStorage.setRahuAlertEnabled(ctx, on)
            onOverlayChanged()
        }
        addSwitchRow(
            root, ctx, palette, "நல்ல நேரம் பொன் துகள்கள்", "Nalla Neram Sparkle",
            BuddyStorage.isNallaSparkleEnabled(ctx)
        ) { on -> BuddyStorage.setNallaSparkleEnabled(ctx, on) }
        addSwitchRow(
            root, ctx, palette, "காலை பஞ்சாங்க வாழ்த்து", "Morning Panchangam Brief",
            BuddyStorage.isPanchBriefEnabled(ctx)
        ) { on -> BuddyStorage.setPanchBriefEnabled(ctx, on) }
        addCycleRow(root, ctx, palette, "உங்கள் ராசி", "Your Rasi / Zodiac", {
            val idx = BuddyStorage.userRasiIndex(ctx)
            if (idx in rasiTitles.indices) rasiTitles[idx] else YaazhLabels.pickCompact(ctx, "தேர்வு இல்லை", "Not set")
        }) {
            val cur = BuddyStorage.userRasiIndex(ctx)
            BuddyStorage.setUserRasiIndex(ctx, if (cur >= rasiTitles.lastIndex) -1 else cur + 1)
        }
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
            text = YaazhLabels.pickSettings(ctx, ta, en)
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
            text = YaazhLabels.pickSettings(ctx, ta, en)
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
            text = YaazhLabels.pickSettings(ctx, ta, en)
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

    fun pillBtn(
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
