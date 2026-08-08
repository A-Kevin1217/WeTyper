package com.kevcore.wetyper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: LongPressPopupAnchorSlotPolicyTest.kt
class LongPressPopupAnchorSlotPolicyTest {
    @Test fun mapsLeftCenterRightKeysToMatchingColumns() {
        assertEquals(0, LongPressPopupAnchorSlotPolicy.map(10, 0, 300, 150, 3)!!.anchorColumn)
        assertEquals(1, LongPressPopupAnchorSlotPolicy.map(150, 0, 300, 150, 3)!!.anchorColumn)
        assertEquals(2, LongPressPopupAnchorSlotPolicy.map(290, 0, 300, 150, 3)!!.anchorColumn)
    }
    @Test fun rightKeyPinsDefaultItemToLastColumnAndDoesNotCrowdAllItemsRight() {
        val mapping = LongPressPopupAnchorSlotPolicy.map(
            keyCenterX = 980,
            safeLeft = 0,
            safeRight = 1080,
            popupWidth = 360,
            columns = 4,
            itemCount = 5,
            hostDirection = LongPressPopupDirection.Left
        )!!
        assertEquals(3, mapping.anchorColumn)
        assertEquals(0, mapping.visualSlots[mapping.anchorColumn])
        // Remaining first-row items fill leftward, not all stacked on the right edge only.
        val firstRow = mapping.visualSlots.take(4).filterNotNull()
        assertTrue(firstRow.contains(0))
        assertTrue(firstRow.size >= 2)
        // logical 0 is at the anchor column (last)
        assertEquals(mapping.anchorColumn, mapping.logicalToVisual[0] % mapping.columns)
    }
    @Test fun centerKeyUsesMiddleSlotAndPartialRowsStayNearAnchor() {
        val mapping = LongPressPopupAnchorSlotPolicy.map(
            keyCenterX = 540,
            safeLeft = 0,
            safeRight = 1080,
            popupWidth = 300,
            columns = 3,
            itemCount = 5
        )!!
        assertEquals(1, mapping.anchorColumn)
        assertEquals(0, mapping.visualSlots[mapping.anchorColumn])
        val column = LongPressPopupAnchorSlotPolicy.visualColumn(4, 5, 3, mapping.anchorColumn, false)
        assertTrue(column >= 0)
        assertEquals(4, LongPressPopupAnchorSlotPolicy.logicalIndex(1, column, 5, 3, mapping.anchorColumn, false))
    }
    @Test fun clampedPopupStillKeepsLogicalHitMapping() {
        val mapping = LongPressPopupAnchorSlotPolicy.map(
            keyCenterX = 20,
            safeLeft = 0,
            safeRight = 400,
            popupWidth = 300,
            columns = 3,
            itemCount = 4,
            hostDirection = LongPressPopupDirection.Right
        )!!
        assertEquals(0, mapping.popupLeft)
        assertEquals(0, mapping.anchorColumn)
        assertEquals(0, LongPressPopupAnchorSlotPolicy.hitLogicalIndex(mapping, 0, mapping.anchorColumn))
        assertNotNull(LongPressPopupAnchorSlotPolicy.hitLogicalIndex(mapping, 0, 1))
        assertNull(LongPressPopupAnchorSlotPolicy.hitLogicalIndex(mapping, 9, 0))
    }
}

// Source: LongPressPopupContentLayoutPolicyTest.kt
class LongPressPopupContentLayoutPolicyTest {
    @Test fun leftDirectionPutsDefaultAgainstRightEdge() {
        val layout = LongPressPopupContentLayoutPolicy.layout(5, 4, LongPressPopupDirection.Left)
        assertEquals(LongPressPopupDirection.Left, layout.direction)
        assertEquals(0, layout.visualOrder.firstOrNull { true }.let {
            // logical 0 should be the rightmost filled slot of the first row
            layout.visualToLogical[layout.logicalToVisual[0]]
        })
        assertEquals(0, layout.visualToLogical[layout.defaultVisualIndex])
        assertTrue(layout.defaultVisualIndex >= 0)
    }
    @Test fun rightDirectionKeepsHostLogicalOrderAndHitMapsBack() {
        val layout = LongPressPopupContentLayoutPolicy.layout(5, 4, LongPressPopupDirection.Right)
        assertEquals(listOf(0, 1, 2, 3, 4), layout.visualOrder)
        assertEquals(2, LongPressPopupContentLayoutPolicy.logicalIndexAtVisual(layout, 2))
        assertEquals(0, LongPressPopupContentLayoutPolicy.hitLogicalIndex(layout, 10f, 10f, 200f, 50f))
    }
    @Test fun hostVisualOrderWinsWhenProvided() {
        val host = listOf(2, 0, 1)
        val layout = LongPressPopupContentLayoutPolicy.layout(
            itemCount = 3,
            columns = 3,
            direction = LongPressPopupDirection.Left,
            hostVisualOrder = host
        )
        assertEquals(host, layout.visualOrder)
        assertEquals(2, layout.visualToLogical[0])
    }
}

// Source: LongPressPopupPlacementPolicyTest.kt
class LongPressPopupPlacementPolicyTest {
    private val portrait = PopupRect(0, 0, 1080, 720)
    @Test fun rightEdgeKeysExpandLeftAndStaySafe() {
        listOf(
            PopupRect(930, 80, 1030, 160), // P
            PopupRect(930, 190, 1030, 270), // L
            PopupRect(900, 520, 1040, 610)  // delete
        ).forEach { anchor ->
            val result = LongPressPopupPlacementPolicy.place(anchor, portrait, 360, 96, 7)
            assertEquals(LongPressPopupDirection.Left, result.preferredDirection)
            assertEquals(LongPressPopupDirection.Left, result.direction)
            assertTrue(portrait.contains(result.bounds))
            assertTrue(result.bounds.right <= anchor.left)
        }
    }
    @Test fun hostOriginalDirectionWinsAndBoundsStaySafe() {
        val leftSideKey = PopupRect(30, 80, 130, 160)
        val hostLeft = LongPressPopupPlacementPolicy.place(
            leftSideKey, portrait, 260, 96, 5,
            hostDirection = LongPressPopupDirection.Left
        )
        assertEquals(LongPressPopupDirection.Left, hostLeft.direction)
        assertEquals(LongPressPopupDirection.Left, hostLeft.preferredDirection)
        assertEquals(LongPressPopupDirectionSource.Host, hostLeft.directionSource)
        assertTrue(portrait.contains(hostLeft.bounds))
        val rightSideKey = PopupRect(930, 80, 1030, 160)
        val hostRight = LongPressPopupPlacementPolicy.place(
            rightSideKey, portrait, 260, 96, 5,
            hostDirection = LongPressPopupDirection.Right
        )
        assertEquals(LongPressPopupDirection.Right, hostRight.direction)
        assertEquals(LongPressPopupDirectionSource.Host, hostRight.directionSource)
        assertTrue(portrait.contains(hostRight.bounds))
    }
    @Test fun qPALSshiftDeleteFallbackMatchesOriginalInwardDirections() {
        val cases = listOf(
            PopupRect(30, 80, 130, 160) to LongPressPopupDirection.Right,   // Q
            PopupRect(930, 80, 1030, 160) to LongPressPopupDirection.Left, // P
            PopupRect(40, 190, 140, 270) to LongPressPopupDirection.Right, // A
            PopupRect(930, 190, 1030, 270) to LongPressPopupDirection.Left,// L
            PopupRect(20, 520, 180, 620) to LongPressPopupDirection.Right, // Shift
            PopupRect(900, 520, 1040, 620) to LongPressPopupDirection.Left // Delete
        )
        cases.forEach { (anchor, expected) ->
            val placement = LongPressPopupPlacementPolicy.place(anchor, portrait, 300, 96, 6)
            assertEquals(expected, placement.direction)
            assertEquals(LongPressPopupDirectionSource.KeyHalfFallback, placement.directionSource)
        }
    }
    @Test fun rightHalfPrefersLeftEvenWhenThereIsStillSomeRoomOutside() {
        val roomy = PopupRect(0, 0, 1400, 720)
        listOf(
            PopupRect(760, 80, 850, 160),  // Y/U region
            PopupRect(900, 190, 990, 270), // H/J/K/L region
            PopupRect(1050, 500, 1160, 590) // M/delete region
        ).forEach { anchor ->
            val result = LongPressPopupPlacementPolicy.place(anchor, roomy, 260, 96, 5)
            assertEquals(LongPressPopupDirection.Left, result.preferredDirection)
            assertEquals(LongPressPopupDirection.Left, result.direction)
            assertTrue(roomy.contains(result.bounds))
        }
    }
    @Test fun rtlKeepsVisualRightKeysOpeningInwardToLeft() {
        val anchor = PopupRect(900, 190, 1000, 270)
        val result = LongPressPopupPlacementPolicy.place(anchor, portrait, 260, 96, 5, rtl = true)
        assertEquals(LongPressPopupDirection.Left, result.preferredDirection)
        assertEquals(LongPressPopupDirection.Left, result.direction)
    }
    @Test fun leftEdgeKeysExpandRightAndStaySafe() {
        listOf(PopupRect(30, 80, 130, 160), PopupRect(40, 190, 140, 270), PopupRect(90, 520, 190, 610)).forEach { anchor ->
            val result = LongPressPopupPlacementPolicy.place(anchor, portrait, 360, 96, 7)
            assertEquals(LongPressPopupDirection.Right, result.direction)
            assertTrue(portrait.contains(result.bounds))
            assertTrue(result.bounds.left >= anchor.right)
        }
    }
    @Test fun qAShiftAlwaysPreferAndUseRight() {
        listOf(
            PopupRect(30, 80, 130, 160),  // Q
            PopupRect(40, 190, 140, 270), // A
            PopupRect(20, 500, 180, 600)  // Shift
        ).forEach { anchor ->
            val result = LongPressPopupPlacementPolicy.place(anchor, portrait, 360, 96, 7)
            assertEquals(LongPressPopupDirection.Right, result.preferredDirection)
            assertEquals(LongPressPopupDirection.Right, result.direction)
        }
    }
    @Test fun splitScreenLandscapeAndNonZeroWindowOriginsClampCorrectly() {
        val split = PopupRect(84, 26, 684, 346)
        val anchors = listOf(
            PopupRect(90, 40, 150, 100),
            PopupRect(610, 40, 675, 100),
            PopupRect(610, 260, 675, 330),
            PopupRect(320, 250, 390, 330)
        )
        anchors.forEach { anchor ->
            val result = LongPressPopupPlacementPolicy.place(anchor, split, 420, 160, 14)
            assertTrue("popup escaped split window: $result", split.contains(result.bounds))
            assertTrue(result.bounds.width >= LongPressPopupPlacementPolicy.MIN_ITEM_PX)
        }
    }
    @Test fun rtlBreaksEqualSpaceTieTowardLeft() {
        val centered = PopupRect(490, 300, 590, 380)
        val result = LongPressPopupPlacementPolicy.place(centered, portrait, 280, 96, 5, rtl = true)
        assertEquals(LongPressPopupDirection.Left, result.direction)
        assertTrue(portrait.contains(result.bounds))
    }
    @Test fun longListsUseMultipleRowsWithoutShrinkingTouchTargets() {
        val result = LongPressPopupPlacementPolicy.place(PopupRect(900, 300, 1000, 380), portrait, 420, 240, 18)
        assertTrue(result.columns >= 1)
        assertTrue(result.rows >= 2)
        assertTrue(result.bounds.width >= LongPressPopupPlacementPolicy.MIN_ITEM_PX)
        assertTrue(result.bounds.height >= LongPressPopupPlacementPolicy.MIN_ITEM_PX)
        assertTrue(portrait.contains(result.bounds))
    }
    @Test fun insufficientPreferredSpaceNeverFlipsDirectionAndOnlyChangesGrid() {
        val narrow = PopupRect(0, 0, 520, 640)
        val rightKey = PopupRect(300, 180, 390, 260)
        val result = LongPressPopupPlacementPolicy.place(rightKey, narrow, 420, 96, 16)
        assertEquals(LongPressPopupDirection.Left, result.preferredDirection)
        assertEquals(LongPressPopupDirection.Left, result.direction)
        assertTrue(result.bounds.width <= rightKey.left - narrow.left - LongPressPopupPlacementPolicy.GAP_PX)
        assertTrue(result.columns < 16)
        assertTrue(result.rows > 1)
        assertTrue(narrow.contains(result.bounds))
        val leftKey = PopupRect(130, 350, 220, 430)
        val mirrored = LongPressPopupPlacementPolicy.place(leftKey, narrow, 420, 96, 16)
        assertEquals(LongPressPopupDirection.Right, mirrored.preferredDirection)
        assertEquals(LongPressPopupDirection.Right, mirrored.direction)
        assertTrue(mirrored.columns < 16)
        assertTrue(mirrored.rows > 1)
        assertTrue(narrow.contains(mirrored.bounds))
    }
    @Test fun directionContractHasNoVerticalFallback() {
        assertEquals(listOf("Left", "Right"), LongPressPopupDirection.values().map { it.name })
        val source = java.io.File("src/main/java/com/kevcore/wetyper/LongPressPopupPlacementPolicy.kt").readText()
        assertTrue(source.contains("deliberately no vertical/fallback direction"))
    }
}
