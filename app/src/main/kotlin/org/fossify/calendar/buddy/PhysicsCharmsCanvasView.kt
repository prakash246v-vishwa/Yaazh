@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 60fps interactive pendulum-physics Canvas View rendering YAAZH hanging lucky charms
 * across 3 hang layouts (Separate Strings / Joined Together / Cradle), 8 chain/thread
 * styles, touch drag/flick/reorder, 5 tap rituals, particle bursts, & gyro gravity tilt.
 */
@Suppress("TooManyFunctions")
internal class PhysicsCharmsCanvasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs), SensorEventListener {

    data class CharmNode(
        val charm: CharmItem,
        var bitmap: Bitmap? = null,
        var anchorX: Float = 0f,
        var angleRad: Float = 0f,
        var angularVel: Float = 0f,
        var spinDeg: Float = 0f,
        var haloProgress: Float = 0f,
        var hitRect: RectF = RectF(),
    )

    private data class SparkleParticle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var alpha: Float,
        var radius: Float,
        val color: Int,
    )

    var onCharmSelected: ((CharmItem) -> Unit)? = null
    var onCharmsReordered: ((List<String>) -> Unit)? = null
    var onClusterDragged: ((Float) -> Unit)? = null
    var onOverlayDragXDelta: ((Float) -> Unit)? = null
    var onHitRectsUpdated: ((List<RectF>) -> Unit)? = null
    var isRahuCaution: Boolean = false
    var isOverlayMode: Boolean = false

    private val nodes = mutableListOf<CharmNode>()
    private val particles = mutableListOf<SparkleParticle>()
    private var hangMode: HangMode = HangMode.SEPARATE_STRINGS
    private var chainStyle: ChainStyle = ChainStyle.GOLD_CHAIN
    private var sizeMultiplier: Float = 1f
    private var lengthMultiplier: Float = 1f
    private var alphaMultiplier: Float = 1f
    private var clusterCenterNorm: Float = 0.5f
    private var gyroEnabled: Boolean = true
    private var locked: Boolean = false
    private var gravityTiltX: Float = 0f

    private var draggedIndex: Int = -1
    private var dragStartX: Float = 0f
    private var dragLastX: Float = 0f
    private var dragMoved: Boolean = false
    private var draggingWholeCluster: Boolean = false
    private var downTimeMs: Long = 0L

    private val handlerUi = Handler(Looper.getMainLooper())
    private var sensorManager: SensorManager? = null
    private var runningLoop = false
    private var idleFrames = 0

    private val chainPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dstRect = RectF()

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!runningLoop) return
            val moved = stepPhysics()
            val hasClock = nodes.any { it.charm.functionKind != CharmFunctionKind.NONE }
            if (moved || particles.isNotEmpty() || isRahuCaution) {
                idleFrames = 0
                invalidate()
                handlerUi.postDelayed(this, 16L)
            } else if (++idleFrames < 20) {
                handlerUi.postDelayed(this, 32L)
            } else if (hasClock) {
                invalidate()
                handlerUi.postDelayed(this, 500L)
            } else {
                runningLoop = false
            }
        }
    }

    fun reloadFromStorage() {
        val ctx = context
        val items = BuddyStorage.activeCharms(ctx)
        hangMode = BuddyStorage.hangMode(ctx)
        chainStyle = BuddyStorage.chainStyle(ctx)
        sizeMultiplier = BuddyStorage.charmSizePercent(ctx) / 100f
        lengthMultiplier = BuddyStorage.chainLengthPercent(ctx) / 100f
        alphaMultiplier = BuddyStorage.charmOpacityPercent(ctx) / 100f
        gyroEnabled = BuddyStorage.isGyroSwayEnabled(ctx)
        locked = BuddyStorage.isCharmsLocked(ctx)
        clusterCenterNorm = 0.5f

        nodes.clear()
        val px = (76 * resources.displayMetrics.density * sizeMultiplier).toInt()
        items.forEachIndexed { idx, charm ->
            nodes.add(
                CharmNode(
                    charm = charm,
                    bitmap = if (charm.functionKind != CharmFunctionKind.NONE) null else {
                        BuddyArtworkEngine.loadCharmBitmap(ctx, charm, px.coerceIn(96, 260))
                    },
                    angleRad = (idx - 1) * 0.08f
                )
            )
        }
        updateGyroListener()
        kickPhysics()
        invalidate()
    }

    fun desiredOverlayBoxPx(): Pair<Int, Int> {
        val density = resources.displayMetrics.density
        val count = nodes.size.coerceAtLeast(1)
        val charmSize = 66f * density * sizeMultiplier
        val baseCordLen = 76f * density * lengthMultiplier
        val spreadW = charmSize * (1f + (count - 1) * 1.12f) + 20f * density
        val maxH = baseCordLen + count * charmSize * 0.44f + charmSize + 34f * density
        return spreadW.toInt().coerceAtLeast((106 * density).toInt()) to
            maxH.toInt().coerceAtLeast((150 * density).toInt())
    }

    fun giveFlick(index: Int = -1) {
        if (nodes.isEmpty()) return
        val targets = if (index in nodes.indices) listOf(nodes[index]) else nodes
        targets.forEachIndexed { idx, n ->
            val sign = if (idx % 2 == 0) 1f else -1f
            n.angularVel += sign * 0.14f
            triggerRitual(n, isFlick = true)
        }
        kickPhysics()
    }

    fun triggerNodeTap(index: Int) {
        val node = nodes.getOrNull(index) ?: return
        if (node.charm.functionKind == CharmFunctionKind.FOCUS_TIMER) {
            toggleFocusTimer()
        }
        node.angularVel = (node.angularVel + 0.08f).coerceIn(-0.18f, 0.18f)
        triggerRitual(node, isFlick = false)
        onCharmSelected?.invoke(node.charm)
        kickPhysics()
    }

    fun nudgeNodeDrag(index: Int, dx: Float) {
        val node = nodes.getOrNull(index) ?: return
        node.angularVel = (-dx / 380f).coerceIn(-0.16f, 0.16f)
        node.angleRad = (node.angleRad - dx / 480f).coerceIn(-0.45f, 0.45f)
        kickPhysics()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        reloadFromStorage()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        runningLoop = false
        handlerUi.removeCallbacks(tickRunnable)
        sensorManager?.unregisterListener(this)
    }

    private fun updateGyroListener() {
        val mgr = sensorManager ?: (context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager)
            ?.also { sensorManager = it }
        mgr?.unregisterListener(this)
        if (gyroEnabled && isAttachedToWindow) {
            mgr?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { accel ->
                mgr.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!gyroEnabled) return
        val tilt = (-event.values[0] / 9.8f).coerceIn(-0.45f, 0.45f)
        if (abs(tilt - gravityTiltX) > 0.03f) {
            gravityTiltX = tilt
            kickPhysics()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun kickPhysics() {
        idleFrames = 0
        if (!runningLoop) {
            runningLoop = true
            handlerUi.removeCallbacks(tickRunnable)
            handlerUi.post(tickRunnable)
        }
    }

    private fun stepPhysics(): Boolean {
        var anyMoving = false
        val targetTilt = if (gyroEnabled) gravityTiltX * 0.20f else 0f
        nodes.forEach { n ->
            if (draggedIndex < 0 || nodes.getOrNull(draggedIndex) !== n) {
                val springForce = -0.020f * (n.angleRad - targetTilt)
                n.angularVel = (n.angularVel + springForce) * 0.87f
                n.angleRad = (n.angleRad + n.angularVel).coerceIn(-0.42f, 0.42f)
                if (abs(n.angularVel) > 0.0018f || abs(n.angleRad - targetTilt) > 0.004f) {
                    anyMoving = true
                }
            }
            if (n.spinDeg > 0f) {
                n.spinDeg = (n.spinDeg - 18f).coerceAtLeast(0f)
                anyMoving = true
            }
            if (n.haloProgress > 0f) {
                n.haloProgress = (n.haloProgress - 0.04f).coerceAtLeast(0f)
                anyMoving = true
            }
        }
        if (resolveNodeCollisions()) {
            anyMoving = true
        }
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.x += p.vx
            p.y += p.vy
            p.vy += 0.18f
            p.alpha -= 0.035f
            if (p.alpha <= 0f) it.remove() else anyMoving = true
        }
        return anyMoving
    }

    private fun resolveNodeCollisions(): Boolean {
        if (nodes.size < 2) return false
        var collided = false
        val minDist = 60f * resources.displayMetrics.density * sizeMultiplier
        for (i in 0 until nodes.size - 1) {
            val a = nodes[i]
            val b = nodes[i + 1]
            val ax = a.hitRect.centerX()
            val bx = b.hitRect.centerX()
            val dx = bx - ax
            val dy = b.hitRect.centerY() - a.hitRect.centerY()
            val dist = sqrt(dx * dx + dy * dy)
            val relVel = a.angularVel - b.angularVel
            val swinging = abs(a.angularVel) > 0.035f || abs(b.angularVel) > 0.035f
            val validPair = ax != 0f && bx != 0f
            val approaching = dist < minDist && dx * relVel > 0.006f
            if (validPair && approaching && swinging) {
                val impulse = ((minDist - dist) / minDist).coerceIn(0.01f, 0.08f) * 0.045f
                a.angularVel = (a.angularVel * 0.45f - impulse).coerceIn(-0.10f, 0.10f)
                b.angularVel = (b.angularVel * 0.45f + impulse).coerceIn(-0.10f, 0.10f)
                a.angleRad = (a.angleRad - 0.010f).coerceIn(-0.42f, 0.42f)
                b.angleRad = (b.angleRad + 0.010f).coerceIn(-0.42f, 0.42f)
                BuddySoundPlayer.playCollisionClink(context)
                collided = true
            }
        }
        return collided
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (nodes.isEmpty() || width == 0 || height == 0) return

        val density = resources.displayMetrics.density
        val count = nodes.size
        val rawSize = 66f * density * sizeMultiplier
        val maxAllowW = (width - 14f * density).coerceAtLeast(60f)
        val maxPerSlot = if (count > 1) maxAllowW / (1f + (count - 1) * 1.12f) else maxAllowW
        val charmSize = min(rawSize, maxPerSlot)
        val rawCordLen = (if (isOverlayMode) 76f else 104f) * density * lengthMultiplier
        val baseCordLen = if (isOverlayMode) {
            rawCordLen
        } else {
            min(rawCordLen, (height - charmSize - 18f * density).coerceAtLeast(30f * density))
        }
        val span = (charmSize * 1.12f) * (count - 1).coerceAtLeast(1)
        val startX = (width * clusterCenterNorm) - span / 2f

        if (hangMode == HangMode.CRADLE && nodes.size >= 2) {
            drawCradleArch(canvas, startX, startX + span, baseCordLen * 0.55f, density)
        }
        nodes.forEachIndexed { idx, node ->
            drawIndexedNode(canvas, node, idx, startX, charmSize, baseCordLen, density)
        }
        drawSparkParticles(canvas)
        if (isOverlayMode) {
            onHitRectsUpdated?.invoke(nodes.map { RectF(it.hitRect) })
        }
    }

    private fun drawIndexedNode(
        canvas: Canvas,
        node: CharmNode,
        idx: Int,
        startX: Float,
        charmSize: Float,
        baseCordLen: Float,
        density: Float,
    ) {
        val count = nodes.size
        val anchorX = resolveAnchorX(node, idx, startX, charmSize)
        node.anchorX = anchorX
        val cordLen = when (hangMode) {
            HangMode.JOINED_TOGETHER -> baseCordLen + idx * charmSize * 0.52f
            HangMode.CRADLE -> baseCordLen * 0.72f + sin((idx + 0.5) / count * PI).toFloat() * 14f * density
            HangMode.SEPARATE_STRINGS -> baseCordLen + (if (idx % 2 == 1) 14f * density else 0f)
        }
        val spreadAngle = if (hangMode == HangMode.JOINED_TOGETHER) {
            (idx - (count - 1) / 2f) * 0.16f
        } else {
            0f
        }
        drawSingleNode(canvas, node, anchorX, cordLen, charmSize, node.angleRad + spreadAngle, density)
    }

    private fun resolveAnchorX(node: CharmNode, idx: Int, startX: Float, charmSize: Float): Float {
        return when {
            hangMode == HangMode.JOINED_TOGETHER -> width * clusterCenterNorm
            draggedIndex == idx && !draggingWholeCluster -> node.anchorX
            else -> startX + idx * charmSize * 1.12f
        }
    }

    private fun drawSparkParticles(canvas: Canvas) {
        particles.forEach { p ->
            particlePaint.color = p.color
            particlePaint.alpha = (p.alpha * 255 * alphaMultiplier).toInt().coerceIn(0, 255)
            canvas.drawCircle(p.x, p.y, p.radius, particlePaint)
        }
    }

    private fun drawSingleNode(
        canvas: Canvas,
        node: CharmNode,
        anchorX: Float,
        cordLen: Float,
        charmSize: Float,
        totalAngle: Float,
        density: Float,
    ) {
        val endX = anchorX + cordLen * sin(totalAngle)
        val endY = cordLen * cos(totalAngle)
        drawChainSegment(canvas, anchorX, 0f, endX, endY, density)

        val cx = endX
        val cy = endY + charmSize * 0.44f
        if (isRahuCaution || node.haloProgress > 0f) {
            val haloAlpha = if (node.haloProgress > 0f) {
                (node.haloProgress * 120).toInt()
            } else {
                65
            }
            val rScale = 0.6f + (1f - node.haloProgress) * 0.28f
            haloPaint.style = Paint.Style.FILL
            haloPaint.color = if (isRahuCaution) 0xFFFF9800.toInt() else node.charm.accentColor
            haloPaint.alpha = (haloAlpha * alphaMultiplier).toInt().coerceIn(0, 255)
            canvas.drawCircle(cx, cy, charmSize * rScale, haloPaint)
        }

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(Math.toDegrees(-totalAngle.toDouble()).toFloat())
        if (node.spinDeg > 0f) {
            val scaleX = cos(Math.toRadians(node.spinDeg.toDouble())).toFloat()
            canvas.scale(if (abs(scaleX) < 0.12f) 0.12f else scaleX, 1f)
        }
        val half = charmSize / 2f
        if (node.charm.functionKind != CharmFunctionKind.NONE) {
            BuddyFunctionalCharmsRenderer.drawFunctionalCharm(
                context, canvas, node.charm, 0f, 0f, half, alphaMultiplier
            )
        } else {
            val bmp = node.bitmap
            dstRect.set(-half, -half, half, half)
            bmpPaint.alpha = (255 * alphaMultiplier).toInt().coerceIn(30, 255)
            if (bmp != null && !bmp.isRecycled) {
                canvas.drawBitmap(bmp, null, dstRect, bmpPaint)
            }
        }
        canvas.restore()
        node.hitRect.set(cx - half * 1.15f, cy - half * 1.15f, cx + half * 1.15f, cy + half * 1.15f)
    }

    private fun drawCradleArch(canvas: Canvas, x1: Float, x2: Float, sagY: Float, density: Float) {
        chainPaint.style = Paint.Style.STROKE
        chainPaint.strokeWidth = 2.6f * density
        chainPaint.color = chainPrimaryColor()
        chainPaint.alpha = (240 * alphaMultiplier).toInt().coerceIn(40, 255)
        val path = Path().apply {
            moveTo(x1 - 24f * density, 0f)
            quadTo((x1 + x2) / 2f, sagY, x2 + 24f * density, 0f)
        }
        canvas.drawPath(path, chainPaint)
    }

    private fun drawChainSegment(
        canvas: Canvas,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        density: Float,
    ) {
        val dx = x1 - x0
        val dy = y1 - y0
        val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        val alpha = (245 * alphaMultiplier).toInt().coerceIn(40, 255)
        when (chainStyle) {
            ChainStyle.RUDRAKSHA_MALA, ChainStyle.PEARL_STRING ->
                drawBeadChain(canvas, x0, y0, dx, dy, dist, density, alpha)
            ChainStyle.KALAVA_THREAD ->
                drawKalavaThread(canvas, x0, y0, dx, dy, dist, density, alpha)
            ChainStyle.GOLD_CHAIN, ChainStyle.SILVER_CHAIN, ChainStyle.ROSE_GOLD ->
                drawMetalChain(canvas, x0, y0, dx, dy, dist, density, alpha)
            else -> {
                chainPaint.style = Paint.Style.STROKE
                chainPaint.strokeWidth = 2.6f * density
                chainPaint.strokeCap = Paint.Cap.ROUND
                chainPaint.color = chainPrimaryColor()
                chainPaint.alpha = alpha
                canvas.drawLine(x0, y0, x1, y1, chainPaint)
            }
        }
    }

    private fun drawBeadChain(
        canvas: Canvas,
        x0: Float,
        y0: Float,
        dx: Float,
        dy: Float,
        dist: Float,
        density: Float,
        alpha: Int,
    ) {
        val steps = (dist / (7.5f * density)).toInt().coerceAtLeast(2)
        val isMala = chainStyle == ChainStyle.RUDRAKSHA_MALA
        chainPaint.style = Paint.Style.FILL
        chainPaint.alpha = alpha
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            chainPaint.color = if (isMala) {
                if (i % 2 == 0) 0xFF6D3B1E.toInt() else 0xFF8C4E27.toInt()
            } else {
                0xFFFFF8EE.toInt()
            }
            canvas.drawCircle(x0 + dx * t, y0 + dy * t, 3.1f * density, chainPaint)
        }
    }

    private fun drawKalavaThread(
        canvas: Canvas,
        x0: Float,
        y0: Float,
        dx: Float,
        dy: Float,
        dist: Float,
        density: Float,
        alpha: Int,
    ) {
        val steps = (dist / (8f * density)).toInt().coerceAtLeast(2)
        chainPaint.style = Paint.Style.STROKE
        chainPaint.strokeWidth = 3f * density
        chainPaint.strokeCap = Paint.Cap.ROUND
        chainPaint.alpha = alpha
        for (i in 0 until steps) {
            val t0 = i.toFloat() / steps
            val t1 = (i + 1).toFloat() / steps
            chainPaint.color = if (i % 2 == 0) 0xFFD32F2F.toInt() else 0xFFFBC02D.toInt()
            canvas.drawLine(x0 + dx * t0, y0 + dy * t0, x0 + dx * t1, y0 + dy * t1, chainPaint)
        }
    }

    private fun drawMetalChain(
        canvas: Canvas,
        x0: Float,
        y0: Float,
        dx: Float,
        dy: Float,
        dist: Float,
        density: Float,
        alpha: Int,
    ) {
        val steps = (dist / (6.5f * density)).toInt().coerceAtLeast(3)
        chainPaint.style = Paint.Style.STROKE
        chainPaint.strokeWidth = 1.6f * density
        chainPaint.color = chainPrimaryColor()
        chainPaint.alpha = alpha
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val rx = if (i % 2 == 0) 2.2f * density else 1.3f * density
            canvas.drawOval(
                x0 + dx * t - rx, y0 + dy * t - 3.2f * density,
                x0 + dx * t + rx, y0 + dy * t + 3.2f * density,
                chainPaint
            )
        }
    }

    private fun chainPrimaryColor(): Int = when (chainStyle) {
        ChainStyle.GOLD_CHAIN -> 0xFFD4A23E.toInt()
        ChainStyle.SILVER_CHAIN -> 0xFFD8DEE4.toInt()
        ChainStyle.ROSE_GOLD -> 0xFFE5A49B.toInt()
        ChainStyle.BLACK_THREAD -> 0xFF212422.toInt()
        ChainStyle.EMERALD_SILK -> 0xFF0F766E.toInt()
        ChainStyle.KALAVA_THREAD -> 0xFFD32F2F.toInt()
        ChainStyle.RUDRAKSHA_MALA -> 0xFF7A411F.toInt()
        ChainStyle.PEARL_STRING -> 0xFFFDF6E7.toInt()
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        return when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> handleActionDown(event.x, event.y)
            MotionEvent.ACTION_MOVE -> handleActionMove(event.x)
            MotionEvent.ACTION_UP -> {
                if (!dragMoved && draggedIndex in nodes.indices) {
                    performClick()
                }
                handleActionUp()
            }
            MotionEvent.ACTION_CANCEL -> handleActionUp()
            else -> super.onTouchEvent(event)
        }
    }

    private fun handleActionDown(x: Float, y: Float): Boolean {
        draggedIndex = nodes.indexOfLast { it.hitRect.contains(x, y) }
        val hit = draggedIndex >= 0
        if (hit) {
            dragStartX = x
            dragLastX = x
            dragMoved = false
            downTimeMs = System.currentTimeMillis()
            draggingWholeCluster = isOverlayMode && nodes.size == 1
            parent?.requestDisallowInterceptTouchEvent(true)
        }
        return if (hit) true else !isOverlayMode
    }

    private fun handleActionMove(x: Float): Boolean {
        if (draggedIndex !in nodes.indices) return false
        val node = nodes[draggedIndex]
        val dx = x - dragLastX
        if (abs(x - dragStartX) > 10f) dragMoved = true
        applyDragPhysics(node, x, dx)
        dragLastX = x
        kickPhysics()
        return true
    }

    private fun applyDragPhysics(node: CharmNode, x: Float, dx: Float) {
        if (!locked && dragMoved) {
            val heldLong = isOverlayMode &&
                System.currentTimeMillis() - downTimeMs > 260L &&
                hangMode == HangMode.JOINED_TOGETHER
            if (heldLong) draggingWholeCluster = true
            val moveWindow = draggingWholeCluster || hangMode == HangMode.JOINED_TOGETHER || nodes.size == 1
            val overlayDragCb = onOverlayDragXDelta
            if (isOverlayMode && overlayDragCb != null && moveWindow) {
                overlayDragCb.invoke(dx)
                node.angularVel = (-dx / 240f).coerceIn(-0.35f, 0.35f)
            } else if (draggingWholeCluster) {
                clusterCenterNorm = (x / width.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                onClusterDragged?.invoke(clusterCenterNorm)
            } else {
                node.anchorX = (node.anchorX + dx).coerceIn(48f, width - 48f)
                node.angularVel = (-dx / 240f).coerceIn(-0.4f, 0.4f)
                node.angleRad = (-dx / 180f).coerceIn(-0.6f, 0.6f)
                maybeSwapNodes(draggedIndex)
            }
        } else {
            node.angularVel = (-dx / 220f).coerceIn(-0.35f, 0.35f)
            node.angleRad = (node.angleRad - dx / 360f).coerceIn(-0.65f, 0.65f)
        }
    }

    private fun handleActionUp(): Boolean {
        if (draggedIndex in nodes.indices) {
            val node = nodes[draggedIndex]
            if (!dragMoved) {
                if (node.charm.functionKind == CharmFunctionKind.FOCUS_TIMER) {
                    toggleFocusTimer()
                }
                triggerRitual(node, isFlick = false)
                onCharmSelected?.invoke(node.charm)
            } else if (!locked && nodes.size > 1) {
                onCharmsReordered?.invoke(nodes.map { it.charm.id })
            }
        }
        draggedIndex = -1
        draggingWholeCluster = false
        parent?.requestDisallowInterceptTouchEvent(false)
        kickPhysics()
        return true
    }

    private fun toggleFocusTimer() {
        val now = System.currentTimeMillis()
        val end = BuddyStorage.focusTimerEndMs(context)
        if (end > now) {
            BuddyStorage.setFocusTimerEndMs(context, 0L)
        } else {
            BuddyStorage.setFocusTimerEndMs(context, now + 25L * 60L * 1000L)
        }
        invalidate()
    }

    private fun maybeSwapNodes(currentIdx: Int) {
        if (nodes.size < 2) return
        val cur = nodes[currentIdx]
        val left = nodes.getOrNull(currentIdx - 1)
        val right = nodes.getOrNull(currentIdx + 1)
        if (left != null && cur.anchorX < left.anchorX - 18f) {
            nodes[currentIdx] = left
            nodes[currentIdx - 1] = cur
            draggedIndex = currentIdx - 1
        } else if (right != null && cur.anchorX > right.anchorX + 18f) {
            nodes[currentIdx] = right
            nodes[currentIdx + 1] = cur
            draggedIndex = currentIdx + 1
        }
    }

    private fun triggerRitual(node: CharmNode, isFlick: Boolean) {
        BuddySoundPlayer.play(context, node.charm.sound)
        val dir = if (node.angleRad >= 0f) -1f else 1f
        when (node.charm.ritual) {
            CharmRitual.BELL_SWING -> node.angularVel += dir * 0.34f
            CharmRitual.SPIN -> node.spinDeg = 360f
            CharmRitual.SHAKE_GUARD -> node.angularVel += dir * 0.42f
            CharmRitual.SPARKLE_BURST -> spawnParticles(node)
            CharmRitual.PULSE_HALO -> {
                node.haloProgress = 1f
                if (!isFlick) node.angularVel += dir * 0.16f
            }
        }
        if (isFlick) {
            node.haloProgress = 0.85f
            spawnParticles(node)
        }
        kickPhysics()
    }

    private fun spawnParticles(node: CharmNode) {
        val cx = node.hitRect.centerX().takeIf { it > 0f } ?: node.anchorX
        val cy = node.hitRect.centerY().takeIf { it > 0f } ?: (height * 0.45f)
        val palette = intArrayOf(0xFFF5C75B.toInt(), 0xFF0F766E.toInt(), node.charm.accentColor, Color.WHITE)
        for (i in 0 until 12) {
            val angle = i * (2 * PI / 12)
            particles.add(
                SparkleParticle(
                    x = cx,
                    y = cy,
                    vx = (cos(angle) * (2.5 + (i % 3) * 1.4)).toFloat(),
                    vy = (sin(angle) * (2.5 + (i % 3) * 1.4) - 1.5).toFloat(),
                    alpha = 1f,
                    radius = (3 + i % 3) * resources.displayMetrics.density,
                    color = palette[i % palette.size]
                )
            )
        }
    }
}
