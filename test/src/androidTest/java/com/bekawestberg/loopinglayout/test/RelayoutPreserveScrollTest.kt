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

package com.bekawestberg.loopinglayout.test

import android.content.Context
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.ActivityTestRule
import com.bekawestberg.loopinglayout.library.LoopingLayoutManager
import com.bekawestberg.loopinglayout.test.androidTest.utils.RecyclerViewActions
import com.bekawestberg.loopinglayout.test.androidTest.utils.setAdapter
import com.bekawestberg.loopinglayout.test.androidTest.utils.setRtl
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class RelayoutPreserveScrollTest {

    private val HORIZ = LoopingLayoutManager.HORIZONTAL
    private val VERT = LoopingLayoutManager.VERTICAL

    @get:Rule
    var activityRule = ActivityTestRule(ActivityGeneric::class.java)

    private data class AnchorSnapshot(
        val anchorIndex: Int,
        val anchorViewPosition: Int,
        val anchorOffset: Int,
        val topLeftIndex: Int,
        val bottomRightIndex: Int,
        val viewportFilled: Boolean
    )

    private class TrackingLoopingLayoutManager(
        context: Context,
        orientation: Int,
        reverseLayout: Boolean
    ) : LoopingLayoutManager(context, orientation, reverseLayout) {
        @Volatile
        var onLayoutCompletedCallback: (() -> Unit)? = null

        override fun onLayoutCompleted(state: RecyclerView.State?) {
            super.onLayoutCompleted(state)
            onLayoutCompletedCallback?.invoke()
        }
    }

    @Test
    fun horiz_ltr_notRev_manualScroll_preservesOffset() {
        assertManualScrollPreservesOffset(HORIZ, rtl = false, reverseLayout = false)
    }

    @Test
    fun horiz_ltr_rev_manualScroll_preservesOffset() {
        assertManualScrollPreservesOffset(HORIZ, rtl = false, reverseLayout = true)
    }

    @Test
    fun horiz_rtl_notRev_manualScroll_preservesOffset() {
        assertManualScrollPreservesOffset(HORIZ, rtl = true, reverseLayout = false)
    }

    @Test
    fun horiz_rtl_rev_manualScroll_preservesOffset() {
        assertManualScrollPreservesOffset(HORIZ, rtl = true, reverseLayout = true)
    }

    @Test
    fun vert_notRev_manualScroll_preservesOffset() {
        assertManualScrollPreservesOffset(VERT, rtl = false, reverseLayout = false)
    }

    @Test
    fun vert_rev_manualScroll_preservesOffset() {
        assertManualScrollPreservesOffset(VERT, rtl = false, reverseLayout = true)
    }

    @Test
    fun horiz_ltr_notRev_smoothScroll_preservesOffset() {
        assertSmoothScrollPreservesOffset(HORIZ, rtl = false, reverseLayout = false)
    }

    @Test
    fun horiz_ltr_rev_smoothScroll_preservesOffset() {
        assertSmoothScrollPreservesOffset(HORIZ, rtl = false, reverseLayout = true)
    }

    @Test
    fun horiz_rtl_notRev_smoothScroll_preservesOffset() {
        assertSmoothScrollPreservesOffset(HORIZ, rtl = true, reverseLayout = false)
    }

    @Test
    fun horiz_rtl_rev_smoothScroll_preservesOffset() {
        assertSmoothScrollPreservesOffset(HORIZ, rtl = true, reverseLayout = true)
    }

    @Test
    fun vert_notRev_smoothScroll_preservesOffset() {
        assertSmoothScrollPreservesOffset(VERT, rtl = false, reverseLayout = false)
    }

    @Test
    fun vert_rev_smoothScroll_preservesOffset() {
        assertSmoothScrollPreservesOffset(VERT, rtl = false, reverseLayout = true)
    }

    @Test
    fun adapterShrink_pastAnchorIndex_clampsIndicesAndResetsOffset() {
        val adapter = setAdapter(Array(16) { it.toString() }, Array(16) { 250 })
        val layoutManager = setTrackingLayoutManager(VERT, false)

        onView(withId(R.id.recycler))
            .perform(RecyclerViewActions.scrollBy(y = 250 * 8 + 75))

        val beforeShrink = captureAnchorSnapshot(layoutManager)
        assertEquals(8, beforeShrink.anchorIndex)
        assertEquals(75, beforeShrink.anchorOffset)

        runAndAwaitRelayout(layoutManager) {
            adapter.updateData(Array(3) { it.toString() }, Array(3) { 250 })
            adapter.notifyDataSetChanged()
        }

        val afterShrink = captureAnchorSnapshot(layoutManager)
        assertEquals(2, afterShrink.anchorIndex)
        assertEquals(0, afterShrink.anchorOffset)
        assertTrue(afterShrink.topLeftIndex in 0 until 3)
        assertTrue(afterShrink.bottomRightIndex in 0 until 3)
        assertTrue(afterShrink.viewportFilled)
    }

    @Test
    fun emptyAdapter_notifyDataSetChanged_clearsViewsAndResetsIndices() {
        val adapter = setAdapter(Array(16) { it.toString() }, Array(16) { 250 })
        val layoutManager = setTrackingLayoutManager(VERT, false)

        onView(withId(R.id.recycler))
            .perform(RecyclerViewActions.scrollBy(y = 325))

        runAndAwaitRelayout(layoutManager) {
            adapter.updateData(emptyArray(), emptyArray())
            adapter.notifyDataSetChanged()
        }

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            assertEquals(0, layoutManager.childCount)
            assertEquals(0, layoutManager.topLeftIndex)
            assertEquals(0, layoutManager.bottomRightIndex)
        }

        runAndAwaitRelayout(layoutManager) {
            adapter.updateData(Array(6) { it.toString() }, Array(6) { 250 })
            adapter.notifyDataSetChanged()
        }

        val afterRepopulate = captureAnchorSnapshot(layoutManager)
        assertEquals(0, afterRepopulate.anchorIndex)
        assertEquals(0, afterRepopulate.anchorOffset)
        assertTrue(afterRepopulate.viewportFilled)
    }

    @Test
    fun resizedSmallerAnchorItem_clampsOffsetAndKeepsIndicesSynced() {
        val adapter = setAdapter(Array(16) { it.toString() }, Array(16) { 250 })
        val layoutManager = setTrackingLayoutManager(VERT, false)

        onView(withId(R.id.recycler))
            .perform(RecyclerViewActions.scrollBy(y = 250 * 2 + 150))

        val beforeResize = captureAnchorSnapshot(layoutManager)
        assertEquals(2, beforeResize.anchorIndex)
        assertEquals(150, beforeResize.anchorOffset)

        runAndAwaitRelayout(layoutManager) {
            val sizes = Array(16) { if (it == 2) 100 else 250 }
            adapter.updateData(Array(16) { it.toString() }, sizes)
            adapter.notifyItemChanged(2)
        }

        val afterResize = captureAnchorSnapshot(layoutManager)
        assertEquals(2, afterResize.anchorIndex)
        assertEquals(2, afterResize.anchorViewPosition)
        assertEquals(99, afterResize.anchorOffset)
        assertTrue(afterResize.viewportFilled)

        // A subsequent re-layout should remain synced with the visible anchor view.
        runAndAwaitRelayout(layoutManager) {
            adapter.notifyDataSetChanged()
        }

        val afterSecondRelayout = captureAnchorSnapshot(layoutManager)
        assertSnapshotMatches("subsequent relayout after resize", afterResize, afterSecondRelayout)
    }

    private fun assertManualScrollPreservesOffset(
        orientation: Int,
        rtl: Boolean,
        reverseLayout: Boolean
    ) {
        val adapter = setAdapter(Array(16) { it.toString() }, Array(16) { 250 })
        if (rtl) {
            setRtl()
        }
        val layoutManager = setTrackingLayoutManager(orientation, reverseLayout)

        val forwardMovementDir = layoutManager.convertAdapterDirToMovementDir(
            LoopingLayoutManager.TOWARDS_HIGHER_INDICES
        )
        val scrollDelta = forwardMovementDir * 325
        if (orientation == HORIZ) {
            onView(withId(R.id.recycler))
                .perform(RecyclerViewActions.scrollBy(x = scrollDelta))
        } else {
            onView(withId(R.id.recycler))
                .perform(RecyclerViewActions.scrollBy(y = scrollDelta))
        }

        val before = captureAnchorSnapshot(layoutManager)
        assertTrue("Expected non-zero scroll offset before re-layout", before.anchorOffset > 0)
        assertTrue("Expected viewport to be filled before re-layout", before.viewportFilled)

        runAndAwaitRelayout(layoutManager) {
            adapter.notifyItemRangeChanged(0, adapter.itemCount)
        }

        val afterRangeChanged = captureAnchorSnapshot(layoutManager)
        assertSnapshotMatches("notifyItemRangeChanged", before, afterRangeChanged)

        runAndAwaitRelayout(layoutManager) {
            adapter.notifyDataSetChanged()
        }

        val afterDataSetChanged = captureAnchorSnapshot(layoutManager)
        assertSnapshotMatches("notifyDataSetChanged", before, afterDataSetChanged)
    }

    private fun assertSmoothScrollPreservesOffset(
        orientation: Int,
        rtl: Boolean,
        reverseLayout: Boolean
    ) {
        val adapter = setAdapter(Array(16) { it.toString() }, Array(16) { 250 })
        if (rtl) {
            setRtl()
        }
        val layoutManager = setTrackingLayoutManager(orientation, reverseLayout)
        val recycler = activityRule.activity.findViewById<RecyclerView>(R.id.recycler)

        // Smooth scroll to an item, then stop mid-scroll once we have a non-zero offset so that
        // LoopingSmoothScroller.onStop() runs while extraLayoutSpace views are still attached.
        val stoppedLatch = CountDownLatch(1)
        val listener = object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val snap = readAnchorSnapshotOnMainThread(layoutManager)
                if (snap.anchorIndex != 0 && snap.anchorOffset > 0) {
                    recyclerView.stopScroll()
                }
            }

            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    stoppedLatch.countDown()
                }
            }
        }

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            recycler.addOnScrollListener(listener)
            recycler.smoothScrollToPosition(8)
        }
        assertTrue(
            "Timed out waiting for smooth scroll to stop",
            stoppedLatch.await(10, TimeUnit.SECONDS)
        )
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            recycler.removeOnScrollListener(listener)
        }
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()

        val before = captureAnchorSnapshot(layoutManager)
        assertTrue("Expected non-zero scroll offset after smooth scroll", before.anchorOffset > 0)
        assertTrue("Expected viewport to be filled after smooth scroll", before.viewportFilled)

        runAndAwaitRelayout(layoutManager) {
            adapter.notifyItemRangeChanged(0, adapter.itemCount)
        }

        val afterRangeChanged = captureAnchorSnapshot(layoutManager)
        assertSnapshotMatches("notifyItemRangeChanged after smooth scroll", before, afterRangeChanged)

        runAndAwaitRelayout(layoutManager) {
            adapter.notifyDataSetChanged()
        }

        val afterDataSetChanged = captureAnchorSnapshot(layoutManager)
        assertSnapshotMatches("notifyDataSetChanged after smooth scroll", before, afterDataSetChanged)
    }

    private fun setTrackingLayoutManager(
        orientation: Int,
        reverseLayout: Boolean
    ): TrackingLoopingLayoutManager {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val layoutManager = TrackingLoopingLayoutManager(context, orientation, reverseLayout)
        onView(withId(R.id.recycler))
            .perform(RecyclerViewActions.setLayoutManager(layoutManager))
        return layoutManager
    }

    private fun runAndAwaitRelayout(
        layoutManager: TrackingLoopingLayoutManager,
        action: () -> Unit
    ) {
        val latch = CountDownLatch(1)
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            layoutManager.onLayoutCompletedCallback = {
                layoutManager.onLayoutCompletedCallback = null
                latch.countDown()
            }
            action()
        }
        val completed = latch.await(10, TimeUnit.SECONDS)
        if (!completed) {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                layoutManager.onLayoutCompletedCallback = null
            }
        }
        assertTrue("Timed out waiting for RecyclerView re-layout", completed)
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
    }

    private fun assertSnapshotMatches(
        label: String,
        expected: AnchorSnapshot,
        actual: AnchorSnapshot
    ) {
        assertEquals("$label: anchorIndex changed", expected.anchorIndex, actual.anchorIndex)
        assertEquals(
            "$label: anchor view position changed",
            expected.anchorViewPosition,
            actual.anchorViewPosition
        )
        assertEquals("$label: anchorOffset changed", expected.anchorOffset, actual.anchorOffset)
        assertEquals("$label: topLeftIndex changed", expected.topLeftIndex, actual.topLeftIndex)
        assertEquals(
            "$label: bottomRightIndex changed",
            expected.bottomRightIndex,
            actual.bottomRightIndex
        )
        assertTrue("$label: viewport not filled", actual.viewportFilled)
    }

    private fun captureAnchorSnapshot(layoutManager: LoopingLayoutManager): AnchorSnapshot {
        lateinit var snapshot: AnchorSnapshot
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            snapshot = readAnchorSnapshotOnMainThread(layoutManager)
        }
        return snapshot
    }

    private fun readAnchorSnapshotOnMainThread(layoutManager: LoopingLayoutManager): AnchorSnapshot {
        val anchorDir = layoutManager.convertAdapterDirToMovementDir(
            LoopingLayoutManager.TOWARDS_LOWER_INDICES
        )
        val range = if (anchorDir == LoopingLayoutManager.TOWARDS_TOP_LEFT) {
            0 until layoutManager.childCount
        } else {
            layoutManager.childCount - 1 downTo 0
        }
        val visibleViews = range.mapNotNull { layoutManager.getChildAt(it) }
            .filter { isViewVisible(layoutManager, it) }
        assertTrue("Expected at least one visible child", visibleViews.isNotEmpty())

        val anchorView = visibleViews.first()
        val oppositeView = visibleViews.last()
        val anchorOffset = hiddenSizeAtEdge(layoutManager, anchorView, anchorDir)
        val viewportFilled = isOppositeEdgeCovered(layoutManager, oppositeView, anchorDir)

        return AnchorSnapshot(
            anchorIndex = layoutManager.anchorIndex,
            anchorViewPosition = layoutManager.getPosition(anchorView),
            anchorOffset = anchorOffset,
            topLeftIndex = layoutManager.topLeftIndex,
            bottomRightIndex = layoutManager.bottomRightIndex,
            viewportFilled = viewportFilled
        )
    }

    private fun isViewVisible(layoutManager: LoopingLayoutManager, view: View): Boolean {
        return if (layoutManager.orientation == HORIZ) {
            layoutManager.getDecoratedRight(view) > layoutManager.paddingLeft &&
                layoutManager.getDecoratedLeft(view) < layoutManager.width - layoutManager.paddingRight
        } else {
            layoutManager.getDecoratedBottom(view) > layoutManager.paddingTop &&
                layoutManager.getDecoratedTop(view) < layoutManager.height - layoutManager.paddingBottom
        }
    }

    private fun hiddenSizeAtEdge(
        layoutManager: LoopingLayoutManager,
        view: View,
        edgeMovementDir: Int
    ): Int {
        return if (layoutManager.orientation == HORIZ) {
            if (edgeMovementDir == LoopingLayoutManager.TOWARDS_TOP_LEFT) {
                (layoutManager.paddingLeft - layoutManager.getDecoratedLeft(view)).coerceAtLeast(0)
            } else {
                (layoutManager.getDecoratedRight(view) - (layoutManager.width - layoutManager.paddingRight))
                    .coerceAtLeast(0)
            }
        } else {
            if (edgeMovementDir == LoopingLayoutManager.TOWARDS_TOP_LEFT) {
                (layoutManager.paddingTop - layoutManager.getDecoratedTop(view)).coerceAtLeast(0)
            } else {
                (layoutManager.getDecoratedBottom(view) - (layoutManager.height - layoutManager.paddingBottom))
                    .coerceAtLeast(0)
            }
        }
    }

    private fun isOppositeEdgeCovered(
        layoutManager: LoopingLayoutManager,
        oppositeView: View,
        anchorEdgeDir: Int
    ): Boolean {
        return if (layoutManager.orientation == HORIZ) {
            if (anchorEdgeDir == LoopingLayoutManager.TOWARDS_TOP_LEFT) {
                layoutManager.getDecoratedRight(oppositeView) >= layoutManager.width - layoutManager.paddingRight
            } else {
                layoutManager.getDecoratedLeft(oppositeView) <= layoutManager.paddingLeft
            }
        } else {
            if (anchorEdgeDir == LoopingLayoutManager.TOWARDS_TOP_LEFT) {
                layoutManager.getDecoratedBottom(oppositeView) >= layoutManager.height - layoutManager.paddingBottom
            } else {
                layoutManager.getDecoratedTop(oppositeView) <= layoutManager.paddingTop
            }
        }
    }
}
