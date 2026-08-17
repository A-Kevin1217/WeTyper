package com.kevcore.wetyper

import android.graphics.Canvas
import android.graphics.Paint
import java.lang.reflect.Method
import kotlin.math.roundToInt

object PunctuationOffsetPolicy {
    data class Context(
        val keyId: String?,
        val dxPx: Float,
        val dyPx: Float
    )

    fun clampDp(value: Int): Int = value.coerceIn(-40, 40)

    fun dpToPx(value: Int, density: Float): Float =
        clampDp(value) * density.coerceAtLeast(0.5f)

    fun activeContext(enabled: Boolean, keyId: String?, dxDp: Int, dyDp: Int, density: Float): Context? {
        if (!enabled) return null
        val dx = dpToPx(dxDp, density)
        val dy = dpToPx(dyDp, density)
        if (dx.roundToInt() == 0 && dy.roundToInt() == 0) return null
        return Context(keyId, dx, dy)
    }

    fun isCanvasTextDrawMethod(method: Method): Boolean {
        if (method.name != "drawText" && method.name != "drawTextRun") return false
        val params = method.parameterTypes
        return params.isNotEmpty() && params.lastOrNull() == Paint::class.java
    }

    fun textArg(args: List<Any?>?): String? {
        args ?: return null
        val first = args.firstOrNull() ?: return null
        return when (first) {
            is String -> first
            is CharSequence -> first.toString()
            is CharArray -> {
                val start = (args.getOrNull(1) as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                val count = (args.getOrNull(2) as? Number)?.toInt()?.coerceAtLeast(0) ?: first.size
                first.concatToString(start, (start + count).coerceAtMost(first.size))
            }
            else -> null
        }?.trim()
    }

    fun shouldOffset(text: String?, keyId: String?): Boolean {
        val value = text?.trim().orEmpty()
        if (value.isEmpty() || value.length > 3) return false
        if (keyId?.startsWith("S1_key_") == true && keyId != "S1_key_1") return false
        if (value.any { it.isLetterOrDigit() }) return false
        return value.any { char ->
            val type = Character.getType(char)
            type == Character.CONNECTOR_PUNCTUATION.toInt() ||
                type == Character.DASH_PUNCTUATION.toInt() ||
                type == Character.START_PUNCTUATION.toInt() ||
                type == Character.END_PUNCTUATION.toInt() ||
                type == Character.INITIAL_QUOTE_PUNCTUATION.toInt() ||
                type == Character.FINAL_QUOTE_PUNCTUATION.toInt() ||
                type == Character.OTHER_PUNCTUATION.toInt() ||
                type == Character.MATH_SYMBOL.toInt() ||
                type == Character.CURRENCY_SYMBOL.toInt() ||
                type == Character.MODIFIER_SYMBOL.toInt() ||
                type == Character.OTHER_SYMBOL.toInt()
        }
    }

    fun applyOffset(args: MutableList<Any?>?, method: Method, context: Context, text: String?): Boolean {
        if (!shouldOffset(text, context.keyId)) return false
        args ?: return false
        val params = method.parameterTypes
        for (index in params.indices) {
            if (params[index] == Float::class.javaPrimitiveType &&
                index + 1 < params.size &&
                params[index + 1] == Float::class.javaPrimitiveType
            ) {
                val x = args.getOrNull(index) as? Float ?: continue
                val y = args.getOrNull(index + 1) as? Float ?: continue
                args[index] = x + context.dxPx
                args[index + 1] = y + context.dyPx
                return true
            }
        }
        return false
    }
}
