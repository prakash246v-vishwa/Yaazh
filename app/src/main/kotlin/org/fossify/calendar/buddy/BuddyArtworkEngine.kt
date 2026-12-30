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
        if (buddy.isCustom && buddy.skinKind == BuddyCustomSkinKind.FACE_SWAP_ROBOT) {
            return loadFaceSwapBuddyFrames(ctx, buddy, sizePx)
        }
        if (buddy.isCustom) return loadCustomBuddyFrames(buddy, sizePx)
        val outfitId = BuddyStorage.buddyOutfitId(ctx, buddy.id)
        val outfit = buddy.outfits.firstOrNull { it.id == outfitId } ?: buddy.outfits.firstOrNull()
        val userTint = BuddyStorage.buddyDressColor(ctx, buddy.id)
        val tint = if (userTint != 0) userTint else (outfit?.colorTint ?: 0)
        if (outfit != null && outfit.spriteSheetRes != 0) {
            return if (outfit.isGrid3x2) {
                sliceResourceSheet3x2(ctx, "${buddy.id}_s3x2_${outfit.id}", outfit, tint, sizePx)
            } else {
                sliceResourceSheet2x2(
                    ctx, "${buddy.id}_sheet_${outfit.id}", outfit.spriteSheetRes,
                    outfit.mirrorWalk2, tint, sizePx
                )
            }
        }
        return loadLegacyBuddyStageFrames(ctx, buddy, outfit, tint, sizePx)
    }

    private fun loadFaceSwapBuddyFrames(
        ctx: Context,
        buddy: BuddyProfile,
        sizePx: Int,
    ): BuddyStageFrames {
        val host = BuddyCatalog.builtInBuddies.firstOrNull { it.id == buddy.hostBuddyId }
            ?: BuddyCatalog.builtInBuddies.first { it.id == "aqua_girl" }
        val outfit = host.outfits.firstOrNull { it.id == buddy.faceOutfitId } ?: host.outfits.first()
        val base = sliceResourceSheet3x2(ctx, "${host.id}_s3x2_${outfit.id}", outfit, buddy.faceDressColor, sizePx)
        val faceBmp = loadBuddyVariantFile(
            "${buddy.id}_face", buddy.customIdleFile, CharmFrameStyle.NONE_CUTOUT, sizePx
        )?.let { BuddyVideoFrameExtractor.createCircularFaceCutout(it) }
        return base.copy(faceCutout = faceBmp)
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
        return BuddyVideoFrameExtractor.loadCustomBuddyFrames(buddy, sizePx) { tag, file, frame, px ->
            loadBuddyVariantFile(tag, file, frame, px)
        }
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

    private fun sliceResourceSheet3x2(
        ctx: Context,
        tag: String,
        outfit: BuddyOutfit,
        tintColor: Int,
        sizePx: Int,
    ): BuddyStageFrames {
        val raw = BitmapFactory.decodeResource(ctx.resources, outfit.spriteSheetRes) ?: return BuddyStageFrames()
        return sliceBitmapSheet3x2(tag, raw, outfit.flipTopCol3, tintColor, sizePx).also {
            if (!raw.isRecycled) raw.recycle()
        }
    }

    fun sliceBitmapSheetAuto(
        tag: String,
        sheet: Bitmap,
        mirrorWalk2: Boolean,
        tintColor: Int,
        sizePx: Int,
    ): BuddyStageFrames {
        return if (sheet.width > sheet.height * 1.25f) {
            sliceBitmapSheet3x2(tag, sheet, mirrorWalk2, tintColor, sizePx)
        } else {
            sliceBitmapSheet2x2(tag, sheet, mirrorWalk2, tintColor, sizePx)
        }
    }

    fun sliceBitmapSheet3x2(
        tag: String,
        raw: Bitmap,
        flipTopCol3: Boolean,
        tintColor: Int,
        sizePx: Int,
    ): BuddyStageFrames {
        val keyBase = "${tag}_3x2_${flipTopCol3}_${tintColor}_$sizePx"
        val cached = Array(6) { idx -> cache.get("${keyBase}_$idx") }
        if (cached.all { it != null }) {
            return framesFromSixCells(cached.filterNotNull())
        }
        val cw = raw.width / 3
        val ch = raw.height / 2
        val boxes = (0..5).map { idx ->
            val col = idx % 3
            val row = idx / 3
            Rect(col * cw, row * ch, if (col == 2) raw.width else (col + 1) * cw, if (row == 1) raw.height else ch)
        }
        val processed = boxes.mapIndexed { idx, box ->
            sliceAndProcessCell(tag, raw, idx, box, flipTopCol3 && idx == 2, tintColor, sizePx, keyBase)
        }
        return framesFromSixCells(processed)
    }

    private fun framesFromSixCells(cells: List<Bitmap>): BuddyStageFrames {
        val w1 = cells.getOrNull(0)
        val w2 = cells.getOrNull(1)
        val w3 = cells.getOrNull(2)
        val stand = cells.getOrNull(3) ?: w1
        val offer = cells.getOrNull(4) ?: stand
        val happy = cells.getOrNull(5) ?: stand
        val walkSeq = listOfNotNull(w1, w2, w3, w2)
        return BuddyStageFrames(
            walk1 = w1,
            walk2 = w2 ?: w1,
            stand = stand,
            happy = happy,
            offerProp = offer,
            walkFrames = walkSeq
        )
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
            tag.contains("murugar") -> 1
            else -> 0
        }
        val pxHsv = FloatArray(3)

        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a >= 24 && inGarmentRegion(mode, i % w, i / w, w, h)) {
                pixels[i] = recolorClothPixel(px, a, mode, pxHsv, targetHsv)
            }
        }
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun inGarmentRegion(mode: Int, x: Int, y: Int, w: Int, h: Int): Boolean {
        return when (mode) {
            1 -> x <= w * 0.62f && y >= h * 0.36f
            else -> true
        }
    }

    private fun recolorClothPixel(px: Int, a: Int, mode: Int, pxHsv: FloatArray, targetHsv: FloatArray): Int {
        Color.colorToHSV(px, pxHsv)
        val maxHue = if (mode == 1) 168f else 192f
        val isGreenCloth = pxHsv[0] in 82f..maxHue && pxHsv[1] >= 0.14f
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

    fun removeWhiteBorderPublic(src: Bitmap): Bitmap = BuddyVideoFrameExtractor.removeWhiteBorderCutout(src)

    private fun removeWhiteBorder(src: Bitmap): Bitmap = BuddyVideoFrameExtractor.removeWhiteBorderCutout(src)
}
