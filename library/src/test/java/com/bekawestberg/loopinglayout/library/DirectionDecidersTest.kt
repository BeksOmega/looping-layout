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

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests for the functions in `DirectionDeciders.kt`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DirectionDecidersTest {

    @Test
    fun calculateDistances_computesInLoopAndOverSeamCorrectly() {
        assertEquals(Pair(2, 8), calculateDistances(adapterIndex = 2, anchorIndex = 0, count = 10))
        assertEquals(Pair(8, 2), calculateDistances(adapterIndex = 8, anchorIndex = 0, count = 10))
        assertEquals(Pair(0, 10), calculateDistances(adapterIndex = 3, anchorIndex = 3, count = 10))
        assertEquals(Pair(5, 5), calculateDistances(adapterIndex = 5, anchorIndex = 0, count = 10))
        assertEquals(Pair(2, 8), calculateDistances(adapterIndex = 0, anchorIndex = 2, count = 10))
        assertEquals(Pair(0, 1), calculateDistances(adapterIndex = 0, anchorIndex = 0, count = 1))
    }

    @Test
    fun addViewsAtAnchorEdge_matchesLayoutOrientationAndDirection() {
        val vertNormal = createHarness(orientation = LoopingLayoutManager.VERTICAL, reverseLayout = false)
        assertEquals(
            LoopingLayoutManager.TOWARDS_TOP_LEFT,
            addViewsAtAnchorEdge(5, vertNormal.layoutManager, 10)
        )

        val vertReversed = createHarness(orientation = LoopingLayoutManager.VERTICAL, reverseLayout = true)
        assertEquals(
            LoopingLayoutManager.TOWARDS_BOTTOM_RIGHT,
            addViewsAtAnchorEdge(5, vertReversed.layoutManager, 10)
        )

        val horizLtrNormal = createHarness(
            orientation = LoopingLayoutManager.HORIZONTAL,
            reverseLayout = false,
            isRtl = false
        )
        assertEquals(
            LoopingLayoutManager.TOWARDS_TOP_LEFT,
            addViewsAtAnchorEdge(5, horizLtrNormal.layoutManager, 10)
        )

        val horizRtlNormal = createHarness(
            orientation = LoopingLayoutManager.HORIZONTAL,
            reverseLayout = false,
            isRtl = true
        )
        assertEquals(
            LoopingLayoutManager.TOWARDS_BOTTOM_RIGHT,
            addViewsAtAnchorEdge(5, horizRtlNormal.layoutManager, 10)
        )
    }

    @Test
    fun addViewsAtOptAnchorEdge_isOppositeOfAnchorEdge() {
        val vertNormal = createHarness(orientation = LoopingLayoutManager.VERTICAL, reverseLayout = false)
        assertEquals(
            LoopingLayoutManager.TOWARDS_BOTTOM_RIGHT,
            addViewsAtOptAnchorEdge(5, vertNormal.layoutManager, 10)
        )

        val vertReversed = createHarness(orientation = LoopingLayoutManager.VERTICAL, reverseLayout = true)
        assertEquals(
            LoopingLayoutManager.TOWARDS_TOP_LEFT,
            addViewsAtOptAnchorEdge(5, vertReversed.layoutManager, 10)
        )

        val horizRtlNormal = createHarness(
            orientation = LoopingLayoutManager.HORIZONTAL,
            reverseLayout = false,
            isRtl = true
        )
        assertEquals(
            LoopingLayoutManager.TOWARDS_TOP_LEFT,
            addViewsAtOptAnchorEdge(5, horizRtlNormal.layoutManager, 10)
        )
    }

    @Test
    fun estimateShortestRoute_choosesShortestDirectionIncludingOverSeam() {
        // Vertical normal, 10 items, viewport 400px, item 100px -> visible indices [0, 1, 2, 3].
        // topLeftIndex = 0, bottomRightIndex = 3.
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            reverseLayout = false,
            viewportHeight = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager

        // Target 5 is 2 away from bottomRightIndex(3) in-loop -> scroll towards bottom/right.
        assertEquals(
            LoopingLayoutManager.TOWARDS_BOTTOM_RIGHT,
            estimateShortestRoute(5, lm, 10)
        )
        // Target 8 is 2 away from topLeftIndex(0) over the seam -> scroll towards top/left.
        assertEquals(
            LoopingLayoutManager.TOWARDS_TOP_LEFT,
            estimateShortestRoute(8, lm, 10)
        )
        // Default decider delegates to estimateShortestRoute.
        assertEquals(
            estimateShortestRoute(8, lm, 10),
            defaultDecider(8, lm, 10)
        )
    }

    @Test
    fun estimateShortestRoute_handlesPartiallyVisibleEdgeIndices() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            reverseLayout = false,
            viewportHeight = 400,
            itemSize = 100
        )
        // Scroll 50px so 0 is partially visible at top (topLeftIndex=0) and 4 is partially visible at bottom (bottomRightIndex=4).
        harness.scrollBy(50)
        val lm = harness.layoutManager
        assertEquals(0, lm.topLeftIndex)
        assertEquals(4, lm.bottomRightIndex)

        assertEquals(
            LoopingLayoutManager.TOWARDS_TOP_LEFT,
            estimateShortestRoute(0, lm, 10)
        )
        assertEquals(
            LoopingLayoutManager.TOWARDS_BOTTOM_RIGHT,
            estimateShortestRoute(4, lm, 10)
        )
    }

    @Test
    fun estimateShortestRoute_respectsReversedAndRtlLayouts() {
        // Horizontal RTL normal: 0 at right, increasing right-to-left -> visual [3, 2, 1, 0].
        // topLeftIndex = 3, bottomRightIndex = 0.
        val rtlHarness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.HORIZONTAL,
            reverseLayout = false,
            isRtl = true,
            viewportWidth = 400,
            itemSize = 100
        )
        val rtlLm = rtlHarness.layoutManager
        // Target 5 is closer to topLeftIndex(3) -> towards higher indices -> TOWARDS_TOP_LEFT in RTL.
        assertEquals(
            LoopingLayoutManager.TOWARDS_TOP_LEFT,
            estimateShortestRoute(5, rtlLm, 10)
        )
        // Target 9 is 1 away from bottomRightIndex(0) over seam -> towards lower indices -> TOWARDS_BOTTOM_RIGHT in RTL.
        assertEquals(
            LoopingLayoutManager.TOWARDS_BOTTOM_RIGHT,
            estimateShortestRoute(9, rtlLm, 10)
        )
    }
}
