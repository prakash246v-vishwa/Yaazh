@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.engine.TamilDateCalculator
import org.joda.time.LocalDate
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders live ticking functional charms directly inside hanging charm pendants:
 * Pocket Watch Analog Clock, Frosted Glass Digital Clock, Live Tamil Date Coin, and Focus Timer.
 */
internal object BuddyFunctionalCharmsRenderer {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val rectF = RectF()
    private var cachedTamilDay = -1
    private var cachedTamilMonth = ""
    private var cachedEpochDay = -1L

    fun drawFunctionalCharm(
        ctx: Context,
        canvas: Canvas,
        charm: CharmItem,
        cx: Float,
        cy: Float,
        half: Float,
        alphaMult: Float,
    ) {
        val alpha = (255 * alphaMult).toInt().coerceIn(30, 255)
        drawPendantRim(canvas, cx, cy, half, charm.accentColor, alpha)
        when (charm.functionKind) {
            CharmFunctionKind.CLOCK_ANALOG -> drawAnalogWatch(canvas, cx, cy, half, alpha)
            CharmFunctionKind.CLOCK_DIGITAL -> drawDigitalClock(canvas, cx, cy, half, alpha)
            CharmFunctionKind.TAMIL_DATE -> drawTamilDateCoin(ctx, canvas, cx, cy, half, alpha)
            CharmFunctionKind.FOCUS_TIMER -> drawFocusTimer(ctx, canvas, cx, cy, half, alpha)
            CharmFunctionKind.NONE -> Unit
        }
    }

    private fun drawPendantRim(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        half: Float,
        accent: Int,
        alpha: Int,
    ) {
        val r = half * 0.88f
        fillPaint.shader = LinearGradient(
            cx - r, cy - r, cx + r, cy + r,
            0xFFFFF8E7.toInt(), 0xFFE9DFC4.toInt(), Shader.TileMode.CLAMP
        )
        fillPaint.alpha = alpha
        canvas.drawCircle(cx, cy, r, fillPaint)
        fillPaint.shader = null

        strokePaint.color = accent
        strokePaint.strokeWidth = half * 0.10f
        strokePaint.alpha = alpha
        canvas.drawCircle(cx, cy, r, strokePaint)

        strokePaint.color = 0xFFD4A23E.toInt()
        strokePaint.strokeWidth = half * 0.045f
        canvas.drawCircle(cx, cy - r - half * 0.08f, half * 0.11f, strokePaint)
    }

    private fun drawAnalogWatch(canvas: Canvas, cx: Float, cy: Float, half: Float, alpha: Int) {
        val r = half * 0.72f
        fillPaint.color = 0xFF0E3A28.toInt()
        fillPaint.alpha = alpha
        canvas.drawCircle(cx, cy, r, fillPaint)

        strokePaint.color = 0xFFF3D472.toInt()
        strokePaint.strokeWidth = half * 0.03f
        strokePaint.alpha = alpha
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0 - 90.0)
            val ix = cx + (r * 0.80f * cos(a)).toFloat()
            val iy = cy + (r * 0.80f * sin(a)).toFloat()
            val ox = cx + (r * 0.93f * cos(a)).toFloat()
            val oy = cy + (r * 0.93f * sin(a)).toFloat()
            canvas.drawLine(ix, iy, ox, oy, strokePaint)
        }

        val cal = Calendar.getInstance()
        val sec = cal.get(Calendar.SECOND) + cal.get(Calendar.MILLISECOND) / 1000f
        val min = cal.get(Calendar.MINUTE) + sec / 60f
        val hr = (cal.get(Calendar.HOUR) % 12) + min / 60f
        drawWatchHand(canvas, cx, cy, hr * 30f - 90f, r * 0.50f, half * 0.075f, 0xFFFFE599.toInt(), alpha)
        drawWatchHand(canvas, cx, cy, min * 6f - 90f, r * 0.72f, half * 0.052f, Color.WHITE, alpha)
        drawWatchHand(canvas, cx, cy, sec * 6f - 90f, r * 0.78f, half * 0.025f, 0xFFE53935.toInt(), alpha)
        fillPaint.color = 0xFFD4A23E.toInt()
        canvas.drawCircle(cx, cy, half * 0.07f, fillPaint)
    }

    private fun drawWatchHand(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        deg: Float,
        len: Float,
        width: Float,
        color: Int,
        alpha: Int,
    ) {
        val rad = Math.toRadians(deg.toDouble())
        strokePaint.color = color
        strokePaint.strokeWidth = width
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.alpha = alpha
        canvas.drawLine(cx, cy, cx + (len * cos(rad)).toFloat(), cy + (len * sin(rad)).toFloat(), strokePaint)
    }

    private fun drawDigitalClock(canvas: Canvas, cx: Float, cy: Float, half: Float, alpha: Int) {
        val cal = Calendar.getInstance()
        val hr = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        val min = cal.get(Calendar.MINUTE)
        val amPm = if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"

        val r = half * 0.74f
        fillPaint.color = 0xFF104933.toInt()
        fillPaint.alpha = (alpha * 0.90f).toInt()
        canvas.drawCircle(cx, cy, r, fillPaint)

        textPaint.color = Color.WHITE
        textPaint.alpha = alpha
        textPaint.textSize = half * 0.44f
        canvas.drawText("%d:%02d".format(hr, min), cx, cy + half * 0.08f, textPaint)

        textPaint.color = 0xFFF5D77F.toInt()
        textPaint.textSize = half * 0.22f
        canvas.drawText(amPm, cx, cy + half * 0.42f, textPaint)
    }

    private fun drawTamilDateCoin(ctx: Context, canvas: Canvas, cx: Float, cy: Float, half: Float, alpha: Int) {
        val epochDay = System.currentTimeMillis() / 86_400_000L
        if (cachedEpochDay != epochDay) {
            cachedEpochDay = epochDay
            val td = TamilDateCalculator.computeTamilDate(LocalDate.now(), CityRepository.getSelectedCity(ctx))
            cachedTamilDay = td.dayOfMonth
            cachedTamilMonth = td.month.ta.take(4)
        }
        val r = half * 0.74f
        fillPaint.color = 0xFF0B442E.toInt()
        fillPaint.alpha = alpha
        canvas.drawCircle(cx, cy, r, fillPaint)

        textPaint.color = 0xFFF5D77F.toInt()
        textPaint.alpha = alpha
        textPaint.textSize = half * 0.24f
        canvas.drawText(cachedTamilMonth, cx, cy - half * 0.18f, textPaint)

        textPaint.color = Color.WHITE
        textPaint.textSize = half * 0.56f
        canvas.drawText(cachedTamilDay.toString(), cx, cy + half * 0.36f, textPaint)
    }

    private fun drawFocusTimer(ctx: Context, canvas: Canvas, cx: Float, cy: Float, half: Float, alpha: Int) {
        val endMs = BuddyStorage.focusTimerEndMs(ctx)
        val now = System.currentTimeMillis()
        val remainingSec = if (endMs > now) ((endMs - now) / 1000L).toInt() else 25 * 60
        val running = endMs > now

        val r = half * 0.74f
        fillPaint.color = if (running) 0xFF7F1D1D.toInt() else 0xFF0E4B30.toInt()
        fillPaint.alpha = alpha
        canvas.drawCircle(cx, cy, r, fillPaint)

        if (running) {
            val sweep = 360f * (remainingSec / 1500f).coerceIn(0f, 1f)
            strokePaint.color = 0xFFF5D77F.toInt()
            strokePaint.strokeWidth = half * 0.08f
            strokePaint.alpha = alpha
            rectF.set(cx - r * 0.88f, cy - r * 0.88f, cx + r * 0.88f, cy + r * 0.88f)
            canvas.drawArc(rectF, -90f, sweep, false, strokePaint)
        }

        val mm = remainingSec / 60
        val ss = remainingSec % 60
        textPaint.color = Color.WHITE
        textPaint.alpha = alpha
        textPaint.textSize = half * 0.38f
        canvas.drawText("%02d:%02d".format(mm, ss), cx, cy + half * 0.14f, textPaint)
    }
}
