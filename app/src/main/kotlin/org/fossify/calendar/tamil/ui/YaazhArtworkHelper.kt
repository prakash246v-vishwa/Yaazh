package org.fossify.calendar.tamil.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.util.LruCache
import android.view.View
import android.widget.ImageView
import org.fossify.calendar.R
import org.fossify.calendar.extensions.config
import org.fossify.calendar.helpers.ICON_STYLE_HALO
import org.fossify.calendar.helpers.ICON_STYLE_ORIGINAL
import org.fossify.calendar.helpers.ICON_STYLE_SOFT_PILL
import org.fossify.calendar.helpers.ICON_STYLE_TINT_ACCENT
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private const val MAX_CACHE_BYTES = 12 * 1024 * 1024
private const val BG_DIST_CUTOFF = 36
private const val FEATHER_MAX_ALPHA = 255
private const val FADE_TOP_RATIO = 0.22f
private const val DEFAULT_ICON_PX = 180
private const val DEFAULT_CREST_PX = 520
private const val DEFAULT_BANNER_PX = 900
private const val DEFAULT_WALLPAPER_PX = 1280
private const val MIN_DIM_PERCENT = 10
private const val MAX_DIM_PERCENT = 90
private const val FULL_PERCENT = 100f
private const val PILL_CORNER_DP = 10f
private const val ALPHA_CHANNEL_SHIFT = 24
private const val RED_CHANNEL_SHIFT = 16
private const val GREEN_CHANNEL_SHIFT = 8
private const val BYTE_MASK = 0xFF
private const val RGB_MASK = 0x00FFFFFF
private const val COLOR_CREAM_R = 250
private const val COLOR_CREAM_G = 244
private const val COLOR_CREAM_B = 230
private const val DARK_HALO_ALPHA = 46
private const val DARK_RIM_ALPHA = 44
private const val DARK_GOLD_R = 212
private const val DARK_GOLD_G = 175
private const val DARK_GOLD_B = 55
private const val DARK_HALO_PAD_DP = 3f

@Suppress("TooManyFunctions")
internal object YaazhArtworkHelper {
    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun applyCrest(imageView: ImageView, resId: Int) {
        val customBmp = YaazhCustomAssets.loadBitmap(
            imageView.context,
            YaazhCustomAssets.SLOT_BRAND_CREST,
            DEFAULT_CREST_PX
        )
        if (customBmp != null) {
            imageView.setImageBitmap(customBmp)
            return
        }
        val bmp = getOrCreateCutout(imageView.context, resId, DEFAULT_CREST_PX, cropToContent = true)
        if (bmp != null) {
            imageView.setImageBitmap(bmp)
        }
    }

    fun getOccasionBitmap(context: Context, resId: Int): Bitmap? {
        return getOrCreateCutout(context, resId, DEFAULT_ICON_PX, cropToContent = true)
    }

    fun getPersonalEventBitmap(
        context: Context,
        typeId: String,
        title: String,
        fallbackResId: Int,
    ): Bitmap? {
        if (typeId.isNotBlank()) {
            YaazhCustomAssets.loadBitmap(context, YaazhCustomAssets.categorySlot(typeId), DEFAULT_ICON_PX)?.let {
                return it
            }
            val overrideRes = YaazhEventIconPrefs.iconForCategory(context, typeId)
            if (overrideRes != 0) {
                return getOccasionBitmap(context, overrideRes)
            }
        }
        val titleRes = YaazhEventIconPrefs.iconForTitle(context, title)
        if (titleRes != 0) {
            return getOccasionBitmap(context, titleRes)
        }
        return getOccasionBitmap(context, fallbackResId)
    }

    fun applyPersonalCategoryArtwork(
        imageView: ImageView,
        typeId: String,
        title: String,
        fallbackResId: Int,
        isDarkTheme: Boolean = YaazhThemeHelper.getPalette(imageView.context).isDark,
    ) {
        val ctx = imageView.context
        if (typeId.isNotBlank()) {
            val customBmp = YaazhCustomAssets.loadBitmap(ctx, YaazhCustomAssets.categorySlot(typeId), DEFAULT_ICON_PX)
            if (customBmp != null) {
                imageView.clearColorFilter()
                imageView.setImageBitmap(customBmp)
                applyIconContainerStyle(imageView, isDarkTheme)
                return
            }
            val overrideRes = YaazhEventIconPrefs.iconForCategory(ctx, typeId)
            if (overrideRes != 0) {
                applyOccasionArtwork(imageView, overrideRes, isDarkTheme)
                return
            }
        }
        val titleRes = YaazhEventIconPrefs.iconForTitle(ctx, title)
        val resolvedRes = if (titleRes != 0) titleRes else fallbackResId
        applyOccasionArtwork(imageView, resolvedRes, isDarkTheme)
    }

    fun applyCutoutIcon(imageView: ImageView, resId: Int, targetMaxPx: Int = DEFAULT_ICON_PX) {
        val safeId = if (isValidDrawable(imageView.context, resId)) resId else R.drawable.art_yaazh_bell
        val bmp = runCatching {
            getOrCreateCutout(imageView.context, safeId, targetMaxPx, cropToContent = true)
        }.getOrNull()
        if (bmp != null) {
            imageView.setImageBitmap(bmp)
        } else {
            runCatching { imageView.setImageResource(safeId) }
        }
    }

    private fun isValidDrawable(context: Context, resId: Int): Boolean {
        if (resId == 0) return false
        return runCatching {
            context.resources.getResourceTypeName(resId) == "drawable"
        }.getOrDefault(false)
    }

    fun applyOccasionArtwork(
        imageView: ImageView,
        resId: Int,
        isDarkTheme: Boolean = YaazhThemeHelper.getPalette(imageView.context).isDark,
    ) {
        applyCutoutIcon(imageView, resId)
        applyIconContainerStyle(imageView, isDarkTheme)
    }

    private fun applyIconContainerStyle(imageView: ImageView, isDarkTheme: Boolean) {
        val ctx = imageView.context
        val style = ctx.config.yaazhIconStyle
        val palette = YaazhThemeHelper.getPalette(ctx)
        if (style == ICON_STYLE_TINT_ACCENT) {
            imageView.setColorFilter(palette.accentColor)
        } else {
            imageView.clearColorFilter()
        }
        val showHalo = when (style) {
            ICON_STYLE_ORIGINAL -> false
            ICON_STYLE_HALO -> true
            ICON_STYLE_SOFT_PILL -> true
            else -> isDarkTheme
        }
        val padPx = if (showHalo) {
            (DARK_HALO_PAD_DP * imageView.resources.displayMetrics.density).toInt()
        } else {
            0
        }
        imageView.setPadding(padPx, padPx, padPx, padPx)
        imageView.background = when {
            style == ICON_STYLE_SOFT_PILL -> GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = PILL_CORNER_DP * imageView.resources.displayMetrics.density
                setColor(palette.elevatedCardColor)
                setStroke(1, palette.borderColor)
            }
            showHalo -> GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(DARK_HALO_ALPHA, COLOR_CREAM_R, COLOR_CREAM_G, COLOR_CREAM_B))
                setStroke(1, Color.argb(DARK_RIM_ALPHA, DARK_GOLD_R, DARK_GOLD_G, DARK_GOLD_B))
            }
            else -> null
        }
    }

    fun applyWallpaperBackground(view: View, palette: YaazhThemeHelper.HeritagePalette) {
        val ctx = view.context
        val bmp = YaazhCustomAssets.loadBitmap(ctx, YaazhCustomAssets.SLOT_WALLPAPER, DEFAULT_WALLPAPER_PX)
        if (bmp == null) {
            view.setBackgroundColor(palette.backgroundColor)
            return
        }
        val dimAlpha = ((ctx.config.wallpaperDimPercent.coerceIn(MIN_DIM_PERCENT, MAX_DIM_PERCENT) / FULL_PERCENT) *
            FEATHER_MAX_ALPHA).toInt()
        val overlayColor = Color.argb(
            dimAlpha,
            Color.red(palette.backgroundColor),
            Color.green(palette.backgroundColor),
            Color.blue(palette.backgroundColor)
        )
        val drawable = BitmapDrawable(ctx.resources, bmp).apply {
            setColorFilter(overlayColor, android.graphics.PorterDuff.Mode.SRC_OVER)
        }
        view.background = drawable
    }

    fun applyBannerBackground(
        view: View,
        resId: Int,
        topCornerDp: Float = 0f,
        bottomCornerDp: Float = 0f,
        fadeTopToCream: Boolean = false,
        targetWidthPx: Int = DEFAULT_BANNER_PX,
        customSlot: String? = null,
    ) {
        val ctx = view.context
        if (customSlot != null && YaazhCustomAssets.hasCustomAsset(ctx, customSlot)) {
            val stamp = YaazhCustomAssets.assetFile(ctx, customSlot).lastModified()
            val key = "custom_${customSlot}_${stamp}_${topCornerDp}_${bottomCornerDp}_$targetWidthPx"
            val customBmp = cache.get(key) ?: YaazhCustomAssets.loadBitmap(ctx, customSlot, targetWidthPx)?.let { src ->
                buildRoundedBitmapFromSource(ctx, src, topCornerDp, bottomCornerDp, fadeTopToCream = false)
            }?.also { cache.put(key, it) }
            if (customBmp != null) {
                view.background = BitmapDrawable(ctx.resources, customBmp)
                return
            }
        }
        val key = "banner_${resId}_${topCornerDp}_${bottomCornerDp}_${fadeTopToCream}_$targetWidthPx"
        val bmp = cache.get(key) ?: buildRoundedBanner(
            ctx = ctx,
            resId = resId,
            topCornerDp = topCornerDp,
            bottomCornerDp = bottomCornerDp,
            fadeTopToCream = fadeTopToCream,
            targetWidthPx = targetWidthPx
        )?.also { cache.put(key, it) }

        if (bmp != null) {
            view.background = BitmapDrawable(ctx.resources, bmp)
        }
    }

    private fun getOrCreateCutout(
        context: Context,
        resId: Int,
        targetMaxPx: Int,
        cropToContent: Boolean,
    ): Bitmap? {
        val key = "cutout_${resId}_${targetMaxPx}_$cropToContent"
        cache.get(key)?.let { return it }
        val decoded = decodeSampled(context, resId, targetMaxPx) ?: return null
        val cutout = runCatching {
            ArtworkCutoutProcessor.removeBorderBackground(decoded, cropToContent)
        }.getOrDefault(decoded)
        if (cutout !== decoded && !decoded.isRecycled) {
            decoded.recycle()
        }
        cache.put(key, cutout)
        return cutout
    }

    private fun buildRoundedBanner(
        ctx: Context,
        resId: Int,
        topCornerDp: Float,
        bottomCornerDp: Float,
        fadeTopToCream: Boolean,
        targetWidthPx: Int,
    ): Bitmap? {
        val src = decodeSampled(ctx, resId, targetWidthPx) ?: return null
        val out = buildRoundedBitmapFromSource(ctx, src, topCornerDp, bottomCornerDp, fadeTopToCream)
        src.recycle()
        return out
    }

    private fun buildRoundedBitmapFromSource(
        ctx: Context,
        src: Bitmap,
        topCornerDp: Float,
        bottomCornerDp: Float,
        fadeTopToCream: Boolean,
    ): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val density = ctx.resources.displayMetrics.density
        val topR = topCornerDp * density
        val botR = bottomCornerDp * density
        val radii = floatArrayOf(topR, topR, topR, topR, botR, botR, botR, botR)
        val path = Path().apply {
            addRoundRect(RectF(0f, 0f, src.width.toFloat(), src.height.toFloat()), radii, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(path)
        canvas.drawBitmap(src, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        if (fadeTopToCream) {
            val fadeH = src.height * FADE_TOP_RATIO
            val creamSolid = Color.rgb(COLOR_CREAM_R, COLOR_CREAM_G, COLOR_CREAM_B)
            val creamZero = Color.argb(0, COLOR_CREAM_R, COLOR_CREAM_G, COLOR_CREAM_B)
            val fadePaint = Paint().apply {
                shader = LinearGradient(0f, 0f, 0f, fadeH, creamSolid, creamZero, Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, src.width.toFloat(), fadeH, fadePaint)
        }
        canvas.restore()
        return out
    }

    private fun decodeSampled(context: Context, resId: Int, targetMaxPx: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, boundsOpts)
        var sample = 1
        val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
        while (maxDim / (sample * 2) >= targetMaxPx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeResource(context.resources, resId, opts)
    }
}

private object ArtworkCutoutProcessor {
    fun removeBorderBackground(src: Bitmap, cropToContent: Boolean): Bitmap {
        if (src.width <= 0 || src.height <= 0 || src.isRecycled) return src
        val safeSrc = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
            src.config == Bitmap.Config.HARDWARE
        ) {
            src.copy(Bitmap.Config.ARGB_8888, false) ?: return src
        } else {
            src
        }
        val cornerAlpha = (safeSrc.getPixel(0, 0) ushr ALPHA_CHANNEL_SHIFT) and BYTE_MASK
        if (cornerAlpha < FEATHER_MAX_ALPHA) {
            return safeSrc
        }
        val w = safeSrc.width
        val h = safeSrc.height
        val pixels = IntArray(w * h)
        safeSrc.getPixels(pixels, 0, w, 0, 0, w, h)
        if (safeSrc !== src && !safeSrc.isRecycled) {
            safeSrc.recycle()
        }
        val bg = pixels[0]
        val visited = floodFillBorder(pixels, w, h, bg)
        return buildAlphaBitmap(pixels, visited, w, h, bg, cropToContent)
    }

    private fun floodFillBorder(pixels: IntArray, w: Int, h: Int, bg: Int): BooleanArray {
        val bgR = (bg shr RED_CHANNEL_SHIFT) and BYTE_MASK
        val bgG = (bg shr GREEN_CHANNEL_SHIFT) and BYTE_MASK
        val bgB = bg and BYTE_MASK
        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun tryPush(idx: Int) {
            if (!visited[idx] && colorDistance(pixels[idx], bgR, bgG, bgB) <= BG_DIST_CUTOFF) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) {
            tryPush(x)
            tryPush((h - 1) * w + x)
        }
        for (y in 0 until h) {
            tryPush(y * w)
            tryPush(y * w + w - 1)
        }

        while (head < tail) {
            val idx = queue[head++]
            val x = idx % w
            val y = idx / w
            if (x > 0) tryPush(idx - 1)
            if (x + 1 < w) tryPush(idx + 1)
            if (y > 0) tryPush(idx - w)
            if (y + 1 < h) tryPush(idx + w)
        }
        return visited
    }

    private fun buildAlphaBitmap(
        pixels: IntArray,
        visited: BooleanArray,
        w: Int,
        h: Int,
        bg: Int,
        cropToContent: Boolean,
    ): Bitmap {
        val bgR = (bg shr RED_CHANNEL_SHIFT) and BYTE_MASK
        val bgG = (bg shr GREEN_CHANNEL_SHIFT) and BYTE_MASK
        val bgB = bg and BYTE_MASK
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1

        for (idx in pixels.indices) {
            if (visited[idx]) {
                pixels[idx] = 0
                continue
            }
            val dist = colorDistance(pixels[idx], bgR, bgG, bgB)
            val nearEdge = dist <= BG_DIST_CUTOFF * 2 && hasTransparentNeighbor(visited, idx, w, h)
            val alpha = if (nearEdge) {
                ((dist - BG_DIST_CUTOFF).coerceAtLeast(0) * FEATHER_MAX_ALPHA / BG_DIST_CUTOFF)
                    .coerceIn(0, FEATHER_MAX_ALPHA)
            } else {
                FEATHER_MAX_ALPHA
            }
            pixels[idx] = (alpha shl ALPHA_CHANNEL_SHIFT) or (pixels[idx] and RGB_MASK)
            if (alpha > 0) {
                minX = min(minX, idx % w)
                maxX = max(maxX, idx % w)
                minY = min(minY, idx / w)
                maxY = max(maxY, idx / w)
            }
        }

        val outFull = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
        if (!cropToContent || maxX < minX || maxY < minY) {
            return outFull
        }
        val cropped = Bitmap.createBitmap(outFull, minX, minY, maxX - minX + 1, maxY - minY + 1)
        if (cropped !== outFull) {
            outFull.recycle()
        }
        return cropped
    }

    private fun hasTransparentNeighbor(visited: BooleanArray, idx: Int, w: Int, h: Int): Boolean {
        val x = idx % w
        val y = idx / w
        val left = x > 0 && visited[idx - 1]
        val right = x + 1 < w && visited[idx + 1]
        val top = y > 0 && visited[idx - w]
        val bottom = y + 1 < h && visited[idx + w]
        return left || right || top || bottom
    }

    private fun colorDistance(px: Int, bgR: Int, bgG: Int, bgB: Int): Int {
        val r = (px shr RED_CHANNEL_SHIFT) and BYTE_MASK
        val g = (px shr GREEN_CHANNEL_SHIFT) and BYTE_MASK
        val b = px and BYTE_MASK
        return max(abs(r - bgR), max(abs(g - bgG), abs(b - bgB)))
    }
}
