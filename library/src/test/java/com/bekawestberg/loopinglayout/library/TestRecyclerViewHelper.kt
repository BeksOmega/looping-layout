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

import android.content.pm.ApplicationInfo
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider

internal class FixedSizeAdapter(
    private val count: Int,
    private val itemSize: Int,
    private val orientation: Int
) : RecyclerView.Adapter<FixedSizeAdapter.SimpleViewHolder>() {

    class SimpleViewHolder(val textView: TextView) : RecyclerView.ViewHolder(textView)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SimpleViewHolder {
        val view = TextView(parent.context)
        val lp = if (orientation == LoopingLayoutManager.HORIZONTAL) {
            RecyclerView.LayoutParams(itemSize, ViewGroup.LayoutParams.MATCH_PARENT)
        } else {
            RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, itemSize)
        }
        view.layoutParams = lp
        return SimpleViewHolder(view)
    }

    override fun onBindViewHolder(holder: SimpleViewHolder, position: Int) {
        holder.textView.text = position.toString()
    }

    override fun getItemCount(): Int = count
}

internal class LayoutHarness(
    val recyclerView: RecyclerView,
    val layoutManager: LoopingLayoutManager,
    val adapter: FixedSizeAdapter,
    private val viewportWidth: Int,
    private val viewportHeight: Int
) {
    fun layout() {
        val widthSpec = MeasureSpec.makeMeasureSpec(viewportWidth, MeasureSpec.EXACTLY)
        val heightSpec = MeasureSpec.makeMeasureSpec(viewportHeight, MeasureSpec.EXACTLY)
        recyclerView.measure(widthSpec, heightSpec)
        recyclerView.layout(0, 0, viewportWidth, viewportHeight)
    }

    fun scrollBy(delta: Int) {
        if (layoutManager.orientation == LoopingLayoutManager.HORIZONTAL) {
            recyclerView.scrollBy(delta, 0)
        } else {
            recyclerView.scrollBy(0, delta)
        }
    }

    /**
     * Returns adapter positions of all attached child views in child-index order (0 until childCount).
     */
    fun childAdapterPositions(): List<Int> {
        return (0 until layoutManager.childCount).map { i ->
            val child = layoutManager.getChildAt(i)!!
            layoutManager.getPosition(child)
        }
    }

    /**
     * Returns adapter positions of all attached child views sorted visually from
     * left-to-right (horizontal) or top-to-bottom (vertical).
     */
    fun childAdapterPositionsInVisualOrder(): List<Int> {
        val children = (0 until layoutManager.childCount).map { layoutManager.getChildAt(it)!! }
        val sorted = if (layoutManager.orientation == LoopingLayoutManager.HORIZONTAL) {
            children.sortedBy { layoutManager.getDecoratedLeft(it) }
        } else {
            children.sortedBy { layoutManager.getDecoratedTop(it) }
        }
        return sorted.map { layoutManager.getPosition(it) }
    }
}

internal fun createHarness(
    itemCount: Int = 10,
    orientation: Int = LoopingLayoutManager.VERTICAL,
    reverseLayout: Boolean = false,
    isRtl: Boolean = false,
    viewportWidth: Int = 400,
    viewportHeight: Int = 400,
    itemSize: Int = 100,
    paddingLeft: Int = 0,
    paddingTop: Int = 0,
    paddingRight: Int = 0,
    paddingBottom: Int = 0,
    performInitialLayout: Boolean = true
): LayoutHarness {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    context.applicationInfo.flags = context.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
    val recyclerView = RecyclerView(context)
    recyclerView.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom)
    recyclerView.layoutDirection = if (isRtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
    val layoutManager = LoopingLayoutManager(context, orientation, reverseLayout)
    val adapter = FixedSizeAdapter(itemCount, itemSize, orientation)
    recyclerView.layoutManager = layoutManager
    recyclerView.adapter = adapter
    val harness = LayoutHarness(recyclerView, layoutManager, adapter, viewportWidth, viewportHeight)
    if (performInitialLayout) {
        harness.layout()
    }
    return harness
}
