@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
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
    private const val CACHE_BYTES = 20 * 1024 * 1024
    private const val BG_CUTOFF = 44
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

    fun loadSpriteRes(ctx: Context, resId: Int, sizePx: Int = MAX_DIM_DEFAULT): Bitmap? {
        val key = "sprite_${resId}_$sizePx"
        cache.get(key)?.let { if (!it.isRecycled) return it }
        val bmp = loadResourceSprite(ctx, resId, sizePx) ?: return null
        cache.put(key, bmp)
        return bmp
    }

    fun loadBuddyBitmap(ctx: Context, buddy: BuddyProfile, sizePx: Int = 320): Bitmap? {
        return loadBuddyStageFrames(ctx, buddy, sizePx).stand
    }

    /** Returns multi-pose stage frames: walk1 / walk2 / stand / happy. */
    fun loadBuddyStageFrames(
        ctx: Context,
        buddy: BuddyProfile,
        sizePx: Int = 340,
    ): BuddyStageFrames {
        if (buddy.isCustom) return loadCustomBuddyFrames(buddy, sizePx)
        val outfitId = BuddyStorage.buddyOutfitId(ctx, buddy.id)
        val outfit = buddy.outfits.firstOrNull { it.id == outfitId } ?: buddy.outfits.firstOrNull()
        val userTint = BuddyStorage.buddyDressColor(ctx, buddy.id)
        val tint = if (userTint != 0) userTint else (outfit?.colorTint ?: 0)
        if (outfit != null && outfit.spriteSheetRes != 0) {
            return sliceResourceSheet2x2(
                ctx, "${buddy.id}_sheet_${outfit.id}", outfit.spriteSheetRes,
                outfit.mirrorWalk2, tint, sizePx
            )
        }
        return loadLegacyBuddyStageFrames(ctx, buddy, outfit, tint, sizePx)
    }

    private fun loadLegacyBuddyStageFrames(
        ctx: Context,
        buddy: BuddyProfile,
        outfit: BuddyOutfit?,
        tint: Int,
        sizePx: Int,
    ): BuddyStageFrames {
        val standRes = outfit?.drawableRes?.takeIf { it != 0 }
            ?: buddy.standDrawableRes.takeIf { it != 0 }
            ?: buddy.drawableRes
        val flyRes = outfit?.flyDrawableRes?.takeIf { it != 0 }
            ?: buddy.flyDrawableRes.takeIf { it != 0 }
            ?: standRes

        val flyBmpRaw = loadBuddyVariantBitmap(
            ctx, "${buddy.id}_fly_${outfit?.id}", "", flyRes, buddy.frameStyle, tint, sizePx
        )
        val flyBmp = if (buddy.id == "murugar" && flyBmpRaw != null) {
            flipHorizontalCached("${buddy.id}_fly_r_${outfit?.id}_$tint", flyBmpRaw, sizePx)
        } else {
            flyBmpRaw
        }
        val flyDownBmp = if (buddy.id == "murugar") {
            loadMurugarFlyDownBitmap(ctx, buddy, sizePx)
        } else {
            flyBmp
        }
        val standBmp = if (standRes == flyRes && tint == 0) {
            flyBmp
        } else {
            loadBuddyVariantBitmap(ctx, "${buddy.id}_stand_${outfit?.id}", "", standRes, buddy.frameStyle, tint, sizePx)
        }
        val autoRig = if (buddy.id != "murugar" && standBmp != null) {
            BuddyVideoFrameExtractor.segmentAPoseParts(standBmp)
        } else {
            null
        }
        return BuddyStageFrames(
            walk1 = flyBmp, walk2 = flyDownBmp, stand = standBmp, happy = standBmp, rigParts = autoRig
        )
    }

    private fun loadCustomBuddyFrames(buddy: BuddyProfile, sizePx: Int): BuddyStageFrames {
        val videoSeq = if (buddy.skinKind == BuddyCustomSkinKind.VIDEO_FRAMES_24FPS &&
            buddy.customVideoFramesDir.isNotBlank()
        ) {
            BuddyVideoFrameExtractor.loadSequenceFrames(buddy.customVideoFramesDir)
        } else {
            emptyList()
        }
        val isSheet = buddy.skinKind == BuddyCustomSkinKind.AUTO_SHEET_2X2 || buddy.isSpriteSheet2x2
        val result: BuddyStageFrames? = when {
            videoSeq.isNotEmpty() -> BuddyStageFrames(
                walk1 = videoSeq.first(),
                walk2 = videoSeq[videoSeq.size / 2],
                stand = videoSeq.first(),
                happy = videoSeq.last(),
                sequenceFrames = videoSeq
            )
            isSheet && buddy.customMoveFile.isNotBlank() ->
                BitmapFactory.decodeFile(buddy.customMoveFile)?.let { raw ->
                    sliceBitmapSheet2x2("${buddy.id}_c2x2", raw, buddy.mirrorWalk2, 0, sizePx).also {
                        if (!raw.isRecycled) raw.recycle()
                    }
                }
            buddy.skinKind == BuddyCustomSkinKind.DUAL_SIDE_FRONT && buddy.customMoveFile.isNotBlank() ->
                BitmapFactory.decodeFile(buddy.customMoveFile)?.let { raw ->
                    BuddyVideoFrameExtractor.sliceDualViewSheet(raw, sizePx).also {
                        if (!raw.isRecycled) raw.recycle()
                    }
                }
            else -> null
        }
        if (result != null) return result

        val stand = loadBuddyVariantFile(
            "${buddy.id}_stand", buddy.customIdleFile, buddy.frameStyle, sizePx
        )
        return when {
            buddy.skinKind == BuddyCustomSkinKind.FACE_SWAP_ROBOT && stand != null -> {
                val face = BuddyVideoFrameExtractor.createCircularFaceCutout(stand)
                BuddyStageFrames(walk1 = face, walk2 = face, stand = face, happy = face)
            }
            buddy.skinKind == BuddyCustomSkinKind.AUTO_RIG_APOSE && stand != null -> {
                val parts = BuddyVideoFrameExtractor.segmentAPoseParts(stand)
                BuddyStageFrames(walk1 = stand, walk2 = stand, stand = stand, happy = stand, rigParts = parts)
            }
            else -> loadStandardCustomPoses(buddy, stand, sizePx)
        }
    }

    private fun loadStandardCustomPoses(buddy: BuddyProfile, stand: Bitmap?, sizePx: Int): BuddyStageFrames {
        val walk1 = if (buddy.customMoveFile.isNotBlank()) {
            loadBuddyVariantFile("${buddy.id}_m1", buddy.customMoveFile, buddy.frameStyle, sizePx)
        } else {
            stand
        }
        val walk2 = if (buddy.customWalk2File.isNotBlank()) {
            loadBuddyVariantFile("${buddy.id}_m2", buddy.customWalk2File, buddy.frameStyle, sizePx)
        } else {
            walk1
        }
        val happy = if (buddy.customHappyFile.isNotBlank()) {
            loadBuddyVariantFile("${buddy.id}_hp", buddy.customHappyFile, buddy.frameStyle, sizePx)
        } else {
            stand
        }
        return BuddyStageFrames(walk1 = walk1, walk2 = walk2, stand = stand, happy = happy)
    }

    private fun loadBuddyVariantFile(
        tag: String,
        customFile: String,
        frame: CharmFrameStyle,
        sizePx: Int,
    ): Bitmap? {
        if (customFile.isBlank()) return null
        val key = "buddy_${tag}_${customFile}_${frame.id}_$sizePx"
        cache.get(key)?.let { if (!it.isRecycled) return it }
        val bmp = loadCustomImage(customFile, frame, sizePx) ?: return null
        cache.put(key, bmp)
        return bmp
    }

    private fun sliceResourceSheet2x2(
        ctx: Context,
        tag: String,
        sheetResId: Int,
        mirrorWalk2: Boolean,
        tintColor: Int,
        sizePx: Int,
    ): BuddyStageFrames {
        val raw = BitmapFactory.decodeResource(ctx.resources, sheetResId) ?: return BuddyStageFrames()
        return sliceBitmapSheet2x2(tag, raw, mirrorWalk2, tintColor, sizePx).also {
            if (!raw.isRecycled) raw.recycle()
        }
    }

    fun sliceBitmapSheet2x2(
        tag: String,
        sheet: Bitmap,
        mirrorWalk2: Boolean,
        tintColor: Int,
        sizePx: Int,
    ): BuddyStageFrames {
        val keyBase = "${tag}_${mirrorWalk2}_${tintColor}_$sizePx"
        val cached = Array(4) { idx -> cache.get("${keyBase}_$idx") }
        if (cached.all { it != null }) {
            return BuddyStageFrames(cached[0], cached[1], cached[2], cached[3])
        }
        val mw = sheet.width / 2
        val mh = sheet.height / 2
        val boxes = listOf(
            Rect(0, 0, mw, mh),
            Rect(mw, 0, sheet.width, mh),
            Rect(0, mh, mw, sheet.height),
            Rect(mw, mh, sheet.width, sheet.height)
        )
        val processed = boxes.mapIndexed { idx, box ->
            sliceAndProcessCell(tag, sheet, idx, box, mirrorWalk2 && idx == 1, tintColor, sizePx, keyBase)
        }
        return BuddyStageFrames(processed[0], processed[1], processed[2], processed[3])
    }

    @Suppress("LongParameterList")
    private fun sliceAndProcessCell(
        tag: String,
        sheet: Bitmap,
        idx: Int,
        box: Rect,
        flipHorizontally: Boolean,
        tintColor: Int,
        sizePx: Int,
        keyBase: String,
    ): Bitmap {
        val sub = Bitmap.createBitmap(sheet, box.left, box.top, box.width(), box.height())
        val oriented = if (flipHorizontally) {
            val m = Matrix().apply { postScale(-1f, 1f, sub.width / 2f, sub.height / 2f) }
            Bitmap.createBitmap(sub, 0, 0, sub.width, sub.height, m, true).also {
                if (it !== sub) sub.recycle()
            }
        } else {
            sub
        }
        val scaled = scaleDownMax(oriented, sizePx)
        if (scaled !== oriented && !oriented.isRecycled) oriented.recycle()
        val cut = removeWhiteBorder(scaled)
        if (cut !== scaled && !scaled.isRecycled) scaled.recycle()
        val tinted = if (tintColor != 0) recolorGarmentHSV("${tag}_q$idx", cut, tintColor) else cut
        cache.put("${keyBase}_$idx", tinted)
        return tinted
    }

    fun loadMurugarFlyDownBitmap(ctx: Context, buddy: BuddyProfile, sizePx: Int = 340): Bitmap? {
        if (buddy.id != "murugar") return null
        val outfitId = BuddyStorage.buddyOutfitId(ctx, buddy.id)
        val outfit = buddy.outfits.firstOrNull { it.id == outfitId } ?: buddy.outfits.firstOrNull()
        val userTint = BuddyStorage.buddyDressColor(ctx, buddy.id)
        val tint = if (userTint != 0) userTint else (outfit?.colorTint ?: 0)
        return loadBuddyVariantBitmap(
            ctx, "murugar_fly_down_${outfit?.id}", "",
            org.fossify.calendar.R.drawable.buddy_art_murugar_fly_down, buddy.frameStyle, tint, sizePx
        )
    }

    private fun flipHorizontalCached(tag: String, src: Bitmap, sizePx: Int): Bitmap {
        val key = "${tag}_flip_$sizePx"
        cache.get(key)?.let { if (!it.isRecycled) return it }
        val m = Matrix().apply { postScale(-1f, 1f, src.width / 2f, src.height / 2f) }
        val flipped = Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
        cache.put(key, flipped)
        return flipped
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
        val out = if (tintColor != 0) recolorGarmentHSV(tag, base, tintColor) else base
        cache.put(key, out)
        return out
    }

    /**
     * Selectively recolors emerald/teal garment regions in HSV while preserving natural
     * warm skin tones, eyes, dark hair, & Murugar's iridescent peacock wings.
     */
    private fun recolorGarmentHSV(tag: String, src: Bitmap, targetColor: Int): Bitmap {
        val w = src.width
        val h = src.height
        val out = src.copy(Bitmap.Config.ARGB_8888, true) ?: return src
        val pixels = IntArray(w * h)
        out.getPixels(pixels, 0, w, 0, 0, w, h)
        val targetHsv = FloatArray(3)
        Color.colorToHSV(targetColor, targetHsv)
        val mode = when {
            tag.startsWith("murugar_stand") -> 1
            tag.startsWith("murugar_fly") -> 2
            else -> 0
        }
        val pxHsv = FloatArray(3)

        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a >= 24 && inGarmentRegion(mode, i % w, i / w, w, h)) {
                pixels[i] = recolorClothPixel(px, a, pxHsv, targetHsv)
            }
        }
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun inGarmentRegion(mode: Int, x: Int, y: Int, w: Int, h: Int): Boolean {
        return when (mode) {
            1 -> x >= w * 0.36f && y >= h * 0.48f
            2 -> x >= w * 0.28f && x <= w * 0.65f && y >= h * 0.40f
            else -> true
        }
    }

    private fun recolorClothPixel(px: Int, a: Int, pxHsv: FloatArray, targetHsv: FloatArray): Int {
        Color.colorToHSV(px, pxHsv)
        val isGreenCloth = pxHsv[0] in 82f..212f && pxHsv[1] >= 0.14f
        if (!isGreenCloth || pxHsv[2] < 0.12f) return px
        pxHsv[0] = targetHsv[0]
        pxHsv[1] = (pxHsv[1] * 0.65f + targetHsv[1] * 0.35f).coerceIn(0.25f, 0.96f)
        val valBoost = if (targetHsv[2] > 0.7f) 1.08f else 0.95f
        pxHsv[2] = (pxHsv[2] * valBoost).coerceIn(0.10f, 1.0f)
        return Color.HSVToColor(a, pxHsv)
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

    fun removeWhiteBorderPublic(src: Bitmap): Bitmap = removeWhiteBorder(src)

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
