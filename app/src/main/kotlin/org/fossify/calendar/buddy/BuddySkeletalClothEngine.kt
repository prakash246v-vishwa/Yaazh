@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

/**
 * 24/60fps 2.5D Skeletal Rig + Secondary Cloth-Flutter Mesh + Shaded Reminder Props Engine.
 */
@Suppress("TooManyFunctions")
internal object BuddySkeletalClothEngine {
    enum class PropKind {
        NONE, WATER, WAKE, STUDY, EXERCISE, COFFEE, EYE_REST, SLEEP, BIRTHDAY, TEMPLE
    }

    private const val MESH_COLS = 10
    private const val MESH_ROWS = 10
    private val clothVerts = FloatArray((MESH_COLS + 1) * (MESH_ROWS + 1) * 2)
    private val partRect by lazy(LazyThreadSafetyMode.NONE) { RectF() }
    private val drawPaint by lazy(LazyThreadSafetyMode.NONE) { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val rimPaint by lazy(LazyThreadSafetyMode.NONE) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    }

    private val PROP_RULES: List<Pair<PropKind, List<String>>> = listOf(
        PropKind.WATER to listOf("water", "தண்ணீர்"),
        PropKind.WAKE to listOf("wake", "எழு"),
        PropKind.STUDY to listOf("study", "படிப்", "focus"),
        PropKind.EXERCISE to listOf("exercise", "உடற்", "stretch"),
        PropKind.COFFEE to listOf("break", "ஓய்வு", "tea"),
        PropKind.EYE_REST to listOf("eye", "கண்"),
        PropKind.SLEEP to listOf("sleep", "தூங்", "night"),
        PropKind.BIRTHDAY to listOf("birth", "பிறந்த"),
        PropKind.TEMPLE to listOf("temple", "கோவில்", "விரத")
    )

    fun detectPropKind(id: String?, header: String, msg: String): PropKind {
        val combo = "${id.orEmpty()} $header $msg".lowercase()
        return PROP_RULES.firstOrNull { (_, keys) -> keys.any { it in combo } }?.first ?: PropKind.NONE
    }

    /**
     * Draws a character sprite with secondary cloth physics (saree/lehenga/chudidar/veshti hem
     * gently rippling below waist y > 48% while keeping head & upper torso 100% crisp and undistorted).
     */
    @Suppress("LongParameterList")
    fun drawSpriteWithClothFlutter(
        canvas: Canvas,
        bmp: Bitmap,
        dstRect: RectF,
        paint: Paint,
        phase: Float,
        clothAmp: Float,
        genderRig: BuddyGenderRig,
    ) {
        if (clothAmp <= 0.02f || genderRig == BuddyGenderRig.FLY) {
            canvas.drawBitmap(bmp, null, dstRect, paint)
            return
        }
        val left = dstRect.left
        val top = dstRect.top
        val w = dstRect.width()
        val h = dstRect.height()
        val swayBase = if (genderRig == BuddyGenderRig.GIRL) 0.055f else 0.032f
        var idx = 0
        for (r in 0..MESH_ROWS) {
            val yf = r / MESH_ROWS.toFloat()
            val skirtWeight = if (yf <= 0.48f) 0f else ((yf - 0.48f) / 0.52f).pow(1.45f)
            val flutter = sin(phase * 3.1f - yf * 4.2f) * w * swayBase * skirtWeight * clothAmp
            val hemLift = -abs(sin(phase * 2.2f - yf * 3.1f)) * h * 0.022f * skirtWeight * clothAmp
            for (c in 0..MESH_COLS) {
                val xf = c / MESH_COLS.toFloat()
                val edgeGain = 0.65f + 0.35f * abs(xf - 0.5f) * 2f
                clothVerts[idx++] = left + xf * w + flutter * edgeGain
                clothVerts[idx++] = top + yf * h + hemLift * edgeGain
            }
        }
        canvas.drawBitmapMesh(bmp, MESH_COLS, MESH_ROWS, clothVerts, 0, null, 0, paint)
    }

    /** Renders a 24/60fps Articulated Girl or Boy Skeletal Buddy from Front A-Pose segmented parts. */
    @Suppress("LongParameterList")
    fun drawRiggedAPoseBuddy(
        canvas: Canvas,
        rig: BuddyRigParts,
        half: Float,
        traveling: Boolean,
        celebrating: Boolean,
        announcing: Boolean,
        genderRig: BuddyGenderRig,
        phase: Float,
        clothAmp: Float,
        paint: Paint,
    ) {
        val isGirl = genderRig == BuddyGenderRig.GIRL
        val strideAngle = if (traveling) sin(phase * 3.0f) * (if (isGirl) 16f else 24f) else 0f
        val armAngle = if (traveling) sin(phase * 3.0f) * (if (isGirl) 20f else 30f) else 0f
        val hipSwayX = if (isGirl) sin(phase * 3.0f) * half * 0.045f * clothAmp else 0f
        val breatheY = sin(phase * 1.8f) * half * 0.025f
        val headTilt = when {
            celebrating -> sin(phase * 4.5f) * 8f
            isGirl -> sin(phase * 1.8f) * 5.5f
            else -> sin(phase * 1.5f) * 2.5f
        }
        val rigW = half * 1.38f
        val legY = half * 0.22f
        val legH = half * 0.78f
        val legW = rigW * 0.36f
        val rightWave = when {
            announcing -> -52f + sin(phase * 3.4f) * 8f
            celebrating -> -68f + sin(phase * 4.8f) * 14f
            else -> -armAngle - 6f
        }

        drawRotatedPart(
            canvas, rig.leftLeg, -rigW * 0.14f + hipSwayX, legY, -strideAngle,
            -legW * 0.5f, -4f, legW * 0.5f, legH, paint
        )
        drawRotatedPart(
            canvas, rig.rightLeg, rigW * 0.14f + hipSwayX, legY, strideAngle,
            -legW * 0.5f, -4f, legW * 0.5f, legH, paint
        )
        drawRotatedPart(
            canvas, rig.leftArm, -rigW * 0.32f + hipSwayX * 0.6f, -half * 0.32f + breatheY,
            armAngle + if (celebrating) 42f else 6f, -rigW * 0.22f, -4f, rigW * 0.10f, half * 0.58f, paint
        )
        drawAPoseTorso(canvas, rig.torso, hipSwayX, breatheY, rigW, half, phase, clothAmp, genderRig, paint)
        drawRotatedPart(
            canvas, rig.rightArm, rigW * 0.32f + hipSwayX * 0.6f, -half * 0.32f + breatheY,
            rightWave, -rigW * 0.10f, -4f, rigW * 0.22f, half * 0.58f, paint
        )
        val headH = half * 0.56f
        val headW = rigW * 0.48f
        drawRotatedPart(
            canvas, rig.head, hipSwayX * 0.4f, -half * 0.38f + breatheY, headTilt,
            -headW * 0.5f, -headH * 0.92f, headW * 0.5f, headH * 0.08f, paint
        )
    }

    @Suppress("LongParameterList")
    private fun drawAPoseTorso(
        canvas: Canvas,
        torso: Bitmap?,
        hipSwayX: Float,
        breatheY: Float,
        rigW: Float,
        half: Float,
        phase: Float,
        clothAmp: Float,
        genderRig: BuddyGenderRig,
        paint: Paint,
    ) {
        if (torso == null) return
        canvas.save()
        canvas.translate(hipSwayX * 0.5f, breatheY)
        partRect.set(-rigW * 0.36f, -half * 0.38f, rigW * 0.36f, half * 0.34f)
        drawSpriteWithClothFlutter(canvas, torso, partRect, paint, phase, clothAmp, genderRig)
        canvas.restore()
    }

    @Suppress("LongParameterList")
    private fun drawRotatedPart(
        canvas: Canvas,
        bmp: Bitmap?,
        tx: Float,
        ty: Float,
        deg: Float,
        l: Float,
        t: Float,
        r: Float,
        b: Float,
        paint: Paint,
    ) {
        if (bmp == null) return
        canvas.save()
        canvas.translate(tx, ty)
        canvas.rotate(deg)
        partRect.set(l, t, r, b)
        canvas.drawBitmap(bmp, null, partRect, paint)
        canvas.restore()
    }

    /** Renders the Articulated Robot Body + User's Selfie Portrait Face inside Head slot! */
    @Suppress("LongParameterList")
    fun drawFaceSwapRobotBuddy(
        canvas: Canvas,
        faceCutout: Bitmap?,
        half: Float,
        traveling: Boolean,
        celebrating: Boolean,
        announcing: Boolean,
        genderRig: BuddyGenderRig,
        outfitId: String,
        dressColor: Int,
        headScalePct: Int,
        phase: Float,
        alphaMult: Float,
    ) {
        val isGirl = genderRig == BuddyGenderRig.GIRL
        val stride = if (traveling) sin(phase * 3.0f) * (if (isGirl) 16f else 24f) else 0f
        val armSwing = if (traveling) sin(phase * 3.0f) * (if (isGirl) 20f else 30f) else 0f
        val hipX = if (isGirl) sin(phase * 3.0f) * half * 0.04f else 0f
        val bobY = sin(phase * 1.8f) * half * 0.02f
        val aInt = (255 * alphaMult).toInt().coerceIn(50, 255)
        val shoulderW = half * (if (isGirl) 0.42f else 0.52f)
        drawPaint.alpha = aInt

        drawRobotLegs(canvas, half, shoulderW, hipX, stride, outfitId, aInt)
        val leftDeg = armSwing + if (celebrating) 45f else 8f
        drawRobotArm(canvas, hipX - shoulderW, -half * 0.28f + bobY, leftDeg, half, aInt)
        drawRobotTorso(canvas, isGirl, traveling, dressColor, hipX, bobY, shoulderW, half, phase, aInt)
        val rightDeg = when {
            announcing -> -56f + sin(phase * 3.0f) * 6f
            celebrating -> -75f + sin(phase * 4.5f) * 14f
            else -> -armSwing - 8f
        }
        drawRobotArm(canvas, hipX + shoulderW, -half * 0.28f + bobY, rightDeg, half, aInt)
        drawRobotHead(canvas, faceCutout, isGirl, hipX, bobY, half, headScalePct, phase, aInt)
    }

    @Suppress("LongParameterList")
    private fun drawRobotLegs(
        canvas: Canvas,
        half: Float,
        shoulderW: Float,
        hipX: Float,
        stride: Float,
        outfitId: String,
        aInt: Int,
    ) {
        val legCol = if (outfitId.contains("veshti") || outfitId.contains("saree")) {
            0xFFFAF3E0.toInt()
        } else {
            0xFFE8B48E.toInt()
        }
        listOf(-1f to -stride, 1f to stride).forEach { (side, ang) ->
            canvas.save()
            canvas.translate(hipX + side * shoulderW * 0.36f, half * 0.25f)
            canvas.rotate(ang)
            drawPaint.color = legCol
            drawPaint.alpha = aInt
            partRect.set(-half * 0.09f, 0f, half * 0.09f, half * 0.68f)
            canvas.drawRoundRect(partRect, half * 0.06f, half * 0.06f, drawPaint)
            drawPaint.color = 0xFF3E2723.toInt()
            drawPaint.alpha = aInt
            partRect.set(-half * 0.11f, half * 0.60f, half * 0.13f, half * 0.72f)
            canvas.drawRoundRect(partRect, half * 0.06f, half * 0.06f, drawPaint)
            canvas.restore()
        }
    }

    @Suppress("LongParameterList")
    private fun drawRobotArm(canvas: Canvas, ax: Float, ay: Float, deg: Float, half: Float, aInt: Int) {
        canvas.save()
        canvas.translate(ax, ay)
        canvas.rotate(deg)
        drawPaint.color = 0xFFE8B48E.toInt()
        drawPaint.alpha = aInt
        partRect.set(-half * 0.08f, 0f, half * 0.08f, half * 0.46f)
        canvas.drawRoundRect(partRect, half * 0.06f, half * 0.06f, drawPaint)
        canvas.restore()
    }

    @Suppress("LongParameterList")
    private fun drawRobotTorso(
        canvas: Canvas,
        isGirl: Boolean,
        traveling: Boolean,
        dressColor: Int,
        hipX: Float,
        bobY: Float,
        shoulderW: Float,
        half: Float,
        phase: Float,
        aInt: Int,
    ) {
        val primary = if (dressColor != 0) dressColor else if (isGirl) 0xFF0F766E.toInt() else 0xFF1E3A8A.toInt()
        canvas.save()
        canvas.translate(hipX, bobY)
        drawPaint.color = primary
        drawPaint.alpha = aInt
        if (isGirl) {
            val flare = sin(phase * 3.0f) * half * (if (traveling) 0.06f else 0.02f)
            val skirt = Path().apply {
                moveTo(-shoulderW * 0.78f, -half * 0.32f)
                lineTo(shoulderW * 0.78f, -half * 0.32f)
                lineTo(shoulderW * 1.15f + flare, half * 0.56f)
                lineTo(-shoulderW * 1.15f + flare, half * 0.56f)
                close()
            }
            canvas.drawPath(skirt, drawPaint)
            rimPaint.color = 0xFFE6B84D.toInt()
            rimPaint.alpha = aInt
            rimPaint.strokeWidth = half * 0.045f
            canvas.drawLine(
                -shoulderW * 1.12f + flare, half * 0.52f, shoulderW * 1.12f + flare, half * 0.52f, rimPaint
            )
        } else {
            partRect.set(-shoulderW * 0.85f, -half * 0.34f, shoulderW * 0.85f, half * 0.38f)
            canvas.drawRoundRect(partRect, half * 0.14f, half * 0.14f, drawPaint)
        }
        canvas.restore()
    }

    @Suppress("LongParameterList")
    private fun drawRobotHead(
        canvas: Canvas,
        faceCutout: Bitmap?,
        isGirl: Boolean,
        hipX: Float,
        bobY: Float,
        half: Float,
        headScalePct: Int,
        phase: Float,
        aInt: Int,
    ) {
        val headR = half * 0.28f * (headScalePct.coerceIn(70, 140) / 100f)
        canvas.save()
        canvas.translate(hipX * 0.6f, -half * 0.36f - headR * 0.82f + bobY)
        canvas.rotate(if (isGirl) sin(phase * 1.8f) * 5.5f else sin(phase * 1.5f) * 2.5f)
        drawPaint.color = if (isGirl) 0xFF2D1B14.toInt() else 0xFF1F1612.toInt()
        drawPaint.alpha = aInt
        canvas.drawCircle(0f, -headR * 0.06f, headR * 1.12f, drawPaint)
        if (faceCutout != null && !faceCutout.isRecycled) {
            partRect.set(-headR, -headR, headR, headR)
            canvas.drawBitmap(faceCutout, null, partRect, drawPaint)
        } else {
            drawPaint.color = 0xFFE8B48E.toInt()
            drawPaint.alpha = aInt
            canvas.drawCircle(0f, 0f, headR, drawPaint)
        }
        rimPaint.color = 0xFFE6B84D.toInt()
        rimPaint.alpha = aInt
        rimPaint.strokeWidth = half * 0.03f
        canvas.drawCircle(0f, 0f, headR, rimPaint)
        canvas.restore()
    }

    /** Draws a crisp shaded Prop in the Buddy's extended hand matching the active reminder! */
    @Suppress("LongParameterList")
    fun drawHeldReminderProp(
        canvas: Canvas,
        prop: PropKind,
        px: Float,
        py: Float,
        density: Float,
        sizeMult: Float,
        alphaMult: Float,
        phase: Float,
    ) {
        if (prop == PropKind.NONE) return
        val s = 18f * density * sizeMult.coerceIn(0.85f, 1.3f)
        val hoverY = py + sin(phase * 2.4f) * 3.5f * density
        val a = (255 * alphaMult).toInt().coerceIn(60, 255)
        canvas.save()
        canvas.translate(px, hoverY)
        canvas.rotate(sin(phase * 2.1f) * 6f)
        drawPaint.alpha = a
        rimPaint.alpha = a
        when (prop) {
            PropKind.WATER -> drawWaterBottleProp(canvas, s)
            PropKind.COFFEE -> drawCoffeeCupProp(canvas, s)
            PropKind.STUDY -> drawBookProp(canvas, s)
            PropKind.EXERCISE -> drawDumbbellProp(canvas, s)
            PropKind.SLEEP -> drawMoonProp(canvas, s)
            PropKind.BIRTHDAY -> drawCakeProp(canvas, s)
            PropKind.TEMPLE -> drawDiyaProp(canvas, s)
            PropKind.WAKE -> drawSunProp(canvas, s)
            PropKind.EYE_REST -> drawLeafProp(canvas, s)
            PropKind.NONE -> Unit
        }
        canvas.restore()
    }

    private fun drawWaterBottleProp(canvas: Canvas, s: Float) {
        drawPaint.color = 0xFF0284C7.toInt()
        partRect.set(-s * 0.42f, -s * 0.72f, s * 0.42f, s * 0.92f)
        canvas.drawRoundRect(partRect, s * 0.24f, s * 0.24f, drawPaint)
        drawPaint.color = 0xFFBAE6FD.toInt()
        partRect.set(-s * 0.34f, -s * 0.10f, s * 0.34f, s * 0.78f)
        canvas.drawRoundRect(partRect, s * 0.16f, s * 0.16f, drawPaint)
        drawPaint.color = 0xFF0F766E.toInt()
        partRect.set(-s * 0.25f, -s * 1.02f, s * 0.25f, -s * 0.68f)
        canvas.drawRoundRect(partRect, s * 0.10f, s * 0.10f, drawPaint)
        drawPaint.color = Color.WHITE
        partRect.set(-s * 0.24f, -s * 0.46f, -s * 0.12f, s * 0.48f)
        canvas.drawRoundRect(partRect, s * 0.06f, s * 0.06f, drawPaint)
    }

    private fun drawCoffeeCupProp(canvas: Canvas, s: Float) {
        drawPaint.color = 0xFFFFFBF2.toInt()
        partRect.set(-s * 0.65f, -s * 0.35f, s * 0.65f, s * 0.78f)
        canvas.drawRoundRect(partRect, s * 0.25f, s * 0.25f, drawPaint)
        rimPaint.color = 0xFFD4A23E.toInt()
        rimPaint.strokeWidth = s * 0.14f
        canvas.drawCircle(s * 0.70f, s * 0.20f, s * 0.24f, rimPaint)
        drawPaint.color = 0xFF6D4C41.toInt()
        canvas.drawOval(-s * 0.50f, -s * 0.42f, s * 0.50f, -s * 0.16f, drawPaint)
    }

    private fun drawBookProp(canvas: Canvas, s: Float) {
        drawPaint.color = 0xFF1D4ED8.toInt()
        partRect.set(-s * 0.85f, -s * 0.65f, s * 0.85f, s * 0.72f)
        canvas.drawRoundRect(partRect, s * 0.14f, s * 0.14f, drawPaint)
        drawPaint.color = 0xFFFFFDF7.toInt()
        partRect.set(-s * 0.70f, -s * 0.52f, s * 0.70f, s * 0.55f)
        canvas.drawRoundRect(partRect, s * 0.08f, s * 0.08f, drawPaint)
        drawPaint.color = 0xFFD4A23E.toInt()
        canvas.drawRect(-s * 0.04f, -s * 0.55f, s * 0.04f, s * 0.60f, drawPaint)
    }

    private fun drawDumbbellProp(canvas: Canvas, s: Float) {
        drawPaint.color = 0xFF334155.toInt()
        canvas.drawRect(-s * 0.75f, -s * 0.14f, s * 0.75f, s * 0.14f, drawPaint)
        drawPaint.color = 0xFF0F766E.toInt()
        partRect.set(-s * 0.95f, -s * 0.58f, -s * 0.52f, s * 0.58f)
        canvas.drawRoundRect(partRect, s * 0.14f, s * 0.14f, drawPaint)
        partRect.set(s * 0.52f, -s * 0.58f, s * 0.95f, s * 0.58f)
        canvas.drawRoundRect(partRect, s * 0.14f, s * 0.14f, drawPaint)
    }

    private fun drawMoonProp(canvas: Canvas, s: Float) {
        drawPaint.color = 0xFFF5C75B.toInt()
        canvas.drawCircle(0f, 0f, s * 0.75f, drawPaint)
        drawPaint.color = 0xFF0F422C.toInt()
        canvas.drawCircle(s * 0.34f, -s * 0.18f, s * 0.58f, drawPaint)
    }

    private fun drawCakeProp(canvas: Canvas, s: Float) {
        drawPaint.color = 0xFFF48FB1.toInt()
        partRect.set(-s * 0.78f, -s * 0.15f, s * 0.78f, s * 0.75f)
        canvas.drawRoundRect(partRect, s * 0.20f, s * 0.20f, drawPaint)
        drawPaint.color = 0xFFFFFDF7.toInt()
        partRect.set(-s * 0.78f, -s * 0.25f, s * 0.78f, s * 0.12f)
        canvas.drawRoundRect(partRect, s * 0.16f, s * 0.16f, drawPaint)
        drawPaint.color = 0xFFF59E0B.toInt()
        canvas.drawCircle(0f, -s * 0.62f, s * 0.22f, drawPaint)
    }

    private fun drawDiyaProp(canvas: Canvas, s: Float) {
        drawPaint.color = 0xFFB45309.toInt()
        partRect.set(-s * 0.80f, 0f, s * 0.80f, s * 0.65f)
        canvas.drawArc(partRect, 0f, 180f, true, drawPaint)
        drawPaint.color = 0xFFF59E0B.toInt()
        canvas.drawOval(-s * 0.22f, -s * 0.68f, s * 0.22f, s * 0.05f, drawPaint)
    }

    private fun drawSunProp(canvas: Canvas, s: Float) {
        drawPaint.color = 0xFFF59E0B.toInt()
        canvas.drawCircle(0f, 0f, s * 0.56f, drawPaint)
        rimPaint.color = 0xFFFBBF24.toInt()
        rimPaint.strokeWidth = s * 0.15f
        canvas.drawCircle(0f, 0f, s * 0.80f, rimPaint)
    }

    private fun drawLeafProp(canvas: Canvas, s: Float) {
        drawPaint.color = 0xFF16A34A.toInt()
        canvas.drawOval(-s * 0.70f, -s * 0.42f, s * 0.70f, s * 0.42f, drawPaint)
        rimPaint.color = 0xFFDCFCE7.toInt()
        rimPaint.strokeWidth = s * 0.10f
        canvas.drawLine(-s * 0.48f, 0f, s * 0.48f, 0f, rimPaint)
    }
}
