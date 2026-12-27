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
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.rule.ActivityTestRule
import com.bekawestberg.loopinglayout.library.LoopingLayoutManager
import com.bekawestberg.loopinglayout.library.addViewsAtOptAnchorEdge
import com.bekawestberg.loopinglayout.library.defaultDecider
import com.bekawestberg.loopinglayout.test.androidTest.utils.RecyclerViewActions
import com.bekawestberg.loopinglayout.test.androidTest.utils.ViewAssertions.isRightAlignedWithPadding
import com.bekawestberg.loopinglayout.test.androidTest.utils.setAdapter
import com.bekawestberg.loopinglayout.test.androidTest.utils.setLayoutManager
import com.bekawestberg.loopinglayout.test.androidTest.utils.setRtl
import org.hamcrest.Matcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith


/**
 * Regression tests for redrawing (via notifyDataSetChanged or state restoration) while the
 * leading item is partially scrolled off-screen (GitHub issue #68).
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class RedrawWhileScrolledTest {

    private val HORIZ = LoopingLayoutManager.HORIZONTAL
    private val VERT = LoopingLayoutManager.VERTICAL

    @get:Rule
    var activityRule = ActivityTestRule(ActivityGeneric::class.java)

    @Test
    fun horiz_ltr_notRev_redrawWhileScrolled() {
        verifyRedrawWhileScrolled(
                orientation = HORIZ,
                reverseLayout = false,
                rtl = false,
                expectedTopLeftIndex = 0,
                expectedBottomRightIndex = 4
        )
    }

    @Test
    fun horiz_ltr_rev_redrawWhileScrolled() {
        verifyRedrawWhileScrolled(
                orientation = HORIZ,
                reverseLayout = true,
                rtl = false,
                expectedTopLeftIndex = 4,
                expectedBottomRightIndex = 0
        )
    }

    @Test
    fun horiz_rtl_notRev_redrawWhileScrolled() {
        verifyRedrawWhileScrolled(
                orientation = HORIZ,
                reverseLayout = false,
                rtl = true,
                expectedTopLeftIndex = 4,
                expectedBottomRightIndex = 0
        )
    }

    @Test
    fun horiz_rtl_rev_redrawWhileScrolled() {
        verifyRedrawWhileScrolled(
                orientation = HORIZ,
                reverseLayout = true,
                rtl = true,
                expectedTopLeftIndex = 0,
                expectedBottomRightIndex = 4
        )
    }

    @Test
    fun vert_notRev_redrawWhileScrolled() {
        verifyRedrawWhileScrolled(
                orientation = VERT,
                reverseLayout = false,
                rtl = false,
                expectedTopLeftIndex = 0,
                expectedBottomRightIndex = 4
        )
    }

    @Test
    fun vert_rev_redrawWhileScrolled() {
        verifyRedrawWhileScrolled(
                orientation = VERT,
                reverseLayout = true,
                rtl = false,
                expectedTopLeftIndex = 4,
                expectedBottomRightIndex = 0
        )
    }

    @Test
    fun horiz_ltr_notRev_withPadding_redrawWhileScrolled() {
        setRecyclerPadding(40, 24, 56, 32)
        verifyRedrawWhileScrolled(
                orientation = HORIZ,
                reverseLayout = false,
                rtl = false,
                expectedTopLeftIndex = 0,
                expectedBottomRightIndex = 4
        )
    }

    @Test
    fun vert_rev_withPadding_redrawWhileScrolled() {
        setRecyclerPadding(24, 48, 32, 36)
        verifyRedrawWhileScrolled(
                orientation = VERT,
                reverseLayout = true,
                rtl = false,
                expectedTopLeftIndex = 4,
                expectedBottomRightIndex = 0
        )
    }

    @Test
    fun twoItemFullWidthPager_redrawWhileScrolled() {
        val layoutManager = setLayoutManager(HORIZ, false)
        val viewportSize = layoutManager.layoutWidth
        val adapter = setAdapter(arrayOf("0", "1"), arrayOf(viewportSize, viewportSize))
        val scrollAmount = viewportSize / 3

        onView(withId(R.id.recycler))
                .perform(RecyclerViewActions.scrollBy(x = scrollAmount))
                .perform(notifyDataSetChangedAction(adapter))

        onView(withText("0")).check(matches(isDisplayed()))
        onView(withText("1")).check(matches(isDisplayed()))
        assertEquals(0, layoutManager.topLeftIndex)
        assertEquals(1, layoutManager.bottomRightIndex)
        assertViewportFilled(layoutManager, HORIZ)
    }

    @Test
    fun saveAndRestoreInstanceState_whileScrolled() {
        val initialLayoutManager = setLayoutManager(HORIZ, false)
        val viewportSize = initialLayoutManager.layoutWidth
        val itemSize = (viewportSize + 3) / 4
        setAdapter(Array(16) { it.toString() }, Array(16) { itemSize })
        val scrollAmount = itemSize / 2

        onView(withId(R.id.recycler))
                .perform(RecyclerViewActions.scrollBy(x = scrollAmount))

        val savedState = initialLayoutManager.onSaveInstanceState()
        assertNotNull(savedState)
        val restoredParcelState = roundTripParcelable(savedState!!)

        val restoredLayoutManager = LoopingLayoutManager(activityRule.activity, HORIZ, false)
        restoredLayoutManager.onRestoreInstanceState(restoredParcelState)
        onView(withId(R.id.recycler))
                .perform(RecyclerViewActions.setLayoutManager(restoredLayoutManager))

        onView(withText("4")).check(matches(isDisplayed()))
        assertEquals(0, restoredLayoutManager.topLeftIndex)
        assertEquals(4, restoredLayoutManager.bottomRightIndex)
        assertViewportFilled(restoredLayoutManager, HORIZ)
    }

    @Test
    fun scrollToPosition_optAnchor_andEstimatedShortest_withPadding() {
        setRecyclerPadding(36, 20, 44, 28)
        val layoutManager = setLayoutManager(HORIZ, false)
        val viewportSize = layoutManager.layoutWidth
        val targetSize = 100
        val fillerSize = viewportSize - targetSize / 2
        setAdapter(arrayOf("F", "T"), arrayOf(fillerSize, targetSize))

        onView(withId(R.id.recycler))
                .perform(RecyclerViewActions.scrollToPositionViaManager(1, ::addViewsAtOptAnchorEdge))

        onView(withText("T")).check(isRightAlignedWithPadding(withId(R.id.recycler)))
        assertEquals(0, layoutManager.topLeftIndex)
        assertEquals(1, layoutManager.bottomRightIndex)
        assertViewportFilled(layoutManager, HORIZ)

        onView(withId(R.id.recycler))
                .perform(RecyclerViewActions.scrollToPositionViaManager(0, ::defaultDecider))

        onView(withText("F")).check(matches(isDisplayed()))
        assertViewportFilled(layoutManager, HORIZ)
    }

    @Test
    fun shrinkingAnchorItem_detachesOffScreenAndUpdatesEdgeIndices() {
        val layoutManager = setLayoutManager(HORIZ, false)
        val viewportSize = layoutManager.layoutWidth
        val initialAnchorSize = viewportSize / 2
        val normalSize = (viewportSize + 3) / 4
        val initialSizes = Array(16) { index -> if (index == 0) initialAnchorSize else normalSize }
        val adapter = setAdapter(Array(16) { it.toString() }, initialSizes)

        val scrollAmount = viewportSize / 3
        onView(withId(R.id.recycler))
                .perform(RecyclerViewActions.scrollBy(x = scrollAmount))

        val shrunkAnchorSize = scrollAmount / 2
        val updatedSizes = Array(16) { index -> if (index == 0) shrunkAnchorSize else normalSize }
        onView(withId(R.id.recycler)).perform(object : ViewAction {
            override fun getConstraints(): Matcher<View> = isAssignableFrom(RecyclerView::class.java)
            override fun getDescription(): String = "Shrink anchor item and notifyDataSetChanged"
            override fun perform(uiController: UiController, view: View) {
                adapter.updateData(Array(16) { it.toString() }, updatedSizes)
                adapter.notifyDataSetChanged()
                uiController.loopMainThreadUntilIdle()
            }
        })

        onView(withText("0")).check(doesNotExist())
        onView(withText("1")).check(matches(isDisplayed()))
        assertEquals(1, layoutManager.topLeftIndex)
        assertViewportFilled(layoutManager, HORIZ)
    }

    private fun verifyRedrawWhileScrolled(
        orientation: Int,
        reverseLayout: Boolean,
        rtl: Boolean,
        expectedTopLeftIndex: Int,
        expectedBottomRightIndex: Int
    ) {
        if (rtl) {
            setRtl()
        }
        val layoutManager = setLayoutManager(orientation, reverseLayout)
        val viewportSize = if (orientation == HORIZ) {
            layoutManager.layoutWidth
        } else {
            layoutManager.layoutHeight
        }
        // Choose itemSize so 4 items fill the viewport unscrolled, and scrolling by itemSize / 2
        // brings item 4 into view.
        val itemSize = (viewportSize + 3) / 4
        val adapter = setAdapter(Array(16) { it.toString() }, Array(16) { itemSize })
        val scrollAmount = itemSize / 2

        val scrollsTowardsTopLeft = expectedTopLeftIndex > expectedBottomRightIndex
        val signedScroll = if (scrollsTowardsTopLeft) -scrollAmount else scrollAmount
        val scrollAction = if (orientation == HORIZ) {
            RecyclerViewActions.scrollBy(x = signedScroll)
        } else {
            RecyclerViewActions.scrollBy(y = signedScroll)
        }

        onView(withId(R.id.recycler))
                .perform(scrollAction)
                .perform(notifyDataSetChangedAction(adapter))

        onView(withText("4")).check(matches(isDisplayed()))
        assertEquals(expectedTopLeftIndex, layoutManager.topLeftIndex)
        assertEquals(expectedBottomRightIndex, layoutManager.bottomRightIndex)
        assertViewportFilled(layoutManager, orientation)
    }

    private fun assertViewportFilled(layoutManager: LoopingLayoutManager, orientation: Int) {
        assertTrue("Expected at least one laid out child", layoutManager.childCount > 0)
        val firstChild = layoutManager.getChildAt(0)!!
        val lastChild = layoutManager.getChildAt(layoutManager.childCount - 1)!!
        if (orientation == HORIZ) {
            assertTrue(
                    "Leading edge should cover paddingLeft",
                    layoutManager.getDecoratedLeft(firstChild) <= layoutManager.paddingLeft
            )
            assertTrue(
                    "Trailing edge should cover width - paddingRight",
                    layoutManager.getDecoratedRight(lastChild) >=
                            layoutManager.width - layoutManager.paddingRight
            )
        } else {
            assertTrue(
                    "Leading edge should cover paddingTop",
                    layoutManager.getDecoratedTop(firstChild) <= layoutManager.paddingTop
            )
            assertTrue(
                    "Trailing edge should cover height - paddingBottom",
                    layoutManager.getDecoratedBottom(lastChild) >=
                            layoutManager.height - layoutManager.paddingBottom
            )
        }
    }

    private fun setRecyclerPadding(left: Int, top: Int, right: Int, bottom: Int) {
        onView(withId(R.id.recycler)).perform(object : ViewAction {
            override fun getConstraints(): Matcher<View> = isAssignableFrom(RecyclerView::class.java)
            override fun getDescription(): String = "Set padding on RecyclerView"
            override fun perform(uiController: UiController, view: View) {
                view.setPadding(left, top, right, bottom)
                view.requestLayout()
                uiController.loopMainThreadUntilIdle()
            }
        })
    }

    private fun notifyDataSetChangedAction(adapter: RecyclerView.Adapter<*>): ViewAction {
        return object : ViewAction {
            override fun getConstraints(): Matcher<View> = isAssignableFrom(RecyclerView::class.java)
            override fun getDescription(): String = "Call adapter.notifyDataSetChanged()"
            override fun perform(uiController: UiController, view: View) {
                adapter.notifyDataSetChanged()
                uiController.loopMainThreadUntilIdle()
            }
        }
    }

    private fun roundTripParcelable(parcelable: Parcelable): Parcelable {
        val parcel = Parcel.obtain()
        try {
            parcel.writeParcelable(parcelable, 0)
            parcel.setDataPosition(0)
            return parcel.readParcelable(parcelable.javaClass.classLoader)!!
        } finally {
            parcel.recycle()
        }
    }
}
