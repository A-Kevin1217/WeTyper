package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatBottomBarHideContractsTest {
    private val windowHooks = File("src/main/java/com/xposed/wetypehook/wetype/hook/WeTypeAppearanceHooks.kt").readText()

    private fun block(start: String, end: String): String {
        val startIndex = windowHooks.indexOf(start)
        val endIndex = windowHooks.indexOf(end, startIndex + start.length)
        assertTrue("Missing block start: $start", startIndex >= 0)
        assertTrue("Missing block end: $end", endIndex > startIndex)
        return windowHooks.substring(startIndex, endIndex)
    }

    @Test fun floatBottomBarHideCollapsesHeightWithoutForcingHostGeometry() {
        assertTrue(windowHooks.contains("private data class FloatHiddenBottomViewState"))
        assertTrue(windowHooks.contains("private data class CollapsedBottomBarLayoutSnapshot"))

        val collapse = block(
            "private fun collapseOrdinaryBottomBarForFloat",
            "private fun snapshotBottomBarLayout"
        )
        assertTrue(collapse.contains("background = view.background"))
        assertTrue(collapse.contains("layout = view.layoutParams?.let(::snapshotBottomBarLayout)"))
        assertTrue(collapse.contains("view.visibility = View.GONE"))
        assertTrue(collapse.contains("view.background = null"))
        assertTrue(collapse.contains("collapseBottomBarLayoutForFloat(view)"))
        assertTrue(collapse.contains("view.requestLayout()"))

        val layout = block(
            "private fun collapseBottomBarLayoutForFloat",
            "private fun restoreOrdinaryBottomBarAfterFloat"
        )
        assertTrue(layout.contains("layoutParams.height = 0"))
        assertTrue(layout.contains("margins.topMargin = 0"))
        assertTrue(layout.contains("margins.bottomMargin = 0"))
        assertFalse(layout.contains("layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT"))
        assertFalse(layout.contains("margins.leftMargin = 0"))
    }

    @Test fun floatBottomBarHideIsReappliedAndRestorable() {
        val delayedHide = block(
            "private fun hideOrdinaryBottomBarForFloatNowAndLater",
            "private fun hideOrdinaryBottomBarForFloat"
        )
        assertTrue(delayedHide.contains("WETYPE_FLOAT_BOTTOM_HIDE_DELAYS_MS.forEach"))
        assertTrue(delayedHide.contains("mainHandler.postDelayed"))
        assertTrue(delayedHide.contains("hideOrdinaryBottomBarForFloat(inputMethodService, state)"))

        val restore = block(
            "private fun restoreOrdinaryBottomBarAfterFloat",
            "private fun ensureFloatPopupWindowTransparent"
        )
        assertFalse(restore.contains("restoreCollapsedBottomBarLayout"))
        assertTrue(restore.contains("restoreBottomBarLayoutAfterFloat(view, snapshot.layout)"))
        assertTrue(restore.contains("if (layoutParams.height != 0) return"))
        assertTrue(restore.contains("layoutParams.height = restoredBottomBarHeight(snapshot.height)"))
        assertTrue(restore.contains("height > 0 -> height"))
        assertFalse(restore.contains("layoutParams.width ="))
        assertFalse(restore.contains("leftMargin"))
        assertFalse(restore.contains("rightMargin"))
        assertTrue(restore.contains("view.background = snapshot.background"))
        assertTrue(restore.contains("view.visibility = snapshot.visibility"))
        assertTrue(restore.contains("state.floatPopupHiddenBottomViews.clear()"))
    }
}
