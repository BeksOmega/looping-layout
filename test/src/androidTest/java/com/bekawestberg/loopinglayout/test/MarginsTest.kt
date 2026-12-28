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

import android.graphics.Rect
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.PositionAssertions.isCompletelyAbove
import androidx.test.espresso.assertion.PositionAssertions.isCompletelyBelow
import androidx.test.espresso.assertion.PositionAssertions.isCompletelyLeftOf
import androidx.test.espresso.assertion.PositionAssertions.isCompletelyRightOf
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.rule.ActivityTestRule
import com.bekawestberg.loopinglayout.library.LoopingLayoutManager
import com.bekawestberg.loopinglayout.test.androidTest.utils.RecyclerViewActions.scrollBy
import com.bekawestberg.loopinglayout.test.androidTest.utils.RecyclerViewMatcher
import com.bekawestberg.loopinglayout.test.androidTest.utils.setAdapter
import com.bekawestberg.loopinglayout.test.androidTest.utils.setLayoutManager
import com.bekawestberg.loopinglayout.test.androidTest.utils.setRtl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented tests verifying that XML / LayoutParams item margins are respected across
 * initial layout, scrolling, recycling, and view picking in all layout configurations.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class MarginsTest {

    private val HORIZ = LoopingLayoutManager.HORIZONTAL
    private val VERT = LoopingLayoutManager.VERTICAL
    private val ITEM_SIZE = 200
    private val ITEM_COUNT = 16

    private val SYMMETRIC_MARGINS = Rect(24, 24, 24, 24)
    private val ASYMMETRIC_MARGINS = Rect(12, 16, 36, 44)

    @get:Rule
    var activityRule = ActivityTestRule(ActivityGeneric::class.java)

    // region Horizontal symmetric & asymmetric layout, scrolling, and recycling

    @Test
    fun horiz_ltr_notRev_symmetricMargins() {
        setUpAdapter(SYMMETRIC_MARGINS)
        setLayoutManager(HORIZ, false)
        assertInitialAndScrolledSpacing(HORIZ, startsAtEnd = false, margins = SYMMETRIC_MARGINS)
    }

    @Test
    fun horiz_ltr_notRev_asymmetricMargins() {
        setUpAdapter(ASYMMETRIC_MARGINS)
        setLayoutManager(HORIZ, false)
        assertInitialAndScrolledSpacing(HORIZ, startsAtEnd = false, margins = ASYMMETRIC_MARGINS)
    }

    @Test
    fun horiz_ltr_rev_asymmetricMargins() {
        setUpAdapter(ASYMMETRIC_MARGINS)
        setLayoutManager(HORIZ, true)
        assertInitialAndScrolledSpacing(HORIZ, startsAtEnd = true, margins = ASYMMETRIC_MARGINS)
    }

    @Test
    fun horiz_rtl_notRev_asymmetricMargins() {
        setRtl()
        setUpAdapter(ASYMMETRIC_MARGINS)
        setLayoutManager(HORIZ, false)
        assertInitialAndScrolledSpacing(HORIZ, startsAtEnd = true, margins = ASYMMETRIC_MARGINS)
    }

    @Test
    fun horiz_rtl_rev_asymmetricMargins() {
        setRtl()
        setUpAdapter(ASYMMETRIC_MARGINS)
        setLayoutManager(HORIZ, true)
        assertInitialAndScrolledSpacing(HORIZ, startsAtEnd = false, margins = ASYMMETRIC_MARGINS)
    }

    // endregion

    // region Vertical symmetric & asymmetric layout, scrolling, and recycling

    @Test
    fun vert_notRev_symmetricMargins() {
        setUpAdapter(SYMMETRIC_MARGINS)
        setLayoutManager(VERT, false)
        assertInitialAndScrolledSpacing(VERT, startsAtEnd = false, margins = SYMMETRIC_MARGINS)
    }

    @Test
    fun vert_notRev_asymmetricMargins() {
        setUpAdapter(ASYMMETRIC_MARGINS)
        setLayoutManager(VERT, false)
        assertInitialAndScrolledSpacing(VERT, startsAtEnd = false, margins = ASYMMETRIC_MARGINS)
    }

    @Test
    fun vert_rev_asymmetricMargins() {
        setUpAdapter(ASYMMETRIC_MARGINS)
        setLayoutManager(VERT, true)
        assertInitialAndScrolledSpacing(VERT, startsAtEnd = true, margins = ASYMMETRIC_MARGINS)
    }

    // endregion

    // region childClosestToMiddle with asymmetric margins

    @Test
    fun horiz_ltr_notRev_childClosestToMiddle_asymmetricMargins() {
        val targetSize = 100
        val targetMargins = Rect(0, 0, 100, 0)
        val fillerSize = calculateAsymmetricFillerSize(HORIZ, targetSize, targetMargins)
        setAdapter(
            arrayOf("T", "F"),
            arrayOf(targetSize, fillerSize),
            arrayOf(targetMargins, Rect())
        )
        setLayoutManager(HORIZ, false)

        // Scroll so the first T's visual center is further from middle than the second T's visual
        // center, while the first T's margin-inclusive center is closer to middle.
        onView(withId(R.id.recycler)).perform(scrollBy(x = 80))

        onView(RecyclerViewMatcher(R.id.recycler).atAdapterPosViaManager(0))
            .check(isCompletelyLeftOf(withText("F")))
    }

    @Test
    fun horiz_rtl_notRev_childClosestToMiddle_asymmetricMargins() {
        setRtl()
        val targetSize = 100
        val targetMargins = Rect(100, 0, 0, 0)
        val fillerSize = calculateAsymmetricFillerSize(HORIZ, targetSize, targetMargins)
        setAdapter(
            arrayOf("T", "F"),
            arrayOf(targetSize, fillerSize),
            arrayOf(targetMargins, Rect())
        )
        setLayoutManager(HORIZ, false)

        onView(withId(R.id.recycler)).perform(scrollBy(x = -80))

        onView(RecyclerViewMatcher(R.id.recycler).atAdapterPosViaManager(0))
            .check(isCompletelyRightOf(withText("F")))
    }

    @Test
    fun vert_notRev_childClosestToMiddle_asymmetricMargins() {
        val targetSize = 100
        val targetMargins = Rect(0, 0, 0, 100)
        val fillerSize = calculateAsymmetricFillerSize(VERT, targetSize, targetMargins)
        setAdapter(
            arrayOf("T", "F"),
            arrayOf(targetSize, fillerSize),
            arrayOf(targetMargins, Rect())
        )
        setLayoutManager(VERT, false)

        onView(withId(R.id.recycler)).perform(scrollBy(y = 80))

        onView(RecyclerViewMatcher(R.id.recycler).atAdapterPosViaManager(0))
            .check(isCompletelyAbove(withText("F")))
    }

    @Test
    fun vert_rev_childClosestToMiddle_asymmetricMargins() {
        val targetSize = 100
        val targetMargins = Rect(0, 100, 0, 0)
        val fillerSize = calculateAsymmetricFillerSize(VERT, targetSize, targetMargins)
        setAdapter(
            arrayOf("T", "F"),
            arrayOf(targetSize, fillerSize),
            arrayOf(targetMargins, Rect())
        )
        setLayoutManager(VERT, true)

        onView(withId(R.id.recycler)).perform(scrollBy(y = -80))

        onView(RecyclerViewMatcher(R.id.recycler).atAdapterPosViaManager(0))
            .check(isCompletelyBelow(withText("F")))
    }

    // endregion

    private fun setUpAdapter(margins: Rect) {
        setAdapter(
            Array(ITEM_COUNT) { i -> i.toString() },
            Array(ITEM_COUNT) { ITEM_SIZE },
            Array(ITEM_COUNT) { Rect(margins) }
        )
    }

    private fun calculateAsymmetricFillerSize(
        orientation: Int,
        targetSize: Int,
        targetMargins: Rect
    ): Int {
        val activity = activityRule.activity
        val linearLayout = activity.findViewById<LinearLayout>(R.id.main_activity)
        val targetTotal = if (orientation == HORIZ) {
            targetSize + targetMargins.left + targetMargins.right
        } else {
            targetSize + targetMargins.top + targetMargins.bottom
        }
        val parentSize = if (orientation == HORIZ) linearLayout.width else linearLayout.height
        return parentSize - targetTotal - 20
    }

    private fun assertInitialAndScrolledSpacing(
        orientation: Int,
        startsAtEnd: Boolean,
        margins: Rect
    ) {
        val recycler = activityRule.activity.findViewById<RecyclerView>(R.id.recycler)
        val layoutManager = recycler.layoutManager as LoopingLayoutManager

        // Verify initial anchor edge alignment includes leading margin.
        assertTrue("Expected at least 2 children to verify spacing", recycler.childCount >= 2)
        if (orientation == HORIZ) {
            if (startsAtEnd) {
                val anchorChild = recycler.getChildAt(recycler.childCount - 1)
                assertEquals(
                    recycler.width - recycler.paddingRight - margins.right,
                    layoutManager.getDecoratedRight(anchorChild)
                )
            } else {
                val anchorChild = recycler.getChildAt(0)
                assertEquals(
                    recycler.paddingLeft + margins.left,
                    layoutManager.getDecoratedLeft(anchorChild)
                )
            }
        } else {
            if (startsAtEnd) {
                val anchorChild = recycler.getChildAt(recycler.childCount - 1)
                assertEquals(
                    recycler.height - recycler.paddingBottom - margins.bottom,
                    layoutManager.getDecoratedBottom(anchorChild)
                )
            } else {
                val anchorChild = recycler.getChildAt(0)
                assertEquals(
                    recycler.paddingTop + margins.top,
                    layoutManager.getDecoratedTop(anchorChild)
                )
            }
        }

        assertAdjacentSpacingAndVisibility(recycler, orientation)

        // Scroll forward across multiple items and verify continuity & recycling.
        val scrollStep = ITEM_SIZE * 3 + 50
        if (orientation == HORIZ) {
            onView(withId(R.id.recycler)).perform(scrollBy(x = scrollStep))
        } else {
            onView(withId(R.id.recycler)).perform(scrollBy(y = scrollStep))
        }
        assertAdjacentSpacingAndVisibility(recycler, orientation)

        // Scroll backward across multiple items and verify continuity & recycling.
        if (orientation == HORIZ) {
            onView(withId(R.id.recycler)).perform(scrollBy(x = -scrollStep * 2))
        } else {
            onView(withId(R.id.recycler)).perform(scrollBy(y = -scrollStep * 2))
        }
        assertAdjacentSpacingAndVisibility(recycler, orientation)
    }

    private fun assertAdjacentSpacingAndVisibility(recycler: RecyclerView, orientation: Int) {
        val layoutManager = recycler.layoutManager as LoopingLayoutManager
        assertTrue("Expected at least 2 children", recycler.childCount >= 2)

        for (i in 0 until recycler.childCount) {
            val child = recycler.getChildAt(i)
            val lp = child.layoutParams as ViewGroup.MarginLayoutParams
            if (orientation == HORIZ) {
                // Cross-axis top margin inset.
                assertEquals(recycler.paddingTop + lp.topMargin, layoutManager.getDecoratedTop(child))
                // Every retained child must be visible with margin-inclusive bounds.
                assertTrue(layoutManager.getDecoratedRight(child) + lp.rightMargin > recycler.paddingLeft)
                assertTrue(layoutManager.getDecoratedLeft(child) - lp.leftMargin < recycler.width - recycler.paddingRight)
            } else {
                // Cross-axis left margin inset.
                assertEquals(recycler.paddingLeft + lp.leftMargin, layoutManager.getDecoratedLeft(child))
                // Every retained child must be visible with margin-inclusive bounds.
                assertTrue(layoutManager.getDecoratedBottom(child) + lp.bottomMargin > recycler.paddingTop)
                assertTrue(layoutManager.getDecoratedTop(child) - lp.topMargin < recycler.height - recycler.paddingBottom)
            }

            if (i < recycler.childCount - 1) {
                val next = recycler.getChildAt(i + 1)
                val nextLp = next.layoutParams as ViewGroup.MarginLayoutParams
                if (orientation == HORIZ) {
                    val expectedGap = lp.rightMargin + nextLp.leftMargin
                    val actualGap = layoutManager.getDecoratedLeft(next) - layoutManager.getDecoratedRight(child)
                    assertEquals(expectedGap, actualGap)
                } else {
                    val expectedGap = lp.bottomMargin + nextLp.topMargin
                    val actualGap = layoutManager.getDecoratedTop(next) - layoutManager.getDecoratedBottom(child)
                    assertEquals(expectedGap, actualGap)
                }
            }
        }
    }
}
