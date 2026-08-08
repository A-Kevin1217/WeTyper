package com.kevcore.wetyper

internal object PunctuationLanguagePolicy {
    fun isConfirmedChineseKeyboardIdentity(className: String?): Boolean {
        val name = className.orEmpty()
        if (name.isEmpty()) return false
        // English carriers must fail closed even if they share S2/dot drawer classes.
        if (name.contains("S3EnglishQwertyKeyboard", ignoreCase = true) ||
            name.contains("S3English", ignoreCase = true) ||
            name.contains("EnglishQwerty", ignoreCase = true) ||
            name.contains("EnglishKeyboard", ignoreCase = true)
        ) return false
        return name.contains("S2Chinese", ignoreCase = true) ||
            name.contains("ChineseQwerty", ignoreCase = true) ||
            name.contains("S9DoublePin", ignoreCase = true) ||
            name.contains("S17WuBi", ignoreCase = true) ||
            name.contains("S1Chinese", ignoreCase = true)
    }
}
