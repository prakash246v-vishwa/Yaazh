@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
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

/** Handles Custom 3D Screen Buddy creation (2x2 AI Sprite Sheets, Multi-Pose & AI Prompts). */
internal object BuddyCustomAiCreatorHelper {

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
        root.addView(BuddyCustomCreatorDialogs.makeChipButton(
            ctx, palette, "📋 AI Prompt Copy (ChatGPT / Gemini)", "📋 Copy AI Sprite Prompt"
        ).apply { setOnClickListener { showAiPromptPickerDialog(ctx) } })

        val btns = buildCreatorUploadButtons(ctx, palette, state, singlePreview, sheetPreviewRow, onPickImage)
        btns.forEach { root.addView(it) }
        val mirrorRow = BuddyCustomCreatorDialogs.addCycleOption(
            root, ctx, palette, "Walk 2 எதிர்திசை (Mirror)", "Mirror Walk 2 Stride"
        ) {
            state.mirrorWalk2 = !state.mirrorWalk2
            refreshBuddyCreatorPreviews(
                ctx, state.createMode, state.sheetOrStandPath, state.frame, state.mirrorWalk2,
                singlePreview, sheetPreviewRow
            )
            if (state.mirrorWalk2) "ON ⇄" else "OFF"
        }
        mirrorRow.text = "ON ⇄"

        val modeRow = BuddyCustomCreatorDialogs.addCycleOption(
            root, ctx, palette, "உருவாக்கும் முறை", "Creation Mode"
        ) {
            state.createMode = (state.createMode + 1) % 3
            syncCreatorModeVisibility(ctx, state, mirrorRow, singlePreview, sheetPreviewRow, btns)
            buddyModeLabel(ctx, state.createMode)
        }
        modeRow.text = buddyModeLabel(ctx, state.createMode)
        syncCreatorModeVisibility(ctx, state, mirrorRow, singlePreview, sheetPreviewRow, btns)

        val nameInput = BuddyCustomCreatorDialogs.makeInput(
            ctx, palette, YaazhLabels.pickSettings(ctx, "Buddy பெயர்", "Buddy name")
        )
        val greetInput = BuddyCustomCreatorDialogs.makeInput(
            ctx, palette, YaazhLabels.pickSettings(ctx, "நினைவூட்டல் பேச்சு", "Reminder speech")
        )
        val happyInput = BuddyCustomCreatorDialogs.makeInput(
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
        val pickSheetBtn = BuddyCustomCreatorDialogs.makeChipButton(
            ctx, palette, "1. 2×2 AI Sprite படம் எடு", "1. Upload 2×2 AI Sheet"
        )
        val pickStandBtn = BuddyCustomCreatorDialogs.makeChipButton(
            ctx, palette, "1. Stand / Talk படம் எடு", "1. Pick Stand / Talk Image"
        )
        val pickWalk1Btn = BuddyCustomCreatorDialogs.makeChipButton(
            ctx, palette, "2. Walk / Fly 1 படம் எடு", "2. Pick Walk / Fly 1"
        )
        val pickWalk2Btn = BuddyCustomCreatorDialogs.makeChipButton(
            ctx, palette, "3. Walk / Fly 2 படம் எடு", "3. Pick Walk / Fly 2"
        )
        val pickHappyBtn = BuddyCustomCreatorDialogs.makeChipButton(
            ctx, palette, "4. Happy கொண்டாட்ட படம்", "4. Pick Happy Pose"
        )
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
        val frameRow = BuddyCustomCreatorDialogs.addCycleOption(root, ctx, palette, "வடிவம்", "Cutout / Frame") {
            val list = CharmFrameStyle.entries
            state.frame = list[(list.indexOf(state.frame) + 1) % list.size]
            refreshBuddyCreatorPreviews(
                ctx, state.createMode, state.sheetOrStandPath, state.frame, state.mirrorWalk2,
                singlePreview, sheetPreviewRow
            )
            YaazhLabels.pickCompact(ctx, state.frame.nameTa, state.frame.nameEn)
        }
        val motionRow = BuddyCustomCreatorDialogs.addCycleOption(
            root, ctx, palette, "அசைவு பாணி", "Motion Style"
        ) {
            val list = BuddyMotionStyle.entries
            state.motion = list[(list.indexOf(state.motion) + 1) % list.size]
            YaazhLabels.pickCompact(ctx, state.motion.nameTa, state.motion.nameEn)
        }
        val auraRow = BuddyCustomCreatorDialogs.addCycleOption(
            root, ctx, palette, "ஒளி / துகள்கள்", "Particle Aura"
        ) {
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
            BuddyCustomCreatorDialogs.updateCharmPreview(singlePreview, imgPath, frame)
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
                "2) Save the generated 2x2 white-background image and upload it in '+ Custom' -> '2×2 AI Sprite'.\n" +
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
