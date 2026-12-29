@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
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

    private const val PROMPT_WALK_2X2 =
        "Using my attached photo as the character, create a high-detail 3D Pixar-style stylized full-body " +
            "character sprite sheet in a clean 2x2 grid on a pure solid #FFFFFF white background (no floor shadows, " +
            "no grid lines, generous spacing between cells). All 4 poses keep the exact same face, outfit, " +
            "proportions, and full body head-to-toe inside each quadrant: " +
            "Top-Left: full body side profile facing RIGHT mid-walk stride right leg forward swinging arms; " +
            "Top-Right: full body side profile facing RIGHT alternate-stride left leg forward looking lively; " +
            "Bottom-Left: full body front-facing standing smiling waving gently with friendly gesture; " +
            "Bottom-Right: full body front-facing happy joyful celebrate pose with warm sparkle eyes."

    private const val PROMPT_FLY_2X2 =
        "Using my attached photo, create a 3D Pixar-style 2x2 sprite sheet on a pure solid #FFFFFF white " +
            "background (no borders, no grid lines, full body head-to-toe in each cell): " +
            "Top-Left: side view facing RIGHT flying smoothly on golden wings/vehicle wings swept DOWN; " +
            "Top-Right: side view facing RIGHT flying gracefully wings raised UP; " +
            "Bottom-Left: front-facing standing calmly smiling holding blessing/prop; " +
            "Bottom-Right: front-facing joyful celebratory smiling blessing pose."

    fun showCustomBuddyDialog(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        onPickImage: ((String) -> Unit) -> Unit,
        onSaved: (BuddyProfile) -> Unit,
    ) {
        val density = ctx.resources.displayMetrics.density
        val state = BuddyCreatorDraft()
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((18 * density).toInt(), (14 * density).toInt(), (18 * density).toInt(), (10 * density).toInt())
        }
        val singlePreview = ImageView(ctx).apply {
            val s = (84 * density).toInt()
            layoutParams = LinearLayout.LayoutParams(s, s).apply { gravity = Gravity.CENTER_HORIZONTAL }
        }
        val sheetPreviewRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, (4 * density).toInt(), 0, (4 * density).toInt())
        }
        root.addView(singlePreview)
        root.addView(sheetPreviewRow)
        root.addView(makeChipButton(
            ctx, palette, "📋 AI Prompt Copy (ChatGPT / Gemini)", "📋 Copy AI Sprite Prompt"
        ).apply { setOnClickListener { showAiPromptPickerDialog(ctx) } })

        val btns = buildCreatorUploadButtons(ctx, palette, state, singlePreview, sheetPreviewRow, onPickImage)
        btns.forEach { root.addView(it) }
        val mirrorRow = addCycleOption(root, ctx, palette, "Walk 2 எதிர்திசை (Mirror)", "Mirror Walk 2 Stride") {
            state.mirrorWalk2 = !state.mirrorWalk2
            refreshBuddyCreatorPreviews(
                ctx, state.createMode, state.sheetOrStandPath, state.frame, state.mirrorWalk2,
                singlePreview, sheetPreviewRow
            )
            if (state.mirrorWalk2) "ON ⇄" else "OFF"
        }
        mirrorRow.text = "ON ⇄"

        val modeRow = addCycleOption(root, ctx, palette, "உருவாக்கும் முறை", "Creation Mode") {
            state.createMode = (state.createMode + 1) % 3
            syncCreatorModeVisibility(ctx, state, mirrorRow, singlePreview, sheetPreviewRow, btns)
            buddyModeLabel(ctx, state.createMode)
        }
        modeRow.text = buddyModeLabel(ctx, state.createMode)
        syncCreatorModeVisibility(ctx, state, mirrorRow, singlePreview, sheetPreviewRow, btns)

        val nameInput = makeInput(ctx, palette, YaazhLabels.pickSettings(ctx, "Buddy பெயர்", "Buddy name"))
        val greetInput = makeInput(ctx, palette, YaazhLabels.pickSettings(ctx, "நினைவூட்டல் பேச்சு", "Reminder speech"))
        val happyInput = makeInput(
            ctx, palette, YaazhLabels.pickSettings(ctx, "முடித்தபின் பதில்", "Happy completion line")
        )
        root.addView(nameInput)
        root.addView(greetInput)
        root.addView(happyInput)
        bindBuddyStyleCycles(root, ctx, palette, state, singlePreview, sheetPreviewRow)

        AlertDialog.Builder(ctx)
            .setTitle(YaazhLabels.pickSettings(ctx, "புதிய 3D Buddy உருவாக்கு", "Create 3D Screen Buddy"))
            .setView(ScrollView(ctx).apply { addView(root) })
            .setPositiveButton(YaazhLabels.pickSettings(ctx, "சேமி", "Save")) { _, _ ->
                saveCustomBuddyEntry(
                    ctx = ctx,
                    isSheet2x2 = state.createMode == 0,
                    mirrorWalk2 = state.mirrorWalk2,
                    standOrSheetPath = state.sheetOrStandPath,
                    walk1Path = if (state.createMode == 0) state.sheetOrStandPath else state.walk1Path,
                    walk2Path = if (state.createMode == 2) state.walk2Path else "",
                    happyPath = if (state.createMode == 2) state.happyPath else "",
                    nameInput = nameInput,
                    greetInput = greetInput,
                    happyInput = happyInput,
                    frame = state.frame,
                    motion = state.motion,
                    aura = state.aura,
                    onSaved = onSaved
                )
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private class BuddyCreatorDraft {
        var motion = BuddyMotionStyle.WALK_HOP
        var aura = BuddyAuraStyle.GOLDEN_STARS
        var frame = CharmFrameStyle.NONE_CUTOUT
        var createMode = 0
        var mirrorWalk2 = true
        var sheetOrStandPath = ""
        var walk1Path = ""
        var walk2Path = ""
        var happyPath = ""
    }

    @Suppress("LongParameterList")
    private fun buildCreatorUploadButtons(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        state: BuddyCreatorDraft,
        singlePreview: ImageView,
        sheetPreviewRow: LinearLayout,
        onPickImage: ((String) -> Unit) -> Unit,
    ): List<TextView> {
        val pickSheetBtn = makeChipButton(ctx, palette, "1. 2×2 AI Sprite படம் எடு", "1. Upload 2×2 AI Sheet")
        val pickStandBtn = makeChipButton(ctx, palette, "1. Stand / Talk படம் எடு", "1. Pick Stand / Talk Image")
        val pickWalk1Btn = makeChipButton(ctx, palette, "2. Walk / Fly 1 படம் எடு", "2. Pick Walk / Fly 1")
        val pickWalk2Btn = makeChipButton(ctx, palette, "3. Walk / Fly 2 படம் எடு", "3. Pick Walk / Fly 2")
        val pickHappyBtn = makeChipButton(ctx, palette, "4. Happy கொண்டாட்ட படம்", "4. Pick Happy Pose")
        pickSheetBtn.setOnClickListener {
            onPickImage { path ->
                state.sheetOrStandPath = path
                pickSheetBtn.text = YaazhLabels.pickSettings(
                    ctx, "2×2 AI Sheet சேர்க்கப்பட்டது ✓", "2×2 AI Sheet Added ✓"
                )
                refreshBuddyCreatorPreviews(
                    ctx, state.createMode, path, state.frame, state.mirrorWalk2, singlePreview, sheetPreviewRow
                )
            }
        }
        pickStandBtn.setOnClickListener {
            onPickImage { path ->
                state.sheetOrStandPath = path
                pickStandBtn.text = YaazhLabels.pickSettings(ctx, "1. Stand படம் ✓", "1. Stand Image ✓")
                refreshBuddyCreatorPreviews(
                    ctx, state.createMode, path, state.frame, state.mirrorWalk2, singlePreview, sheetPreviewRow
                )
            }
        }
        pickWalk1Btn.setOnClickListener {
            onPickImage { path ->
                state.walk1Path = path
                pickWalk1Btn.text = YaazhLabels.pickSettings(ctx, "2. Walk/Fly 1 ✓", "2. Walk/Fly 1 ✓")
            }
        }
        pickWalk2Btn.setOnClickListener {
            onPickImage { path ->
                state.walk2Path = path
                pickWalk2Btn.text = YaazhLabels.pickSettings(ctx, "3. Walk/Fly 2 ✓", "3. Walk/Fly 2 ✓")
            }
        }
        pickHappyBtn.setOnClickListener {
            onPickImage { path ->
                state.happyPath = path
                pickHappyBtn.text = YaazhLabels.pickSettings(ctx, "4. Happy படம் ✓", "4. Happy Pose ✓")
            }
        }
        return listOf(pickSheetBtn, pickStandBtn, pickWalk1Btn, pickWalk2Btn, pickHappyBtn)
    }

    @Suppress("LongParameterList")
    private fun bindBuddyStyleCycles(
        root: LinearLayout,
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        state: BuddyCreatorDraft,
        singlePreview: ImageView,
        sheetPreviewRow: LinearLayout,
    ) {
        val frameRow = addCycleOption(root, ctx, palette, "வடிவம்", "Cutout / Frame") {
            val list = CharmFrameStyle.entries
            state.frame = list[(list.indexOf(state.frame) + 1) % list.size]
            refreshBuddyCreatorPreviews(
                ctx, state.createMode, state.sheetOrStandPath, state.frame, state.mirrorWalk2,
                singlePreview, sheetPreviewRow
            )
            YaazhLabels.pickCompact(ctx, state.frame.nameTa, state.frame.nameEn)
        }
        val motionRow = addCycleOption(root, ctx, palette, "அசைவு பாணி", "Motion Style") {
            val list = BuddyMotionStyle.entries
            state.motion = list[(list.indexOf(state.motion) + 1) % list.size]
            YaazhLabels.pickCompact(ctx, state.motion.nameTa, state.motion.nameEn)
        }
        val auraRow = addCycleOption(root, ctx, palette, "ஒளி / துகள்கள்", "Particle Aura") {
            val list = BuddyAuraStyle.entries
            state.aura = list[(list.indexOf(state.aura) + 1) % list.size]
            YaazhLabels.pickCompact(ctx, state.aura.nameTa, state.aura.nameEn)
        }
        frameRow.text = YaazhLabels.pickCompact(ctx, state.frame.nameTa, state.frame.nameEn)
        motionRow.text = YaazhLabels.pickCompact(ctx, state.motion.nameTa, state.motion.nameEn)
        auraRow.text = YaazhLabels.pickCompact(ctx, state.aura.nameTa, state.aura.nameEn)
    }

    private fun buddyModeLabel(ctx: Context, mode: Int): String = when (mode) {
        0 -> YaazhLabels.pickSettings(ctx, "2×2 AI Sprite ✨ (பரிந்துரை)", "2×2 AI Sprite Sheet ✨")
        1 -> YaazhLabels.pickSettings(ctx, "ஒற்றைப் படம் (Single)", "Single Photo")
        else -> YaazhLabels.pickSettings(ctx, "4 தனித்தனி படங்கள் (Pro)", "Pro Multi-Pose (4)")
    }

    @Suppress("LongParameterList")
    private fun syncCreatorModeVisibility(
        ctx: Context,
        state: BuddyCreatorDraft,
        mirrorRow: TextView,
        singlePreview: ImageView,
        sheetPreviewRow: LinearLayout,
        btns: List<TextView>,
    ) {
        val isSheet = state.createMode == 0
        val isPro = state.createMode == 2
        btns[0].visibility = if (isSheet) View.VISIBLE else View.GONE
        mirrorRow.visibility = if (isSheet) View.VISIBLE else View.GONE
        sheetPreviewRow.visibility = if (isSheet) View.VISIBLE else View.GONE
        singlePreview.visibility = if (isSheet) View.GONE else View.VISIBLE
        btns[1].visibility = if (isSheet) View.GONE else View.VISIBLE
        btns[2].visibility = if (isPro) View.VISIBLE else View.GONE
        btns[3].visibility = if (isPro) View.VISIBLE else View.GONE
        btns[4].visibility = if (isPro) View.VISIBLE else View.GONE
        refreshBuddyCreatorPreviews(
            ctx, state.createMode, state.sheetOrStandPath, state.frame, state.mirrorWalk2,
            singlePreview, sheetPreviewRow
        )
    }

    @Suppress("LongParameterList")
    private fun refreshBuddyCreatorPreviews(
        ctx: Context,
        mode: Int,
        imgPath: String,
        frame: CharmFrameStyle,
        mirrorWalk2: Boolean,
        singlePreview: ImageView,
        sheetPreviewRow: LinearLayout,
    ) {
        if (mode != 0) {
            updateCharmPreview(singlePreview, imgPath, frame)
            return
        }
        sheetPreviewRow.removeAllViews()
        val d = ctx.resources.displayMetrics.density
        val labels = listOf("Walk 1", "Walk 2", "Stand", "Happy")
        if (imgPath.isBlank()) {
            val tv = TextView(ctx).apply {
                text = YaazhLabels.pickSettings(
                    ctx,
                    "👆 2×2 AI Sheet பதிவேற்றினால் 4 அசைவுகளும் இங்கே பிரியும்",
                    "👆 Upload a 2×2 AI Sprite Sheet to preview Walk 1/2, Stand & Happy"
                )
                textSize = 11.5f
                gravity = Gravity.CENTER
                setTextColor(0xFF476054.toInt())
                setPadding((8 * d).toInt(), (10 * d).toInt(), (8 * d).toInt(), (10 * d).toInt())
            }
            sheetPreviewRow.addView(tv)
            return
        }
        val raw = BitmapFactory.decodeFile(imgPath) ?: return
        val frames = BuddyArtworkEngine.sliceBitmapSheet2x2("preview_${imgPath.hashCode()}", raw, mirrorWalk2, 0, 140)
        if (!raw.isRecycled) raw.recycle()
        val bmps = listOf(frames.walk1, frames.walk2, frames.stand, frames.happy)
        bmps.forEachIndexed { idx, bmp ->
            val col = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding((4 * d).toInt(), 0, (4 * d).toInt(), 0)
            }
            col.addView(ImageView(ctx).apply {
                val s = (58 * d).toInt()
                layoutParams = LinearLayout.LayoutParams(s, s)
                setImageBitmap(bmp)
            })
            col.addView(TextView(ctx).apply {
                text = labels[idx]
                textSize = 10f
                setTextColor(0xFF476054.toInt())
            })
            sheetPreviewRow.addView(col)
        }
    }

    @Suppress("LongParameterList")
    private fun saveCustomBuddyEntry(
        ctx: Context,
        isSheet2x2: Boolean,
        mirrorWalk2: Boolean,
        standOrSheetPath: String,
        walk1Path: String,
        walk2Path: String,
        happyPath: String,
        nameInput: EditText,
        greetInput: EditText,
        happyInput: EditText,
        frame: CharmFrameStyle,
        motion: BuddyMotionStyle,
        aura: BuddyAuraStyle,
        onSaved: (BuddyProfile) -> Unit,
    ) {
        if (standOrSheetPath.isBlank()) {
            ctx.toast(YaazhLabels.pickSettings(ctx, "முதலில் ஒரு படத்தைத் தேர்வு செய்யவும்", "Pick an image first"))
            return
        }
        val nm = nameInput.text.toString().trim().ifBlank { "My Buddy" }
        val gr = greetInput.text.toString().trim().ifBlank { "ஹாய் Buddy! நேரம் ஆச்சு ✨" }
        val hp = happyInput.text.toString().trim().ifBlank { "சூப்பர் Buddy! நலம் ✨" }
        val buddy = BuddyProfile(
            id = "custom_buddy_${System.currentTimeMillis()}",
            nameTa = nm,
            nameEn = nm,
            taglineTa = "உங்கள் சொந்தத் தோழன்",
            taglineEn = "Your custom companion",
            customIdleFile = standOrSheetPath,
            customMoveFile = walk1Path,
            customWalk2File = walk2Path,
            customHappyFile = happyPath,
            isSpriteSheet2x2 = isSheet2x2,
            mirrorWalk2 = mirrorWalk2,
            frameStyle = frame,
            motionStyle = motion,
            auraStyle = aura,
            defaultGreetTa = gr,
            defaultGreetEn = gr,
            happyReplyTa = hp,
            happyReplyEn = hp,
            isCustom = true
        )
        BuddyStorage.saveCustomBuddy(ctx, buddy)
        onSaved(buddy)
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

    private fun updateCharmPreview(iv: ImageView, path: String, frame: CharmFrameStyle) {
        if (path.isBlank()) {
            iv.setImageResource(org.fossify.calendar.R.drawable.ic_yaazh_charm_studio)
            return
        }
        val dummy = CharmItem("tmp", "", "", CharmTheme.CUSTOM, customImageFile = path, frameStyle = frame)
        iv.setImageBitmap(BuddyArtworkEngine.loadCharmBitmap(iv.context, dummy, 180))
    }

    private fun makeChipButton(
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

    private fun makeInput(ctx: Context, palette: YaazhThemeHelper.HeritagePalette, hintStr: String): EditText {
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

    private fun addCycleOption(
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

    fun showAiPromptPickerDialog(ctx: Context) {
        val opts = arrayOf(
            YaazhLabels.pickSettings(ctx, "🚶‍♂️ 3D Walk 2×2 Prompt Copy செய்", "🚶‍♂️ Copy 3D Walk 2×2 Prompt"),
            YaazhLabels.pickSettings(ctx, "🦚 3D Fly (மயில்/இறகு) 2×2 Prompt", "🦚 Copy 3D Wing/Mount Fly Prompt")
        )
        AlertDialog.Builder(ctx)
            .setTitle(YaazhLabels.pickSettings(ctx, "ChatGPT / Gemini AI Prompt", "Copy ChatGPT / Gemini Prompt"))
            .setItems(opts) { _, which ->
                val text = if (which == 0) PROMPT_WALK_2X2 else PROMPT_FLY_2X2
                copyPromptText(ctx, text)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun copyPromptText(ctx: Context, prompt: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("YAAZH Buddy 2x2 Prompt", prompt))
        ctx.toast(
            YaazhLabels.pickSettings(
                ctx,
                "Prompt நகலெடுக்கப்பட்டது! ChatGPT/Gemini-ல் உங்கள் படத்துடன் Paste செய்யுங்கள் ✨",
                "Prompt copied! Paste in ChatGPT or Gemini with your photo ✨"
            )
        )
    }

    fun showCreatorGuide(ctx: Context) {
        val body = YaazhLabels.pickSettings(
            ctx,
            "1) ChatGPT அல்லது Gemini AI திறந்து உங்கள்/விரும்பிய கதாபாத்திரப் படத்தைக் கொடுத்து " +
                "கீழே உள்ள 'Copy Walk Prompt' அழுத்தி Paste செய்து 2×2 Sprite Sheet உருவாக்குங்கள்.\n" +
                "2) Buddy tab-ல் '+ Custom' → '2×2 AI Sprite ✨' தேர்வு செய்து அந்த 1 படத்தை Upload செய்யுங்கள்!\n" +
                "3) YAAZH தானாகவே 4 அசைவுகளாகப் (Walk 1, Walk 2, Stand, Happy) " +
                    "பிரித்து வெள்ளைப் பின்னணியை நீக்கிவிடும்.\n" +
                "4) தேவைப்பட்டால் 'Mirror Walk 2' ON/OFF செய்து நடை திசையைச் சரிபார்க்கலாம்.\n" +
                "5) Pro பயனர்கள் 4 தனித்தனி படங்களையும் (Stand, Walk 1, Walk 2, Happy) Upload செய்யலாம்!",
            "1) Open ChatGPT or Gemini AI, attach your character photo, and paste the copied 2x2 Prompt.\n" +
                "2) Save the generated 2x2 white-background image and upload it in '+ Custom' -> '2x2 AI Sprite'.\n" +
                "3) YAAZH automatically slices Walk 1, Walk 2, Stand & Happy poses and removes white background!\n" +
                "4) Toggle 'Mirror Walk 2' if your stride direction needs flipping.\n" +
                "5) Pro users can also upload 4 separate poses or 1 single cutout photo."
        )
        AlertDialog.Builder(ctx)
            .setTitle(YaazhLabels.pickSettings(ctx, "3D Custom Buddy AI வழிகாட்டி", "3D Custom Buddy AI Guide"))
            .setMessage(body)
            .setPositiveButton(android.R.string.ok, null)
            .setNeutralButton(YaazhLabels.pickSettings(ctx, "Walk Prompt Copy", "Copy Walk Prompt")) { _, _ ->
                copyPromptText(ctx, PROMPT_WALK_2X2)
            }
            .show()
    }
}
