package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatBottomBarHideContractsTest {
    private val windowHooks = File(
        "src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt"
    ).readText()

    private fun block(start: String, end: String): String {
        val startIndex = windowHooks.indexOf(start)
        val endIndex = windowHooks.indexOf(end, startIndex + start.length)
        assertTrue("Missing block start: $start", startIndex >= 0)
        assertTrue("Missing block end: $end", endIndex > startIndex)
        return windowHooks.substring(startIndex, endIndex)
    }

    @Test fun floatPopupDoesNotOwnOrdinaryBottomBarGeometryOrVisibility() {
        assertFalse(windowHooks.contains("WETYPE_FLOAT_BOTTOM_HIDE_DELAYS_MS"))
        assertFalse(windowHooks.contains("FloatHiddenBottomViewState"))
        assertFalse(windowHooks.contains("CollapsedBottomBarLayoutSnapshot"))
        assertFalse(windowHooks.contains("floatPopupHiddenBottomViews"))
        assertFalse(windowHooks.contains("collapseOrdinaryBottomBarForFloat"))
        assertFalse(windowHooks.contains("hideOrdinaryBottomBarForFloat"))
        assertFalse(windowHooks.contains("restoreOrdinaryBottomBarAfterFloat"))
    }

    @Test fun floatPopupInstanceReconciliationOnlyUpdatesOwnedSurfaces() {
        val reconcile = block(
            "private fun registerFloatPopupInstanceListeners",
            "private fun unregisterFloatPopupInstanceListeners"
        )
        assertTrue(reconcile.contains("clearFloatKeyboardReferenceTree(currentDecor, state)"))
        assertTrue(reconcile.contains("updateFloatOverlayLayout(state.floatPopupCarrier, height)"))
        assertTrue(reconcile.contains("updateFloatOverlayLayout(state.floatPopupHighlight, height)"))
        assertFalse(reconcile.contains("visibility = View.GONE"))
        assertFalse(reconcile.contains("layoutParams.height = 0"))
        assertFalse(reconcile.contains("topMargin = 0"))
        assertFalse(reconcile.contains("bottomMargin = 0"))
    }
}
