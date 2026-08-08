package com.kevcore.wetyper

/**
 * Fail-closed validation for editor selections used by clipboard actions.
 * Never treats index -1 / reversed / collapsed / empty text as copyable content.
 */
internal object TextSelectionSafetyPolicy {
    data class ValidSelection(val start: Int, val end: Int, val text: String) {
        val length: Int get() = text.length
    }

    fun validSelection(
        text: CharSequence?,
        startOffset: Int,
        selectionStart: Int,
        selectionEnd: Int
    ): ValidSelection? {
        if (text == null) return null
        val length = text.length
        if (length <= 0) return null
        if (startOffset < 0 || selectionStart < 0 || selectionEnd < 0) return null
        if (selectionStart >= selectionEnd) return null
        if (selectionStart > length || selectionEnd > length) return null
        val absoluteStart = startOffset.toLong() + selectionStart.toLong()
        val absoluteEnd = startOffset.toLong() + selectionEnd.toLong()
        if (absoluteStart < 0L || absoluteEnd > Int.MAX_VALUE.toLong()) return null
        val selected = text.subSequence(selectionStart, selectionEnd).toString()
        if (selected.isEmpty()) return null
        return ValidSelection(absoluteStart.toInt(), absoluteEnd.toInt(), selected)
    }

    fun hasNonEmptyText(text: CharSequence?): Boolean = !text.isNullOrEmpty()

    fun isSafeClipboardPayload(text: CharSequence?): Boolean = !text.isNullOrEmpty()
}
