@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * Extracts 24fps animation frame sequences from user MP4/GIF clips, slices Dual-View
 * (Side Walk + Front Talk) skins, and auto-segments Front A-Pose artwork into anatomical rig parts.
 */
@Suppress("TooManyFunctions")
internal object BuddyVideoFrameExtractor {
    private const val TARGET_FRAME_COUNT = 24
    private const val MAX_FRAME_DIM = 220
    private const val BG_CUTOFF = 44

    fun loadCustomBuddyFrames(
        buddy: BuddyProfile,
        sizePx: Int,
        variantLoader: (tag: String, file: String, frame: CharmFrameStyle, px: Int) -> Bitmap?,
    ): BuddyStageFrames {
        val preBuilt = loadCustomVideoOrSheet(buddy, sizePx)
        if (preBuilt != null) return preBuilt
        val stand = variantLoader("${buddy.id}_stand", buddy.customIdleFile, buddy.frameStyle, sizePx)
        return when {
            buddy.skinKind == BuddyCustomSkinKind.FACE_SWAP_ROBOT && stand != null -> {
                val face = createCircularFaceCutout(stand)
                BuddyStageFrames(walk1 = face, walk2 = face, stand = face, happy = face)
            }
            buddy.skinKind == BuddyCustomSkinKind.AUTO_RIG_APOSE && stand != null -> {
                val parts = segmentAPoseParts(stand)
                BuddyStageFrames(walk1 = stand, walk2 = stand, stand = stand, happy = stand, rigParts = parts)
            }
            else -> loadStandardCustomPoses(buddy, stand, sizePx, variantLoader)
        }
    }

    private fun loadCustomVideoOrSheet(buddy: BuddyProfile, sizePx: Int): BuddyStageFrames? {
        val videoSeq = buddy.customVideoFramesDir
            .takeIf { buddy.skinKind == BuddyCustomSkinKind.VIDEO_FRAMES_24FPS && it.isNotBlank() }
            ?.let(::loadSequenceFrames)
            ?.takeIf { it.isNotEmpty() }
        val isSheet = buddy.skinKind == BuddyCustomSkinKind.AUTO_SHEET_2X2 || buddy.isSpriteSheet2x2
        return when {
            videoSeq != null -> BuddyStageFrames(
                walk1 = videoSeq.first(),
                walk2 = videoSeq[videoSeq.size / 2],
                stand = videoSeq.first(),
                happy = videoSeq.last(),
                sequenceFrames = videoSeq
            )
            isSheet -> decodeSheetAndRecycle(buddy.customMoveFile) { raw ->
                BuddyArtworkEngine.sliceBitmapSheetAuto("${buddy.id}_cauto", raw, buddy.mirrorWalk2, 0, sizePx)
            }
            buddy.skinKind == BuddyCustomSkinKind.DUAL_SIDE_FRONT ->
                decodeSheetAndRecycle(buddy.customMoveFile) { raw -> sliceDualViewSheet(raw, sizePx) }
            else -> null
        }
    }

    private inline fun decodeSheetAndRecycle(
        path: String,
        transform: (Bitmap) -> BuddyStageFrames,
    ): BuddyStageFrames? {
        if (path.isBlank()) return null
        val raw = BitmapFactory.decodeFile(path) ?: return null
        return transform(raw).also { if (!raw.isRecycled) raw.recycle() }
    }

    private fun loadStandardCustomPoses(
        buddy: BuddyProfile,
        stand: Bitmap?,
        sizePx: Int,
        variantLoader: (tag: String, file: String, frame: CharmFrameStyle, px: Int) -> Bitmap?,
    ): BuddyStageFrames {
        val walk1 = buddy.customMoveFile.takeIf { it.isNotBlank() }?.let {
            variantLoader("${buddy.id}_m1", it, buddy.frameStyle, sizePx)
        } ?: stand
        val walk2 = buddy.customWalk2File.takeIf { it.isNotBlank() }?.let {
            variantLoader("${buddy.id}_m2", it, buddy.frameStyle, sizePx)
        } ?: walk1
        val happy = buddy.customHappyFile.takeIf { it.isNotBlank() }?.let {
            variantLoader("${buddy.id}_hp", it, buddy.frameStyle, sizePx)
        } ?: stand
        return BuddyStageFrames(walk1 = walk1, walk2 = walk2, stand = stand, happy = happy)
    }

    fun removeWhiteBorderCutout(src: Bitmap): Bitmap {
        val safe = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
            src.config == Bitmap.Config.HARDWARE
        ) {
            src.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            src
        }
        if (safe.width <= 0 || safe.height <= 0) return src
        val bg = safe.getPixel(0, 0)
        if (!isNearWhiteOpaque(bg)) return safe
        val bgR = (bg shr 16) and 0xFF
        val bgG = (bg shr 8) and 0xFF
        val bgB = bg and 0xFF

        val w = safe.width
        val h = safe.height
        val pixels = IntArray(w * h)
        safe.getPixels(pixels, 0, w, 0, 0, w, h)
        val visited = BooleanArray(w * h)
        floodFillBorder(pixels, visited, w, h, bgR, bgG, bgB)
        return finishAlphaCrop(pixels, visited, w, h, bgR, bgG, bgB)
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

    private fun isNearWhiteOpaque(bg: Int): Boolean {
        val alpha = (bg ushr 24) and 0xFF
        val minRgb = minOf((bg shr 16) and 0xFF, minOf((bg shr 8) and 0xFF, bg and 0xFF))
        return alpha == 255 && minRgb >= 225
    }

    private fun hasVisitedNeighbor(visited: BooleanArray, idx: Int, w: Int, h: Int): Boolean {
        val x = idx % w
        val y = idx / w
        val hHit = (x > 0 && visited[idx - 1]) || (x + 1 < w && visited[idx + 1])
        val vHit = (y > 0 && visited[idx - w]) || (y + 1 < h && visited[idx + w])
        return hHit || vHit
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
            val edge = dist <= BG_CUTOFF * 2 && hasVisitedNeighbor(visited, idx, w, h)
            val alpha = if (edge) ((dist - BG_CUTOFF).coerceAtLeast(0) * 255 / BG_CUTOFF).coerceIn(0, 255) else 255
            pixels[idx] = (alpha shl 24) or (pixels[idx] and 0x00FFFFFF)
            if (alpha > 0) {
                val x = idx % w
                val y = idx / w
                minX = minOf(minX, x)
                maxX = maxOf(maxX, x)
                minY = minOf(minY, y)
                maxY = maxOf(maxY, y)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(pixels, 0, w, 0, 0, w, h) }
        if (maxX < minX || maxY < minY) return out
        return Bitmap.createBitmap(out, minX, minY, maxX - minX + 1, maxY - minY + 1).also {
            if (it !== out) out.recycle()
        }
    }

    private fun colorDist(px: Int, r0: Int, g0: Int, b0: Int): Int {
        val r = (px shr 16) and 0xFF
        val g = (px shr 8) and 0xFF
        val b = px and 0xFF
        return maxOf(kotlin.math.abs(r - r0), kotlin.math.abs(g - g0), kotlin.math.abs(b - b0))
    }

    fun extractMediaToFramesDir(ctx: Context, uri: Uri, tagId: String): String? {
        val outDir = File(ctx.filesDir, "buddy_video_frames/$tagId").apply { mkdirs() }
        val mime = ctx.contentResolver.getType(uri).orEmpty().lowercase()
        val count = if (mime.contains("gif")) {
            extractGifFrames(ctx, uri, outDir)
        } else {
            extractVideoFrames(ctx, uri, outDir)
        }
        if (count > 0) return outDir.absolutePath
        runCatching { outDir.deleteRecursively() }
        return null
    }

    private fun extractVideoFrames(ctx: Context, uri: Uri, outDir: File): Int {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(ctx, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(400L) ?: 1800L
            val usableDurUs = durMs.coerceAtMost(5000L) * 1000L
            var saved = 0
            for (i in 0 until TARGET_FRAME_COUNT) {
                val tUs = (i * usableDurUs) / TARGET_FRAME_COUNT
                val raw = retriever.getFrameAtTime(tUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: continue
                saveCleanFrame(raw, outDir, saved)
                if (!raw.isRecycled) raw.recycle()
                saved++
            }
            saved
        } catch (_: Throwable) {
            0
        } finally {
            runCatching { retriever.release() }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractGifFrames(ctx: Context, uri: Uri, outDir: File): Int {
        return try {
            val movie = ctx.contentResolver.openInputStream(uri)?.use { android.graphics.Movie.decodeStream(it) }
                ?: return 0
            val w = movie.width().coerceAtLeast(1)
            val h = movie.height().coerceAtLeast(1)
            val dur = movie.duration().coerceAtLeast(800)
            var saved = 0
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            for (i in 0 until TARGET_FRAME_COUNT) {
                val t = (i * dur) / TARGET_FRAME_COUNT
                movie.setTime(t)
                canvas.drawColor(Color.WHITE)
                movie.draw(canvas, 0f, 0f)
                saveCleanFrame(bmp, outDir, saved)
                saved++
            }
            bmp.recycle()
            saved
        } catch (_: Throwable) {
            0
        }
    }

    private fun saveCleanFrame(raw: Bitmap, outDir: File, index: Int) {
        val scaled = scaleMax(raw, MAX_FRAME_DIM)
        val clean = BuddyArtworkEngine.removeWhiteBorderPublic(scaled)
        if (scaled !== raw && scaled !== clean && !scaled.isRecycled) scaled.recycle()
        val f = File(outDir, "f_%02d.png".format(index))
        FileOutputStream(f).use { clean.compress(Bitmap.CompressFormat.PNG, 92, it) }
        if (!clean.isRecycled) clean.recycle()
    }

    fun loadSequenceFrames(dirPath: String): List<Bitmap> {
        if (dirPath.isBlank()) return emptyList()
        val dir = File(dirPath)
        if (!dir.isDirectory) return emptyList()
        val files = dir.listFiles { f -> f.name.endsWith(".png") }?.sortedBy { it.name } ?: return emptyList()
        return files.mapNotNull { BitmapFactory.decodeFile(it.absolutePath) }
    }

    fun sliceDualViewSheet(sheet: Bitmap, sizePx: Int): BuddyStageFrames {
        val mw = sheet.width / 2
        val sideRaw = Bitmap.createBitmap(sheet, 0, 0, mw, sheet.height)
        val frontRaw = Bitmap.createBitmap(sheet, mw, 0, sheet.width - mw, sheet.height)
        val sideScaled = scaleMax(sideRaw, sizePx)
        val frontScaled = scaleMax(frontRaw, sizePx)
        if (sideRaw !== sideScaled) sideRaw.recycle()
        if (frontRaw !== frontScaled) frontRaw.recycle()
        val walk1 = BuddyArtworkEngine.removeWhiteBorderPublic(sideScaled)
        val stand = BuddyArtworkEngine.removeWhiteBorderPublic(frontScaled)
        val tiltMat = Matrix().apply { postRotate(-4f, walk1.width / 2f, walk1.height.toFloat()) }
        val walk2 = Bitmap.createBitmap(walk1, 0, 0, walk1.width, walk1.height, tiltMat, true)
        return BuddyStageFrames(walk1 = walk1, walk2 = walk2, stand = stand, happy = stand)
    }

    fun segmentAPoseParts(src: Bitmap): BuddyRigParts {
        val bounds = findOpaqueBounds(src)
        val bw = (bounds.width()).coerceAtLeast(12)
        val bh = (bounds.height()).coerceAtLeast(16)
        fun cropFrac(fx0: Float, fy0: Float, fx1: Float, fy1: Float): Bitmap {
            val l = (bounds.left + bw * fx0).toInt().coerceIn(0, src.width - 1)
            val t = (bounds.top + bh * fy0).toInt().coerceIn(0, src.height - 1)
            val r = (bounds.left + bw * fx1).toInt().coerceIn(l + 1, src.width)
            val b = (bounds.top + bh * fy1).toInt().coerceIn(t + 1, src.height)
            return Bitmap.createBitmap(src, l, t, r - l, b - t)
        }
        return BuddyRigParts(
            head = cropFrac(0.24f, 0.0f, 0.76f, 0.31f),
            torso = cropFrac(0.24f, 0.27f, 0.76f, 0.67f),
            leftArm = cropFrac(0.0f, 0.26f, 0.33f, 0.64f),
            rightArm = cropFrac(0.67f, 0.26f, 1.0f, 0.64f),
            leftLeg = cropFrac(0.18f, 0.61f, 0.52f, 1.0f),
            rightLeg = cropFrac(0.48f, 0.61f, 0.82f, 1.0f)
        )
    }

    fun createCircularFaceCutout(src: Bitmap, targetSize: Int = 140): Bitmap {
        val minSide = minOf(src.width, src.height).coerceAtLeast(2)
        val cx = src.width / 2
        val cy = (src.height * 0.42f).toInt().coerceIn(minSide / 4, src.height - minSide / 4)
        val cropSide = (minSide * 0.68f).toInt().coerceAtLeast(16)
        val l = (cx - cropSide / 2).coerceIn(0, (src.width - cropSide).coerceAtLeast(0))
        val t = (cy - cropSide / 2).coerceIn(0, (src.height - cropSide).coerceAtLeast(0))
        val sq = Bitmap.createBitmap(
            src, l, t, cropSide.coerceAtMost(src.width - l), cropSide.coerceAtMost(src.height - t)
        )
        val scaled = Bitmap.createScaledBitmap(sq, targetSize, targetSize, true)
        if (sq !== scaled) sq.recycle()
        val out = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawCircle(targetSize / 2f, targetSize / 2f, targetSize * 0.47f, p)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        c.drawBitmap(scaled, 0f, 0f, p)
        scaled.recycle()
        return out
    }

    private fun findOpaqueBounds(bmp: Bitmap): Rect {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0
        for (idx in px.indices) {
            if (Color.alpha(px[idx]) > 24) {
                val x = idx % w
                val y = idx / w
                if (x < minX) minX = x
                if (y < minY) minY = y
                if (x > maxX) maxX = x
                if (y > maxY) maxY = y
            }
        }
        return if (maxX > minX && maxY > minY) Rect(minX, minY, maxX, maxY) else Rect(0, 0, w, h)
    }

    private fun scaleMax(src: Bitmap, maxDim: Int): Bitmap {
        val m = maxOf(src.width, src.height)
        if (m <= maxDim) return src
        val r = maxDim.toFloat() / m
        return Bitmap.createScaledBitmap(
            src,
            (src.width * r).toInt().coerceAtLeast(1),
            (src.height * r).toInt().coerceAtLeast(1),
            true
        )
    }
}
