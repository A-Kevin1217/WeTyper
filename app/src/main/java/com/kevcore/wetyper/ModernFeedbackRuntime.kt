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
import android.view.ViewParent
import com.xposed.wetypehook.xposed.HookEnvironment
import com.xposed.wetypehook.xposed.Log
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Collections
import java.util.EnumMap
import java.util.WeakHashMap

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
        var configuredPath: String? = null,
        var identity: String? = null,
        var soundId: Int = 0,
        var loaded: Boolean = false,
        var failed: Boolean = false,
        var lastPlayMs: Long = 0L
    )
    private data class FeedbackSnapshot(
        val soundEnabled: Boolean,
        val hapticEnabled: Boolean,
        val soundSlots: Map<KeyFeedbackSlot, SoundSlotSnapshot> = emptyMap(),
        val hapticSlots: Map<HapticFeedbackSlot, HapticSlotSnapshot> = emptyMap()
    ) {
        val active: Boolean get() = soundEnabled || hapticEnabled
    }
    private data class SoundSlotSnapshot(
        val enabled: Boolean,
        val path: String,
        val volumePercent: Int
    )
    private data class HapticSlotSnapshot(
        val slotEnabledExplicit: Boolean,
        val slotEnabled: Boolean,
        val stageMode: HapticStageMode,
        val down: HapticStageSnapshot,
        val up: HapticStageSnapshot,
        val legacyDown: LegacyHapticSnapshot,
        val legacyUp: LegacyHapticSnapshot
    ) {
        val canEmit: Boolean
            get() = if (down.hasNewType || up.hasNewType) {
                down.type != HapticFeedbackType.OFF || up.type != HapticFeedbackType.OFF
            } else if (slotEnabledExplicit) {
                slotEnabled
            } else {
                legacyDown.canEmit || legacyUp.canEmit
            }
    }
    private data class HapticStageSnapshot(
        val hasNewType: Boolean,
        val type: HapticFeedbackType,
        val waveform: WaveformSnapshot,
        val systemStyle: Int,
        val durationMs: Int,
        val strength: Int
    )
    private data class LegacyHapticSnapshot(
        val mode: Int,
        val systemStyle: Int,
        val durationMs: Int,
        val strength: Int
    ) {
        val canEmit: Boolean get() = mode == 1 || mode == 2
    }
    private data class WaveformSnapshot(
        val timings: LongArray,
        val amplitudes: IntArray
    )
    private data class AncestorClassSnapshot(
        val parent: ViewParent?,
        val names: List<String>
    )
    private data class FloatingKeySnapshot(
        val parent: ViewParent?,
        val floating: Boolean
    )

    private val lock = Any()
    private val soundPlayers = EnumMap<KeyFeedbackSlot, SoundPlayer>(KeyFeedbackSlot::class.java)
    private val lastHapticMs = HashMap<String, Long>()
    private val viewAncestorClassCache = Collections.synchronizedMap(WeakHashMap<View, AncestorClassSnapshot>())
    private val floatingKeyViewCache = Collections.synchronizedMap(WeakHashMap<View, FloatingKeySnapshot>())

    @Volatile
    private var feedbackSnapshot: FeedbackSnapshot? = null

    fun onKeyDown(view: View, keyId: String?, entryValidated: Boolean, ambiguousEntry: Boolean): Boolean {
        val snapshot = runtimeFeedbackSnapshot()
        if (!snapshot.active) return false
        if (!FeedbackRuntimePolicy.canRunForKey(keyId, entryValidated, ambiguousEntry)) return false
        var consumed = false
        if (snapshot.soundEnabled) {
            consumed = playSound(view.context, keyId, snapshot) || consumed
        }
        if (snapshot.hapticEnabled) {
            val hapticSlot = HapticFeedbackSlot.classify(keyId)
            if (hapticSlotCanEmit(snapshot, hapticSlot, isDown = true)) {
                consumed = HapticFeedbackPolicy.classifyKeyboardKey(
                    keyId,
                    floating = isFloatingKeyboardView(view)
                )?.let { performHaptic(view, it, isDown = true, snapshot) } == true || consumed
            }
        }
        return consumed
    }

    fun onKeyUp(view: View, keyId: String?, entryValidated: Boolean, ambiguousEntry: Boolean): Boolean {
        val snapshot = runtimeFeedbackSnapshot()
        if (!snapshot.hapticEnabled) return false
        if (!FeedbackRuntimePolicy.canRunForKey(keyId, entryValidated, ambiguousEntry)) return false
        val hapticSlot = HapticFeedbackSlot.classify(keyId)
        if (!hapticSlotCanEmit(snapshot, hapticSlot, isDown = false)) return false
        return HapticFeedbackPolicy.classifyKeyboardKey(
            keyId,
            floating = isFloatingKeyboardView(view)
        )?.let { performHaptic(view, it, isDown = false, snapshot) } == true
    }

    fun shouldTrackKeyUp(keyId: String?, entryValidated: Boolean, ambiguousEntry: Boolean): Boolean {
        val snapshot = runtimeFeedbackSnapshot()
        if (!snapshot.hapticEnabled) return false
        if (!FeedbackRuntimePolicy.canRunForKey(keyId, entryValidated, ambiguousEntry)) return false
        return hapticSlotCanEmit(snapshot, HapticFeedbackSlot.classify(keyId), isDown = false)
    }

    fun onClick(view: View): Boolean {
        val snapshot = runtimeFeedbackSnapshot()
        if (!snapshot.hapticEnabled) return false
        val target = HapticFeedbackPolicy.classifyClickView(view.javaClass.name, ancestorClassNames(view))
            ?: return false
        if (!hapticSlotCanEmit(snapshot, HapticFeedbackSlot.classifyTarget(target), isDown = true)) return false
        val now = HapticFeedbackPolicy.now()
        synchronized(lock) {
            val last = lastHapticMs[target.syntheticKeyId] ?: 0L
            if (!HapticFeedbackPolicy.shouldEmitClick(now, last)) return false
            lastHapticMs[target.syntheticKeyId] = now
        }
        return performHaptic(view, target, isDown = true, snapshot)
    }

    fun onConfigReload() = release()

    fun release(slot: KeyFeedbackSlot? = null) = synchronized(lock) {
        if (slot == null) {
            feedbackSnapshot = null
            soundPlayers.values.forEach(::releasePlayer)
            soundPlayers.clear()
            lastHapticMs.clear()
            viewAncestorClassCache.clear()
            floatingKeyViewCache.clear()
        } else {
            soundPlayers.remove(slot)?.let(::releasePlayer)
        }
    }

    private fun runtimeFeedbackSnapshot(): FeedbackSnapshot {
        feedbackSnapshot?.let { return it }
        val snapshot = if (!ModernActionSettings.isModuleActivated()) {
            FeedbackSnapshot(soundEnabled = false, hapticEnabled = false)
        } else {
            val masterSoundEnabled = ActionConfig.getBooleanForHook(
                ActionConfig.KEY_SOUND_ENABLED,
                ActionConfig.DEFAULT_SOUND_ENABLED
            )
            val soundSlots = if (masterSoundEnabled) buildSoundSlotSnapshots() else emptyMap()
            val soundEnabled = masterSoundEnabled && soundSlots.values.any { it.enabled && it.path.isNotBlank() }
            val masterHapticEnabled = ActionConfig.getBooleanForHook(
                ActionConfig.KEY_HAPTIC_ENABLED,
                ActionConfig.DEFAULT_HAPTIC_ENABLED
            )
            val hapticSlots = if (masterHapticEnabled) buildHapticSlotSnapshots() else emptyMap()
            val hapticEnabled = masterHapticEnabled && hapticSlots.values.any { it.canEmit }
            FeedbackSnapshot(
                soundEnabled = soundEnabled,
                hapticEnabled = hapticEnabled,
                soundSlots = soundSlots,
                hapticSlots = hapticSlots
            )
        }
        feedbackSnapshot = snapshot
        return snapshot
    }

    private fun buildSoundSlotSnapshots(): Map<KeyFeedbackSlot, SoundSlotSnapshot> {
        val snapshots = EnumMap<KeyFeedbackSlot, SoundSlotSnapshot>(KeyFeedbackSlot::class.java)
        KeyFeedbackSlot.entries.forEach { slot ->
            snapshots[slot] = SoundSlotSnapshot(
                enabled = ActionConfig.getBooleanForHook(slot.enabledKey(), slot.defaultEnabled),
                path = ActionConfig.getStringForHook(slot.pathKey(), "").orEmpty(),
                volumePercent = ActionConfig.getIntForHook(slot.volumeKey(), 100).coerceIn(0, 100)
            )
        }
        return snapshots
    }

    private fun buildHapticSlotSnapshots(): Map<HapticFeedbackSlot, HapticSlotSnapshot> {
        val snapshots = EnumMap<HapticFeedbackSlot, HapticSlotSnapshot>(HapticFeedbackSlot::class.java)
        HapticFeedbackSlot.entries.forEach { slot ->
            snapshots[slot] = buildHapticSlotSnapshot(slot)
        }
        return snapshots
    }

    private fun buildHapticSlotSnapshot(slot: HapticFeedbackSlot): HapticSlotSnapshot {
        val enabledKey = slot.enabledKey()
        val stageMode = selectedHapticStageMode(slot)
        return HapticSlotSnapshot(
            slotEnabledExplicit = ActionConfig.hasRawHookConfig(enabledKey),
            slotEnabled = ActionConfig.getBooleanForHook(enabledKey, slot.defaultEnabled),
            stageMode = stageMode,
            down = buildHapticStageSnapshot(slot, stageMode, isDown = true),
            up = buildHapticStageSnapshot(slot, stageMode, isDown = false),
            legacyDown = buildLegacyHapticSnapshot(isDown = true),
            legacyUp = buildLegacyHapticSnapshot(isDown = false)
        )
    }

    private fun buildHapticStageSnapshot(
        slot: HapticFeedbackSlot,
        stageMode: HapticStageMode,
        isDown: Boolean
    ): HapticStageSnapshot {
        val typeKey = selectedHapticTypeKey(slot, stageMode, isDown)
        return HapticStageSnapshot(
            hasNewType = ActionConfig.hasRawHookConfig(typeKey),
            type = selectedHapticType(slot, stageMode, isDown),
            waveform = buildWaveformSnapshot(selectedHapticCurve(slot, stageMode, isDown)),
            systemStyle = selectedSystemStyle(slot, stageMode, isDown),
            durationMs = selectedDuration(slot, stageMode, isDown),
            strength = selectedStrength(slot, stageMode, isDown)
        )
    }

    private fun buildLegacyHapticSnapshot(isDown: Boolean): LegacyHapticSnapshot {
        val mode = ActionConfig.getIntForHook(
            if (isDown) ActionConfig.KEY_HAPTIC_DOWN_MODE else ActionConfig.KEY_HAPTIC_UP_MODE,
            if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_MODE else ActionConfig.DEFAULT_HAPTIC_UP_MODE
        )
        val systemStyle = ActionConfig.getIntForHook(
            if (isDown) ActionConfig.KEY_HAPTIC_DOWN_SYSTEM_STYLE else ActionConfig.KEY_HAPTIC_UP_SYSTEM_STYLE,
            if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_SYSTEM_STYLE else ActionConfig.DEFAULT_HAPTIC_UP_SYSTEM_STYLE
        )
        val duration = ActionConfig.getIntForHook(
            if (isDown) ActionConfig.KEY_HAPTIC_DOWN_DURATION_MS else ActionConfig.KEY_HAPTIC_UP_DURATION_MS,
            if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_DURATION_MS else ActionConfig.DEFAULT_HAPTIC_UP_DURATION_MS
        ).coerceIn(1, 200)
        val strength = ActionConfig.getIntForHook(
            if (isDown) ActionConfig.KEY_HAPTIC_DOWN_STRENGTH else ActionConfig.KEY_HAPTIC_UP_STRENGTH,
            if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_STRENGTH else ActionConfig.DEFAULT_HAPTIC_UP_STRENGTH
        ).coerceIn(1, 255)
        return LegacyHapticSnapshot(mode, systemStyle, duration, strength)
    }

    private fun buildWaveformSnapshot(rawCurve: String?): WaveformSnapshot {
        val points = FeedbackCurvePolicy.points(rawCurve)
        val timings = LongArray(points.size)
        val amplitudes = IntArray(points.size)
        points.forEachIndexed { index, point ->
            timings[index] = if (index == 0) point.first.toLong().coerceAtLeast(1L)
            else (point.first - points[index - 1].first).toLong().coerceAtLeast(1L)
            amplitudes[index] = point.second
        }
        return WaveformSnapshot(timings, amplitudes)
    }

    private fun hapticSlotCanEmit(
        snapshot: FeedbackSnapshot,
        slot: HapticFeedbackSlot,
        isDown: Boolean
    ): Boolean {
        val slotSnapshot = snapshot.hapticSlots[slot] ?: return false
        val stageSnapshot = if (isDown) slotSnapshot.down else slotSnapshot.up
        if (stageSnapshot.hasNewType) {
            return (slotSnapshot.stageMode != HapticStageMode.SINGLE || isDown) &&
                stageSnapshot.type != HapticFeedbackType.OFF
        }
        if (slotSnapshot.slotEnabledExplicit) return slotSnapshot.slotEnabled
        return if (isDown) slotSnapshot.legacyDown.canEmit else slotSnapshot.legacyUp.canEmit
    }

    private fun playSound(context: Context, keyId: String?, snapshot: FeedbackSnapshot): Boolean {
        val slot = KeyFeedbackSlot.classify(keyId)
        val slotSnapshot = snapshot.soundSlots[slot]
        if (slotSnapshot == null || !slotSnapshot.enabled) {
            release(slot)
            return false
        }
        val configuredPath = slotSnapshot.path
        if (configuredPath.isBlank()) {
            release(slot)
            return false
        }
        return runCatching {
            playSoundLocked(
                context.applicationContext ?: context,
                slot,
                configuredPath,
                slotSnapshot.volumePercent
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

        if (player.configuredPath != configuredPath || player.identity == null) {
            val identity = soundIdentity(context, slot, configuredPath)
            if (player.configuredPath != configuredPath || player.identity != identity) {
                prepareSoundLocked(context, slot, player, configuredPath, identity)
            }
        }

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
        player.configuredPath = configuredPath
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
            releasePlayer(player)
            player.configuredPath = configuredPath
            player.identity = identity
            player.failed = true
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
            val cacheDir = File(context.filesDir, "key_sounds").apply { if (!exists()) mkdirs() }
            val cacheFile = File(cacheDir, durableRemoteSoundFileName(slot, identity, extension))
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
                cacheFile.setReadable(true, false)
                cleanupStaleRemoteSoundFiles(cacheDir, cacheFile, slot)
            }
            cacheFile.takeIf {
                FeedbackSafetyPolicy.isSafeAudioFile(it.name, it.length(), it.canRead(), it.isFile)
            }
        }.onFailure {
            Log.i("Diagnostic: remote ${slot.id} key sound unavailable: ${it.message}")
        }.getOrNull()

    private fun durableRemoteSoundFileName(slot: KeyFeedbackSlot, identity: String, extension: String): String =
        "wetyper_key_sound_${slot.id}_${Integer.toHexString(identity.hashCode())}.$extension"

    private fun cleanupStaleRemoteSoundFiles(cacheDir: File, keep: File, slot: KeyFeedbackSlot) {
        cacheDir.listFiles()?.forEach { file ->
            if (file != keep && file.name.startsWith("wetyper_key_sound_${slot.id}_")) {
                runCatching { file.delete() }
            }
        }
    }

    private fun performHaptic(
        view: View,
        target: HapticFeedbackPolicy.Target,
        isDown: Boolean,
        snapshot: FeedbackSnapshot
    ): Boolean {
        if (!snapshot.hapticEnabled) return false
        val slot = HapticFeedbackSlot.classifyTarget(target)
        val slotSnapshot = snapshot.hapticSlots[slot] ?: return false
        val stageSnapshot = if (isDown) slotSnapshot.down else slotSnapshot.up
        val legacySnapshot = if (isDown) slotSnapshot.legacyDown else slotSnapshot.legacyUp
        if (!stageSnapshot.hasNewType && slotSnapshot.slotEnabledExplicit && !slotSnapshot.slotEnabled) return false

        val now = SystemClock.uptimeMillis()
        val throttleKey = hapticThrottleKey(slot, target.syntheticKeyId, isDown)
        synchronized(lock) {
            if (FeedbackSafetyPolicy.shouldThrottle(now, lastHapticMs[throttleKey] ?: 0L)) return false
            lastHapticMs[throttleKey] = now
        }
        return if (stageSnapshot.hasNewType) {
            performTypedHaptic(view, slotSnapshot.stageMode, stageSnapshot, legacySnapshot, isDown)
        } else if (slotSnapshot.slotEnabledExplicit && slotSnapshot.slotEnabled) {
            performWaveformWithLegacyFallback(view, stageSnapshot.waveform, legacySnapshot)
        } else {
            performLegacyHaptic(view, legacySnapshot)
        }
    }

    private fun performTypedHaptic(
        view: View,
        stageMode: HapticStageMode,
        stage: HapticStageSnapshot,
        legacy: LegacyHapticSnapshot,
        isDown: Boolean
    ): Boolean {
        if (stageMode == HapticStageMode.SINGLE && !isDown) return false
        return when (stage.type) {
            HapticFeedbackType.OFF -> false
            HapticFeedbackType.WAVEFORM -> performWaveformWithLegacyFallback(view, stage.waveform, legacy)
            HapticFeedbackType.SYSTEM -> runSystemHaptic(view, stage.systemStyle)
            HapticFeedbackType.FIXED -> vibrateOneShot(
                view,
                stage.durationMs,
                stage.strength
            )
        }
    }

    private fun performWaveformWithLegacyFallback(
        view: View,
        waveform: WaveformSnapshot,
        legacy: LegacyHapticSnapshot
    ): Boolean = vibrateWaveform(view, waveform) || performLegacyHaptic(view, legacy)

    private fun selectedHapticTypeKey(slot: HapticFeedbackSlot, stageMode: HapticStageMode, isDown: Boolean): String =
        if (stageMode == HapticStageMode.SINGLE) slot.typeKey() else slot.typeKey(isDown)

    internal fun selectedHapticType(
        slot: HapticFeedbackSlot,
        stageMode: HapticStageMode,
        isDown: Boolean
    ): HapticFeedbackType = HapticFeedbackType.normalize(
        ActionConfig.getStringForHook(
            selectedHapticTypeKey(slot, stageMode, isDown),
            HapticFeedbackType.OFF.id
        )
    )

    internal fun selectedHapticStageMode(slot: HapticFeedbackSlot): HapticStageMode {
        val key = slot.stageModeKey()
        val raw = ActionConfig.getStringForHook(key, "")
        if (!raw.isNullOrBlank()) return HapticStageMode.normalize(raw)
        return HapticStageMode.fromLegacyInt(ActionConfig.getIntForHook(key, 1))
    }

    internal fun selectedHapticCurve(
        slot: HapticFeedbackSlot,
        stageMode: HapticStageMode,
        isDown: Boolean
    ): String {
        val presetIndex = ActionConfig.getIntForHook(slot.presetKey(), 1)
        val presetCurve = FeedbackCurvePolicy.PRESETS.getOrNull(presetIndex) ?: FeedbackCurvePolicy.DEFAULT_CURVE
        val baseCurve = ActionConfig.getStringForHook(slot.curveKey(), presetCurve)
        val stageCurve = when (stageMode) {
            HapticStageMode.SINGLE -> baseCurve
            HapticStageMode.DOUBLE -> ActionConfig.getStringForHook(
                slot.curveKey(isDown), baseCurve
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
            durationKey,
            FeedbackCurvePolicy.totalDuration(stageCurve)
        )
        val strength = ActionConfig.getIntForHook(
            strengthKey,
            FeedbackCurvePolicy.peakAmplitude(stageCurve)
        )
        return FeedbackCurvePolicy.withPeakAmplitude(
            FeedbackCurvePolicy.withTotalDuration(stageCurve, duration),
            strength
        )
    }

    private fun selectedSystemStyle(slot: HapticFeedbackSlot, stageMode: HapticStageMode, isDown: Boolean): Int {
        val key = if (stageMode == HapticStageMode.SINGLE) slot.systemStyleKey() else slot.systemStyleKey(isDown)
        return ActionConfig.getIntForHook(
            key,
            ActionConfig.getIntForHook(
                if (isDown) ActionConfig.KEY_HAPTIC_DOWN_SYSTEM_STYLE else ActionConfig.KEY_HAPTIC_UP_SYSTEM_STYLE,
                if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_SYSTEM_STYLE else ActionConfig.DEFAULT_HAPTIC_UP_SYSTEM_STYLE
            )
        )
    }

    private fun selectedDuration(slot: HapticFeedbackSlot, stageMode: HapticStageMode, isDown: Boolean): Int {
        val key = if (stageMode == HapticStageMode.SINGLE) slot.durationKey() else slot.durationKey(isDown)
        return ActionConfig.getIntForHook(
            key,
            ActionConfig.getIntForHook(
                if (isDown) ActionConfig.KEY_HAPTIC_DOWN_DURATION_MS else ActionConfig.KEY_HAPTIC_UP_DURATION_MS,
                if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_DURATION_MS else ActionConfig.DEFAULT_HAPTIC_UP_DURATION_MS
            )
        ).coerceIn(1, 200)
    }

    private fun selectedStrength(slot: HapticFeedbackSlot, stageMode: HapticStageMode, isDown: Boolean): Int {
        val key = if (stageMode == HapticStageMode.SINGLE) slot.strengthKey() else slot.strengthKey(isDown)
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

    private fun ancestorClassNames(view: View): List<String> {
        val parentSnapshot = view.parent
        viewAncestorClassCache[view]?.takeIf { it.parent === parentSnapshot }?.let { return it.names }
        val names = ArrayList<String>(6)
        var parent = parentSnapshot
        var depth = 0
        while (parent is View && depth < 8) {
            names += parent.javaClass.name
            parent = parent.parent
            depth++
        }
        return names.also { viewAncestorClassCache[view] = AncestorClassSnapshot(parentSnapshot, it) }
    }

    private fun isFloatingKeyboardView(view: View): Boolean {
        val parentSnapshot = view.parent
        floatingKeyViewCache[view]?.takeIf { it.parent === parentSnapshot }?.let { return it.floating }
        val result = sequenceOf(view.javaClass.name)
            .plus(ancestorClassNames(view).asSequence())
            .any(::isFloatingKeyboardClassName)
        floatingKeyViewCache[view] = FloatingKeySnapshot(parentSnapshot, result)
        return result
    }

    private fun isFloatingKeyboardClassName(name: String): Boolean {
        return name.startsWith("com.tencent.wetype.plugin.hld.floatview.") ||
            name.contains("FloatView", ignoreCase = true) ||
            name.contains("Floating", ignoreCase = true)
    }

    private fun performLegacyHaptic(view: View, legacy: LegacyHapticSnapshot): Boolean {
        return when (legacy.mode) {
            1 -> runCatching {
                runSystemHaptic(view, legacy.systemStyle)
            }.getOrDefault(false)
            2 -> vibrateOneShot(view, legacy.durationMs, legacy.strength)
            else -> false
        }
    }

    private fun vibrateWaveform(view: View, waveform: WaveformSnapshot): Boolean = runCatching {
        val vibrator = view.context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return@runCatching false
        if (!vibrator.hasVibrator()) return@runCatching false
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(
                VibrationEffect.createWaveform(
                    waveform.timings,
                    waveform.amplitudes,
                    -1
                )
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(waveform.timings, -1)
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
        player.configuredPath = null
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
