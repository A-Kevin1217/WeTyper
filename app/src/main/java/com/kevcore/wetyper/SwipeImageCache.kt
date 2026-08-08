package com.kevcore.wetyper

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import com.xposed.wetypehook.xposed.Log
import java.io.File
import java.util.Locale

object SwipeImageCache {
    enum class ImageType { PNG, JPEG, STATIC_WEBP, ANIMATED_WEBP, GIF, SVG, UNSUPPORTED }

    data class Request(
        val keyId: String,
        val up: Boolean,
        val path: String,
        val declaredType: String,
        val targetWidth: Int,
        val targetHeight: Int
    )

    data class Result(
        val drawable: Drawable,
        val type: ImageType,
        val animated: Boolean,
        val cacheKey: String
    )

    private const val MAX_CACHE_BYTES = 8 * 1024 * 1024

    private val cache = object : LruCache<String, Result>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Result): Int {
            val drawable = value.drawable
            val bitmap = (drawable as? BitmapDrawable)?.bitmap
            return bitmap?.allocationByteCount ?: (value.drawable.intrinsicWidth.coerceAtLeast(1) *
                value.drawable.intrinsicHeight.coerceAtLeast(1) * 4).coerceAtMost(512 * 1024)
        }

        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Result, newValue: Result?) {
            if (newValue == null) stop(oldValue.drawable)
        }
    }

    fun getOrDecode(context: Context?, request: Request): Result? {
        if (context == null || request.path.isBlank() || request.targetWidth <= 0 || request.targetHeight <= 0) return null
        val file = File(request.path)
        val mtime = runCatching { file.lastModified() }.getOrDefault(0L)
        if (!file.isFile || mtime <= 0L) return null
        val type = resolveType(request.path, request.declaredType)
        if (type == ImageType.UNSUPPORTED || type == ImageType.SVG) return null
        val key = listOf(file.absolutePath, mtime, request.targetWidth, request.targetHeight, type.name).joinToString("|")
        cache.get(key)?.let { return it }
        return synchronized(cache) {
            cache.get(key) ?: decode(context, file, type, request.targetWidth, request.targetHeight, key)?.also {
                cache.put(key, it)
            }
        }
    }

    fun clear() = synchronized(cache) { cache.evictAll() }

    fun stopAllAnimated() = synchronized(cache) {
        cache.snapshot().values.forEach { if (it.animated) stop(it.drawable) }
    }

    fun start(drawable: Drawable) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && drawable is AnimatedImageDrawable) {
            drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            drawable.start()
        }
    }

    fun stop(drawable: Drawable) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && drawable is AnimatedImageDrawable) {
            drawable.stop()
        }
    }

    fun resolveType(path: String, declaredType: String?): ImageType {
        val declared = declaredType.orEmpty().trim().lowercase(Locale.ROOT)
        val lower = path.lowercase(Locale.ROOT)
        return when {
            declared in setOf("png", "image/png") || lower.endsWith(".png") -> ImageType.PNG
            declared in setOf("jpg", "jpeg", "image/jpeg") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> ImageType.JPEG
            declared in setOf("gif", "image/gif") || lower.endsWith(".gif") -> ImageType.GIF
            declared in setOf("webp", "static_webp", "image/webp") || lower.endsWith(".webp") -> ImageType.STATIC_WEBP
            declared in setOf("animated_webp", "webp_animated") -> ImageType.ANIMATED_WEBP
            declared in setOf("svg", "image/svg+xml") || lower.endsWith(".svg") -> ImageType.SVG
            else -> ImageType.UNSUPPORTED
        }
    }

    private fun decode(context: Context, file: File, type: ImageType, targetWidth: Int, targetHeight: Int, key: String): Result? =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && type in setOf(ImageType.GIF, ImageType.ANIMATED_WEBP, ImageType.STATIC_WEBP)) {
                val source = ImageDecoder.createSource(file)
                val drawable = ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                    val srcW = info.size.width.coerceAtLeast(1)
                    val srcH = info.size.height.coerceAtLeast(1)
                    val scale = minOf(targetWidth.toFloat() / srcW, targetHeight.toFloat() / srcH).coerceAtMost(1f)
                    decoder.setTargetSize((srcW * scale).toInt().coerceAtLeast(1), (srcH * scale).toInt().coerceAtLeast(1))
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
                val animated = drawable is AnimatedImageDrawable
                if (animated) (drawable as AnimatedImageDrawable).repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                Result(drawable, if (animated && type == ImageType.STATIC_WEBP) ImageType.ANIMATED_WEBP else type, animated, key)
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val sample = computeSampleSize(bounds.outWidth, bounds.outHeight, targetWidth, targetHeight)
                val bitmap = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
                    ?: return@runCatching null
                Result(BitmapDrawable(context.resources, bitmap), type, false, key)
            }
        }.onFailure { Log.e("Failed: Swipe image decode path=${file.name} type=$type error=${it.message}") }.getOrNull()

    private fun computeSampleSize(width: Int, height: Int, targetWidth: Int, targetHeight: Int): Int {
        var sample = 1
        var halfW = width / 2
        var halfH = height / 2
        while (halfW / sample >= targetWidth && halfH / sample >= targetHeight) sample *= 2
        return sample.coerceAtLeast(1)
    }
}
