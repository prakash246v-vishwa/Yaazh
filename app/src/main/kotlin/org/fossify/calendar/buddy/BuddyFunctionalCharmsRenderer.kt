@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import org.fossify.calendar.R
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.engine.TamilDateCalculator
import org.joda.time.LocalDate
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders live ticking functional charms directly inside 3D antique pocket-watch,
 * Victorian digital chronometer, Chola Tamil date coin, & 1920s brass stopwatch casings.
 */
internal object BuddyFunctionalCharmsRenderer {
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.SERIF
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
        val bezelBmp = loadAntiqueBezel(ctx, charm.functionKind, (half * 2.2f).toInt().coerceIn(120, 320))
        if (bezelBmp != null && !bezelBmp.isRecycled) {
            bmpPaint.alpha = alpha
            val drawHalf = half * 1.06f
            rectF.set(cx - drawHalf, cy - drawHalf, cx + drawHalf, cy + drawHalf)
            canvas.drawBitmap(bezelBmp, null, rectF, bmpPaint)
        }
        val dialCy = cy + half * 0.14f
        when (charm.functionKind) {
            CharmFunctionKind.CLOCK_ANALOG -> drawAnalogWatch(canvas, cx, dialCy, half * 0.56f, alpha)
            CharmFunctionKind.CLOCK_DIGITAL -> drawDigitalClock(canvas, cx, dialCy, half * 0.56f, alpha)
            CharmFunctionKind.TAMIL_DATE -> drawTamilDateCoin(ctx, canvas, cx, dialCy, half * 0.56f, alpha)
            CharmFunctionKind.FOCUS_TIMER -> drawStopwatchTimer(ctx, canvas, cx, dialCy, half * 0.56f, alpha)
            CharmFunctionKind.NONE -> Unit
        }
    }

    private fun loadAntiqueBezel(ctx: Context, kind: CharmFunctionKind, sizePx: Int): Bitmap? {
        val resId = when (kind) {
            CharmFunctionKind.CLOCK_ANALOG -> R.drawable.charm_bg_antique_clock
            CharmFunctionKind.CLOCK_DIGITAL -> R.drawable.charm_bg_antique_digital
            CharmFunctionKind.TAMIL_DATE -> R.drawable.charm_bg_antique_tamil_coin
            CharmFunctionKind.FOCUS_TIMER -> R.drawable.charm_bg_antique_stopwatch
            CharmFunctionKind.NONE -> return null
        }
        return BuddyArtworkEngine.loadSpriteRes(ctx, resId, sizePx)
    }

    private fun drawAnalogWatch(canvas: Canvas, cx: Float, cy: Float, r: Float, alpha: Int) {
        // Antique railway minute track & gilded Roman dots
        strokePaint.color = 0xFF3E2712.toInt()
        strokePaint.strokeCap = Paint.Cap.BUTT
        strokePaint.alpha = alpha
        for (i in 0 until 60) {
            val rad = Math.toRadians(i * 6.0 - 90.0)
            val isHour = i % 5 == 0
            strokePaint.strokeWidth = r * if (isHour) 0.048f else 0.018f
            val inner = r * if (isHour) 0.72f else 0.81f
            val outer = r * 0.89f
            canvas.drawLine(
                cx + (inner * cos(rad)).toFloat(), cy + (inner * sin(rad)).toFloat(),
                cx + (outer * cos(rad)).toFloat(), cy + (outer * sin(rad)).toFloat(),
                strokePaint
            )
        }
        val roman = arrayOf("XII", "III", "VI", "IX")
        textPaint.color = 0xFF2B1A0B.toInt()
        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textPaint.textSize = r * 0.22f
        textPaint.alpha = alpha
        roman.forEachIndexed { idx, label ->
            val a = Math.toRadians(idx * 90.0 - 90.0)
            canvas.drawText(
                label, cx + (r * 0.56f * cos(a)).toFloat(),
                cy + (r * 0.56f * sin(a)).toFloat() + r * 0.08f, textPaint
            )
        }

        val cal = Calendar.getInstance()
        val sec = cal.get(Calendar.SECOND) + cal.get(Calendar.MILLISECOND) / 1000f
        val min = cal.get(Calendar.MINUTE) + sec / 60f
        val hr = (cal.get(Calendar.HOUR) % 12) + min / 60f
        drawBreguetHand(canvas, cx, cy, hr * 30f - 90f, r * 0.46f, r * 0.082f, 0xFF1B140C.toInt(), alpha)
        drawBreguetHand(canvas, cx, cy, min * 6f - 90f, r * 0.68f, r * 0.056f, 0xFF1B140C.toInt(), alpha)
        drawWatchHand(canvas, cx, cy, sec * 6f - 90f, r * 0.74f, r * 0.028f, 0xFF9E1C1C.toInt(), alpha)
        fillPaint.color = 0xFFC5932C.toInt()
        fillPaint.alpha = alpha
        canvas.drawCircle(cx, cy, r * 0.095f, fillPaint)
    }

    private fun drawBreguetHand(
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
        val tipX = cx + (len * cos(rad)).toFloat()
        val tipY = cy + (len * sin(rad)).toFloat()
        val perp = rad + Math.PI / 2.0
        val wx = (width * 0.9f * cos(perp)).toFloat()
        val wy = (width * 0.9f * sin(perp)).toFloat()
        val midX = cx + (len * 0.72f * cos(rad)).toFloat()
        val midY = cy + (len * 0.72f * sin(rad)).toFloat()
        val path = Path().apply {
            moveTo(cx - wx, cy - wy)
            lineTo(midX - wx * 0.5f, midY - wy * 0.5f)
            lineTo(tipX, tipY)
            lineTo(midX + wx * 0.5f, midY + wy * 0.5f)
            lineTo(cx + wx, cy + wy)
            close()
        }
        fillPaint.color = color
        fillPaint.alpha = alpha
        canvas.drawPath(path, fillPaint)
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

    private fun drawDigitalClock(canvas: Canvas, cx: Float, cy: Float, r: Float, alpha: Int) {
        val cal = Calendar.getInstance()
        val hr = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        val min = cal.get(Calendar.MINUTE)
        val sec = cal.get(Calendar.SECOND)
        val amPm = if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"

        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textPaint.color = 0xFFF9E29C.toInt()
        textPaint.alpha = alpha
        textPaint.textSize = r * 0.52f
        canvas.drawText("%d:%02d".format(hr, min), cx, cy + r * 0.08f, textPaint)

        textPaint.color = 0xFFD4A23E.toInt()
        textPaint.textSize = r * 0.25f
        canvas.drawText("%02ds • %s".format(sec, amPm), cx, cy + r * 0.44f, textPaint)
    }

    private fun drawTamilDateCoin(ctx: Context, canvas: Canvas, cx: Float, cy: Float, r: Float, alpha: Int) {
        val epochDay = System.currentTimeMillis() / 86_400_000L
        if (cachedEpochDay != epochDay) {
            cachedEpochDay = epochDay
            val td = TamilDateCalculator.computeTamilDate(LocalDate.now(), CityRepository.getSelectedCity(ctx))
            cachedTamilDay = td.dayOfMonth
            cachedTamilMonth = td.month.ta.take(5)
        }
        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textPaint.color = 0xFFF9E29C.toInt()
        textPaint.alpha = alpha
        textPaint.textSize = r * 0.28f
        canvas.drawText(cachedTamilMonth, cx, cy - r * 0.16f, textPaint)

        textPaint.color = Color.WHITE
        textPaint.textSize = r * 0.66f
        canvas.drawText(cachedTamilDay.toString(), cx, cy + r * 0.42f, textPaint)
    }

    private fun drawStopwatchTimer(ctx: Context, canvas: Canvas, cx: Float, cy: Float, r: Float, alpha: Int) {
        val endMs = BuddyStorage.focusTimerEndMs(ctx)
        val now = System.currentTimeMillis()
        val running = endMs > now
        val remainingSec = if (running) ((endMs - now) / 1000L).toInt() else 25 * 60

        strokePaint.color = 0xFF5A3F1B.toInt()
        strokePaint.strokeCap = Paint.Cap.BUTT
        strokePaint.alpha = alpha
        for (i in 0 until 24) {
            val rad = Math.toRadians(i * 15.0 - 90.0)
            strokePaint.strokeWidth = r * if (i % 2 == 0) 0.042f else 0.02f
            val inner = r * 0.75f
            val outer = r * 0.89f
            canvas.drawLine(
                cx + (inner * cos(rad)).toFloat(), cy + (inner * sin(rad)).toFloat(),
                cx + (outer * cos(rad)).toFloat(), cy + (outer * sin(rad)).toFloat(),
                strokePaint
            )
        }
        if (running) {
            val sweep = 360f * (remainingSec / 1500f).coerceIn(0f, 1f)
            strokePaint.color = 0xFF9E1C1C.toInt()
            strokePaint.strokeWidth = r * 0.10f
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.alpha = alpha
            rectF.set(cx - r * 0.78f, cy - r * 0.78f, cx + r * 0.78f, cy + r * 0.78f)
            canvas.drawArc(rectF, -90f, sweep, false, strokePaint)
        }

        val sweepDeg = if (running) ((1500 - remainingSec) % 60) * 6f - 90f else -90f
        drawWatchHand(canvas, cx, cy, sweepDeg, r * 0.65f, r * 0.032f, 0xFF9E1C1C.toInt(), alpha)

        val mm = remainingSec / 60
        val ss = remainingSec % 60
        textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textPaint.color = 0xFF2B1A0B.toInt()
        textPaint.alpha = alpha
        textPaint.textSize = r * 0.38f
        canvas.drawText("%02d:%02d".format(mm, ss), cx, cy + r * 0.24f, textPaint)
    }
}
