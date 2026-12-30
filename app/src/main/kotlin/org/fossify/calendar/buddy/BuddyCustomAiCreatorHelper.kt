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
 * Clean 2-Path Custom Buddy Creator:
 * 1) Quick Face-Only Swap on Built-in 3D-shaded Bodies (Aqua Girl, Kavin, Murugar)
 * 2) Unified Custom Character Sheet / Animated Video (exact same 3x2 / 2x2 / 24fps engine)
 */
@Suppress("TooManyFunctions")
internal object BuddyCustomAiCreatorHelper {

    private const val PROMPT_SHEET_3X2 =
        "Using my attached photo, create a 3D Pixar-style full-body 3x2 sprite sheet on a pure solid flat " +
            "#FFFFFF white background (ZERO grid lines, ZERO text, ZERO floor shadows, completely empty open hands): " +
            "Top row 3 right-facing 3/4 walk strides; Bottom-left front calm standing; Bottom-center front standing " +
            "with right open empty palm raised upward; Bottom-right joyful front celebrating wave."

    private const val PROMPT_VIDEO_3S =
        "Using my attached photo on a clean pure solid #FFFFFF white background, animate a seamless 3-second " +
            "loop of the full-body 3D Pixar character walking cheerfully and waving, zero background clutter."

    private class DraftState {
        var isFaceSwapPath = true
        var hostIdx = 0
        var outfitIdx = 0
        var faceDressColor = 0
        var headScalePct = 100
        var faceOffsetYPct = 0
        var primaryPath = ""
        var videoDirPath = ""
        var mirrorWalk2 = false
    }

    fun showCustomBuddyDialog(
        ctx: Context,
        palette: YaazhThemeHelper.HeritagePalette,
        onPickImage: ((String) -> Unit) -> Unit,
        onSaved: (BuddyProfile) -> Unit,
    ) {
        val d = ctx.resources.displayMetrics.density
        val st = DraftState()
        val hosts = BuddyCatalog.builtInBuddies.filter { it.outfits.isNotEmpty() }
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * d).toInt(), (12 * d).toInt(), (16 * d).toInt(), (10 * d).toInt())
        }
        val liveStage = ScreenBuddyStageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (164 * d).toInt()
            ).apply { bottomMargin = (6 * d).toInt() }
            YaazhThemeHelper.styleCard(this, palette, 16f)
        }
        val stripRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, (2 * d).toInt(), 0, (4 * d).toInt())
        }
        root.addView(liveStage)
        root.addView(stripRow)

        val uploadBtn = BuddyCustomCreatorDialogs.makeChipButton(ctx, palette, "முகம் படம் எடு", "1. Upload Face Photo")
        val promptBtn = BuddyCustomCreatorDialogs.makeChipButton(
            ctx, palette, "📋 AI Prompt Copy", "📋 Copy 3×2 Sheet Prompt"
        ).apply { setOnClickListener { showAiPromptPickerDialog(ctx) } }

        val hostRow = BuddyCustomCreatorDialogs.addCycleOption(root, ctx, palette, "உடல் தேர்வு", "Host Body") {
            st.hostIdx = (st.hostIdx + 1) % hosts.size
            st.outfitIdx = 0
            refreshDraft(ctx, st, hosts, liveStage, stripRow)
            val h = hosts[st.hostIdx]
            YaazhLabels.pickCompact(ctx, h.nameTa, h.nameEn)
        }
        val outfitRow = BuddyCustomCreatorDialogs.addCycleOption(root, ctx, palette, "உடை", "Outfit") {
            val outs = hosts[st.hostIdx].outfits
            st.outfitIdx = (st.outfitIdx + 1) % outs.size
            refreshDraft(ctx, st, hosts, liveStage, stripRow)
            val o = outs[st.outfitIdx]
            YaazhLabels.pickCompact(ctx, o.nameTa, o.nameEn)
        }
        val colorRow = BuddyCustomCreatorDialogs.addCycleOption(root, ctx, palette, "உடை நிறம்", "Dress Color") {
            val cols = BuddyCatalog.dressColorOptions
            val idx = (cols.indexOfFirst { it.third == st.faceDressColor } + 1) % cols.size
            st.faceDressColor = cols[idx].third
            refreshDraft(ctx, st, hosts, liveStage, stripRow)
            YaazhLabels.pickCompact(ctx, cols[idx].first, cols[idx].second)
        }
        val headSizeSlider = YaazhSliderControls.buildSliderRow(
            ctx, palette, YaazhLabels.pickSettings(ctx, "முக அளவு", "Face Zoom"), 70, 140, st.headScalePct, "%"
        ) {
            st.headScalePct = it
            refreshDraft(ctx, st, hosts, liveStage, stripRow)
        }
        val headOffsetSlider = YaazhSliderControls.buildSliderRow(
            ctx,
            palette,
            YaazhLabels.pickSettings(ctx, "முக உயரம்", "Face Vertical Align"),
            -40,
            40,
            st.faceOffsetYPct,
            "%"
        ) {
            st.faceOffsetYPct = it
            refreshDraft(ctx, st, hosts, liveStage, stripRow)
        }
        val mirrorRow = BuddyCustomCreatorDialogs.addCycleOption(root, ctx, palette, "Walk எதிர்திசை", "Mirror Walk") {
            st.mirrorWalk2 = !st.mirrorWalk2
            refreshDraft(ctx, st, hosts, liveStage, stripRow)
            if (st.mirrorWalk2) "ON ⇄" else "OFF"
        }

        val pathRow = BuddyCustomCreatorDialogs.addCycleOption(root, ctx, palette, "உருவாக்கும் விதம்", "Create Mode") {
            st.isFaceSwapPath = !st.isFaceSwapPath
            syncModeUi(
                ctx, st, hosts, hostRow, outfitRow, colorRow,
                headSizeSlider, headOffsetSlider, mirrorRow, uploadBtn, promptBtn
            )
            refreshDraft(ctx, st, hosts, liveStage, stripRow)
            modeTitle(ctx, st.isFaceSwapPath)
        }
        pathRow.text = modeTitle(ctx, st.isFaceSwapPath)

        uploadBtn.setOnClickListener {
            onPickImage { path ->
                if (path.startsWith("VID::")) {
                    st.videoDirPath = path.removePrefix("VID::")
                    st.isFaceSwapPath = false
                    pathRow.text = modeTitle(ctx, false)
                    uploadBtn.text = "24fps Video Ready ✓"
                } else {
                    st.primaryPath = path
                    uploadBtn.text = "Uploaded ✓"
                }
                refreshDraft(ctx, st, hosts, liveStage, stripRow)
            }
        }
        root.addView(uploadBtn)
        root.addView(promptBtn)
        root.addView(headSizeSlider)
        root.addView(headOffsetSlider)

        syncModeUi(
            ctx, st, hosts, hostRow, outfitRow, colorRow,
            headSizeSlider, headOffsetSlider, mirrorRow, uploadBtn, promptBtn
        )
        refreshDraft(ctx, st, hosts, liveStage, stripRow)

        val nameInput = BuddyCustomCreatorDialogs.makeInput(ctx, palette, "Buddy Name (e.g. Nila)")
        val greetInput = BuddyCustomCreatorDialogs.makeInput(ctx, palette, "Reminder Greeting")
        val happyInput = BuddyCustomCreatorDialogs.makeInput(ctx, palette, "Happy Reply Line")
        root.addView(nameInput)
        root.addView(greetInput)
        root.addView(happyInput)

        AlertDialog.Builder(ctx)
            .setTitle(YaazhLabels.pickSettings(ctx, "சொந்த Buddy உருவாக்கு", "Create Custom Buddy"))
            .setView(ScrollView(ctx).apply { addView(root) })
            .setPositiveButton(YaazhLabels.pickSettings(ctx, "சேமி", "Save")) { _, _ ->
                saveDraft(ctx, st, hosts, nameInput, greetInput, happyInput, onSaved)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    @Suppress("LongParameterList")
    private fun syncModeUi(
        ctx: Context,
        st: DraftState,
        hosts: List<BuddyProfile>,
        hostRow: TextView,
        outfitRow: TextView,
        colorRow: TextView,
        headSizeSlider: View,
        headOffsetSlider: View,
        mirrorRow: TextView,
        uploadBtn: TextView,
        promptBtn: TextView,
    ) {
        val face = st.isFaceSwapPath
        val h = hosts[st.hostIdx]
        val o = h.outfits.getOrNull(st.outfitIdx) ?: h.outfits.first()
        hostRow.text = YaazhLabels.pickCompact(ctx, h.nameTa, h.nameEn)
        outfitRow.text = YaazhLabels.pickCompact(ctx, o.nameTa, o.nameEn)
        val colName = BuddyCatalog.dressColorOptions.firstOrNull { it.third == st.faceDressColor }
        colorRow.text = colName?.let { YaazhLabels.pickCompact(ctx, it.first, it.second) } ?: "Original"
        mirrorRow.text = if (st.mirrorWalk2) "ON ⇄" else "OFF"
        listOf(hostRow, outfitRow, colorRow).forEach { tv ->
            (tv.parent as? View)?.visibility = if (face) View.VISIBLE else View.GONE
        }
        headSizeSlider.visibility = if (face) View.VISIBLE else View.GONE
        headOffsetSlider.visibility = if (face) View.VISIBLE else View.GONE
        (mirrorRow.parent as? View)?.visibility = if (!face) View.VISIBLE else View.GONE
        promptBtn.visibility = if (!face) View.VISIBLE else View.GONE
        uploadBtn.text = if (face) {
            YaazhLabels.pickSettings(ctx, "1. உங்கள் முகப் படம் எடு", "1. Upload Face Photo")
        } else {
            YaazhLabels.pickSettings(ctx, "1. 3×2 Sheet / GIF / MP4 எடு", "1. Upload 3×2 Sheet / GIF / MP4")
        }
    }

    private fun refreshDraft(
        ctx: Context,
        st: DraftState,
        hosts: List<BuddyProfile>,
        liveStage: ScreenBuddyStageView,
        stripRow: LinearLayout,
    ) {
        stripRow.removeAllViews()
        if (!st.isFaceSwapPath && st.primaryPath.isNotBlank()) {
            val raw = BitmapFactory.decodeFile(st.primaryPath)
            if (raw != null) {
                val fr = BuddyArtworkEngine.sliceBitmapSheetAuto(
                    "prev_${st.primaryPath.hashCode()}", raw, st.mirrorWalk2, 0, 120
                )
                if (!raw.isRecycled) raw.recycle()
                val d = ctx.resources.displayMetrics.density
                listOfNotNull(fr.walk1, fr.walk2, fr.stand, fr.offerProp, fr.happy).forEach { bmp ->
                    stripRow.addView(ImageView(ctx).apply {
                        val s = (44 * d).toInt()
                        layoutParams = LinearLayout.LayoutParams(s, s).apply { marginEnd = (6 * d).toInt() }
                        setImageBitmap(bmp)
                    })
                }
            }
        }
        val previewDraft = buildDraftProfile(
            st, hosts, "Preview", "Walks, holds prop & walks back ✨", "Super ✨"
        )
        liveStage.previewDraftBuddy(previewDraft)
    }

    private fun buildDraftProfile(
        st: DraftState,
        hosts: List<BuddyProfile>,
        nm: String,
        gr: String,
        hp: String,
    ): BuddyProfile {
        val host = hosts[st.hostIdx]
        val outfit = host.outfits.getOrNull(st.outfitIdx) ?: host.outfits.first()
        val skinKind = when {
            st.isFaceSwapPath -> BuddyCustomSkinKind.FACE_SWAP_ROBOT
            st.videoDirPath.isNotBlank() -> BuddyCustomSkinKind.VIDEO_FRAMES_24FPS
            else -> BuddyCustomSkinKind.AUTO_SHEET_2X2
        }
        return BuddyProfile(
            id = "custom_buddy_${System.currentTimeMillis()}",
            nameTa = nm,
            nameEn = nm,
            taglineTa = if (st.isFaceSwapPath) "என் முகத்துடன் Buddy" else "என் 3D Buddy",
            taglineEn = if (st.isFaceSwapPath) "My Face Buddy" else "Custom Sprite Buddy",
            customIdleFile = st.primaryPath,
            customMoveFile = if (st.isFaceSwapPath) "" else st.primaryPath,
            isSpriteSheet2x2 = !st.isFaceSwapPath && st.videoDirPath.isBlank(),
            mirrorWalk2 = st.mirrorWalk2,
            genderRig = host.genderRig,
            skinKind = skinKind,
            customVideoFramesDir = st.videoDirPath,
            faceOutfitId = outfit.id,
            faceDressColor = st.faceDressColor,
            headScalePercent = st.headScalePct,
            hostBuddyId = host.id,
            faceOffsetYPct = st.faceOffsetYPct,
            motionStyle = if (st.isFaceSwapPath) host.motionStyle else BuddyMotionStyle.WALK_HOP,
            auraStyle = if (st.isFaceSwapPath) host.auraStyle else BuddyAuraStyle.GOLDEN_STARS,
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
        hosts: List<BuddyProfile>,
        nameInput: EditText,
        greetInput: EditText,
        happyInput: EditText,
        onSaved: (BuddyProfile) -> Unit,
    ) {
        if (st.primaryPath.isBlank() && st.videoDirPath.isBlank()) {
            ctx.toast(
                YaazhLabels.pickSettings(ctx, "முதலில் படம் அல்லது Video எடுக்கவும்", "Pick a photo or video first")
            )
            return
        }
        val nm = nameInput.text.toString().trim().ifBlank { "My Buddy" }
        val gr = greetInput.text.toString().trim().ifBlank { "ஹாய் Buddy! நேரம் ஆச்சு ✨" }
        val hp = happyInput.text.toString().trim().ifBlank { "சூப்பர் Buddy! ✨" }
        val buddy = buildDraftProfile(st, hosts, nm, gr, hp)
        BuddyStorage.saveCustomBuddy(ctx, buddy)
        onSaved(buddy)
    }

    private fun modeTitle(ctx: Context, isFace: Boolean): String = if (isFace) {
        YaazhLabels.pickSettings(ctx, "🎭 என் முகத்துடன் (Face Swap)", "🎭 My Face on Built-in")
    } else {
        YaazhLabels.pickSettings(ctx, "✨ சொந்த Character / Video", "✨ Custom Character / Video")
    }

    fun showAiPromptPickerDialog(ctx: Context) {
        val items = arrayOf(
            "🎭 3×2 Sprite Sheet Prompt (Built-in Quality!)",
            "🎬 3s Walk & Wave Video Prompt (MP4 -> 24fps)"
        )
        val prompts = listOf(PROMPT_SHEET_3X2, PROMPT_VIDEO_3S)
        AlertDialog.Builder(ctx)
            .setTitle("Copy AI Prompt (ChatGPT / Gemini)")
            .setItems(items) { _, idx ->
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("YAAZH Aura Prompt", prompts[idx]))
                ctx.toast("Prompt Copied! ✨")
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    fun showCreatorGuide(ctx: Context) {
        val body = "1) Quick Face Swap (Recommended!): Upload 1 clear photo of your face, choose Aqua Girl, " +
            "Kavin, or Murugar body + any Dress & Color — walks in, offers props, and walks back out!\n\n" +
            "2) Custom Character (Same 3×2 Method): Copy our single 3×2 prompt into ChatGPT/Gemini " +
            "(or upload a short MP4/GIF clip) to animate your own original character."
        AlertDialog.Builder(ctx)
            .setTitle("Aura Custom Buddy Guide")
            .setMessage(body)
            .setPositiveButton(android.R.string.ok, null)
            .setNeutralButton("Copy Prompts") { _, _ -> showAiPromptPickerDialog(ctx) }
            .show()
    }
}
