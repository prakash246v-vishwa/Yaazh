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
import org.fossify.calendar.tamil.ui.YaazhSliderControls
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.toast

/**
 * Custom 3D/2.5D Buddy Creator supporting:
 * 1) Front A-Pose Auto-Rig (Girl/Boy skeleton + saree/cloth physics)
 * 2) 2x2 AI Sprite Sheet
 * 3) Dual-View Skin Sheet (Left Side Walk + Right Front Talk)
 * 4) Selfie Face + Dress Robot (zero AI needed)
 * 5) MP4 / GIF 24fps Animated Video Extractor
 * 6) Pro 4-Pose & Single Photo + Copyable ChatGPT/Gemini Prompts
 */
@Suppress("TooManyFunctions")
internal object BuddyCustomAiCreatorHelper {

    private const val PROMPT_APOSE_GIRL =
        "Using my attached photo, create ONE clean full-body 3D Pixar-style young South Indian woman standing " +
            "straight facing directly forward in a relaxed symmetrical A-pose (arms gently angled 25 degrees out " +
            "away from hips, empty open hands, legs standing straight shoulder-width apart showing full feet) on a " +
            "pure solid #FFFFFF white background (no floor shadow, no props). Keep arms and legs clearly separated " +
            "from the torso for clean character rigging, wearing a graceful emerald saree or chudidar."

    private const val PROMPT_APOSE_BOY =
        "Using my attached photo, create ONE clean full-body 3D Pixar-style young South Indian man standing " +
            "straight facing forward in a relaxed symmetrical A-pose (arms angled 25 deg out, empty open hands, " +
            "legs shoulder-width apart showing full shoes) on pure solid #FFFFFF background " +
            "(no floor shadow, no props). Keep arms and legs cleanly separated for character rigging."

    private const val PROMPT_DUAL_VIEW =
        "Using my attached photo, create a 2-column horizontal character sheet on pure solid #FFFFFF background " +
            "(no divider lines, no shadows): LEFT HALF shows the character full body in 3/4 side profile RIGHT " +
            "mid-walk stride with arms swinging naturally; RIGHT HALF shows the same character full body facing " +
            "FRONT smiling warmly with one welcoming waving hand (empty palms)."

    private const val PROMPT_WALK_2X2 =
        "Using my attached photo, create a 3D Pixar-style full-body 2x2 sprite sheet on pure solid #FFFFFF " +
            "white background (no grid lines, empty hands): Top-Left side walk right stride facing RIGHT; " +
            "Top-Right side walk left stride facing RIGHT; Bottom-Left front standing open smiling wave; " +
            "Bottom-Right front joyful celebrate pose."

    private const val PROMPT_VIDEO_3S =
        "Using my attached photo on a clean pure solid #FFFFFF white studio background, animate a seamless 3-second " +
            "loop of the full-body 3D Pixar character walking cheerfully with gentle arm swing and flowing outfit " +
            "movement, zero background clutter."

    private class DraftState {
        var skinKind = BuddyCustomSkinKind.AUTO_RIG_APOSE
        var genderRig = BuddyGenderRig.GIRL
        var motion = BuddyMotionStyle.AQUA_FLOAT
        var aura = BuddyAuraStyle.WATER_BUBBLES
        var frame = CharmFrameStyle.NONE_CUTOUT
        var mirrorWalk2 = false
        var faceOutfitId = "a_chudidar"
        var faceDressColor = 0xFF0F766E.toInt()
        var headScalePct = 100
        var primaryPath = ""
        var walk1Path = ""
        var walk2Path = ""
        var happyPath = ""
        var videoDirPath = ""
    }

    fun showCustomBuddyDialog(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        onPickImage: ((String) -> Unit) -> Unit,
        onSaved: (BuddyProfile) -> Unit,
    ) {
        val d = ctx.resources.displayMetrics.density
        val st = DraftState()
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * d).toInt(), (12 * d).toInt(), (16 * d).toInt(), (10 * d).toInt())
        }
        val liveStage = ScreenBuddyStageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (154 * d).toInt()
            ).apply { bottomMargin = (6 * d).toInt() }
            YaazhThemeHelper.styleCard(this, palette, 16f)
        }
        val sheetPreviewRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, (2 * d).toInt(), 0, (4 * d).toInt())
        }
        root.addView(liveStage)
        root.addView(sheetPreviewRow)
        root.addView(BuddyCustomCreatorDialogs.makeChipButton(
            ctx, palette, "📋 AI Prompt Copy", "📋 Copy ChatGPT / Gemini AI Prompt"
        ).apply { setOnClickListener { showAiPromptPickerDialog(ctx) } })

        val btns = buildMediaUploadButtons(ctx, palette, st, liveStage, sheetPreviewRow, onPickImage)
        btns.forEach { root.addView(it) }

        val genderRow = BuddyCustomCreatorDialogs.addCycleOption(root, ctx, palette, "உடல் அசைவு", "Character Rig") {
            val all = BuddyGenderRig.entries
            st.genderRig = all[(all.indexOf(st.genderRig) + 1) % all.size]
            st.motion = when (st.genderRig) {
                BuddyGenderRig.GIRL -> BuddyMotionStyle.AQUA_FLOAT
                BuddyGenderRig.FLY -> BuddyMotionStyle.PEACOCK_FLY
                BuddyGenderRig.BOY -> BuddyMotionStyle.WALK_HOP
            }
            refreshLiveDraftPreview(ctx, st, liveStage, sheetPreviewRow)
            YaazhLabels.pickCompact(ctx, st.genderRig.nameTa, st.genderRig.nameEn)
        }
        genderRow.text = YaazhLabels.pickCompact(ctx, st.genderRig.nameTa, st.genderRig.nameEn)

        val mirrorRow = BuddyCustomCreatorDialogs.addCycleOption(
            root, ctx, palette, "Walk 2 எதிர்திசை", "Mirror Walk 2"
        ) {
            st.mirrorWalk2 = !st.mirrorWalk2
            refreshLiveDraftPreview(ctx, st, liveStage, sheetPreviewRow)
            if (st.mirrorWalk2) "ON ⇄" else "OFF"
        }
        mirrorRow.text = "OFF"

        val dressColorRow = BuddyCustomCreatorDialogs.addCycleOption(
            root, ctx, palette, "Robot உடை நிறம்", "Dress Color"
        ) {
            val cols = BuddyCatalog.dressColorOptions
            val curIdx = cols.indexOfFirst { it.third == st.faceDressColor }.coerceAtLeast(0)
            val next = cols[(curIdx + 1) % cols.size]
            st.faceDressColor = next.third
            refreshLiveDraftPreview(ctx, st, liveStage, sheetPreviewRow)
            YaazhLabels.pickCompact(ctx, next.first, next.second)
        }
        dressColorRow.text = "Royal Emerald"

        val headSlider = YaazhSliderControls.buildSliderRow(
            ctx, palette, YaazhLabels.pickSettings(ctx, "முக அளவு", "Head Size"), 75, 130, st.headScalePct, "%"
        ) { v ->
            st.headScalePct = v
            refreshLiveDraftPreview(ctx, st, liveStage, sheetPreviewRow)
        }
        root.addView(headSlider)

        val modeRow = BuddyCustomCreatorDialogs.addCycleOption(root, ctx, palette, "உருவாக்கும் முறை", "Skin Mode") {
            val all = BuddyCustomSkinKind.entries
            st.skinKind = all[(all.indexOf(st.skinKind) + 1) % all.size]
            syncVisibility(ctx, st, mirrorRow, dressColorRow, headSlider, btns, liveStage, sheetPreviewRow)
            YaazhLabels.pickCompact(ctx, st.skinKind.nameTa, st.skinKind.nameEn)
        }
        modeRow.text = YaazhLabels.pickCompact(ctx, st.skinKind.nameTa, st.skinKind.nameEn)
        syncVisibility(ctx, st, mirrorRow, dressColorRow, headSlider, btns, liveStage, sheetPreviewRow)

        val nameInput = BuddyCustomCreatorDialogs.makeInput(ctx, palette, "Buddy Name (e.g. Nila)")
        val greetInput = BuddyCustomCreatorDialogs.makeInput(ctx, palette, "Reminder Greeting")
        val happyInput = BuddyCustomCreatorDialogs.makeInput(ctx, palette, "Happy Completion Line")
        root.addView(nameInput)
        root.addView(greetInput)
        root.addView(happyInput)

        AlertDialog.Builder(ctx)
            .setTitle(YaazhLabels.pickSettings(ctx, "3D Custom Buddy உருவாக்கு", "Create 3D Custom Buddy"))
            .setView(ScrollView(ctx).apply { addView(root) })
            .setPositiveButton(YaazhLabels.pickSettings(ctx, "சேமி", "Save")) { _, _ ->
                saveDraft(ctx, st, nameInput, greetInput, happyInput, onSaved)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    @Suppress("LongParameterList")
    private fun buildMediaUploadButtons(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        st: DraftState,
        liveStage: ScreenBuddyStageView,
        sheetRow: LinearLayout,
        onPickImage: ((String) -> Unit) -> Unit,
    ): List<TextView> {
        val mainBtn = BuddyCustomCreatorDialogs.makeChipButton(ctx, palette, "படம் / Video எடு", "Upload Photo / Skin")
        val walk1Btn = BuddyCustomCreatorDialogs.makeChipButton(ctx, palette, "Walk 1 படம்", "2. Walk / Fly 1")
        val walk2Btn = BuddyCustomCreatorDialogs.makeChipButton(ctx, palette, "Walk 2 படம்", "3. Walk / Fly 2")
        val happyBtn = BuddyCustomCreatorDialogs.makeChipButton(ctx, palette, "Happy படம்", "4. Happy Pose")
        mainBtn.setOnClickListener {
            onPickImage { path ->
                if (path.startsWith("VID::")) {
                    st.videoDirPath = path.removePrefix("VID::")
                    st.skinKind = BuddyCustomSkinKind.VIDEO_FRAMES_24FPS
                    mainBtn.text = "MP4 / GIF 24fps Extracted ✓"
                } else {
                    st.primaryPath = path
                    mainBtn.text = "Uploaded ✓"
                }
                refreshLiveDraftPreview(ctx, st, liveStage, sheetRow)
            }
        }
        walk1Btn.setOnClickListener {
            onPickImage { p ->
                st.walk1Path = p.removePrefix("VID::")
                walk1Btn.text = "Walk 1 Added ✓"
            }
        }
        walk2Btn.setOnClickListener {
            onPickImage { p ->
                st.walk2Path = p.removePrefix("VID::")
                walk2Btn.text = "Walk 2 Added ✓"
            }
        }
        happyBtn.setOnClickListener {
            onPickImage { p ->
                st.happyPath = p.removePrefix("VID::")
                happyBtn.text = "Happy Added ✓"
            }
        }
        return listOf(mainBtn, walk1Btn, walk2Btn, happyBtn)
    }

    @Suppress("LongParameterList")
    private fun syncVisibility(
        ctx: Context,
        st: DraftState,
        mirrorRow: TextView,
        dressColorRow: TextView,
        headSlider: View,
        btns: List<TextView>,
        liveStage: ScreenBuddyStageView,
        sheetRow: LinearLayout,
    ) {
        val k = st.skinKind
        btns[0].text = when (k) {
            BuddyCustomSkinKind.AUTO_RIG_APOSE -> "1. Upload A-Pose Character Photo"
            BuddyCustomSkinKind.AUTO_SHEET_2X2 -> "1. Upload 2×2 AI Sprite Sheet"
            BuddyCustomSkinKind.DUAL_SIDE_FRONT -> "1. Upload Dual-View (Side+Front)"
            BuddyCustomSkinKind.FACE_SWAP_ROBOT -> "1. Upload Face / Selfie Photo"
            BuddyCustomSkinKind.VIDEO_FRAMES_24FPS -> "1. Upload MP4 / GIF Video (3–5s)"
            else -> "1. Pick Stand / Talk Image"
        }
        val showPro = k == BuddyCustomSkinKind.PRO_MULTI_POSE
        btns[1].visibility = if (showPro) View.VISIBLE else View.GONE
        btns[2].visibility = if (showPro) View.VISIBLE else View.GONE
        btns[3].visibility = if (showPro) View.VISIBLE else View.GONE
        mirrorRow.visibility = if (k == BuddyCustomSkinKind.AUTO_SHEET_2X2) View.VISIBLE else View.GONE
        val isFaceSwap = k == BuddyCustomSkinKind.FACE_SWAP_ROBOT
        (dressColorRow.parent as? View)?.visibility = if (isFaceSwap) View.VISIBLE else View.GONE
        headSlider.visibility = if (isFaceSwap) View.VISIBLE else View.GONE
        refreshLiveDraftPreview(ctx, st, liveStage, sheetRow)
    }

    private fun refreshLiveDraftPreview(
        ctx: Context,
        st: DraftState,
        liveStage: ScreenBuddyStageView,
        sheetRow: LinearLayout,
    ) {
        sheetRow.removeAllViews()
        if (st.skinKind == BuddyCustomSkinKind.AUTO_SHEET_2X2 && st.primaryPath.isNotBlank()) {
            val raw = BitmapFactory.decodeFile(st.primaryPath)
            if (raw != null) {
                val tag = "prev_${st.primaryPath.hashCode()}"
                val fr = BuddyArtworkEngine.sliceBitmapSheet2x2(tag, raw, st.mirrorWalk2, 0, 120)
                if (!raw.isRecycled) raw.recycle()
                val d = ctx.resources.displayMetrics.density
                listOf(fr.walk1, fr.walk2, fr.stand, fr.happy).forEach { bmp ->
                    sheetRow.addView(ImageView(ctx).apply {
                        val s = (44 * d).toInt()
                        layoutParams = LinearLayout.LayoutParams(s, s).apply { marginEnd = (6 * d).toInt() }
                        setImageBitmap(bmp)
                    })
                }
            }
        }
        val hasMedia = st.primaryPath.isNotBlank() ||
            st.videoDirPath.isNotBlank() ||
            st.skinKind == BuddyCustomSkinKind.FACE_SWAP_ROBOT
        if (hasMedia) {
            liveStage.previewDraftBuddy(buildDraftProfile(st, "Preview", "Walks & clothes flow smoothly ✨", "Super ✨"))
        }
    }

    private fun buildDraftProfile(st: DraftState, nm: String, gr: String, hp: String): BuddyProfile {
        val isSheet = st.skinKind == BuddyCustomSkinKind.AUTO_SHEET_2X2
        val isDual = st.skinKind == BuddyCustomSkinKind.DUAL_SIDE_FRONT
        val moveFile = if (isSheet || isDual) st.primaryPath else st.walk1Path
        return BuddyProfile(
            id = "custom_buddy_${System.currentTimeMillis()}",
            nameTa = nm,
            nameEn = nm,
            taglineTa = "உங்கள் 3D தோழன்",
            taglineEn = "Your 3D custom buddy",
            customIdleFile = st.primaryPath,
            customMoveFile = moveFile,
            customWalk2File = st.walk2Path,
            customHappyFile = st.happyPath,
            isSpriteSheet2x2 = isSheet,
            mirrorWalk2 = st.mirrorWalk2,
            genderRig = st.genderRig,
            skinKind = st.skinKind,
            customVideoFramesDir = st.videoDirPath,
            faceOutfitId = st.faceOutfitId,
            faceDressColor = st.faceDressColor,
            headScalePercent = st.headScalePct,
            frameStyle = st.frame,
            motionStyle = st.motion,
            auraStyle = st.aura,
            defaultGreetTa = gr,
            defaultGreetEn = gr,
            happyReplyTa = hp,
            happyReplyEn = hp,
            isCustom = true
        )
    }

    @Suppress("LongParameterList")
    private fun saveDraft(
        ctx: Context,
        st: DraftState,
        nameInput: EditText,
        greetInput: EditText,
        happyInput: EditText,
        onSaved: (BuddyProfile) -> Unit,
    ) {
        val missingMedia = st.primaryPath.isBlank() && st.videoDirPath.isBlank()
        if (missingMedia) {
            ctx.toast(
                YaazhLabels.pickSettings(ctx, "முதலில் படம் அல்லது Video எடுக்கவும்", "Pick a photo or video first")
            )
            return
        }
        val nm = nameInput.text.toString().trim().ifBlank { "My Buddy" }
        val gr = greetInput.text.toString().trim().ifBlank { "ஹாய் Buddy! நேரம் ஆச்சு ✨" }
        val hp = happyInput.text.toString().trim().ifBlank { "சூப்பர் Buddy! ✨" }
        val buddy = buildDraftProfile(st, nm, gr, hp)
        BuddyStorage.saveCustomBuddy(ctx, buddy)
        onSaved(buddy)
    }

    fun showAiPromptPickerDialog(ctx: Context) {
        val items = arrayOf(
            "👗 Girl Front A-Pose 3D Prompt (Auto-Rig + Cloth Physics)",
            "👕 Boy Front A-Pose 3D Prompt (Auto-Rig)",
            "🚶‍♀️ Dual-View Skin Prompt (Side Walk + Front Talk)",
            "🎞️ 2×2 Sprite Sheet Prompt (Walk + Wave + Happy)",
            "🎬 3s Animated Video Prompt (MP4 -> 24fps)"
        )
        val prompts = listOf(PROMPT_APOSE_GIRL, PROMPT_APOSE_BOY, PROMPT_DUAL_VIEW, PROMPT_WALK_2X2, PROMPT_VIDEO_3S)
        AlertDialog.Builder(ctx)
            .setTitle("Copy ChatGPT / Gemini / Grok Prompt")
            .setItems(items) { _, idx -> copyPromptText(ctx, prompts[idx]) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun copyPromptText(ctx: Context, prompt: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("YAAZH 3D Buddy Prompt", prompt))
        ctx.toast("Prompt Copied! Paste in ChatGPT/Gemini with your photo ✨")
    }

    fun showCreatorGuide(ctx: Context) {
        val body = "1) AI A-Pose Auto-Rig: Copy Girl or Boy A-Pose prompt, generate 1 full-body white-background " +
            "image in ChatGPT/Gemini, and upload it — YAAZH rigs head/arms/legs + cloth sway automatically!\n" +
            "2) Selfie Face-Swap Robot: Just upload your face selfie & pick Girl/Boy Dress + Color (no AI needed!).\n" +
            "3) Dual-View / 2x2 Sheet: Upload multi-angle sprite sheet for genuine side stride + front waves.\n" +
            "4) MP4 / GIF Video: Upload any 3–5s AI clip & YAAZH extracts smooth 24fps background-clean frames!"
        AlertDialog.Builder(ctx)
            .setTitle("3D Custom Buddy & AI Skin Guide")
            .setMessage(body)
            .setPositiveButton(android.R.string.ok, null)
            .setNeutralButton("Copy Prompts") { _, _ -> showAiPromptPickerDialog(ctx) }
            .show()
    }
}
