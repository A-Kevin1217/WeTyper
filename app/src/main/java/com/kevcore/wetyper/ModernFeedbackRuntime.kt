package com.kevcore.wetyper

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.HapticFeedbackConstants
import android.view.View
import com.xposed.wetypehook.xposed.HookEnvironment
import com.xposed.wetypehook.xposed.Log
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.EnumMap

/**
 * Modern API102 feedback owner for validated host keyboard key streams.
 *
 * The runtime is deliberately fail-closed: if a sound file is missing, unsafe, still loading, or
 * rejected by SoundPool, WeType's native key handling continues untouched. Haptic ownership is kept
 * here for modern API102 and must not install a second feedback owner.
 */
internal object ModernFeedbackRuntime {
    private const val REMOTE_SOUND_PREFIX = "key_sound_"

    private data class SoundPlayer(
        var pool: SoundPool? = null,
        var identity: String? = null,
        var soundId: Int = 0,
        var loaded: Boolean = false,
        var failed: Boolean = false,
        var lastPlayMs: Long = 0L
    )

    private val lock = Any()
    private val soundPlayers = EnumMap<KeyFeedbackSlot, SoundPlayer>(KeyFeedbackSlot::class.java)
    private val lastHapticMs = HashMap<String, Long>()

    fun onKeyDown(view: View, keyId: String?, entryValidated: Boolean, ambiguousEntry: Boolean): Boolean {
        if (!ModernActionSettings.isFeedbackEnabled()) return false
        if (!FeedbackRuntimePolicy.canRunForKey(keyId, entryValidated, ambiguousEntry)) return false
        var consumed = false
        if (ModernActionSettings.isSoundFeedbackEnabled()) {
            consumed = playSound(view.context, keyId) || consumed
        }
        if (ModernActionSettings.isHapticFeedbackEnabled()) {
            consumed = HapticFeedbackPolicy.classifyKeyboardKey(
                keyId,
                floating = HapticFeedbackPolicy.classifyClickView(
                    view.javaClass.name,
                    ancestorClassNames(view)
                )?.surface == HapticFeedbackPolicy.Surface.FloatingKeyboard
            )?.let { performHaptic(view, it, isDown = true) } == true || consumed
        }
        return consumed
    }

    fun onKeyUp(view: View, keyId: String?, entryValidated: Boolean, ambiguousEntry: Boolean): Boolean {
        if (!ModernActionSettings.isHapticFeedbackEnabled()) return false
        if (!FeedbackRuntimePolicy.canRunForKey(keyId, entryValidated, ambiguousEntry)) return false
        return HapticFeedbackPolicy.classifyKeyboardKey(
            keyId,
            floating = HapticFeedbackPolicy.classifyClickView(
                view.javaClass.name,
                ancestorClassNames(view)
            )?.surface == HapticFeedbackPolicy.Surface.FloatingKeyboard
        )?.let { performHaptic(view, it, isDown = false) } == true
    }

    fun onClick(view: View): Boolean {
        if (!ModernActionSettings.isHapticFeedbackEnabled()) return false
        val target = HapticFeedbackPolicy.classifyClickView(view.javaClass.name, ancestorClassNames(view))
            ?: return false
        val now = HapticFeedbackPolicy.now()
        synchronized(lock) {
            val last = lastHapticMs[target.syntheticKeyId] ?: 0L
            if (!HapticFeedbackPolicy.shouldEmitClick(now, last)) return false
            lastHapticMs[target.syntheticKeyId] = now
        }
        return performHaptic(view, target, isDown = true)
    }

    fun onConfigReload() = release()

    fun release(slot: KeyFeedbackSlot? = null) = synchronized(lock) {
        if (slot == null) {
            soundPlayers.values.forEach(::releasePlayer)
            soundPlayers.clear()
            lastHapticMs.clear()
        } else {
            soundPlayers.remove(slot)?.let(::releasePlayer)
        }
    }

    private fun playSound(context: Context, keyId: String?): Boolean {
        val slot = KeyFeedbackSlot.classify(keyId)
        if (!ActionConfig.getBooleanForHook(ActionConfig.KEY_MODULE_ACTIVATED, false) ||
            !ActionConfig.getBooleanForHook(
                ActionConfig.KEY_SOUND_ENABLED,
                ActionConfig.DEFAULT_SOUND_ENABLED
            ) ||
            !ActionConfig.getBooleanForHook(slot.enabledKey(), false)
        ) {
            release(slot)
            return false
        }
        val configuredPath = ActionConfig.getStringForHook(slot.pathKey(), "").orEmpty()
        if (configuredPath.isBlank()) {
            release(slot)
            return false
        }
        return runCatching {
            playSoundLocked(
                context.applicationContext ?: context,
                slot,
                configuredPath,
                ActionConfig.getIntForHook(slot.volumeKey(), 100)
            )
        }.onFailure {
            Log.e("Failed: Modern ${slot.id} key sound isolated: ${it.message}")
        }.getOrDefault(false)
    }

    private fun playSoundLocked(
        context: Context,
        slot: KeyFeedbackSlot,
        configuredPath: String,
        volumePercent: Int
    ): Boolean = synchronized(lock) {
        val player = soundPlayers.getOrPut(slot) { SoundPlayer() }
        val now = SystemClock.uptimeMillis()
        if (FeedbackSafetyPolicy.shouldThrottle(now, player.lastPlayMs)) return@synchronized false

        val identity = soundIdentity(context, slot, configuredPath)
        if (player.identity != identity) prepareSoundLocked(context, slot, player, configuredPath, identity)

        val pool = player.pool ?: return@synchronized false
        if (!player.loaded || player.failed || player.soundId <= 0) return@synchronized false
        val volume = volumePercent.coerceIn(0, 100) / 100f
        val streamId = runCatching { pool.play(player.soundId, volume, volume, 1, 0, 1f) }.getOrDefault(0)
        if (streamId == 0) return@synchronized false
        player.lastPlayMs = now
        true
    }

    private fun prepareSoundLocked(
        context: Context,
        slot: KeyFeedbackSlot,
        player: SoundPlayer,
        configuredPath: String,
        identity: String
    ) {
        releasePlayer(player)
        player.identity = identity
        if (!FeedbackSafetyPolicy.isSupportedAudioName(File(configuredPath).name)) {
            player.failed = true
            Log.i("Diagnostic: reject unsupported ${slot.id} sound name=$configuredPath")
            return
        }

        val soundFile = directPrivateSoundFile(context, configuredPath)
            ?: importedModuleSoundFile(configuredPath)
            ?: remoteSoundFile(context, slot, configuredPath, identity)
        if (soundFile == null || !FeedbackSafetyPolicy.isSafeAudioFile(
                soundFile.name,
                soundFile.length(),
                soundFile.canRead(),
                soundFile.isFile
            )
        ) {
            player.failed = true
            Log.i("Diagnostic: reject unsafe ${slot.id} sound path=$configuredPath")
            return
        }

        val newPool = SoundPool.Builder()
            .setMaxStreams(FeedbackSafetyPolicy.MAX_SOUND_STREAMS)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
        player.pool = newPool
        newPool.setOnLoadCompleteListener { callbackPool, callbackSoundId, status ->
            synchronized(lock) {
                if (player.pool !== callbackPool || callbackSoundId != player.soundId) {
                    return@setOnLoadCompleteListener
                }
                player.loaded = status == 0
                player.failed = status != 0
            }
        }
        player.soundId = runCatching { newPool.load(soundFile.absolutePath, 1) }.getOrDefault(0)
        if (player.soundId <= 0) {
            player.failed = true
            releasePlayer(player)
        }
    }

    private fun directPrivateSoundFile(context: Context, configuredPath: String): File? = runCatching {
        val candidate = File(configuredPath).canonicalFile
        val privateRoot = File(context.filesDir, "key_sounds").canonicalFile
        if (!candidate.path.startsWith(privateRoot.path + File.separator)) return@runCatching null
        candidate.takeIf {
            FeedbackSafetyPolicy.isSafeAudioFile(it.name, it.length(), it.canRead(), it.isFile)
        }
    }.getOrNull()

    private fun importedModuleSoundFile(configuredPath: String): File? = runCatching {
        val candidate = File(configuredPath).canonicalFile
        val parent = candidate.parentFile ?: return@runCatching null
        if (parent.name != "key_sounds" || !candidate.name.startsWith("key_sound_")) return@runCatching null
        if (!candidate.path.contains("/com.kevcore.wetyper/")) return@runCatching null
        candidate.takeIf {
            FeedbackSafetyPolicy.isSafeAudioFile(it.name, it.length(), it.canRead(), it.isFile)
        }
    }.getOrNull()

    private fun remoteSoundFile(context: Context, slot: KeyFeedbackSlot, configuredPath: String, identity: String): File? =
        runCatching {
            val extension = File(configuredPath).extension.lowercase().takeIf { it.isNotBlank() } ?: "ogg"
            val cacheFile = File(
                context.cacheDir,
                "wetyper_key_sound_${slot.id}_${Integer.toHexString(identity.hashCode())}.$extension"
            )
            if (!cacheFile.isFile || cacheFile.length() <= 0L) {
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    Log.i("Diagnostic: remote ${slot.id} key sound cache missing; skip synchronous main-thread copy")
                    return@runCatching null
                }
                HookEnvironment.openRemoteFile(remoteSoundName(slot)).use { descriptor ->
                    FileInputStream(descriptor.fileDescriptor).use { input ->
                        FileOutputStream(cacheFile, false).use { output -> input.copyTo(output) }
                    }
                }
            }
            cacheFile.takeIf {
                FeedbackSafetyPolicy.isSafeAudioFile(it.name, it.length(), it.canRead(), it.isFile)
            }
        }.onFailure {
            Log.i("Diagnostic: remote ${slot.id} key sound unavailable: ${it.message}")
        }.getOrNull()

    private fun performHaptic(view: View, target: HapticFeedbackPolicy.Target, isDown: Boolean): Boolean {
        if (!ModernActionSettings.isModuleActivated()) {
            release()
            return false
        }
        val slot = HapticFeedbackSlot.classifyTarget(target)
        val stageMode = selectedHapticStageMode(slot)
        val typeKey = effectiveHapticKey(slot, selectedHapticTypeKey(slot, stageMode, isDown))
        val hasNewType = ActionConfig.hasDirectHookConfig(typeKey) ||
            ActionConfig.hasModuleConfigForHook(typeKey)
        val masterEnabled = ActionConfig.getBooleanForHook(
            ActionConfig.KEY_HAPTIC_ENABLED,
            ActionConfig.DEFAULT_HAPTIC_ENABLED
        )
        // The master switch is authoritative for every haptic path. Per-slot enabled keys
        // are legacy compatibility gates only when no per-stage type has been saved.
        if (!masterEnabled) return false
        val enabledKey = effectiveHapticKey(slot, slot.enabledKey())
        val perSlotEnabled = ActionConfig.getBooleanForHook(enabledKey, slot.defaultEnabled)
        val explicitSlotConfig = ActionConfig.hasDirectHookConfig(enabledKey) ||
            ActionConfig.hasModuleConfigForHook(enabledKey)
        if (!hasNewType && explicitSlotConfig && !perSlotEnabled) return false

        val now = SystemClock.uptimeMillis()
        val throttleKey = hapticThrottleKey(slot, target.syntheticKeyId, isDown)
        synchronized(lock) {
            if (FeedbackSafetyPolicy.shouldThrottle(now, lastHapticMs[throttleKey] ?: 0L)) return false
            lastHapticMs[throttleKey] = now
        }
        return if (hasNewType) {
            performTypedHaptic(view, slot, stageMode, isDown)
        } else if (explicitSlotConfig && perSlotEnabled) {
            performWaveformWithLegacyFallback(view, slot, stageMode, isDown)
        } else {
            performLegacyHaptic(view, isDown)
        }
    }

    private fun performTypedHaptic(
        view: View,
        slot: HapticFeedbackSlot,
        stageMode: HapticStageMode,
        isDown: Boolean
    ): Boolean {
        if (stageMode == HapticStageMode.SINGLE && !isDown) return false
        return when (selectedHapticType(slot, stageMode, isDown)) {
            HapticFeedbackType.OFF -> false
            HapticFeedbackType.WAVEFORM -> performWaveformWithLegacyFallback(view, slot, stageMode, isDown)
            HapticFeedbackType.SYSTEM -> runSystemHaptic(view, selectedSystemStyle(slot, stageMode, isDown))
            HapticFeedbackType.FIXED -> vibrateOneShot(
                view,
                selectedDuration(slot, stageMode, isDown),
                selectedStrength(slot, stageMode, isDown)
            )
        }
    }

    private fun performWaveformWithLegacyFallback(
        view: View,
        slot: HapticFeedbackSlot,
        stageMode: HapticStageMode,
        isDown: Boolean
    ): Boolean = vibrateWaveform(view, selectedHapticCurve(slot, stageMode, isDown)) ||
        performLegacyHaptic(view, isDown)

    private fun selectedHapticTypeKey(slot: HapticFeedbackSlot, stageMode: HapticStageMode, isDown: Boolean): String =
        if (stageMode == HapticStageMode.SINGLE) slot.typeKey() else slot.typeKey(isDown)

    internal fun selectedHapticType(
        slot: HapticFeedbackSlot,
        stageMode: HapticStageMode,
        isDown: Boolean
    ): HapticFeedbackType = HapticFeedbackType.normalize(
        ActionConfig.getStringForHook(
            effectiveHapticKey(slot, selectedHapticTypeKey(slot, stageMode, isDown)),
            HapticFeedbackType.OFF.id
        )
    )

    internal fun selectedHapticStageMode(slot: HapticFeedbackSlot): HapticStageMode {
        val key = effectiveHapticKey(slot, slot.stageModeKey())
        val raw = ActionConfig.getStringForHook(key, "")
        if (!raw.isNullOrBlank()) return HapticStageMode.normalize(raw)
        return HapticStageMode.fromLegacyInt(ActionConfig.getIntForHook(key, 1))
    }

    internal fun selectedHapticCurve(
        slot: HapticFeedbackSlot,
        stageMode: HapticStageMode,
        isDown: Boolean
    ): String {
        val presetIndex = ActionConfig.getIntForHook(effectiveHapticKey(slot, slot.presetKey()), 1)
        val presetCurve = FeedbackCurvePolicy.PRESETS.getOrNull(presetIndex) ?: FeedbackCurvePolicy.DEFAULT_CURVE
        val baseCurve = ActionConfig.getStringForHook(effectiveHapticKey(slot, slot.curveKey()), presetCurve)
        val stageCurve = when (stageMode) {
            HapticStageMode.SINGLE -> baseCurve
            HapticStageMode.DOUBLE -> ActionConfig.getStringForHook(
                effectiveHapticKey(slot, slot.curveKey(isDown)), baseCurve
            )
        }
        val durationKey = when (stageMode) {
            HapticStageMode.SINGLE -> slot.durationKey()
            HapticStageMode.DOUBLE -> slot.durationKey(isDown)
        }
        val strengthKey = when (stageMode) {
            HapticStageMode.SINGLE -> slot.strengthKey()
            HapticStageMode.DOUBLE -> slot.strengthKey(isDown)
        }
        val duration = ActionConfig.getIntForHook(
            effectiveHapticKey(slot, durationKey),
            FeedbackCurvePolicy.totalDuration(stageCurve)
        )
        val strength = ActionConfig.getIntForHook(
            effectiveHapticKey(slot, strengthKey),
            FeedbackCurvePolicy.peakAmplitude(stageCurve)
        )
        return FeedbackCurvePolicy.withPeakAmplitude(
            FeedbackCurvePolicy.withTotalDuration(stageCurve, duration),
            strength
        )
    }

    private fun selectedSystemStyle(slot: HapticFeedbackSlot, stageMode: HapticStageMode, isDown: Boolean): Int {
        val key = effectiveHapticKey(
            slot,
            if (stageMode == HapticStageMode.SINGLE) slot.systemStyleKey() else slot.systemStyleKey(isDown)
        )
        return ActionConfig.getIntForHook(
            key,
            ActionConfig.getIntForHook(
                if (isDown) ActionConfig.KEY_HAPTIC_DOWN_SYSTEM_STYLE else ActionConfig.KEY_HAPTIC_UP_SYSTEM_STYLE,
                if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_SYSTEM_STYLE else ActionConfig.DEFAULT_HAPTIC_UP_SYSTEM_STYLE
            )
        )
    }

    private fun selectedDuration(slot: HapticFeedbackSlot, stageMode: HapticStageMode, isDown: Boolean): Int {
        val key = effectiveHapticKey(
            slot,
            if (stageMode == HapticStageMode.SINGLE) slot.durationKey() else slot.durationKey(isDown)
        )
        return ActionConfig.getIntForHook(
            key,
            ActionConfig.getIntForHook(
                if (isDown) ActionConfig.KEY_HAPTIC_DOWN_DURATION_MS else ActionConfig.KEY_HAPTIC_UP_DURATION_MS,
                if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_DURATION_MS else ActionConfig.DEFAULT_HAPTIC_UP_DURATION_MS
            )
        ).coerceIn(1, 200)
    }

    private fun selectedStrength(slot: HapticFeedbackSlot, stageMode: HapticStageMode, isDown: Boolean): Int {
        val key = effectiveHapticKey(
            slot,
            if (stageMode == HapticStageMode.SINGLE) slot.strengthKey() else slot.strengthKey(isDown)
        )
        return ActionConfig.getIntForHook(
            key,
            ActionConfig.getIntForHook(
                if (isDown) ActionConfig.KEY_HAPTIC_DOWN_STRENGTH else ActionConfig.KEY_HAPTIC_UP_STRENGTH,
                if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_STRENGTH else ActionConfig.DEFAULT_HAPTIC_UP_STRENGTH
            )
        ).coerceIn(1, 255)
    }

    private fun runSystemHaptic(view: View, style: Int): Boolean = runCatching {
        view.performHapticFeedback(
            ActionConfig.hapticConstantForIndex(style),
            HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
        )
    }.getOrDefault(false)

    internal fun hapticThrottleKey(slot: HapticFeedbackSlot, keyId: String?, isDown: Boolean): String =
        "${slot.id}:${if (isDown) "down" else "up"}:${keyId.orEmpty()}"

    /** Runtime fallback protects users whose host process reloads before Settings has copied v1 keys. */
    private fun effectiveHapticKey(slot: HapticFeedbackSlot, currentKey: String): String {
        if (ActionConfig.hasDirectHookConfig(currentKey) || ActionConfig.hasModuleConfigForHook(currentKey)) {
            return currentKey
        }
        val legacyId = HapticSlotMigrationPolicy.legacySourceId(slot)
        if (legacyId == slot.id) return currentKey
        val legacyKey = currentKey.replaceFirst("haptic_slot_${slot.id}_", "haptic_slot_${legacyId}_")
        return if (ActionConfig.hasDirectHookConfig(legacyKey) || ActionConfig.hasModuleConfigForHook(legacyKey)) {
            legacyKey
        } else {
            currentKey
        }
    }

    private fun ancestorClassNames(view: View): List<String> {
        val names = ArrayList<String>(6)
        var parent = view.parent
        var depth = 0
        while (parent is View && depth < 8) {
            names += parent.javaClass.name
            parent = parent.parent
            depth++
        }
        return names
    }

    private fun performLegacyHaptic(view: View, isDown: Boolean): Boolean {
        val mode = ActionConfig.getIntForHook(
            if (isDown) ActionConfig.KEY_HAPTIC_DOWN_MODE else ActionConfig.KEY_HAPTIC_UP_MODE,
            if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_MODE else ActionConfig.DEFAULT_HAPTIC_UP_MODE
        )
        return when (mode) {
            1 -> runCatching {
                val style = ActionConfig.getIntForHook(
                    if (isDown) ActionConfig.KEY_HAPTIC_DOWN_SYSTEM_STYLE else ActionConfig.KEY_HAPTIC_UP_SYSTEM_STYLE,
                    if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_SYSTEM_STYLE else ActionConfig.DEFAULT_HAPTIC_UP_SYSTEM_STYLE
                )
                runSystemHaptic(view, style)
            }.getOrDefault(false)
            2 -> {
                val duration = ActionConfig.getIntForHook(
                    if (isDown) ActionConfig.KEY_HAPTIC_DOWN_DURATION_MS else ActionConfig.KEY_HAPTIC_UP_DURATION_MS,
                    if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_DURATION_MS else ActionConfig.DEFAULT_HAPTIC_UP_DURATION_MS
                ).coerceIn(1, 200)
                val strength = ActionConfig.getIntForHook(
                    if (isDown) ActionConfig.KEY_HAPTIC_DOWN_STRENGTH else ActionConfig.KEY_HAPTIC_UP_STRENGTH,
                    if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_STRENGTH else ActionConfig.DEFAULT_HAPTIC_UP_STRENGTH
                ).coerceIn(1, 255)
                vibrateOneShot(view, duration, strength)
            }
            else -> false
        }
    }

    private fun vibrateWaveform(view: View, rawCurve: String?): Boolean = runCatching {
        val vibrator = view.context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return@runCatching false
        if (!vibrator.hasVibrator()) return@runCatching false
        val curve = FeedbackCurvePolicy.sanitize(rawCurve)
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(
                VibrationEffect.createWaveform(
                    FeedbackCurvePolicy.timings(curve),
                    FeedbackCurvePolicy.amplitudes(curve),
                    -1
                )
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(FeedbackCurvePolicy.timings(curve), -1)
        }
        true
    }.getOrDefault(false)

    private fun vibrateOneShot(view: View, durationMs: Int, amplitude: Int): Boolean = runCatching {
        val vibrator = view.context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return@runCatching false
        if (!vibrator.hasVibrator()) return@runCatching false
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs.toLong(), amplitude.coerceIn(1, 255)))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs.toLong())
        }
        true
    }.getOrDefault(false)

    private fun releasePlayer(player: SoundPlayer) {
        val oldPool = player.pool
        player.pool = null
        player.identity = null
        player.soundId = 0
        player.loaded = false
        player.failed = false
        player.lastPlayMs = 0L
        runCatching { oldPool?.release() }
    }

    private fun soundIdentity(context: Context, slot: KeyFeedbackSlot, path: String): String {
        val direct = directPrivateSoundFile(context, path) ?: importedModuleSoundFile(path)
        return if (direct != null) {
            "direct:${direct.absolutePath}:${direct.length()}:${direct.lastModified()}"
        } else {
            "remote:${remoteSoundName(slot)}:$path"
        }
    }

    internal fun remoteSoundName(slot: KeyFeedbackSlot): String = REMOTE_SOUND_PREFIX + slot.id
}

internal object FeedbackRuntimePolicy {
    fun canRunForKey(keyId: String?, entryValidated: Boolean, ambiguousEntry: Boolean): Boolean =
        !keyId.isNullOrBlank() && entryValidated && !ambiguousEntry
}
