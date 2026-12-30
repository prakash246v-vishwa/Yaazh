@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import org.fossify.calendar.tamil.ui.YaazhLabels
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Animated Screen Buddy stage supporting Murugar on Peacock (flying with Vel),
 * Aqua Girl (aqua float & bubbles), Kavin (walk hop), and User Custom Buddies,
 * with interactive reminder speech bubbles ([Yes / Done] & [Snooze]).
 */
@Suppress("TooManyFunctions")
internal class ScreenBuddyStageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {

    private data class AuraSpark(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var alpha: Float,
        var radius: Float,
        val color: Int,
    )

    var onReminderComplete: ((String?) -> Unit)? = null
    var onReminderSnooze: ((String?) -> Unit)? = null
    var onStageDismissed: (() -> Unit)? = null

    private var overrideBuddy: BuddyProfile? = null
    private var activeBuddy: BuddyProfile = BuddyCatalog.builtInBuddies.first()
    private var frames = BuddyStageFrames()
    private var activePropEmoji: String = ""
    private var activePropKind = BuddySkeletalClothEngine.PropKind.NONE
    private var clothAmp = 0f
    private var state: BuddyState = BuddyState.IDLE
    private var buddySizeMult = 1f
    private var buddyAlphaMult = 1f
    private var speedMult = 1f
    private var bubbleStyle = 0
    private var peekOnly = false
    private var activeReminderId: String? = null
    private var entrySeq = 0

    private var phase = 0f
    private var buddyXFraction = 0.5f
    private var startXFraction = 0.5f
    private var targetXFraction = 0.5f
    private var enterFromRight = false
    private val auraSparks = mutableListOf<AuraSpark>()

    private val spriteCanvasView: View
    private val bubbleContainer: LinearLayout
    private val bubbleHeaderView: TextView
    private val bubbleMessageView: TextView
    private val actionsRow: LinearLayout
    private val yesButton: TextView
    private val snoozeButton: TextView

    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dstRect = RectF()
    private val rectFShadow = RectF()
    private val buddyHitRect = RectF()
    private val meshVerts = FloatArray((12 + 1) * (8 + 1) * 2)
    private val uiHandler = Handler(Looper.getMainLooper())
    private var animating = false

    private val frameLoop = object : Runnable {
        override fun run() {
            if (!animating) return
            stepFrame()
            spriteCanvasView.invalidate()
            uiHandler.postDelayed(this, 16L)
        }
    }

    init {
        val density = resources.displayMetrics.density
        clipChildren = false
        clipToPadding = false

        spriteCanvasView = object : View(context) {
            override fun onDraw(canvas: Canvas) {
                drawBuddyAndAura(canvas)
            }

            override fun onTouchEvent(ev: MotionEvent): Boolean {
                val hit = buddyHitRect.contains(ev.x, ev.y)
                if (ev.actionMasked == MotionEvent.ACTION_DOWN) return hit
                if (ev.actionMasked == MotionEvent.ACTION_UP && hit) {
                    performClick()
                    return true
                }
                return super.onTouchEvent(ev)
            }

            override fun performClick(): Boolean {
                super.performClick()
                onBuddyTapped()
                return true
            }
        }
        addView(spriteCanvasView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        bubbleContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14 * density).toInt(), (10 * density).toInt(), (14 * density).toInt(), (10 * density).toInt())
            visibility = GONE
        }
        bubbleHeaderView = TextView(context).apply {
            textSize = 11.5f
            setTypeface(typeface, Typeface.BOLD)
        }
        bubbleMessageView = TextView(context).apply {
            textSize = 13.5f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, (3 * density).toInt(), 0, 0)
        }
        actionsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, (8 * density).toInt(), 0, 0)
        }
        yesButton = buildActionButton(isPrimary = true)
        snoozeButton = buildActionButton(isPrimary = false).apply {
            (layoutParams as MarginLayoutParams).marginStart = (8 * density).toInt()
        }
        actionsRow.addView(yesButton)
        actionsRow.addView(snoozeButton)
        bubbleContainer.addView(bubbleHeaderView)
        bubbleContainer.addView(bubbleMessageView)
        bubbleContainer.addView(actionsRow)

        val bubbleLp = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            topMargin = (8 * density).toInt()
            marginStart = (16 * density).toInt()
            marginEnd = (16 * density).toInt()
        }
        addView(bubbleContainer, bubbleLp)

        yesButton.setOnClickListener { handleYesClick() }
        snoozeButton.setOnClickListener { handleSnoozeClick() }
        reloadFromStorage()
    }

    private fun buildActionButton(isPrimary: Boolean): TextView {
        val density = resources.displayMetrics.density
        return TextView(context).apply {
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            minHeight = (36 * density).toInt()
            setPadding((16 * density).toInt(), (6 * density).toInt(), (16 * density).toInt(), (6 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            background = GradientDrawable().apply {
                cornerRadius = 18 * density
                if (isPrimary) {
                    setColor(0xFF0F5132.toInt())
                    setStroke((1 * density).toInt().coerceAtLeast(1), 0xFFD4A23E.toInt())
                } else {
                    setColor(0xFFF6EFE0.toInt())
                    setStroke((1 * density).toInt().coerceAtLeast(1), 0xFFD0C3A4.toInt())
                }
            }
            setTextColor(if (isPrimary) 0xFFF7E29C.toInt() else 0xFF1D241E.toInt())
        }
    }

    fun previewDraftBuddy(draft: BuddyProfile) {
        overrideBuddy = draft
        reloadFromStorage()
        showGreetingEntrance(
            YaazhLabels.pickCompact(context, draft.nameTa, draft.nameEn),
            YaazhLabels.pickCompact(context, draft.defaultGreetTa, draft.defaultGreetEn)
        )
    }

    fun reloadFromStorage() {
        val ctx = context
        activeBuddy = overrideBuddy ?: BuddyStorage.activeBuddy(ctx)
        buddySizeMult = BuddyStorage.buddySizePercent(ctx) / 100f
        buddyAlphaMult = BuddyStorage.buddyOpacityPercent(ctx) / 100f
        speedMult = BuddyStorage.buddySpeedPercent(ctx) / 100f
        bubbleStyle = BuddyStorage.buddyBubbleStyle(ctx)
        peekOnly = BuddyStorage.isBuddyPeekOnly(ctx)
        val px = (138 * resources.displayMetrics.density * buddySizeMult).toInt().coerceIn(150, 400)
        frames = BuddyArtworkEngine.loadBuddyStageFrames(ctx, activeBuddy, px)
        styleSpeechBubble()
        invalidate()
    }

    fun startIdleLoop() {
        state = BuddyState.IDLE
        buddyXFraction = 0.5f
        targetXFraction = 0.5f
        bubbleContainer.visibility = GONE
        ensureAnimating()
    }

    fun showGreetingEntrance(customTitle: String? = null, customMessage: String? = null) {
        val title = customTitle ?: YaazhLabels.pickCompact(context, activeBuddy.nameTa, activeBuddy.nameEn)
        val msg = customMessage ?: YaazhLabels.pickCompact(
            context, activeBuddy.defaultGreetTa, activeBuddy.defaultGreetEn
        )
        presentReminder(reminderId = null, header = title, message = msg, showSnooze = false)
    }

    fun presentReminder(
        reminderId: String?,
        header: String,
        message: String,
        showSnooze: Boolean = true,
    ) {
        reloadFromStorage()
        activeReminderId = reminderId
        activePropEmoji = detectReminderProp(reminderId, header, message)
        activePropKind = BuddySkeletalClothEngine.detectPropKind(reminderId, header, message)
        val side = BuddyStorage.buddyEntrySide(context)
        enterFromRight = when (side) {
            BuddyEntrySide.RIGHT -> true
            BuddyEntrySide.ALTERNATE -> (entrySeq++ % 2 == 1)
            BuddyEntrySide.LEFT -> false
        }
        state = BuddyState.MOVE_IN
        startXFraction = if (peekOnly) {
            if (enterFromRight) 1.05f else -0.05f
        } else {
            if (enterFromRight) 1.15f else -0.15f
        }
        buddyXFraction = startXFraction
        targetXFraction = if (peekOnly) {
            if (enterFromRight) 0.78f else 0.22f
        } else {
            0.5f
        }

        bubbleHeaderView.text = header
        bubbleMessageView.text = message
        yesButton.text = YaazhLabels.pickCompact(context, "முடிஞ்சது ✓", "Yes ✓")
        snoozeButton.text = YaazhLabels.pickCompact(context, "பிறகு", "Snooze")
        snoozeButton.visibility = if (showSnooze) VISIBLE else GONE
        actionsRow.visibility = VISIBLE
        bubbleContainer.visibility = INVISIBLE
        ensureAnimating()
    }

    fun showSleepState() {
        state = BuddyState.NIGHT_SLEEP
        bubbleHeaderView.text = YaazhLabels.pickCompact(context, activeBuddy.nameTa, activeBuddy.nameEn)
        bubbleMessageView.text = YaazhLabels.pickCompact(
            context,
            "அமைதியான இரவு 🌙 Zzz...",
            "Sleep well, Buddy 🌙 Zzz..."
        )
        actionsRow.visibility = GONE
        styleSpeechBubble()
        bubbleContainer.visibility = VISIBLE
        ensureAnimating()
    }

    private fun handleYesClick() {
        state = BuddyState.HAPPY_CELEBRATE
        spawnAuraBurst(16)
        actionsRow.visibility = GONE
        bubbleMessageView.text = YaazhLabels.pickCompact(
            context, activeBuddy.happyReplyTa, activeBuddy.happyReplyEn
        )
        BuddySoundPlayer.play(context, CharmSound.CHIME)
        onReminderComplete?.invoke(activeReminderId)
        uiHandler.postDelayed({
            if (onStageDismissed != null) {
                beginExitFlightOrWalk()
            } else {
                bubbleContainer.visibility = GONE
                state = BuddyState.IDLE
            }
        }, 1600L)
    }

    private fun handleSnoozeClick() {
        bubbleContainer.visibility = GONE
        onReminderSnooze?.invoke(activeReminderId)
        if (onStageDismissed != null) {
            beginExitFlightOrWalk()
        } else {
            state = BuddyState.IDLE
        }
    }

    private fun beginExitFlightOrWalk() {
        bubbleContainer.visibility = GONE
        state = BuddyState.MOVE_OUT
        startXFraction = buddyXFraction
        targetXFraction = if (enterFromRight) -0.18f else 1.18f
        ensureAnimating()
    }

    private fun onBuddyTapped() {
        state = BuddyState.TAP_REACT
        BuddySoundPlayer.play(context, CharmSound.BELL)
        spawnAuraBurst(10)
        bubbleHeaderView.text = YaazhLabels.pickCompact(context, activeBuddy.nameTa, activeBuddy.nameEn)
        bubbleMessageView.text = YaazhLabels.pickCompact(
            context, activeBuddy.defaultGreetTa, activeBuddy.defaultGreetEn
        )
        actionsRow.visibility = GONE
        styleSpeechBubble()
        bubbleContainer.visibility = VISIBLE
        ensureAnimating()
        uiHandler.removeCallbacksAndMessages("hide_tap")
        uiHandler.postDelayed({
            if (state == BuddyState.TAP_REACT) {
                bubbleContainer.visibility = GONE
                state = BuddyState.IDLE
            }
        }, 2600L)
    }

    private fun styleSpeechBubble() {
        val density = resources.displayMetrics.density
        bubbleContainer.background = GradientDrawable().apply {
            cornerRadius = 18 * density
            when (bubbleStyle) {
                1 -> {
                    setColor(0xF20F422C.toInt())
                    setStroke((1.2f * density).toInt().coerceAtLeast(1), 0xFFE6B84D.toInt())
                    bubbleHeaderView.setTextColor(0xFFF5C75B.toInt())
                    bubbleMessageView.setTextColor(0xFFFAF4E6.toInt())
                }
                2 -> {
                    setColor(0xF5FAF4E6.toInt())
                    setStroke((1.2f * density).toInt().coerceAtLeast(1), 0xFFD4A23E.toInt())
                    bubbleHeaderView.setTextColor(0xFF0F5132.toInt())
                    bubbleMessageView.setTextColor(0xFF1D241E.toInt())
                }
                else -> {
                    setColor(0xEBFFFFFF.toInt())
                    setStroke((1.2f * density).toInt().coerceAtLeast(1), 0xFFD9E4DC.toInt())
                    bubbleHeaderView.setTextColor(activeBuddy.accentColor)
                    bubbleMessageView.setTextColor(0xFF162019.toInt())
                }
            }
        }
    }

    private fun ensureAnimating() {
        if (!animating) {
            animating = true
            uiHandler.removeCallbacks(frameLoop)
            uiHandler.post(frameLoop)
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animating = false
        uiHandler.removeCallbacksAndMessages(null)
    }

    private fun stepFrame() {
        phase += 0.085f * speedMult
        if (state == BuddyState.MOVE_IN) {
            val delta = targetXFraction - buddyXFraction
            if (abs(delta) < 0.014f) {
                buddyXFraction = targetXFraction
                state = BuddyState.REMINDER_ANNOUNCE
                styleSpeechBubble()
                bubbleContainer.visibility = VISIBLE
                bubbleContainer.alpha = 0f
                bubbleContainer.animate().alpha(1f).setDuration(240L).start()
                spawnAuraBurst(12)
            } else {
                val step = delta * 0.036f * speedMult
                val minStep = if (delta > 0f) 0.0022f else -0.0022f
                buddyXFraction += if (abs(step) < abs(minStep)) minStep else step
            }
        } else if (state == BuddyState.MOVE_OUT) {
            val delta = targetXFraction - buddyXFraction
            if (abs(delta) < 0.025f) {
                state = BuddyState.IDLE
                onStageDismissed?.invoke()
            } else {
                val step = if (delta > 0f) 0.014f else -0.014f
                buddyXFraction += step * speedMult
            }
        }
        stepAuraSparks()
        val moving = state == BuddyState.MOVE_IN || state == BuddyState.MOVE_OUT
        clothAmp = if (moving) {
            min(1f, clothAmp + 0.14f)
        } else {
            val decayed = clothAmp * 0.93f
            if (decayed < 0.02f) 0f else decayed
        }
    }

    private fun stepAuraSparks() {
        if ((state == BuddyState.MOVE_IN || state == BuddyState.MOVE_OUT) && auraSparks.size < 14) {
            val trailAlpha = (phase * 10f).toInt()
            if (trailAlpha % 4 == 0) spawnAuraBurst(2)
        }
        val it = auraSparks.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.x += s.vx
            s.y += s.vy
            s.alpha -= 0.03f
            if (s.alpha <= 0f) it.remove()
        }
    }

    private fun drawBuddyAndAura(canvas: Canvas) {
        if (width == 0 || height == 0) return
        val density = resources.displayMetrics.density
        val spriteSize = 112f * density * buddySizeMult
        val cx = width * buddyXFraction
        val traveling = state == BuddyState.MOVE_IN || state == BuddyState.MOVE_OUT
        val flightLift = computeFlightLift(traveling, density)
        val spriteY = height - spriteSize * 0.54f - flightLift + computeMotionOffset(density).first

        drawGroundShadow(canvas, cx, height - spriteSize * 0.06f, spriteSize, flightLift, density)
        drawAuraSparks(canvas)

        val chosenBmp = selectStageBitmap(traveling)
        val half = spriteSize / 2f
        buddyHitRect.set(cx - half * 0.9f, spriteY - half, cx + half * 0.9f, spriteY + half)
        renderSpriteTransform(canvas, chosenBmp, cx, spriteY, half, traveling)

        if (state == BuddyState.REMINDER_ANNOUNCE) {
            val propX = cx + spriteSize * (if (enterFromRight) -0.27f else 0.27f)
            val propY = spriteY - spriteSize * 0.06f
            if (activePropKind != BuddySkeletalClothEngine.PropKind.NONE) {
                BuddySkeletalClothEngine.drawHeldReminderProp(
                    canvas, activePropKind, propX, propY, density, buddySizeMult, buddyAlphaMult, phase
                )
            } else if (activePropEmoji.isNotEmpty()) {
                drawFloatingProp(canvas, propX, propY, density)
            }
        }
    }

    private fun selectStageBitmap(traveling: Boolean): Bitmap? {
        if (state == BuddyState.HAPPY_CELEBRATE || state == BuddyState.TAP_REACT) {
            return frames.happy ?: frames.stand ?: frames.walk1
        }
        if (!traveling) return frames.stand ?: frames.walk1
        val seq = frames.sequenceFrames
        if (seq.isNotEmpty()) {
            val frameIdx = ((phase * 7.5f).toInt().coerceAtLeast(0)) % seq.size
            return seq[frameIdx]
        }
        val beat = if (activeBuddy.motionStyle == BuddyMotionStyle.PEACOCK_FLY) {
            sin(phase * 3.1f) < 0f
        } else {
            cos(phase * 2.2f) < 0f
        }
        return if (beat) (frames.walk2 ?: frames.walk1 ?: frames.stand) else (frames.walk1 ?: frames.stand)
    }

    @Suppress("LongParameterList")
    private fun renderSpriteTransform(
        canvas: Canvas,
        chosenBmp: Bitmap?,
        cx: Float,
        spriteY: Float,
        half: Float,
        traveling: Boolean,
    ) {
        val tiltDeg = computeMotionOffset(resources.displayMetrics.density).second
        val flipIn = state == BuddyState.MOVE_IN && enterFromRight
        val flipOut = state == BuddyState.MOVE_OUT && !enterFromRight
        canvas.save()
        canvas.translate(cx, spriteY)
        canvas.rotate(tiltDeg)
        val sleepScale = if (state == BuddyState.NIGHT_SLEEP) 0.78f else 1f
        val alphaInt = (255 * buddyAlphaMult * sleepScale).toInt().coerceIn(45, 255)
        bmpPaint.alpha = alphaInt
        if (activeBuddy.skinKind == BuddyCustomSkinKind.FACE_SWAP_ROBOT) {
            BuddySkeletalClothEngine.drawFaceSwapRobotBuddy(
                canvas = canvas,
                faceCutout = chosenBmp,
                half = half,
                traveling = traveling,
                celebrating = state == BuddyState.HAPPY_CELEBRATE || state == BuddyState.TAP_REACT,
                announcing = state == BuddyState.REMINDER_ANNOUNCE,
                genderRig = activeBuddy.genderRig,
                outfitId = activeBuddy.faceOutfitId,
                dressColor = activeBuddy.faceDressColor,
                headScalePct = activeBuddy.headScalePercent,
                phase = phase,
                alphaMult = buddyAlphaMult * sleepScale
            )
            canvas.restore()
            return
        }
        val rig = frames.rigParts
        if (rig != null) {
            BuddySkeletalClothEngine.drawRiggedAPoseBuddy(
                canvas = canvas,
                rig = rig,
                half = half,
                traveling = traveling,
                celebrating = state == BuddyState.HAPPY_CELEBRATE || state == BuddyState.TAP_REACT,
                announcing = state == BuddyState.REMINDER_ANNOUNCE,
                genderRig = activeBuddy.genderRig,
                phase = phase,
                clothAmp = clothAmp,
                paint = bmpPaint
            )
            canvas.restore()
            return
        }
        if (traveling && (flipIn || flipOut)) canvas.scale(-1f, 1f)
        if (chosenBmp != null && !chosenBmp.isRecycled) {
            val maxSide = half * 2f
            val scale = min(maxSide / chosenBmp.width.coerceAtLeast(1), maxSide / chosenBmp.height.coerceAtLeast(1))
            val dw = chosenBmp.width * scale
            val dh = chosenBmp.height * scale
            dstRect.set(-dw / 2f, half - dh, dw / 2f, half)
            drawDeformedBuddy(canvas, chosenBmp, traveling)
        }
        canvas.restore()
    }

    private fun computeFlightLift(traveling: Boolean, density: Float): Float {
        if (!traveling || activeBuddy.motionStyle != BuddyMotionStyle.PEACOCK_FLY) return 0f
        val total = abs(targetXFraction - startXFraction).coerceAtLeast(0.05f)
        val remaining = (abs(targetXFraction - buddyXFraction) / total).coerceIn(0f, 1f)
        val arc = if (state == BuddyState.MOVE_IN) remaining * remaining else (1f - remaining) * (1f - remaining)
        return arc * 88f * density
    }

    private fun drawDeformedBuddy(canvas: Canvas, bmp: Bitmap, traveling: Boolean) {
        val isPeacockWingBeat = traveling &&
            activeBuddy.motionStyle == BuddyMotionStyle.PEACOCK_FLY &&
            frames.walk2 == null
        if (isPeacockWingBeat) {
            drawPeacockWingMesh(canvas, bmp)
        } else {
            BuddySkeletalClothEngine.drawSpriteWithClothFlutter(
                canvas, bmp, dstRect, bmpPaint, phase, clothAmp, activeBuddy.genderRig
            )
        }
    }

    private fun drawPeacockWingMesh(canvas: Canvas, bmp: Bitmap) {
        val cols = 12
        val rows = 6
        val left = dstRect.left
        val top = dstRect.top
        val w = dstRect.width()
        val h = dstRect.height()
        val flap = sin(phase * 3.1f)
        var idx = 0
        for (r in 0..rows) {
            val yf = r / rows.toFloat()
            for (c in 0..cols) {
                val xf = c / cols.toFloat()
                val distCenter = abs(xf - 0.5f)
                val wingFactor = ((distCenter - 0.18f) / 0.32f).coerceIn(0f, 1f)
                val vertMask = if (yf in 0.15f..0.75f) 1f else 0.35f
                val liftY = -wingFactor * wingFactor * vertMask * flap * h * 0.18f
                meshVerts[idx++] = left + xf * w
                meshVerts[idx++] = top + yf * h + liftY
            }
        }
        canvas.drawBitmapMesh(bmp, cols, rows, meshVerts, 0, null, 0, bmpPaint)
    }

    private fun drawGroundShadow(
        canvas: Canvas,
        cx: Float,
        groundY: Float,
        spriteSize: Float,
        flightLift: Float,
        density: Float,
    ) {
        val scale = (1f - flightLift / (160f * density)).coerceIn(0.45f, 1f)
        val rx = spriteSize * 0.34f * scale
        val ry = 7f * density * scale
        shadowPaint.color = 0xFF0A1D12.toInt()
        shadowPaint.alpha = (58 * buddyAlphaMult * scale).toInt().coerceIn(10, 80)
        rectFShadow.set(cx - rx, groundY - ry, cx + rx, groundY + ry)
        canvas.drawOval(rectFShadow, shadowPaint)
    }

    private fun drawFloatingProp(canvas: Canvas, px: Float, py: Float, density: Float) {
        val hoverY = py + sin(phase * 2.2f) * 4f * density
        val r = 16f * density * buddySizeMult.coerceIn(0.8f, 1.2f)
        auraPaint.style = Paint.Style.FILL
        auraPaint.color = 0xEEFFFBF0.toInt()
        auraPaint.alpha = (238 * buddyAlphaMult).toInt().coerceIn(60, 255)
        canvas.drawCircle(px, hoverY, r, auraPaint)

        auraPaint.style = Paint.Style.STROKE
        auraPaint.strokeWidth = 1.6f * density
        auraPaint.color = activeBuddy.accentColor
        canvas.drawCircle(px, hoverY, r, auraPaint)

        auraPaint.style = Paint.Style.FILL
        auraPaint.color = Color.BLACK
        auraPaint.textAlign = Paint.Align.CENTER
        auraPaint.textSize = 17f * density * buddySizeMult.coerceIn(0.8f, 1.2f)
        canvas.drawText(activePropEmoji, px, hoverY + 6f * density, auraPaint)
    }

    private fun detectReminderProp(id: String?, header: String, msg: String): String {
        val combo = "${id.orEmpty()} $header $msg".lowercase()
        val propRules = listOf(
            listOf("water", "தண்ணீர்") to "💧",
            listOf("study", "படிப்", "focus") to "📚",
            listOf("exercise", "உடற்", "stretch") to "💪",
            listOf("eye", "கண்") to "👀",
            listOf("sleep", "தூங்") to "🌙",
            listOf("break", "ஓய்வு") to "☕",
            listOf("birth", "பிறந்த") to "🎂",
            listOf("temple", "கோவில்", "விரத") to "🪔"
        )
        return propRules.firstOrNull { (keys, _) -> keys.any { it in combo } }?.second.orEmpty()
    }

    private fun computeMotionOffset(density: Float): Pair<Float, Float> {
        val walking = state == BuddyState.MOVE_IN || state == BuddyState.MOVE_OUT
        val bobY = when (activeBuddy.motionStyle) {
            BuddyMotionStyle.PEACOCK_FLY -> sin(phase * 2.1f) * 8f * density
            BuddyMotionStyle.AQUA_FLOAT -> -abs(sin(phase * 3.2f)) * (if (walking) 9f else 3f) * density
            BuddyMotionStyle.WALK_HOP -> -abs(sin(phase * 3.2f)) * (if (walking) 11f else 3f) * density
            BuddyMotionStyle.EDGE_PEEK -> sin(phase) * 3f * density
        }
        val jump = if (state == BuddyState.HAPPY_CELEBRATE || state == BuddyState.TAP_REACT) {
            -abs(sin(phase * 3f)) * 12f * density
        } else {
            0f
        }
        val tiltDeg = when (activeBuddy.motionStyle) {
            BuddyMotionStyle.PEACOCK_FLY -> cos(phase * 1.9f) * 5.5f
            BuddyMotionStyle.WALK_HOP, BuddyMotionStyle.AQUA_FLOAT ->
                if (walking) sin(phase * 3.2f) * 4.5f else 0f
            else -> sin(phase) * 2.5f
        }
        return (bobY + jump) to tiltDeg
    }

    private fun drawAuraSparks(canvas: Canvas) {
        auraSparks.forEach { s ->
            auraPaint.color = s.color
            auraPaint.alpha = (s.alpha * 255).toInt().coerceIn(0, 255)
            canvas.drawCircle(s.x, s.y, s.radius, auraPaint)
        }
    }

    private fun spawnAuraBurst(count: Int) {
        if (activeBuddy.auraStyle == BuddyAuraStyle.NONE) return
        val w = width.takeIf { it > 0 } ?: 400
        val h = height.takeIf { it > 0 } ?: 240
        val cx = w * buddyXFraction
        val cy = h * 0.65f
        val density = resources.displayMetrics.density
        val palette = when (activeBuddy.auraStyle) {
            BuddyAuraStyle.WATER_BUBBLES -> intArrayOf(0xFF4DD0E1.toInt(), 0xFF80DEEA.toInt(), Color.WHITE)
            BuddyAuraStyle.PEACOCK_FEATHERS -> intArrayOf(0xFF00897B.toInt(), 0xFF1E88E5.toInt(), 0xFFF5C75B.toInt())
            BuddyAuraStyle.LOTUS_PETALS -> intArrayOf(0xFFF48FB1.toInt(), 0xFFFFCDD2.toInt(), 0xFFF5C75B.toInt())
            else -> intArrayOf(0xFFF5C75B.toInt(), 0xFFFFE082.toInt(), 0xFF0F766E.toInt())
        }
        for (i in 0 until count) {
            val angle = i * (2 * PI / count)
            auraSparks.add(
                AuraSpark(
                    x = cx,
                    y = cy,
                    vx = (cos(angle) * (1.8 + i % 3)).toFloat(),
                    vy = (sin(angle) * (1.8 + i % 3) - 1.5).toFloat(),
                    alpha = 1f,
                    radius = (3 + i % 3) * density,
                    color = palette[i % palette.size]
                )
            )
        }
    }
}
