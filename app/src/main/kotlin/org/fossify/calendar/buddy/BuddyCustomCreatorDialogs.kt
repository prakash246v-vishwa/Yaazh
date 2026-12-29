@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.toast

/**
 * Interactive creators for:
 * 1) Custom Lucky Charms (User photo + Auto Cutout / Locket Frame + Ritual + Sound + Mantra)
 * 2) Custom Screen Buddies (User photo + Motion style + Aura + Greeting + Happy reply)
 * 3) Custom & Habit Reminders (Title + Character Message + Time + Repeat interval + Emoji)
 */
@Suppress("TooManyFunctions")
internal object BuddyCustomCreatorDialogs {

    fun showCustomCharmDialog(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        pickedImagePath: () -> String?,
        onPickImage: ((String) -> Unit) -> Unit,
        onSaved: (CharmItem) -> Unit,
    ) {
        val density = ctx.resources.displayMetrics.density
        var frame = CharmFrameStyle.GOLD_MEDALLION
        var ritual = CharmRitual.PULSE_HALO
        var sound = CharmSound.BELL
        var imgPath = pickedImagePath().orEmpty()

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((18 * density).toInt(), (14 * density).toInt(), (18 * density).toInt(), (10 * density).toInt())
        }
        val previewImg = ImageView(ctx).apply {
            val s = (88 * density).toInt()
            layoutParams = LinearLayout.LayoutParams(s, s).apply { gravity = Gravity.CENTER_HORIZONTAL }
        }
        root.addView(previewImg)

        val pickBtn = makeChipButton(ctx, palette, "படம் தேர்வு செய்", "Pick Photo / Sticker")
        root.addView(pickBtn)

        val nameInput = makeInput(ctx, palette, YaazhLabels.pickCompact(ctx, "பதக்கத்தின் பெயர்", "Charm name"))
        val quoteInput = makeInput(ctx, palette, YaazhLabels.pickCompact(ctx, "நல்லெண்ண வாசகம்", "Daily quote"))
        root.addView(nameInput)
        root.addView(quoteInput)

        val frameRow = addCycleOption(root, ctx, palette, "சட்டகம் / Cutout", "Frame Style") {
            val list = CharmFrameStyle.entries
            frame = list[(list.indexOf(frame) + 1) % list.size]
            updateCharmPreview(previewImg, imgPath, frame)
            YaazhLabels.pickCompact(ctx, frame.nameTa, frame.nameEn)
        }
        val ritualRow = addCycleOption(root, ctx, palette, "தட்டினால் செயல்", "Tap Ritual") {
            val list = CharmRitual.entries
            ritual = list[(list.indexOf(ritual) + 1) % list.size]
            YaazhLabels.pickCompact(ctx, ritual.nameTa, ritual.nameEn)
        }
        val soundRow = addCycleOption(root, ctx, palette, "ஒலி", "Sound") {
            val list = CharmSound.entries
            sound = list[(list.indexOf(sound) + 1) % list.size]
            YaazhLabels.pickCompact(ctx, sound.nameTa, sound.nameEn)
        }
        frameRow.text = YaazhLabels.pickCompact(ctx, frame.nameTa, frame.nameEn)
        ritualRow.text = YaazhLabels.pickCompact(ctx, ritual.nameTa, ritual.nameEn)
        soundRow.text = YaazhLabels.pickCompact(ctx, sound.nameTa, sound.nameEn)
        updateCharmPreview(previewImg, imgPath, frame)

        pickBtn.setOnClickListener {
            onPickImage { path ->
                imgPath = path
                updateCharmPreview(previewImg, imgPath, frame)
            }
        }

        val scroll = ScrollView(ctx).apply { addView(root) }
        AlertDialog.Builder(ctx)
            .setTitle(YaazhLabels.pickCompact(ctx, "புதிய அதிர்ஷ்டப் பதக்கம்", "Create Custom Charm"))
            .setView(scroll)
            .setPositiveButton(YaazhLabels.pickCompact(ctx, "சேமி", "Save")) { _, _ ->
                if (imgPath.isBlank()) {
                    ctx.toast(
                        YaazhLabels.pickCompact(ctx, "முதலில் ஒரு படத்தைத் தேர்வு செய்யவும்", "Pick an image first")
                    )
                    return@setPositiveButton
                }
                val nm = nameInput.text.toString().trim().ifBlank { "My Charm" }
                val qt = quoteInput.text.toString().trim().ifBlank { "$nm protects my day ✨" }
                val item = CharmItem(
                    id = "custom_charm_${System.currentTimeMillis()}",
                    nameTa = nm,
                    nameEn = nm,
                    theme = CharmTheme.CUSTOM,
                    customImageFile = imgPath,
                    frameStyle = frame,
                    ritual = ritual,
                    sound = sound,
                    quoteTa = qt,
                    quoteEn = qt,
                    isCustom = true
                )
                BuddyStorage.saveCustomCharm(ctx, item)
                onSaved(item)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    fun showReminderEditorDialog(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        existing: BuddyReminderItem?,
        onSaved: (BuddyReminderItem) -> Unit,
    ) {
        val density = ctx.resources.displayMetrics.density
        var hour = existing?.hour ?: 9
        var minute = existing?.minute ?: 0
        var intervalMin = existing?.repeatIntervalMinutes ?: 0
        val emojis = listOf("🔔", "💧", "📚", "💪", "🧘", "👀", "🌙", "🪔", "🌺")
        var emoji = existing?.emoji ?: "🔔"

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((18 * density).toInt(), (14 * density).toInt(), (18 * density).toInt(), (10 * density).toInt())
        }
        val titleInput = makeInput(
            ctx,
            palette,
            YaazhLabels.pickCompact(ctx, "தலைப்பு (எ.கா. தண்ணீர் குடி)", "Reminder title")
        )
        val msgInput = makeInput(ctx, palette, YaazhLabels.pickCompact(ctx, "Buddy சொல்லும் செய்தி", "Buddy message"))
        existing?.let {
            titleInput.setText(YaazhLabels.pickCompact(ctx, it.titleTa, it.titleEn))
            msgInput.setText(YaazhLabels.pickCompact(ctx, it.messageTa, it.messageEn))
        }
        root.addView(titleInput)
        root.addView(msgInput)

        val timeRow = addCycleOption(root, ctx, palette, "நேரம்", "Time") { "%02d:%02d".format(hour, minute) }
        timeRow.text = "%02d:%02d".format(hour, minute)
        (timeRow.parent as LinearLayout).setOnClickListener {
            TimePickerDialog(ctx, { _, h, m ->
                hour = h
                minute = m
                timeRow.text = "%02d:%02d".format(hour, minute)
            }, hour, minute, true).show()
        }

        val intervalRow = addCycleOption(root, ctx, palette, "மீண்டும் நிகழ", "Repeat") {
            val opts = listOf(0, 60, 120, 180, 240)
            intervalMin = opts[(opts.indexOf(intervalMin) + 1) % opts.size]
            intervalLabel(ctx, intervalMin)
        }
        intervalRow.text = intervalLabel(ctx, intervalMin)

        val emojiRow = addCycleOption(root, ctx, palette, "சின்னம்", "Icon") {
            emoji = emojis[(emojis.indexOf(emoji) + 1) % emojis.size]
            emoji
        }
        emojiRow.text = emoji

        AlertDialog.Builder(ctx)
            .setTitle(
                existing?.let { YaazhLabels.pickCompact(ctx, "நினைவூட்டல் திருத்து", "Edit Reminder") }
                    ?: YaazhLabels.pickCompact(ctx, "புதிய Buddy நினைவூட்டல்", "New Buddy Reminder")
            )
            .setView(ScrollView(ctx).apply { addView(root) })
            .setPositiveButton(YaazhLabels.pickCompact(ctx, "சேமி", "Save")) { _, _ ->
                val t = titleInput.text.toString().trim().ifBlank { "Reminder" }
                val m = msgInput.text.toString().trim().ifBlank { "$emoji $t!" }
                val item = (existing ?: BuddyReminderItem(
                    id = "rem_${System.currentTimeMillis()}",
                    titleTa = t,
                    titleEn = t,
                    messageTa = m,
                    messageEn = m,
                    hour = hour,
                    minute = minute
                )).copy(
                    titleTa = t,
                    titleEn = if (existing == null) t else existing.titleEn,
                    messageTa = m,
                    messageEn = if (existing == null) m else existing.messageEn,
                    hour = hour,
                    minute = minute,
                    repeatIntervalMinutes = intervalMin,
                    emoji = emoji,
                    enabled = true
                )
                onSaved(item)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun intervalLabel(ctx: Context, mins: Int): String = when (mins) {
        0 -> YaazhLabels.pickCompact(ctx, "தினமும் ஒரு முறை", "Daily")
        60 -> YaazhLabels.pickCompact(ctx, "ஒவ்வொரு மணிக்கும்", "Every 1 hr")
        120 -> YaazhLabels.pickCompact(ctx, "2 மணிக்கு ஒருமுறை", "Every 2 hrs")
        180 -> YaazhLabels.pickCompact(ctx, "3 மணிக்கு ஒருமுறை", "Every 3 hrs")
        else -> YaazhLabels.pickCompact(ctx, "4 மணிக்கு ஒருமுறை", "Every 4 hrs")
    }

    internal fun updateCharmPreview(iv: ImageView, path: String, frame: CharmFrameStyle) {
        if (path.isBlank()) {
            iv.setImageResource(org.fossify.calendar.R.drawable.ic_yaazh_charm_studio)
            return
        }
        val dummy = CharmItem("tmp", "", "", CharmTheme.CUSTOM, customImageFile = path, frameStyle = frame)
        iv.setImageBitmap(BuddyArtworkEngine.loadCharmBitmap(iv.context, dummy, 180))
    }

    internal fun makeChipButton(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        ta: String,
        en: String,
    ): TextView {
        val d = ctx.resources.displayMetrics.density
        return TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, ta, en)
            textSize = 13f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.pillTextColor)
            setPadding((14 * d).toInt(), (9 * d).toInt(), (14 * d).toInt(), (9 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = (8 * d).toInt()
                bottomMargin = (8 * d).toInt()
            }
            YaazhThemeHelper.stylePill(this, palette, 18f)
        }
    }

    internal fun makeInput(ctx: Context, palette: YaazhThemeHelper.HeritagePalette, hintStr: String): EditText {
        val d = ctx.resources.displayMetrics.density
        return EditText(ctx).apply {
            hint = hintStr
            textSize = 14f
            setTextColor(palette.textColor)
            setHintTextColor(palette.mutedTextColor)
            background = GradientDrawable().apply {
                setColor(palette.cardColor)
                cornerRadius = 10 * d
                setStroke((1 * d).toInt().coerceAtLeast(1), palette.borderColor)
            }
            setPadding((12 * d).toInt(), (10 * d).toInt(), (12 * d).toInt(), (10 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (8 * d).toInt() }
        }
    }

    internal fun addCycleOption(
        parent: LinearLayout,
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        ta: String,
        en: String,
        onNext: () -> String,
    ): TextView {
        val d = ctx.resources.displayMetrics.density
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, (10 * d).toInt(), 0, (10 * d).toInt())
        }
        row.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, ta, en)
            textSize = 13.5f
            setTextColor(palette.textColor)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val valueTv = TextView(ctx).apply {
            textSize = 13.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
        }
        row.setOnClickListener { valueTv.text = onNext() }
        row.addView(valueTv)
        parent.addView(row)
        return valueTv
    }

    fun buildOutfitAndColorStrip(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        d: Float,
        onMeetBuddy: () -> Unit,
        onDataChanged: () -> Unit,
    ): LinearLayout {
        val activeBuddy = BuddyStorage.activeBuddy(ctx)
        val wrapper = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, (4 * d).toInt(), 0, (10 * d).toInt())
        }
        if (activeBuddy.outfits.isNotEmpty()) {
            wrapper.addView(buildOutfitSelectorRow(ctx, activeBuddy, palette, d, onDataChanged))
        }
        wrapper.addView(buildDressColorRow(ctx, activeBuddy, palette, d, onDataChanged))
        wrapper.addView(TextView(ctx).apply {
            text = YaazhLabels.pickCompact(ctx, "▶ இந்த Buddy & உடையுடன் வரவேற்க", "▶ Preview Entry Animation")
            textSize = 12f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
            setPadding((10 * d).toInt(), (8 * d).toInt(), (10 * d).toInt(), (8 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (8 * d).toInt() }
            YaazhThemeHelper.styleCard(this, palette, 14f)
            setOnClickListener { onMeetBuddy() }
        })
        return wrapper
    }

    private fun buildOutfitSelectorRow(
        ctx: Context,
        buddy: BuddyProfile,
        palette: YaazhThemeHelper.HeritagePalette,
        d: Float,
        onDataChanged: () -> Unit,
    ): android.widget.HorizontalScrollView {
        val activeOutfit = BuddyStorage.buddyOutfitId(ctx, buddy.id)
        val strip = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        buddy.outfits.forEachIndexed { idx, outfit ->
            val sel = activeOutfit == outfit.id || (activeOutfit.isBlank() && idx == 0)
            strip.addView(TextView(ctx).apply {
                text = YaazhLabels.pickCompact(ctx, outfit.nameTa, outfit.nameEn)
                textSize = 11.5f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (sel) palette.pillTextColor else palette.textColor)
                setPadding((11 * d).toInt(), (6 * d).toInt(), (11 * d).toInt(), (6 * d).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = (6 * d).toInt() }
                if (sel) {
                    YaazhThemeHelper.stylePill(this, palette, 14f)
                } else {
                    YaazhThemeHelper.styleCard(this, palette, 14f)
                }
                setOnClickListener {
                    BuddyStorage.setBuddyOutfitId(ctx, buddy.id, outfit.id)
                    BuddyStorage.setBuddyDressColor(ctx, buddy.id, 0)
                    BuddyArtworkEngine.clearCache()
                    onDataChanged()
                }
            })
        }
        return android.widget.HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
            addView(strip)
        }
    }

    private fun buildDressColorRow(
        ctx: Context,
        buddy: BuddyProfile,
        palette: YaazhThemeHelper.HeritagePalette,
        d: Float,
        onDataChanged: () -> Unit,
    ): android.widget.HorizontalScrollView {
        val activeColor = BuddyStorage.buddyDressColor(ctx, buddy.id)
        val colorRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, (8 * d).toInt(), 0, 0)
        }
        colorRow.addView(TextView(ctx).apply {
            text = YaazhLabels.pickSettings(ctx, "உடை நிறம்:", "Outfit Color:")
            textSize = 12f
            setTextColor(palette.mutedTextColor)
            setPadding(0, 0, (8 * d).toInt(), 0)
        })
        BuddyCatalog.dressColorOptions.forEach { (_, _, col) ->
            val dot = makeDressColorDot(ctx, buddy, palette, d, col, activeColor == col, onDataChanged)
            colorRow.addView(dot)
        }
        return android.widget.HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
            addView(colorRow)
        }
    }

    @Suppress("LongParameterList")
    private fun makeDressColorDot(
        ctx: Context,
        buddy: BuddyProfile,
        palette: YaazhThemeHelper.HeritagePalette,
        d: Float,
        col: Int,
        sel: Boolean,
        onDataChanged: () -> Unit,
    ): android.view.View {
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (col == 0) Color.WHITE else col)
            val strokeColor = if (sel) palette.accentColor else palette.borderColor
            setStroke(((if (sel) 3f else 1.2f) * d).toInt().coerceAtLeast(1), strokeColor)
        }
        return android.view.View(ctx).apply {
            val s = (28 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(s, s).apply { marginEnd = (6 * d).toInt() }
            background = bg
            setOnClickListener {
                BuddyStorage.setBuddyDressColor(ctx, buddy.id, col)
                BuddyArtworkEngine.clearCache()
                onDataChanged()
            }
        }
    }

}
