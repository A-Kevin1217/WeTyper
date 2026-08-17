package com.kevcore.wetyper

import android.text.InputType
import android.view.inputmethod.EditorInfo

/** Android-API authoritative semantic role for WeType's shared enter/action key. */
object ImeActionKeyRolePolicy {
    enum class Role { FUNCTION, SEARCH, SEND }

    fun classifyImeOptions(imeOptions: Int?): Role = classify(imeOptions, inputType = null)

    fun classifyEditorInfo(editorInfo: EditorInfo?): Role = classify(editorInfo?.imeOptions, editorInfo?.inputType)

    fun classify(imeOptions: Int?, inputType: Int?): Role {
        if (imeOptions == null) return Role.FUNCTION
        if ((imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return Role.FUNCTION
        val action = imeOptions and EditorInfo.IME_MASK_ACTION
        return when (action) {
            EditorInfo.IME_ACTION_NONE -> Role.FUNCTION
            EditorInfo.IME_ACTION_UNSPECIFIED -> if (isMultiLine(inputType)) Role.FUNCTION else Role.SEND
            EditorInfo.IME_ACTION_SEARCH -> Role.SEARCH
            EditorInfo.IME_ACTION_GO,
            EditorInfo.IME_ACTION_SEND,
            EditorInfo.IME_ACTION_DONE,
            EditorInfo.IME_ACTION_NEXT,
            IME_ACTION_PREVIOUS -> Role.SEND
            else -> Role.FUNCTION
        }
    }

    fun roleForSharedResourceId(resourceId: Int, editorInfo: EditorInfo?): Role = classifyEditorInfo(editorInfo)

    fun shouldRefresh(oldImeOptions: Int?, newImeOptions: Int?): Boolean =
        classifyImeOptions(oldImeOptions) != classifyImeOptions(newImeOptions)

    fun shouldRefresh(oldEditorInfo: EditorInfo?, newEditorInfo: EditorInfo?): Boolean =
        classifyEditorInfo(oldEditorInfo) != classifyEditorInfo(newEditorInfo)

    private fun isMultiLine(inputType: Int?): Boolean =
        inputType != null && (inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0

    private const val IME_ACTION_PREVIOUS = 7
}
