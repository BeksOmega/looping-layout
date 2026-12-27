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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests for the functions in `ViewPickers.kt` and [LoopingLayoutManager.findViewByPosition].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ViewPickersTest {

    @Test
    fun childClosestToMiddle_picksDuplicateViewClosestToViewportCenter() {
        // 2-item adapter, viewport 500px, item 100px -> laid out as [0, 1, 0, 1, 0].
        // Views for index 0 are at [0..100], [200..300], [400..500].
        // Viewport middle is 250; the middle copy [200..300] has center 250.
        val harness = createHarness(
            itemCount = 2,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 500,
            itemSize = 100
        )
        val lm = harness.layoutManager
        val picked = childClosestToMiddle(0, lm)
        assertNotNull(picked)
        assertEquals(200, lm.getDecoratedTop(picked!!))
        assertEquals(300, lm.getDecoratedBottom(picked))

        // defaultPicker delegates to childClosestToMiddle.
        assertEquals(picked, defaultPicker(0, lm))
        assertEquals(picked, lm.findViewByPosition(0))
    }

    @Test
    fun childClosestToMiddle_worksInHorizontalOrientation() {
        val harness = createHarness(
            itemCount = 2,
            orientation = LoopingLayoutManager.HORIZONTAL,
            viewportWidth = 500,
            itemSize = 100
        )
        val lm = harness.layoutManager
        val picked = childClosestToMiddle(0, lm)
        assertNotNull(picked)
        assertEquals(200, lm.getDecoratedLeft(picked!!))
        assertEquals(300, lm.getDecoratedRight(picked))
    }

    @Test
    fun childClosestToAnchorEdge_picksCopyClosestToAnchorInNormalAndReversedLayouts() {
        // Vertical normal: [0(0..100), 1(100..200), 0(200..300), 1(300..400)]. Anchor is top (0).
        val normalHarness = createHarness(
            itemCount = 2,
            orientation = LoopingLayoutManager.VERTICAL,
            reverseLayout = false,
            viewportHeight = 400,
            itemSize = 100
        )
        val normalPicked = normalHarness.layoutManager.findViewByPosition(0, ::childClosestToAnchorEdge)
        assertNotNull(normalPicked)
        assertEquals(0, normalHarness.layoutManager.getDecoratedTop(normalPicked!!))

        // Vertical reversed: anchor is bottom (400). First item 0 is at [300..400].
        val revHarness = createHarness(
            itemCount = 2,
            orientation = LoopingLayoutManager.VERTICAL,
            reverseLayout = true,
            viewportHeight = 400,
            itemSize = 100
        )
        val revPicked = revHarness.layoutManager.findViewByPosition(0, ::childClosestToAnchorEdge)
        assertNotNull(revPicked)
        assertEquals(400, revHarness.layoutManager.getDecoratedBottom(revPicked!!))

        // Horizontal RTL normal: anchor is right (400). First item 0 is at [300..400].
        val rtlHarness = createHarness(
            itemCount = 2,
            orientation = LoopingLayoutManager.HORIZONTAL,
            reverseLayout = false,
            isRtl = true,
            viewportWidth = 400,
            itemSize = 100
        )
        val rtlPicked = rtlHarness.layoutManager.findViewByPosition(0, ::childClosestToAnchorEdge)
        assertNotNull(rtlPicked)
        assertEquals(400, rtlHarness.layoutManager.getDecoratedRight(rtlPicked!!))
    }

    @Test
    fun pickers_returnNullWhenTargetIndexIsNotLaidOut() {
        val harness = createHarness(
            itemCount = 10,
            orientation = LoopingLayoutManager.VERTICAL,
            viewportHeight = 400,
            itemSize = 100
        )
        val lm = harness.layoutManager
        assertNull(childClosestToMiddle(9, lm))
        assertNull(childClosestToAnchorEdge(9, lm))
        assertNull(lm.findViewByPosition(9))
    }
}
