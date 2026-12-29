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
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import org.fossify.calendar.tamil.ui.YaazhLabels
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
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

    private var activeBuddy: BuddyProfile = BuddyCatalog.builtInBuddies.first()
    private var enterFlyBitmap: Bitmap? = null
    private var standTalkBitmap: Bitmap? = null
    private var activePropEmoji: String = ""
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
    private var targetXFraction = 0.5f
    private var movingRight = true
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
    private val dstRect = RectF()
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
        }.apply {
            setOnClickListener { onBuddyTapped() }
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

    fun reloadFromStorage() {
        val ctx = context
        activeBuddy = BuddyStorage.activeBuddy(ctx)
        buddySizeMult = BuddyStorage.buddySizePercent(ctx) / 100f
        buddyAlphaMult = BuddyStorage.buddyOpacityPercent(ctx) / 100f
        speedMult = when (BuddyStorage.buddySpeedMode(ctx)) {
            0 -> 0.65f
            2 -> 1.45f
            else -> 1f
        }
        bubbleStyle = BuddyStorage.buddyBubbleStyle(ctx)
        peekOnly = BuddyStorage.isBuddyPeekOnly(ctx)
        val px = (130 * resources.displayMetrics.density * buddySizeMult).toInt().coerceIn(140, 380)
        val pair = BuddyArtworkEngine.loadBuddyStageBitmaps(ctx, activeBuddy, px)
        enterFlyBitmap = pair.first
        standTalkBitmap = pair.second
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
        val side = BuddyStorage.buddyEntrySide(context)
        enterFromRight = when (side) {
            BuddyEntrySide.RIGHT -> true
            BuddyEntrySide.ALTERNATE -> (entrySeq++ % 2 == 1)
            BuddyEntrySide.LEFT -> false
        }
        state = BuddyState.MOVE_IN
        movingRight = !enterFromRight
        buddyXFraction = if (peekOnly) {
            if (enterFromRight) 1.05f else -0.05f
        } else {
            if (enterFromRight) 1.15f else -0.15f
        }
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
            bubbleContainer.visibility = GONE
            state = BuddyState.IDLE
            onStageDismissed?.invoke()
        }, 2000L)
    }

    private fun handleSnoozeClick() {
        bubbleContainer.visibility = GONE
        onReminderSnooze?.invoke(activeReminderId)
        state = BuddyState.IDLE
        onStageDismissed?.invoke()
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
        phase += 0.08f * speedMult
        if (state == BuddyState.MOVE_IN) {
            val delta = targetXFraction - buddyXFraction
            if (abs(delta) < 0.015f) {
                buddyXFraction = targetXFraction
                state = BuddyState.REMINDER_ANNOUNCE
                styleSpeechBubble()
                bubbleContainer.visibility = VISIBLE
                bubbleContainer.alpha = 0f
                bubbleContainer.animate().alpha(1f).setDuration(220L).start()
                spawnAuraBurst(8)
            } else {
                buddyXFraction += delta * 0.085f * speedMult
            }
        }
        val it = auraSparks.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.x += s.vx
            s.y += s.vy
            s.alpha -= 0.025f
            if (s.alpha <= 0f) it.remove()
        }
    }

    private fun drawBuddyAndAura(canvas: Canvas) {
        if (width == 0 || height == 0) return
        val density = resources.displayMetrics.density
        val spriteSize = 104f * density * buddySizeMult
        val cx = width * buddyXFraction
        val baseY = height - spriteSize * 0.54f
        val (bobY, tiltDeg) = computeMotionOffset(density)

        drawBuddyHalo(canvas, cx, baseY + bobY, spriteSize)
        drawAuraSparks(canvas)

        val chosenBmp = if (state == BuddyState.MOVE_IN) enterFlyBitmap ?: standTalkBitmap else standTalkBitmap
        canvas.save()
        canvas.translate(cx, baseY + bobY)
        canvas.rotate(tiltDeg)
        if (state == BuddyState.MOVE_IN && activeBuddy.motionStyle == BuddyMotionStyle.PEACOCK_FLY) {
            val flapScale = 1f + 0.045f * sin(phase * 3.8f)
            canvas.scale(if (enterFromRight) -flapScale else flapScale, 1f + 0.03f * cos(phase * 3.8f))
        } else if (state == BuddyState.MOVE_IN && enterFromRight) {
            canvas.scale(-1f, 1f)
        }
        val half = spriteSize / 2f
        dstRect.set(-half, -half, half, half)
        val sleepScale = if (state == BuddyState.NIGHT_SLEEP) 0.78f else 1f
        bmpPaint.alpha = (255 * buddyAlphaMult * sleepScale).toInt().coerceIn(45, 255)
        chosenBmp?.takeIf { !it.isRecycled }?.let { bmp ->
            canvas.drawBitmap(bmp, null, dstRect, bmpPaint)
        }
        canvas.restore()

        if (activePropEmoji.isNotEmpty() && state == BuddyState.REMINDER_ANNOUNCE) {
            drawFloatingProp(canvas, cx + spriteSize * 0.42f, baseY + bobY - spriteSize * 0.08f, density)
        }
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
        return when {
            "water" in combo || "தண்ணீர்" in combo -> "💧"
            "study" in combo || "படிப்" in combo || "focus" in combo -> "📚"
            "exercise" in combo || "உடற்" in combo || "stretch" in combo -> "💪"
            "eye" in combo || "கண்" in combo -> "👀"
            "sleep" in combo || "தூங்" in combo -> "🌙"
            "break" in combo || "ஓய்வு" in combo -> "☕"
            "birth" in combo || "பிறந்த" in combo -> "🎂"
            "temple" in combo || "கோவில்" in combo || "விரத" in combo -> "🪔"
            else -> ""
        }
    }

    private fun computeMotionOffset(density: Float): Pair<Float, Float> {
        val bobY = when (activeBuddy.motionStyle) {
            BuddyMotionStyle.PEACOCK_FLY -> sin(phase * 1.6f) * 9f * density
            BuddyMotionStyle.AQUA_FLOAT -> sin(phase * 1.2f) * 6f * density
            BuddyMotionStyle.WALK_HOP -> {
                val amp = if (state == BuddyState.MOVE_IN) 8f else 3f
                -abs(sin(phase * 1.9f)) * amp * density
            }
            BuddyMotionStyle.EDGE_PEEK -> sin(phase) * 3f * density
        }
        val jump = if (state == BuddyState.HAPPY_CELEBRATE || state == BuddyState.TAP_REACT) {
            -abs(sin(phase * 3f)) * 12f * density
        } else {
            0f
        }
        val tiltDeg = when (activeBuddy.motionStyle) {
            BuddyMotionStyle.PEACOCK_FLY -> cos(phase * 1.6f) * 4.5f
            BuddyMotionStyle.WALK_HOP -> if (state == BuddyState.MOVE_IN) sin(phase * 2.1f) * 5f else 0f
            else -> sin(phase) * 2.5f
        }
        return (bobY + jump) to tiltDeg
    }

    private fun drawBuddyHalo(canvas: Canvas, cx: Float, cy: Float, spriteSize: Float) {
        if (activeBuddy.motionStyle != BuddyMotionStyle.PEACOCK_FLY && state != BuddyState.HAPPY_CELEBRATE) {
            return
        }
        auraPaint.style = Paint.Style.FILL
        auraPaint.color = activeBuddy.accentColor
        auraPaint.alpha = (38 + 20 * sin(phase * 2f)).toInt().coerceIn(15, 70)
        canvas.drawCircle(cx, cy, spriteSize * 0.58f, auraPaint)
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
