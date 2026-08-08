package com.kevcore.wetyper

import android.view.View
import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.hookAfter
import com.xposed.wetypehook.xposed.hookAllConstructors
import com.xposed.wetypehook.xposed.loadClassOrNull
import java.util.Collections
import java.util.WeakHashMap

/** Observes the verified voice overlay without rewriting the host 123 key or anchored card. */
object ModernVoiceUiHooks {
    @Volatile private var installed = false
    @Volatile private var managerSingleton: Any? = null
    @Volatile private var lastVisible = false
    private val roots = Collections.synchronizedMap(WeakHashMap<View, VoiceRootState>())
    private val managerActiveMethods = arrayOf("c2", "f2", "j2", "b2")
    private val managerInactiveMethods = arrayOf("e2")

    private data class VoiceRootState(
        var active: Boolean = false,
        var attachListenerInstalled: Boolean = false
    )

    fun install(classLoader: ClassLoader) {
        if (installed) return
        val clazz = loadClassOrNull(VoiceUiPolicy.ROOT_CLASS, classLoader) ?: return
        installManagerStateHooks(classLoader)
        hookAllConstructors(clazz) { param ->
            (param.thisObject as? View)?.let { updateState(it, reason = "constructor") }
        }
        hookVoiceRootMethod(clazz, "H", Boolean::class.javaPrimitiveType!!) { param ->
            val view = param.thisObject as? View ?: return@hookVoiceRootMethod
            val hide = param.args.firstOrNull() as? Boolean ?: return@hookVoiceRootMethod
            updateState(view, explicitActive = !hide, reason = "H")
        }
        hookVoiceRootMethod(clazz, "Q") { param ->
            (param.thisObject as? View)?.let { updateState(it, reason = "Q") }
        }
        hookVoiceRootMethod(clazz, "onAttachedToWindow") { param ->
            (param.thisObject as? View)?.let { updateState(it, reason = "attached") }
        }
        hookVoiceRootMethod(clazz, "onVisibilityChanged", View::class.java, Int::class.javaPrimitiveType!!) { param ->
            val view = param.thisObject as? View ?: return@hookVoiceRootMethod
            val visibility = param.args.getOrNull(1) as? Int ?: return@hookVoiceRootMethod
            updateState(view, explicitActive = if (visibility == View.VISIBLE) null else false, reason = "visibility")
        }
        View::class.java.getMethod("setVisibility", Int::class.javaPrimitiveType).hookAfter { param ->
            val view = param.thisObject as? View ?: return@hookAfter
            if (view.javaClass.name == VoiceUiPolicy.ROOT_CLASS) {
                val visibility = param.args.firstOrNull() as? Int ?: return@hookAfter
                updateState(view, explicitActive = if (visibility == View.VISIBLE) null else false, reason = "setVisibility")
            }
        }
        installed = true
        Log.i("Success: Hook verified ImeVoiceView active state owner")
    }

    fun isVoiceUiVisible(): Boolean = lastVisible

    private fun installManagerStateHooks(classLoader: ClassLoader) {
        val managerClass = loadClassOrNull("com.tencent.wetype.plugin.hld.voice.C2653j", classLoader) ?: return
        managerSingleton = runCatching {
            managerClass.getDeclaredField("f41673k").apply { isAccessible = true }.get(null)
        }.getOrNull()
        managerClass.declaredMethods
            .filter { it.name == "V2" && it.parameterTypes.size == 1 && it.returnType == Void.TYPE }
            .forEach { method ->
                method.isAccessible = true
                method.hookAfter { updateVisibleFromStatus(paramStatusName(it.args.firstOrNull()), reason = "manager.V2") }
            }
    }

    private fun hookVoiceRootMethod(clazz: Class<*>, name: String, vararg params: Class<*>, callback: (com.xposed.wetypehook.xposed.HookParam) -> Unit) {
        runCatching {
            clazz.getDeclaredMethod(name, *params).apply {
                isAccessible = true
                hookAfter(callback)
            }
        }
    }

    private fun updateAllRoots(reason: String) {
        val visible = synchronized(roots) {
            roots.keys.any { view -> updateStateLocked(view, null) }
        }
        updateVisible(visible, reason)
    }

    private fun updateState(view: View, explicitActive: Boolean? = null, reason: String) {
        if (view.javaClass.name != VoiceUiPolicy.ROOT_CLASS || resourceEntryName(view) != VoiceUiPolicy.ROOT_ID) return
        val visible = synchronized(roots) {
            val state = roots.getOrPut(view) { VoiceRootState() }
            installAttachListener(view, state)
            state.active = updateStateLocked(view, explicitActive)
            roots.entries.removeAll { !it.key.isAttachedToWindow }
            roots.values.any { it.active }
        }
        updateVisible(visible, reason)
    }

    private fun installAttachListener(view: View, state: VoiceRootState) {
        if (state.attachListenerInstalled) return
        state.attachListenerInstalled = true
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                updateState(v, reason = "attach-listener")
            }

            override fun onViewDetachedFromWindow(v: View) {
                synchronized(roots) { roots.remove(v) }
                updateVisible(hasActiveRoot(), "detach-listener")
                v.removeOnAttachStateChangeListener(this)
            }
        })
    }

    private fun updateStateLocked(view: View, explicitActive: Boolean?): Boolean {
        val baseVisible = view.isAttachedToWindow && view.visibility == View.VISIBLE && view.alpha > 0f
        if (!baseVisible) return false
        resolveManagerActive()?.let { return it }
        return explicitActive == true
    }

    private fun hasAttachedRoot(): Boolean = synchronized(roots) {
        roots.keys.any { it.isAttachedToWindow }
    }

    private fun hasActiveRoot(): Boolean = synchronized(roots) {
        roots.entries.removeAll { !it.key.isAttachedToWindow }
        roots.values.any { it.active }
    }

    private fun updateVisible(visible: Boolean, reason: String) {
        val changed = setVisible(visible)
        if (changed) {
            ModernKeyLabelHooks.onVoiceUiStateChanged()
            Log.i("Diagnostic: voiceUiActive=$visible reason=$reason")
        }
    }

    private fun updateVisibleFromStatus(statusName: String?, reason: String) {
        if (statusName == null) {
            updateAllRoots(reason)
            return
        }
        val active = statusName !in setOf("NORMAL", "ANIMATION_START", "ANIMATION_END")
        updateVisible(active && hasAttachedRoot(), "$reason.$statusName")
    }

    private fun setVisible(visible: Boolean): Boolean {
        if (lastVisible == visible) return false
        lastVisible = visible
        return true
    }

    private fun resolveManagerActive(): Boolean? {
        val manager = managerSingleton ?: return null
        val active = managerActiveMethods.any { invokeBoolean(manager, it) == true }
        if (active) return true
        val inactive = managerInactiveMethods.any { invokeBoolean(manager, it) == true }
        return if (inactive) false else null
    }

    private fun invokeBoolean(target: Any, name: String): Boolean? =
        runCatching {
            target.javaClass.getDeclaredMethod(name).apply { isAccessible = true }.invoke(target) as? Boolean
        }.getOrNull()

    private fun paramStatusName(value: Any?): String? =
        runCatching { (value as? Enum<*>)?.name ?: value?.toString()?.substringAfterLast('.') }.getOrNull()

    private fun resourceEntryName(view: View): String? {
        if (view.id == View.NO_ID || view.id == 0) return null
        return runCatching { view.resources.getResourceEntryName(view.id) }.getOrNull()
    }
}
