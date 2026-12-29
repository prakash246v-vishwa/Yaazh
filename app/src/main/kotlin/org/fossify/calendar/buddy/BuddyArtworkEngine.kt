@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LightingColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.util.LruCache
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Loads & caches clean transparent cutouts for YAAZH Buddies, 3D Charms, Zodiac Coins,
 * and User Custom imported images with optional Gold/Lotus/Heart/Star locket frames.
 */
@Suppress("TooManyFunctions")
internal object BuddyArtworkEngine {
    private const val CACHE_BYTES = 16 * 1024 * 1024
    private const val BG_CUTOFF = 34
    private const val MAX_DIM_DEFAULT = 240

    private val cache = object : LruCache<String, Bitmap>(CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun clearCache() {
        cache.evictAll()
    }

    fun loadCharmBitmap(ctx: Context, charm: CharmItem, sizePx: Int = MAX_DIM_DEFAULT): Bitmap? {
        val key = "charm_${charm.id}_${charm.customImageFile}_${charm.frameStyle.id}_$sizePx"
        cache.get(key)?.let { if (!it.isRecycled) return it }
        val bmp = when {
            charm.functionKind != CharmFunctionKind.NONE -> {
                val preview = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                BuddyFunctionalCharmsRenderer.drawFunctionalCharm(
                    ctx, Canvas(preview), charm, sizePx / 2f, sizePx / 2f, sizePx * 0.48f, 1f
                )
                preview
            }
            charm.rasiIndex >= 0 -> renderZodiacCoin(charm.rasiSymbol, sizePx)
            charm.customImageFile.isNotBlank() -> loadCustomImage(charm.customImageFile, charm.frameStyle, sizePx)
            charm.drawableRes != 0 -> loadResourceSprite(ctx, charm.drawableRes, sizePx)
            else -> null
        }
        if (bmp != null) cache.put(key, bmp)
        return bmp
    }

    fun loadBuddyBitmap(ctx: Context, buddy: BuddyProfile, sizePx: Int = 320): Bitmap? {
        return loadBuddyStageBitmaps(ctx, buddy, sizePx).second
    }

    /** Returns Pair(enterFlyBitmap, standTalkBitmap) honoring active outfit and custom dress tint. */
    fun loadBuddyStageBitmaps(
        ctx: Context,
        buddy: BuddyProfile,
        sizePx: Int = 340,
    ): Pair<Bitmap?, Bitmap?> {
        if (buddy.isCustom) {
            val stand = loadBuddyVariantBitmap(
                ctx, "${buddy.id}_stand", buddy.customIdleFile, buddy.drawableRes, buddy.frameStyle, 0, sizePx
            )
            val enter = if (buddy.customMoveFile.isNotBlank()) {
                loadBuddyVariantBitmap(
                    ctx, "${buddy.id}_move", buddy.customMoveFile, buddy.drawableRes, buddy.frameStyle, 0, sizePx
                )
            } else {
                stand
            }
            return enter to stand
        }

        val outfitId = BuddyStorage.buddyOutfitId(ctx, buddy.id)
        val outfit = buddy.outfits.firstOrNull { it.id == outfitId } ?: buddy.outfits.firstOrNull()
        val standRes = outfit?.drawableRes?.takeIf { it != 0 }
            ?: buddy.standDrawableRes.takeIf { it != 0 }
            ?: buddy.drawableRes
        val flyRes = outfit?.flyDrawableRes?.takeIf { it != 0 }
            ?: buddy.flyDrawableRes.takeIf { it != 0 }
            ?: standRes
        val userTint = BuddyStorage.buddyDressColor(ctx, buddy.id)
        val tint = if (userTint != 0) userTint else (outfit?.colorTint ?: 0)

        val flyBmp = loadBuddyVariantBitmap(
            ctx, "${buddy.id}_fly_${outfit?.id}", "", flyRes, buddy.frameStyle, tint, sizePx
        )
        val standBmp = if (standRes == flyRes) {
            flyBmp
        } else {
            loadBuddyVariantBitmap(ctx, "${buddy.id}_stand_${outfit?.id}", "", standRes, buddy.frameStyle, tint, sizePx)
        }
        return flyBmp to standBmp
    }

    private fun loadBuddyVariantBitmap(
        ctx: Context,
        tag: String,
        customFile: String,
        resId: Int,
        frame: CharmFrameStyle,
        tintColor: Int,
        sizePx: Int,
    ): Bitmap? {
        val key = "buddy_${tag}_${customFile}_${frame.id}_${tintColor}_$sizePx"
        cache.get(key)?.let { if (!it.isRecycled) return it }
        val base = when {
            customFile.isNotBlank() -> loadCustomImage(customFile, frame, sizePx)
            resId != 0 -> loadResourceSprite(ctx, resId, sizePx)
            else -> null
        } ?: return null
        val out = if (tintColor != 0) applyGentleOutfitAccent(base, tintColor) else base
        cache.put(key, out)
        return out
    }

    private fun applyGentleOutfitAccent(src: Bitmap, accent: Int): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val blend = Color.argb(
            255,
            ((Color.red(accent) + 255 * 2) / 3).coerceIn(0, 255),
            ((Color.green(accent) + 255 * 2) / 3).coerceIn(0, 255),
            ((Color.blue(accent) + 255 * 2) / 3).coerceIn(0, 255)
        )
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = LightingColorFilter(blend, 0x00141008)
        }
        c.drawBitmap(src, 0f, 0f, p)
        return out
    }

    fun importUserUri(ctx: Context, uri: Uri, fileNamePrefix: String): String? {
        return runCatching {
            ctx.contentResolver.openInputStream(uri)?.use { stream ->
                val raw = BitmapFactory.decodeStream(stream) ?: return null
                val scaled = scaleDownMax(raw, 420)
                if (scaled !== raw && !raw.isRecycled) raw.recycle()
                val outFile = File(
                    BuddyStorage.customAssetDir(ctx),
                    "${fileNamePrefix}_${System.currentTimeMillis()}.png"
                )
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 96, fos)
                }
                if (!scaled.isRecycled) scaled.recycle()
                outFile.absolutePath
            }
        }.getOrNull()
    }

    private fun loadCustomImage(path: String, frame: CharmFrameStyle, sizePx: Int): Bitmap? {
        val raw = BitmapFactory.decodeFile(path) ?: return null
        val sized = scaleDownMax(raw, sizePx)
        if (sized !== raw && !raw.isRecycled) raw.recycle()
        return when (frame) {
            CharmFrameStyle.NONE_CUTOUT -> {
                val cut = removeWhiteBorder(sized)
                if (cut !== sized && !sized.isRecycled) sized.recycle()
                cut
            }
            else -> composeLocketFrame(sized, frame, sizePx).also {
                if (!sized.isRecycled) sized.recycle()
            }
        }
    }

    private fun loadResourceSprite(ctx: Context, resId: Int, sizePx: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(ctx.resources, resId, opts)
        if (opts.outWidth > 0 && opts.outHeight > 0) {
            var sample = 1
            val maxDim = max(opts.outWidth, opts.outHeight)
            while (maxDim / (sample * 2) >= sizePx) sample *= 2
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeResource(ctx.resources, resId, decodeOpts) ?: return null
            val cut = removeWhiteBorder(decoded)
            if (cut !== decoded && !decoded.isRecycled) decoded.recycle()
            return cut
        }
        val drawable = ContextCompat.getDrawable(ctx, resId) ?: return null
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bmp
    }

    private fun scaleDownMax(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src.copy(Bitmap.Config.ARGB_8888, false)
        val ratio = maxDim.toFloat() / max(w, h).toFloat()
        val nw = (w * ratio).toInt().coerceAtLeast(1)
        val nh = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, nw, nh, true)
    }

    private fun composeLocketFrame(src: Bitmap, frame: CharmFrameStyle, sizePx: Int): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val cx = sizePx / 2f
        val topPad = sizePx * 0.14f
        val cy = cx + topPad * 0.45f
        val radius = sizePx * 0.37f

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.036f
            color = 0xFFD4A23E.toInt()
        }
        c.drawCircle(cx, sizePx * 0.08f, sizePx * 0.055f, ringPaint)

        val frameFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                0xFFF5D77F.toInt(), 0xFFB07C1B.toInt(), Shader.TileMode.CLAMP
            )
        }
        val path = buildFramePath(frame, cx, cy, radius * 1.12f)
        c.drawPath(path, frameFill)

        val innerPath = buildFramePath(frame, cx, cy, radius * 0.94f)
        val layerId = c.saveLayer(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), null)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        c.drawPath(innerPath, maskPaint)
        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        val dst = Rect(
            (cx - radius).toInt(), (cy - radius).toInt(),
            (cx + radius).toInt(), (cy + radius).toInt()
        )
        c.drawBitmap(src, null, dst, bmpPaint)
        c.restoreToCount(layerId)

        val rimStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.02f
            color = if (frame == CharmFrameStyle.LOTUS_FRAME) 0xFF0F5132.toInt() else 0xFFFFF4D2.toInt()
        }
        c.drawPath(innerPath, rimStroke)
        return out
    }

    private fun buildFramePath(frame: CharmFrameStyle, cx: Float, cy: Float, r: Float): Path = Path().apply {
        when (frame) {
            CharmFrameStyle.HEART_LOCKET -> {
                moveTo(cx, cy + r * 0.9f)
                cubicTo(cx - r * 1.25f, cy + r * 0.25f, cx - r * 1.0f, cy - r * 0.85f, cx, cy - r * 0.3f)
                cubicTo(cx + r * 1.0f, cy - r * 0.85f, cx + r * 1.25f, cy + r * 0.25f, cx, cy + r * 0.9f)
                close()
            }
            CharmFrameStyle.STAR_COIN -> addAlternatingStar(this, cx, cy, 10, 36, r, r * 0.52f)
            CharmFrameStyle.LOTUS_FRAME -> addAlternatingStar(this, cx, cy, 24, 15, r * 1.04f, r * 0.86f)
            else -> addCircle(cx, cy, r, Path.Direction.CW)
        }
    }

    private fun addAlternatingStar(
        path: Path,
        cx: Float,
        cy: Float,
        vertices: Int,
        stepDeg: Int,
        outerR: Float,
        innerR: Float,
    ) {
        for (i in 0 until vertices) {
            val angle = Math.toRadians((i * stepDeg - 90).toDouble())
            val dist = if (i % 2 == 0) outerR else innerR
            val px = cx + (dist * cos(angle)).toFloat()
            val py = cy + (dist * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
    }

    private fun renderZodiacCoin(symbol: String, sizePx: Int): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val cx = sizePx / 2f
        val cy = sizePx * 0.56f
        val r = sizePx * 0.37f

        val loopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.035f
            color = 0xFFD4A23E.toInt()
        }
        c.drawCircle(cx, sizePx * 0.11f, sizePx * 0.055f, loopPaint)

        val coinBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - r, cy - r, cx + r, cy + r,
                0xFFF6D97C.toInt(), 0xFFA67315.toInt(), Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(cx, cy, r, coinBg)

        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0E4B30.toInt() }
        c.drawCircle(cx, cy, r * 0.78f, innerPaint)

        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.02f
            color = 0xFFFFE599.toInt()
        }
        c.drawCircle(cx, cy, r * 0.78f, rim)

        val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF7D560.toInt()
            textSize = sizePx * 0.32f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val fm = txtPaint.fontMetrics
        c.drawText(symbol, cx, cy - (fm.ascent + fm.descent) / 2f, txtPaint)
        return out
    }

    private fun removeWhiteBorder(src: Bitmap): Bitmap {
        val safe = toSoftwareBitmap(src) ?: return src
        val cornerAlpha = (safe.getPixel(0, 0) ushr 24) and 0xFF
        val bg = safe.getPixel(0, 0)
        val bgR = (bg shr 16) and 0xFF
        val bgG = (bg shr 8) and 0xFF
        val bgB = bg and 0xFF
        val hasOpaqueWhiteCorner = cornerAlpha == 255 && bgR >= 225 && bgG >= 225 && bgB >= 225
        if (!hasOpaqueWhiteCorner) return safe

        val w = safe.width
        val h = safe.height
        val pixels = IntArray(w * h)
        safe.getPixels(pixels, 0, w, 0, 0, w, h)
        val visited = BooleanArray(w * h)
        floodFillBorder(pixels, visited, w, h, bgR, bgG, bgB)
        return finishAlphaCrop(pixels, visited, w, h, bgR, bgG, bgB)
    }

    private fun toSoftwareBitmap(src: Bitmap): Bitmap? {
        if (src.width <= 0 || src.height <= 0) return null
        val isHardware = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
            src.config == Bitmap.Config.HARDWARE
        return if (isHardware) src.copy(Bitmap.Config.ARGB_8888, false) else src
    }

    private fun floodFillBorder(
        pixels: IntArray,
        visited: BooleanArray,
        w: Int,
        h: Int,
        bgR: Int,
        bgG: Int,
        bgB: Int,
    ) {
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0
        fun enqueue(idx: Int) {
            if (!visited[idx] && colorDist(pixels[idx], bgR, bgG, bgB) <= BG_CUTOFF) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }
        for (x in 0 until w) {
            enqueue(x)
            enqueue((h - 1) * w + x)
        }
        for (y in 0 until h) {
            enqueue(y * w)
            enqueue(y * w + w - 1)
        }
        while (head < tail) {
            val idx = queue[head++]
            val x = idx % w
            val y = idx / w
            if (x > 0) enqueue(idx - 1)
            if (x + 1 < w) enqueue(idx + 1)
            if (y > 0) enqueue(idx - w)
            if (y + 1 < h) enqueue(idx + w)
        }
    }

    private fun finishAlphaCrop(
        pixels: IntArray,
        visited: BooleanArray,
        w: Int,
        h: Int,
        bgR: Int,
        bgG: Int,
        bgB: Int,
    ): Bitmap {
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        for (idx in pixels.indices) {
            if (visited[idx]) {
                pixels[idx] = 0
                continue
            }
            val dist = colorDist(pixels[idx], bgR, bgG, bgB)
            val edge = dist <= BG_CUTOFF * 2 && hasTransparentEdge(visited, idx, w, h)
            val alpha = if (edge) ((dist - BG_CUTOFF).coerceAtLeast(0) * 255 / BG_CUTOFF).coerceIn(0, 255) else 255
            pixels[idx] = (alpha shl 24) or (pixels[idx] and 0x00FFFFFF)
            if (alpha > 0) {
                minX = min(minX, idx % w)
                maxX = max(maxX, idx % w)
                minY = min(minY, idx / w)
                maxY = max(maxY, idx / w)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
        if (maxX < minX || maxY < minY) return out
        return Bitmap.createBitmap(out, minX, minY, maxX - minX + 1, maxY - minY + 1).also {
            if (it !== out) out.recycle()
        }
    }

    private fun hasTransparentEdge(visited: BooleanArray, idx: Int, w: Int, h: Int): Boolean {
        val x = idx % w
        val y = idx / w
        return (x > 0 && visited[idx - 1]) || (x + 1 < w && visited[idx + 1]) ||
            (y > 0 && visited[idx - w]) || (y + 1 < h && visited[idx + w])
    }

    private fun colorDist(px: Int, r0: Int, g0: Int, b0: Int): Int {
        val r = (px shr 16) and 0xFF
        val g = (px shr 8) and 0xFF
        val b = px and 0xFF
        return max(abs(r - r0), max(abs(g - g0), abs(b - b0)))
    }
}
