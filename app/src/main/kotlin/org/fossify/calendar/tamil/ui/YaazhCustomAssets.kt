package org.fossify.calendar.tamil.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max

/**
 * Stores and decodes user-selected custom visual assets (banners, wallpaper, crest, category icons)
 * inside app-private storage so assets remain readable across Android 16 restarts without fragile URI grants.
 */
object YaazhCustomAssets {
    const val SLOT_MONTH_BANNER = "month_banner"
    const val SLOT_DAY_BANNER = "day_banner"
    const val SLOT_MORE_BANNER = "more_banner"
    const val SLOT_WALLPAPER = "app_wallpaper"
    const val SLOT_BRAND_CREST = "brand_crest"

    private const val ASSETS_DIR = "yaazh_custom_assets"
    private const val MAX_CACHE_BYTES = 16 * 1024 * 1024
    private const val BANNER_MAX_PX = 1280
    private const val ICON_MAX_PX = 256
    private const val PNG_QUALITY = 92

    private val assetRevision = AtomicLong(0L)

    private val bitmapCache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun getAssetStamp(context: Context): Long {
        val dir = File(context.filesDir, ASSETS_DIR)
        val fileMod = dir.listFiles()?.sumOf { it.lastModified() } ?: 0L
        return fileMod + assetRevision.get()
    }

    fun categorySlot(typeId: String): String = "cat_$typeId"

    fun assetFile(context: Context, slotKey: String): File {
        val dir = File(context.filesDir, ASSETS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$slotKey.png")
    }

    fun hasCustomAsset(context: Context, slotKey: String): Boolean {
        val file = assetFile(context, slotKey)
        return file.exists() && file.length() > 0L
    }

    fun importFromUri(context: Context, uri: Uri, slotKey: String, isIcon: Boolean = false): Boolean {
        val maxDim = if (isIcon) ICON_MAX_PX else BANNER_MAX_PX
        val decoded = decodeBounded(context, uri, maxDim) ?: return false
        val scaled = scaleDownIfNeeded(decoded, maxDim)
        return try {
            val dest = assetFile(context, slotKey)
            FileOutputStream(dest).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, out)
            }
            if (scaled !== decoded) decoded.recycle()
            scaled.recycle()
            evictCacheFor(slotKey)
            assetRevision.incrementAndGet()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun clearAsset(context: Context, slotKey: String) {
        assetFile(context, slotKey).delete()
        evictCacheFor(slotKey)
        assetRevision.incrementAndGet()
    }

    fun loadBitmap(context: Context, slotKey: String, maxDimPx: Int): Bitmap? {
        val file = assetFile(context, slotKey)
        if (!file.exists() || file.length() <= 0L) return null
        val cacheKey = "${slotKey}_$maxDimPx"
        bitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return it }
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > maxDimPx * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
            val out = scaleDownIfNeeded(raw, maxDimPx)
            if (out !== raw) raw.recycle()
            bitmapCache.put(cacheKey, out)
            out
        } catch (_: Exception) {
            null
        }
    }

    private fun evictCacheFor(slotKey: String) {
        val prefix = "${slotKey}_"
        bitmapCache.snapshot().keys
            .filter { it.startsWith(prefix) }
            .forEach { bitmapCache.remove(it) }
    }

    private fun decodeBounded(context: Context, uri: Uri, maxDimPx: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > maxDimPx * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDimPx: Int): Bitmap {
        val largest = max(src.width, src.height)
        if (largest <= maxDimPx || largest <= 0) return src
        val ratio = maxDimPx.toFloat() / largest.toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }
}
