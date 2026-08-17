package com.kevcore.wetyper

import android.content.Context
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.util.LruCache
import android.util.Xml
import androidx.core.graphics.PathParser
import com.xposed.wetypehook.xposed.Log
import java.io.File
import java.util.Collections
import java.util.LinkedHashMap
import java.util.LinkedHashSet
import java.util.Locale

object SwipeImageCache {
    enum class ImageType { PNG, JPEG, STATIC_WEBP, ANIMATED_WEBP, GIF, VECTOR_XML, SVG, UNSUPPORTED }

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
    private const val FILE_SNAPSHOT_RECHECK_MS = 2_000L
    private const val MAX_FILE_SNAPSHOTS = 64
    private const val MAX_FAILED_KEYS = 128

    private val failedKeys = Collections.synchronizedSet(LinkedHashSet<String>())
    private val fileSnapshots = Collections.synchronizedMap(LinkedHashMap<String, FileSnapshot>())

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
        val snapshot = fileSnapshot(request.path, request.declaredType) ?: return null
        val key = buildCacheKey(snapshot, request.targetWidth, request.targetHeight)
        if (isKnownFailure(key)) return null
        cache.get(key)?.let { return it }
        return synchronized(cache) {
            cache.get(key) ?: decode(context, snapshot.file, snapshot.type, request.targetWidth, request.targetHeight, key)
                ?.also {
                    clearFailure(key)
                    cache.put(key, it)
                }
                ?: run {
                    rememberFailure(key)
                    null
                }
        }
    }

    fun clear() = synchronized(cache) {
        synchronized(failedKeys) {
            failedKeys.clear()
        }
        synchronized(fileSnapshots) {
            fileSnapshots.clear()
        }
        cache.evictAll()
    }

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
            declared in setOf("xml", "application/xml", "text/xml", "android_vector", "vector_xml") || lower.endsWith(".xml") -> ImageType.VECTOR_XML
            declared in setOf("svg", "image/svg+xml") || lower.endsWith(".svg") -> ImageType.SVG
            else -> ImageType.UNSUPPORTED
        }
    }

    private fun fileSnapshot(path: String, declaredType: String?): FileSnapshot? {
        val now = SystemClock.uptimeMillis()
        val snapshotKey = path + '\u0000' + declaredType.orEmpty()
        synchronized(fileSnapshots) {
            fileSnapshots[snapshotKey]?.let { cached ->
                if (now - cached.checkedAtUptimeMs < FILE_SNAPSHOT_RECHECK_MS) {
                    return if (cached.valid) cached else null
                }
            }
        }

        val file = File(path)
        val mtime = runCatching { file.lastModified() }.getOrDefault(0L)
        val isFile = runCatching { file.isFile }.getOrDefault(false)
        val type = resolveType(path, declaredType)
        val snapshot = FileSnapshot(
            file = file,
            absolutePath = file.absolutePath,
            mtime = mtime,
            isFile = isFile,
            type = type,
            checkedAtUptimeMs = now
        )
        synchronized(fileSnapshots) {
            if (fileSnapshots.size >= MAX_FILE_SNAPSHOTS && !fileSnapshots.containsKey(snapshotKey)) {
                fileSnapshots.keys.iterator().let { if (it.hasNext()) it.next().also { _ -> it.remove() } }
            }
            fileSnapshots[snapshotKey] = snapshot
        }
        return if (snapshot.valid) snapshot else null
    }

    private fun buildCacheKey(snapshot: FileSnapshot, targetWidth: Int, targetHeight: Int): String =
        snapshot.absolutePath + '|' + snapshot.mtime + '|' + targetWidth + 'x' + targetHeight + '|' + snapshot.type.name

    private fun isKnownFailure(key: String): Boolean =
        synchronized(failedKeys) { failedKeys.contains(key) }

    private fun rememberFailure(key: String) {
        synchronized(failedKeys) {
            if (failedKeys.size >= MAX_FAILED_KEYS && !failedKeys.contains(key)) {
                failedKeys.iterator().let { if (it.hasNext()) it.next().also { _ -> it.remove() } }
            }
            failedKeys.add(key)
        }
    }

    private fun clearFailure(key: String) {
        synchronized(failedKeys) {
            failedKeys.remove(key)
        }
    }

    private data class FileSnapshot(
        val file: File,
        val absolutePath: String,
        val mtime: Long,
        val isFile: Boolean,
        val type: ImageType,
        val checkedAtUptimeMs: Long
    ) {
        val valid: Boolean get() = isFile && mtime > 0L && type != ImageType.UNSUPPORTED
    }

    private fun decode(context: Context, file: File, type: ImageType, targetWidth: Int, targetHeight: Int, key: String): Result? =
        runCatching {
            if (type == ImageType.SVG) {
                decodeSvgPathDrawable(file)?.let {
                    return@runCatching Result(it, type, false, key)
                } ?: return@runCatching null
            } else if (type == ImageType.VECTOR_XML) {
                decodeXmlDrawable(context.resources, file)?.let {
                    return@runCatching Result(it, type, false, key)
                } ?: decodeVectorXmlPathDrawable(file)?.let {
                    return@runCatching Result(it, type, false, key)
                } ?: return@runCatching null
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && type in setOf(ImageType.GIF, ImageType.ANIMATED_WEBP, ImageType.STATIC_WEBP)) {
                val source = ImageDecoder.createSource(file)
                val drawable = ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                    val srcW = info.size.width.coerceAtLeast(1)
                    val srcH = info.size.height.coerceAtLeast(1)
                    val scale = minOf(targetWidth.toFloat() / srcW, targetHeight.toFloat() / srcH).coerceAtMost(1f)
                    decoder.setTargetSize((srcW * scale).toInt().coerceAtLeast(1), (srcH * scale).toInt().coerceAtLeast(1))
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
                val animated = drawable is AnimatedImageDrawable
                if (animated) drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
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

    private fun decodeXmlDrawable(resources: Resources, file: File): Drawable? = runCatching {
        file.inputStream().use { input ->
            val parser = Xml.newPullParser()
            parser.setInput(input, null)
            var event = parser.next()
            while (event != org.xmlpull.v1.XmlPullParser.START_TAG &&
                event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT
            ) {
                event = parser.next()
            }
            if (event != org.xmlpull.v1.XmlPullParser.START_TAG) return@runCatching null
            val rootName = parser.name.orEmpty()
            if (rootName != "vector" && rootName != "animated-vector" && rootName != "selector") {
                return@runCatching null
            }
            Drawable.createFromXmlInner(resources, parser, Xml.asAttributeSet(parser), null).mutate()
        }
    }.onFailure {
        Log.e("Failed: Swipe XML drawable decode path=${file.name} error=${it.message}")
    }.getOrNull()

    private fun decodeVectorXmlPathDrawable(file: File): Drawable? = runCatching {
        val text = file.readText(Charsets.UTF_8).take(128 * 1024)
        val vectorTag = Regex("<vector\\b([^>]*)>", RegexOption.IGNORE_CASE).find(text)
            ?: return@runCatching null
        val attrs = vectorTag.groupValues.getOrNull(1).orEmpty()
        fun attr(name: String): String? =
            Regex("""(?:android:)?$name\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(attrs)
                ?.groupValues
                ?.getOrNull(1)
        fun dimension(value: String?, fallback: Float): Float {
            val trimmed = value.orEmpty().trim()
            return Regex("""-?[0-9.]+""").find(trimmed)?.value?.toFloatOrNull()
                ?.takeIf { it > 0f }
                ?: fallback
        }
        val viewport = RectSpec(
            left = 0f,
            top = 0f,
            width = dimension(attr("viewportWidth"), dimension(attr("width"), 24f)),
            height = dimension(attr("viewportHeight"), dimension(attr("height"), 24f))
        )
        val paths = Regex("<path\\b([^>]*)/?>", RegexOption.IGNORE_CASE).findAll(text)
            .mapNotNull { match ->
                val pathAttrs = match.groupValues.getOrNull(1).orEmpty()
                fun pathAttr(name: String): String? =
                    Regex("""(?:android:)?$name\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                        .find(pathAttrs)
                        ?.groupValues
                        ?.getOrNull(1)
                val data = pathAttr("pathData") ?: pathAttr("d") ?: return@mapNotNull null
                val path = PathParser.createPathFromPathData(data)
                SvgPath(path, parseSvgColor(pathAttr("fillColor") ?: pathAttr("fill")))
            }
            .take(64)
            .toList()
        if (paths.isEmpty()) return@runCatching null
        SvgPathDrawable(viewport, paths)
    }.onFailure {
        Log.e("Failed: Swipe vector XML fallback decode path=${file.name} error=${it.message}")
    }.getOrNull()

    private fun decodeSvgPathDrawable(file: File): Drawable? = runCatching {
        val text = file.readText(Charsets.UTF_8).take(128 * 1024)
        val svgTag = Regex("<svg\\b([^>]*)>", RegexOption.IGNORE_CASE).find(text)
            ?: return@runCatching null
        val svgAttrs = svgTag.groupValues.getOrNull(1).orEmpty()
        val viewBox = Regex("""viewBox\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(svgAttrs)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.split(Regex("\\s+|,"))
            ?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.size == 4 }
        val fallbackWidth = Regex("""width\s*=\s*["']([0-9.]+)""", RegexOption.IGNORE_CASE)
            .find(svgAttrs)?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: 24f
        val fallbackHeight = Regex("""height\s*=\s*["']([0-9.]+)""", RegexOption.IGNORE_CASE)
            .find(svgAttrs)?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: fallbackWidth
        val viewport = RectSpec(
            left = viewBox?.get(0) ?: 0f,
            top = viewBox?.get(1) ?: 0f,
            width = viewBox?.get(2)?.takeIf { it > 0f } ?: fallbackWidth.coerceAtLeast(1f),
            height = viewBox?.get(3)?.takeIf { it > 0f } ?: fallbackHeight.coerceAtLeast(1f)
        )
        val paths = Regex("<path\\b([^>]*)/?>", RegexOption.IGNORE_CASE).findAll(text)
            .mapNotNull { match ->
                val attrs = match.groupValues.getOrNull(1).orEmpty()
                val data = Regex("""\bd\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                    .find(attrs)?.groupValues?.getOrNull(1)
                    ?: return@mapNotNull null
                val path = PathParser.createPathFromPathData(data)
                val fillValue = Regex("""\bfill\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                    .find(attrs)?.groupValues?.getOrNull(1)
                SvgPath(path, parseSvgColor(fillValue))
            }
            .take(64)
            .toList()
        if (paths.isEmpty()) return@runCatching null
        SvgPathDrawable(viewport, paths)
    }.onFailure {
        Log.e("Failed: Swipe SVG drawable decode path=${file.name} error=${it.message}")
    }.getOrNull()

    private data class RectSpec(val left: Float, val top: Float, val width: Float, val height: Float)
    private data class SvgPath(val path: android.graphics.Path, val fillColor: Int?)

    private fun parseSvgColor(value: String?): Int? {
        val normalized = value.orEmpty().trim().lowercase(Locale.ROOT)
        if (normalized.isBlank() || normalized == "none") return null
        if (normalized == "currentcolor" || normalized == "currentColor".lowercase(Locale.ROOT)) return Color.WHITE
        return runCatching { Color.parseColor(normalized) }.getOrNull()
    }

    private class SvgPathDrawable(
        private val viewport: RectSpec,
        private val paths: List<SvgPath>
    ) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        override fun draw(canvas: Canvas) {
            val bounds = bounds
            if (bounds.isEmpty) return
            val save = canvas.save()
            val scale = minOf(bounds.width() / viewport.width, bounds.height() / viewport.height)
            val drawW = viewport.width * scale
            val drawH = viewport.height * scale
            canvas.translate(
                bounds.left + (bounds.width() - drawW) / 2f,
                bounds.top + (bounds.height() - drawH) / 2f
            )
            canvas.scale(scale, scale)
            canvas.translate(-viewport.left, -viewport.top)
            paths.forEach { item ->
                paint.color = item.fillColor ?: Color.WHITE
                canvas.drawPath(item.path, paint)
            }
            canvas.restoreToCount(save)
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha.coerceIn(0, 255)
            invalidateSelf()
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
            invalidateSelf()
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

        override fun getIntrinsicWidth(): Int = viewport.width.toInt().coerceAtLeast(1)
        override fun getIntrinsicHeight(): Int = viewport.height.toInt().coerceAtLeast(1)
    }

    private fun computeSampleSize(width: Int, height: Int, targetWidth: Int, targetHeight: Int): Int {
        var sample = 1
        var halfW = width / 2
        var halfH = height / 2
        while (halfW / sample >= targetWidth && halfH / sample >= targetHeight) sample *= 2
        return sample.coerceAtLeast(1)
    }
}
