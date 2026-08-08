package com.kevcore.wetyper

/** Conservative key-id policy for the floating key preview paint. */
object PopupKeyPaintPolicy {
    enum class TextRole { NORMAL, FUNCTION, SEND_ENTER }

    private val sendTokens = setOf("send", "enter", "confirm", "search", "done", "go", "next")
    private val normalNamedTokens = setOf(
        "comma", "period", "dot", "apostrophe", "semicolon", "slash", "space"
    )

    fun classifyTextRole(keyId: String?): TextRole {
        val token = keyId.orEmpty().substringAfterLast("_", "").lowercase()
        if (token in sendTokens) return TextRole.SEND_ENTER
        if (token.length == 1 && token[0].isLetterOrDigit()) return TextRole.NORMAL
        if (token in normalNamedTokens) return TextRole.NORMAL
        return TextRole.FUNCTION
    }
}

/** Pure policy used by the FloatViewOutline-scoped Canvas.drawPath hook. */
object FloatPopupPathOwnerPolicy {
    enum class OwnerField { C_BODY, D_COVER, E_SELECTED, UNKNOWN }
    enum class Layer { BODY, COVER, SELECTED_OR_STROKE, UNKNOWN }

    data class DrawSignature(
        val pathIdentity: Int,
        val color: Int,
        val style: String,
        val ownerField: OwnerField
    )

    class Scope {
        private var fallbackBodyClaimed = false

        fun classify(signature: DrawSignature, drawOrder: Int = 0): Layer {
            if (signature.style != "FILL") return Layer.SELECTED_OR_STROKE
            return when (signature.ownerField) {
                OwnerField.C_BODY -> Layer.BODY
                OwnerField.D_COVER -> Layer.COVER
                OwnerField.E_SELECTED -> Layer.SELECTED_OR_STROKE
                OwnerField.UNKNOWN -> {
                    if (!fallbackBodyClaimed && drawOrder == 1) {
                        fallbackBodyClaimed = true
                        Layer.BODY
                    } else {
                        Layer.UNKNOWN
                    }
                }
            }
        }
    }
}
