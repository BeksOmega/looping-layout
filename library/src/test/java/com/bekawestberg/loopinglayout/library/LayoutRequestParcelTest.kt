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

import android.os.Parcel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LayoutRequestParcelTest {

    private fun roundTrip(request: LoopingLayoutManager.LayoutRequest): LoopingLayoutManager.LayoutRequest {
        val parcel = Parcel.obtain()
        try {
            request.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            return LoopingLayoutManager.LayoutRequest.CREATOR.createFromParcel(parcel)
        } finally {
            parcel.recycle()
        }
    }

    @Test
    fun initializedLayoutRequest_repeatedParcelRoundTrips_preservesState() {
        val original = LoopingLayoutManager.LayoutRequest(
            anchorIndex = 5,
            scrollOffset = 42,
            adapterDirection = LoopingLayoutManager.TOWARDS_LOWER_INDICES
        )

        val firstRestored = roundTrip(original)
        assertEquals(5, firstRestored.anchorIndex)
        assertEquals(42, firstRestored.scrollOffset)
        assertEquals(LoopingLayoutManager.TOWARDS_LOWER_INDICES, firstRestored.adapterDirection)

        val secondRestored = roundTrip(firstRestored)
        assertEquals(5, secondRestored.anchorIndex)
        assertEquals(42, secondRestored.scrollOffset)
        assertEquals(LoopingLayoutManager.TOWARDS_LOWER_INDICES, secondRestored.adapterDirection)
    }

    @Test
    fun initializedLayoutRequest_withHigherIndicesDirection_preservesState() {
        val original = LoopingLayoutManager.LayoutRequest(
            anchorIndex = 12,
            scrollOffset = 128,
            adapterDirection = LoopingLayoutManager.TOWARDS_HIGHER_INDICES
        )

        val firstRestored = roundTrip(original)
        val secondRestored = roundTrip(firstRestored)

        assertEquals(12, secondRestored.anchorIndex)
        assertEquals(128, secondRestored.scrollOffset)
        assertEquals(LoopingLayoutManager.TOWARDS_HIGHER_INDICES, secondRestored.adapterDirection)
    }

    @Test
    fun creatorNewArray_returnsRequestedSize() {
        val array = LoopingLayoutManager.LayoutRequest.CREATOR.newArray(3)
        assertEquals(3, array.size)
    }
}
