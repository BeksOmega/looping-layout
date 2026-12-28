/*
 * Copyright 2019 Looping Layout
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.bekawestberg.loopinglayout.library

import android.content.Context
import android.graphics.PointF
import android.os.Parcel
import android.os.Parcelable
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * JVM unit tests (via Robolectric) for [LoopingLayoutManager].
 */
@RunWith(RobolectricTestRunner::class)
class LoopingLayoutManagerTest {

    // region Initial Layout & Orientation Matrix

    @Test
    fun initialLayout_verticalNormal_laysOutTopToBottomStartingAtZero() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            reverseLayout = false,
            viewportHeight = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager
        assertTrue(lm.canScrollVertically())
        assertFalse(lm.canScrollHorizontally())
        assertEquals(listOf(0, 1, 2, 3), harness.childAdapterPositionsInVisualOrder())
        assertEquals(0, lm.topLeftIndex)
        assertEquals(3, lm.bottomRightIndex)
        assertEquals(0, lm.anchorIndex)
        assertEquals(3, lm.optAnchorIndex)
        assertEquals(0, lm.getDecoratedTop(lm.findViewByPosition(0)!!))
    }

    @Test
    fun initialLayout_verticalReversed_laysOutBottomToTopStartingAtZero() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            reverseLayout = true,
            viewportHeight = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager
        assertEquals(listOf(3, 2, 1, 0), harness.childAdapterPositionsInVisualOrder())
        assertEquals(3, lm.topLeftIndex)
        assertEquals(0, lm.bottomRightIndex)
        assertEquals(0, lm.anchorIndex)
        assertEquals(3, lm.optAnchorIndex)
        assertEquals(400, lm.getDecoratedBottom(lm.findViewByPosition(0)!!))
    }

    @Test
    fun initialLayout_horizontalLtrNormal_laysOutLeftToRightStartingAtZero() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.HORIZONTAL,
            reverseLayout = false,
            isRtl = false,
            viewportWidth = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager
        assertTrue(lm.canScrollHorizontally())
        assertFalse(lm.canScrollVertically())
        assertFalse(lm.isLayoutRTL)
        assertEquals(listOf(0, 1, 2, 3), harness.childAdapterPositionsInVisualOrder())
        assertEquals(0, lm.topLeftIndex)
        assertEquals(3, lm.bottomRightIndex)
        assertEquals(0, lm.getDecoratedLeft(lm.findViewByPosition(0)!!))
    }

    @Test
    fun initialLayout_horizontalLtrReversed_laysOutRightToLeftStartingAtZero() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.HORIZONTAL,
            reverseLayout = true,
            isRtl = false,
            viewportWidth = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager
        assertEquals(listOf(3, 2, 1, 0), harness.childAdapterPositionsInVisualOrder())
        assertEquals(3, lm.topLeftIndex)
        assertEquals(0, lm.bottomRightIndex)
        assertEquals(400, lm.getDecoratedRight(lm.findViewByPosition(0)!!))
    }

    @Test
    fun initialLayout_horizontalRtlNormal_laysOutRightToLeftStartingAtZero() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.HORIZONTAL,
            reverseLayout = false,
            isRtl = true,
            viewportWidth = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager
        assertTrue(lm.isLayoutRTL)
        assertEquals(listOf(3, 2, 1, 0), harness.childAdapterPositionsInVisualOrder())
        assertEquals(3, lm.topLeftIndex)
        assertEquals(0, lm.bottomRightIndex)
        assertEquals(0, lm.anchorIndex)
        assertEquals(3, lm.optAnchorIndex)
        assertEquals(400, lm.getDecoratedRight(lm.findViewByPosition(0)!!))
    }

    @Test
    fun initialLayout_horizontalRtlReversed_laysOutLeftToRightStartingAtZero() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.HORIZONTAL,
            reverseLayout = true,
            isRtl = true,
            viewportWidth = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager
        assertTrue(lm.isLayoutRTL)
        assertEquals(listOf(0, 1, 2, 3), harness.childAdapterPositionsInVisualOrder())
        assertEquals(0, lm.topLeftIndex)
        assertEquals(3, lm.bottomRightIndex)
        assertEquals(0, lm.anchorIndex)
        assertEquals(3, lm.optAnchorIndex)
        assertEquals(0, lm.getDecoratedLeft(lm.findViewByPosition(0)!!))
    }

    @Test(expected = IllegalArgumentException::class)
    fun constructor_invalidOrientation_throwsIllegalArgumentException() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        LoopingLayoutManager(context, orientation = 99)
    }

    // endregion

    // region Scrolling & Wrapping Across Adapter Boundaries

    @Test
    fun scrollForward_verticalNormal_wrapsAcrossAdapterEnd() {
        // 5 items, viewport 400px, item 100px -> initially [0, 1, 2, 3].
        val harness = createHarness(
            itemCount = 5,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager

        // Scroll forward by 2 items (200px) -> [2, 3, 4, 0].
        harness.scrollBy(200)
        assertEquals(listOf(2, 3, 4, 0), harness.childAdapterPositionsInVisualOrder())
        assertEquals(2, lm.topLeftIndex)
        assertEquals(0, lm.bottomRightIndex)
        assertEquals(4, lm.childCount)

        // Scroll forward another 5 items (full loop) -> back to [2, 3, 4, 0].
        harness.scrollBy(500)
        assertEquals(listOf(2, 3, 4, 0), harness.childAdapterPositionsInVisualOrder())
        assertEquals(4, lm.childCount)
    }

    @Test
    fun scrollBackward_verticalNormal_wrapsAcrossZeroToEnd() {
        val harness = createHarness(
            itemCount = 5,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager

        // Scroll backward by 2 items (-200px) -> [3, 4, 0, 1].
        harness.scrollBy(-200)
        assertEquals(listOf(3, 4, 0, 1), harness.childAdapterPositionsInVisualOrder())
        assertEquals(3, lm.topLeftIndex)
        assertEquals(1, lm.bottomRightIndex)
        assertEquals(4, lm.childCount)
    }

    @Test
    fun scrollBothDirections_horizontalLtrAndRtl_wrapsAndRecyclesProperly() {
        // Horizontal LTR normal: [0, 1, 2, 3].
        val ltr = createHarness(
            itemCount = 5,
            orientation = LoopingLayoutManager.HORIZONTAL,
            isRtl = false,
            viewportWidth = 400,
            itemSize = 100
        )
        ltr.scrollBy(300)
        assertEquals(listOf(3, 4, 0, 1), ltr.childAdapterPositionsInVisualOrder())
        ltr.scrollBy(-300)
        assertEquals(listOf(0, 1, 2, 3), ltr.childAdapterPositionsInVisualOrder())
        assertEquals(4, ltr.layoutManager.childCount)

        // Horizontal RTL normal: [3, 2, 1, 0].
        val rtl = createHarness(
            itemCount = 5,
            orientation = LoopingLayoutManager.HORIZONTAL,
            isRtl = true,
            viewportWidth = 400,
            itemSize = 100
        )
        // Scrolling left (negative dx) reveals higher indices on the left in RTL.
        rtl.scrollBy(-200)
        assertEquals(listOf(0, 4, 3, 2), rtl.childAdapterPositionsInVisualOrder())
        // Scrolling right (positive dx) returns to initial state.
        rtl.scrollBy(200)
        assertEquals(listOf(3, 2, 1, 0), rtl.childAdapterPositionsInVisualOrder())
        assertEquals(4, rtl.layoutManager.childCount)
    }

    @Test
    fun scrollVerticalReversed_wrapsInReversedOrder() {
        // Vertical reversed: visual [3, 2, 1, 0].
        val harness = createHarness(
            itemCount = 5,
            orientation = LoopingLayoutManager.VERTICAL,
            reverseLayout = true,
            viewportHeight = 400,
            itemSize = 100
        )
        // Scrolling up (negative dy) reveals higher indices at top -> [0, 4, 3, 2].
        harness.scrollBy(-200)
        assertEquals(listOf(0, 4, 3, 2), harness.childAdapterPositionsInVisualOrder())
        // Scrolling down (positive dy) moves back -> [3, 2, 1, 0].
        harness.scrollBy(200)
        assertEquals(listOf(3, 2, 1, 0), harness.childAdapterPositionsInVisualOrder())
    }

    @Test
    fun scrollBy_zeroDelta_leavesLayoutUnchanged() {
        val harness = createHarness(itemCount = 6, orientation = LoopingLayoutManager.VERTICAL)
        val before = harness.childAdapterPositionsInVisualOrder()
        harness.scrollBy(0)
        assertEquals(before, harness.childAdapterPositionsInVisualOrder())
    }

    // endregion

    // region scrollToPosition & computeScrollVectorForPosition

    @Test
    fun scrollToPosition_defaultDecider_bringsTargetIntoViewViaShortestRoute() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager

        // Target 6 is closer to bottomRightIndex(3) -> placed at bottom edge: [3, 4, 5, 6].
        lm.scrollToPosition(6)
        harness.layout()
        assertEquals(listOf(3, 4, 5, 6), harness.childAdapterPositionsInVisualOrder())
        assertEquals(3, lm.topLeftIndex)
        assertEquals(6, lm.bottomRightIndex)

        // Target 1 is closer to topLeftIndex(3) -> placed at top edge: [1, 2, 3, 4].
        lm.scrollToPosition(1)
        harness.layout()
        assertEquals(listOf(1, 2, 3, 4), harness.childAdapterPositionsInVisualOrder())
    }

    @Test
    fun scrollToPosition_acrossSeam_wrapsCorrectly() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager

        // From [0, 1, 2, 3], target 9 is 1 away over the seam from topLeftIndex(0) -> [9, 0, 1, 2].
        lm.scrollToPosition(9)
        harness.layout()
        assertEquals(listOf(9, 0, 1, 2), harness.childAdapterPositionsInVisualOrder())
    }

    @Test
    fun scrollToPosition_customStrategies_placesAtAnchorOrOppositeAnchorEdge() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager

        // Force anchor edge (top): [6, 7, 8, 9].
        lm.scrollToPosition(6, ::addViewsAtAnchorEdge)
        harness.layout()
        assertEquals(listOf(6, 7, 8, 9), harness.childAdapterPositionsInVisualOrder())

        // Force opposite anchor edge (bottom): [9, 0, 1, 2].
        lm.scrollToPosition(2, ::addViewsAtOptAnchorEdge)
        harness.layout()
        assertEquals(listOf(9, 0, 1, 2), harness.childAdapterPositionsInVisualOrder())
    }

    @Test
    fun scrollToPosition_alreadyFullyVisible_isNoOp() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager

        lm.scrollToPosition(2)
        harness.layout()
        assertEquals(listOf(0, 1, 2, 3), harness.childAdapterPositionsInVisualOrder())
    }

    @Test
    fun computeScrollVectorForPosition_returnsExpectedAxisAndDirection() {
        val vert = createHarness(itemCount = 10, orientation = LoopingLayoutManager.VERTICAL)
        assertEquals(PointF(0f, 1f), vert.layoutManager.computeScrollVectorForPosition(5))
        assertEquals(PointF(0f, -1f), vert.layoutManager.computeScrollVectorForPosition(9))

        val horiz = createHarness(itemCount = 10, orientation = LoopingLayoutManager.HORIZONTAL)
        assertEquals(PointF(1f, 0f), horiz.layoutManager.computeScrollVectorForPosition(5))
        assertEquals(PointF(-1f, 0f), horiz.layoutManager.computeScrollVectorForPosition(9))
    }

    // endregion

    // region Visibility Queries

    @Test
    fun findVisibleItemPositions_fullyAndPartiallyVisible() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager

        // Initially [0, 1, 2, 3] are all completely visible.
        assertEquals(0, lm.findFirstVisibleItemPosition())
        assertEquals(3, lm.findLastVisibleItemPosition())
        assertEquals(0, lm.findFirstCompletelyVisibleItemPosition())
        assertEquals(3, lm.findLastCompletelyVisibleItemPosition())

        // Scroll 50px: 0 is partially visible at top, [1, 2, 3] are completely visible, 4 is partially visible at bottom.
        harness.scrollBy(50)
        assertEquals(0, lm.findFirstVisibleItemPosition())
        assertEquals(4, lm.findLastVisibleItemPosition())
        assertEquals(1, lm.findFirstCompletelyVisibleItemPosition())
        assertEquals(3, lm.findLastCompletelyVisibleItemPosition())
    }

    // endregion

    // region State Save / Restore & Accessibility Metrics

    @Test
    fun saveAndRestoreInstanceState_preservesAnchorIndexAndScrollOffset() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100
        )
        // Scroll 150px -> item 1 is at top with 50px hidden (top = -50).
        harness.scrollBy(150)
        val savedState = harness.layoutManager.onSaveInstanceState()
        assertNotNull(savedState)

        // Restore into a fresh RecyclerView + LoopingLayoutManager.
        val restored = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100,
            performInitialLayout = false
        )
        restored.layoutManager.onRestoreInstanceState(savedState)
        restored.layout()

        assertEquals(1, restored.layoutManager.topLeftIndex)
        assertEquals(-50, restored.layoutManager.getDecoratedTop(restored.layoutManager.findViewByPosition(1)!!))
    }

    @Test
    fun saveAndRestoreInstanceState_repeatedParcelRoundTrip_preservesPosition() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100
        )
        // Scroll 150px -> item 1 is at top with 50px hidden (top = -50).
        harness.scrollBy(150)
        val savedState = harness.layoutManager.onSaveInstanceState()
        assertNotNull(savedState)

        // Round-trip twice before any layout pass runs (regression test for issue #67).
        val firstRestored = parcelRoundTrip(savedState!!)
        assertNotNull(firstRestored)
        val secondRestored = parcelRoundTrip(firstRestored!!)
        assertNotNull(secondRestored)

        val restored = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100,
            performInitialLayout = false
        )
        restored.layoutManager.onRestoreInstanceState(secondRestored)
        restored.layout()

        assertEquals(1, restored.layoutManager.topLeftIndex)
        assertEquals(-50, restored.layoutManager.getDecoratedTop(restored.layoutManager.findViewByPosition(1)!!))
    }

    @Suppress("DEPRECATION")
    private fun parcelRoundTrip(parcelable: Parcelable): Parcelable? {
        val parcel = Parcel.obtain()
        return try {
            parcel.writeParcelable(parcelable, 0)
            parcel.setDataPosition(0)
            parcel.readParcelable(parcelable.javaClass.classLoader)
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun scrollMetrics_returnZeroWhenEmptyAndNonZeroWhenLaidOut() {
        val unlaidOut = createHarness(itemCount = 5, performInitialLayout = false)
        val emptyState = RecyclerView.State()
        assertEquals(0, unlaidOut.layoutManager.computeVerticalScrollOffset(emptyState))
        assertEquals(0, unlaidOut.layoutManager.computeVerticalScrollRange(emptyState))
        assertEquals(0, unlaidOut.layoutManager.computeVerticalScrollExtent(emptyState))
        assertNull(unlaidOut.layoutManager.onSaveInstanceState())

        val laidOut = createHarness(itemCount = 5, performInitialLayout = true)
        assertTrue(laidOut.layoutManager.computeVerticalScrollOffset(emptyState) > 0)
        assertTrue(laidOut.layoutManager.computeVerticalScrollRange(emptyState) > 0)
        assertEquals(0, laidOut.layoutManager.computeVerticalScrollExtent(emptyState))
    }

    // endregion

    // region Edge Cases: Small Adapters, Empty Layout, Padding, Direction Conversion

    @Test
    fun smallAdapter_singleItem_fillsViewportAndScrollsInfinitely() {
        val harness = createHarness(
            itemCount = 1,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100
        )
        assertEquals(listOf(0, 0, 0, 0), harness.childAdapterPositionsInVisualOrder())
        harness.scrollBy(250)
        assertEquals(5, harness.layoutManager.childCount)
        assertTrue(harness.childAdapterPositionsInVisualOrder().all { it == 0 })
        harness.scrollBy(-500)
        assertTrue(harness.childAdapterPositionsInVisualOrder().all { it == 0 })
    }

    @Test
    fun smallAdapter_twoAndThreeItems_repeatsAcrossViewport() {
        val twoItem = createHarness(
            itemCount = 2,
            orientation = LoopingLayoutManager.HORIZONTAL,
            viewportWidth = 400,
            itemSize = 100
        )
        assertEquals(listOf(0, 1, 0, 1), twoItem.childAdapterPositionsInVisualOrder())
        twoItem.scrollBy(100)
        assertEquals(listOf(1, 0, 1, 0), twoItem.childAdapterPositionsInVisualOrder())

        val threeItem = createHarness(
            itemCount = 3,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100
        )
        assertEquals(listOf(0, 1, 2, 0), threeItem.childAdapterPositionsInVisualOrder())
        threeItem.scrollBy(-100)
        assertEquals(listOf(2, 0, 1, 2), threeItem.childAdapterPositionsInVisualOrder())
    }

    @Test
    fun emptyAdapter_handlesLayoutAndScrollSafely() {
        val harness = createHarness(
            itemCount = 0,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportWidth = 400,
            viewportHeight = 400
        )
        val lm = harness.layoutManager
        assertEquals(0, lm.childCount)
        assertEquals(Int.MAX_VALUE, lm.findFirstVisibleItemPosition())
        assertEquals(0, lm.findLastVisibleItemPosition())
        assertNull(lm.onSaveInstanceState())

        // Scrolling when childCount == 0 should safely be a no-op.
        harness.scrollBy(100)
        assertEquals(0, lm.childCount)
    }

    @Test
    fun populatedToEmptyAdapter_recyclesAllViewsAndResetsIndices() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportWidth = 400,
            viewportHeight = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager

        // Scroll so both topLeftIndex and bottomRightIndex are non-zero.
        harness.scrollBy(200)
        assertEquals(4, lm.childCount)
        assertEquals(2, lm.topLeftIndex)
        assertEquals(5, lm.bottomRightIndex)

        // Empty the adapter and re-layout.
        harness.adapter.count = 0
        harness.adapter.notifyDataSetChanged()
        harness.layout()

        assertEquals(0, lm.childCount)
        assertEquals(0, lm.topLeftIndex)
        assertEquals(0, lm.bottomRightIndex)
    }

    @Test
    fun relayout_resizedSmallerAnchorItem_clampsOffsetAndKeepsIndicesSynced() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportWidth = 400,
            viewportHeight = 400,
            itemSize = 200
        )
        val lm = harness.layoutManager

        // Scroll to item 2 with 150px hidden at the top edge.
        harness.scrollBy(200 * 2 + 150)
        assertEquals(2, lm.topLeftIndex)
        assertEquals(-150, lm.getDecoratedTop(lm.getChildAt(0)!!))

        // Shrink items to 100px (smaller than the 150px scrollOffset) and re-layout.
        harness.adapter.itemSize = 100
        harness.adapter.notifyDataSetChanged()
        harness.layout()

        // Item 2 should remain visible (offset clamped to 99px, leaving 1px visible) and stay
        // synced with topLeftIndex across subsequent re-layouts and scrolls.
        assertEquals(2, lm.topLeftIndex)
        val firstChild = lm.getChildAt(0)!!
        assertEquals(2, lm.getPosition(firstChild))
        assertEquals(-99, lm.getDecoratedTop(firstChild))
        assertEquals(1, lm.getDecoratedBottom(firstChild))
        assertTrue(lm.getDecoratedBottom(lm.getChildAt(lm.childCount - 1)!!) >= 400)

        // A second re-layout should preserve the clamped offset and index without drifting.
        harness.adapter.notifyDataSetChanged()
        harness.layout()
        assertEquals(2, lm.topLeftIndex)
        assertEquals(2, lm.getPosition(lm.getChildAt(0)!!))
        assertEquals(-99, lm.getDecoratedTop(lm.getChildAt(0)!!))
    }

    @Test
    fun padding_isRespectedForLayoutDimensionsAndChildEdges() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportWidth = 400,
            viewportHeight = 440,
            itemSize = 100,
            paddingLeft = 10,
            paddingTop = 20,
            paddingRight = 15,
            paddingBottom = 20
        )
        val lm = harness.layoutManager
        assertEquals(375, lm.layoutWidth)
        assertEquals(400, lm.layoutHeight)
        assertEquals(listOf(0, 1, 2, 3), harness.childAdapterPositionsInVisualOrder())
        val firstView = lm.findViewByPosition(0)!!
        assertEquals(20, lm.getDecoratedTop(firstView))
        assertEquals(10, lm.getDecoratedLeft(firstView))
    }

    @Test
    fun convertDirections_isConsistentAcrossConfigurations() {
        val normal = createHarness(orientation = LoopingLayoutManager.VERTICAL, reverseLayout = false).layoutManager
        assertEquals(
            LoopingLayoutManager.TOWARDS_BOTTOM_RIGHT,
            normal.convertAdapterDirToMovementDir(LoopingLayoutManager.TOWARDS_HIGHER_INDICES)
        )
        assertEquals(
            LoopingLayoutManager.TOWARDS_HIGHER_INDICES,
            normal.convertMovementDirToAdapterDir(LoopingLayoutManager.TOWARDS_BOTTOM_RIGHT)
        )

        val reversed = createHarness(orientation = LoopingLayoutManager.VERTICAL, reverseLayout = true).layoutManager
        assertEquals(
            LoopingLayoutManager.TOWARDS_TOP_LEFT,
            reversed.convertAdapterDirToMovementDir(LoopingLayoutManager.TOWARDS_HIGHER_INDICES)
        )
        assertEquals(
            LoopingLayoutManager.TOWARDS_HIGHER_INDICES,
            reversed.convertMovementDirToAdapterDir(LoopingLayoutManager.TOWARDS_TOP_LEFT)
        )
    }

    // endregion
}
