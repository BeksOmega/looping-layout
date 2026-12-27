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

import androidx.recyclerview.widget.RecyclerView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests for [LoopingSnapHelper].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LoopingSnapHelperTest {

    @Test
    fun findTargetSnapPosition_alwaysReturnsNoPosition() {
        val snapHelper = LoopingSnapHelper()
        val harness = createHarness(itemCount = 10, orientation = LoopingLayoutManager.HORIZONTAL)

        assertEquals(RecyclerView.NO_POSITION, snapHelper.findTargetSnapPosition(harness.layoutManager, 0, 0))
        assertEquals(RecyclerView.NO_POSITION, snapHelper.findTargetSnapPosition(harness.layoutManager, 1000, 0))
        assertEquals(RecyclerView.NO_POSITION, snapHelper.findTargetSnapPosition(harness.layoutManager, -1000, 0))
        assertEquals(RecyclerView.NO_POSITION, snapHelper.findTargetSnapPosition(harness.layoutManager, 0, 1000))
        assertEquals(RecyclerView.NO_POSITION, snapHelper.findTargetSnapPosition(harness.layoutManager, 0, -1000))
        assertEquals(RecyclerView.NO_POSITION, snapHelper.findTargetSnapPosition(null, 500, 500))
    }

    @Test
    fun findSnapViewAndDistance_horizontalLayout_snapsClosestChildToCenter() {
        // Viewport 300px, item 100px -> items [0(0..100), 1(100..200), 2(200..300)].
        // Center is 150 -> item 1 is centered (distance 0).
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.HORIZONTAL,
            viewportWidth = 300,
            viewportHeight = 100,
            itemSize = 100
        )
        val snapHelper = LoopingSnapHelper()
        snapHelper.attachToRecyclerView(harness.recyclerView)

        val initialSnapView = snapHelper.findSnapView(harness.layoutManager)
        assertNotNull(initialSnapView)
        assertEquals(1, harness.layoutManager.getPosition(initialSnapView!!))
        val initialDist = snapHelper.calculateDistanceToFinalSnap(harness.layoutManager, initialSnapView)!!
        assertEquals(0, initialDist[0])
        assertEquals(0, initialDist[1])

        // Scroll 30px right: item 1 moves to [70..170] (center 120, still closest to 150, distance -30).
        harness.scrollBy(30)
        val offsetSnapView = snapHelper.findSnapView(harness.layoutManager)!!
        assertEquals(1, harness.layoutManager.getPosition(offsetSnapView))
        val offsetDist = snapHelper.calculateDistanceToFinalSnap(harness.layoutManager, offsetSnapView)!!
        assertEquals(-30, offsetDist[0])
        assertEquals(0, offsetDist[1])
    }

    @Test
    fun findSnapViewAndDistance_verticalLayout_snapsClosestChildToCenter() {
        // Viewport 300px, item 100px -> items [0(0..100), 1(100..200), 2(200..300)].
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportWidth = 100,
            viewportHeight = 300,
            itemSize = 100
        )
        val snapHelper = LoopingSnapHelper()
        snapHelper.attachToRecyclerView(harness.recyclerView)

        // Scroll 70px down: item 2 moves to [130..230] (center 180, closest to 150, distance +30).
        harness.scrollBy(70)
        val snapView = snapHelper.findSnapView(harness.layoutManager)!!
        assertEquals(2, harness.layoutManager.getPosition(snapView))
        val dist = snapHelper.calculateDistanceToFinalSnap(harness.layoutManager, snapView)!!
        assertEquals(0, dist[0])
        assertEquals(30, dist[1])
    }
}
