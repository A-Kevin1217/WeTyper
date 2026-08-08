package com.kevcore.wetyper

/** Pure validation/rate-limit rules shared by runtime feedback code and local tests. */
internal object FeedbackSafetyPolicy {
    const val MAX_CUSTOM_SOUND_BYTES: Long = 2L * 1024L * 1024L
    const val MIN_FEEDBACK_INTERVAL_MS: Long = 8L
    const val MAX_SOUND_STREAMS: Int = 2

    private val supportedExtensions = setOf("wav", "ogg", "mp3", "m4a", "aac", "flac")

    fun isSupportedAudioName(name: String): Boolean {
        val extension = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        return extension in supportedExtensions
    }

    fun isSafeAudioFile(name: String, length: Long, readable: Boolean, regularFile: Boolean): Boolean =
        regularFile && readable && length in 1..MAX_CUSTOM_SOUND_BYTES && isSupportedAudioName(name)

    fun shouldThrottle(nowMs: Long, lastMs: Long): Boolean =
        lastMs > 0L && nowMs >= lastMs && nowMs - lastMs < MIN_FEEDBACK_INTERVAL_MS
}
