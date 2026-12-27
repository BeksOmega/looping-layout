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

import android.os.Parcel
import android.os.Parcelable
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
import com.bekawestberg.loopinglayout.test.androidTest.utils.setLayoutManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented regression tests for saving, parceling, restoring, and re-parceling
 * [LoopingLayoutManager] instance state.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class SaveRestoreStateTest {

    @get:Rule
    var activityRule = ActivityTestRule(ActivityGeneric::class.java)

    @Test
    fun saveRestoreResaveWithoutLayout_preservesAnchorAndScrollOffset() {
        setAdapter(Array(16) { i -> i.toString() }, Array(16) { 250 })
        val layoutManager = setLayoutManager(LoopingLayoutManager.VERTICAL, false)

        onView(withId(R.id.recycler))
            .perform(RecyclerViewActions.scrollBy(y = 300))

        var expectedAnchorIndex = RecyclerView.NO_POSITION
        var expectedScrollOffset = 0

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val restoredManager = LoopingLayoutManager(context, LoopingLayoutManager.VERTICAL, false)

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val recyclerView = activityRule.activity.findViewById<RecyclerView>(R.id.recycler)
            val firstChild = recyclerView.getChildAt(0)
            assertNotNull(firstChild)

            expectedAnchorIndex = layoutManager.anchorIndex
            expectedScrollOffset = recyclerView.paddingTop - layoutManager.getDecoratedTop(firstChild)

            val savedState = layoutManager.onSaveInstanceState()
            assertNotNull(savedState)

            // First Parcel round-trip (save -> restore)
            val firstRestored = parcelRoundTrip(savedState!!)
            assertNotNull(firstRestored)

            // Restore into a new LoopingLayoutManager without running onLayoutChildren
            restoredManager.onRestoreInstanceState(firstRestored)

            // Re-parcel the restored state before onLayoutChildren has run (issue #67 crash)
            val secondRestoredState = parcelRoundTrip(firstRestored!!)
            assertNotNull(secondRestoredState)

            restoredManager.onRestoreInstanceState(secondRestoredState)
        }

        // Attach the restored layout manager so onLayoutChildren executes
        onView(withId(R.id.recycler))
            .perform(RecyclerViewActions.setLayoutManager(restoredManager))

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val recyclerView = activityRule.activity.findViewById<RecyclerView>(R.id.recycler)
            val restoredFirstChild = recyclerView.getChildAt(0)
            assertNotNull(restoredFirstChild)

            assertEquals(expectedAnchorIndex, restoredManager.anchorIndex)
            val restoredScrollOffset =
                recyclerView.paddingTop - restoredManager.getDecoratedTop(restoredFirstChild)
            assertEquals(expectedScrollOffset, restoredScrollOffset)
        }
    }

    @Test
    fun onSaveInstanceState_returnsNullWhenNoChildren() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val layoutManager = LoopingLayoutManager(context, LoopingLayoutManager.VERTICAL, false)

        assertNull(layoutManager.onSaveInstanceState())
    }

    @Suppress("DEPRECATION")
    private fun parcelRoundTrip(parcelable: Parcelable): Parcelable? {
        val parcel = Parcel.obtain()
        try {
            parcel.writeParcelable(parcelable, 0)
            parcel.setDataPosition(0)
            return parcel.readParcelable(parcelable.javaClass.classLoader)
        } finally {
            parcel.recycle()
        }
    }
}
