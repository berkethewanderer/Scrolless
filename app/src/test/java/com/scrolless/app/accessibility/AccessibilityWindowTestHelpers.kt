/*
 * Copyright (C) 2026 Scrolless
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.scrolless.app.accessibility

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.annotation.RealObject
import org.robolectric.shadows.ShadowAccessibilityNodeInfo

/**
 * Replaces the service's windows with one synthetic app window for scanner tests.
 * The window is active and focused, with a single root node and fixed, non-empty screen bounds.
 *
 * [viewId] is the resource name without the package prefix, such as `reel_viewer_root`.
 * [visible] controls the root node's visibility; the window remains present in the service's window list.
 */
internal fun AccessibilityService.showTestWindow(
    packageId: String,
    viewId: String? = null,
    contentDescription: String? = null,
    windowTitle: String? = null,
    visible: Boolean = true,
    windowId: Int = 1,
    childViewIds: List<String> = emptyList(),
    imeVisible: Boolean = false,
) {
    val root = newTestNode(
        packageId = packageId,
        viewId = viewId,
        contentDescription = contentDescription,
        visible = visible,
    )
    val window = AccessibilityWindowInfo.obtain()
    shadowOf(window).apply {
        setId(windowId)
        setRoot(root)
        setType(AccessibilityWindowInfo.TYPE_APPLICATION)
        setActive(true)
        setFocused(true)
        if (windowTitle != null) setTitle(windowTitle)
    }
    shadowOf(root).setAccessibilityWindowInfo(window)
    for (childViewId in childViewIds) {
        val child = newTestNode(packageId = packageId, viewId = childViewId, visible = true)
        shadowOf(child).setAccessibilityWindowInfo(window)
        shadowOf(root).addChild(child)
    }
    val windows = buildList {
        add(window)
        if (imeVisible) {
            val imeWindow = AccessibilityWindowInfo.obtain()
            shadowOf(imeWindow).apply {
                setId(windowId + 1)
                setType(AccessibilityWindowInfo.TYPE_INPUT_METHOD)
                setActive(false)
                setFocused(false)
            }
            add(imeWindow)
        }
    }
    shadowOf(this).apply {
        setRootInActiveWindow(root)
        setWindows(windows)
    }
}

private fun AccessibilityService.newTestNode(
    packageId: String,
    viewId: String? = null,
    contentDescription: String? = null,
    visible: Boolean = true,
): AccessibilityNodeInfo {
    val node = if (Build.VERSION.SDK_INT >= 33) {
        AccessibilityNodeInfo()
    } else {
        @Suppress("DEPRECATION")
        AccessibilityNodeInfo.obtain()
    }
    return node.apply {
        setSource(android.view.View(this@newTestNode))
        packageName = packageId
        viewIdResourceName = viewId?.let { "$packageId:id/$it" }
        this.contentDescription = contentDescription
        isVisibleToUser = visible
        setBoundsInScreen(Rect(0, 97, 1080, 2298))
    }
}

class TestAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent) = Unit
    override fun onInterrupt() = Unit
}

/**
 * Shadow that emulates platform indexed view-ID lookup for Robolectric unit tests,
 * which does not otherwise index nodes by resource ID.
 */
@Implements(AccessibilityNodeInfo::class)
class IndexedTestNode : ShadowAccessibilityNodeInfo() {
    @RealObject private lateinit var node: AccessibilityNodeInfo

    @Suppress("unused")
    @Implementation
    fun findAccessibilityNodeInfosByViewId(viewId: String): List<AccessibilityNodeInfo> {
        val matches = mutableListOf<AccessibilityNodeInfo>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(node)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current.viewIdResourceName == viewId) {
                matches += current
            }
            for (index in 0 until current.childCount) {
                current.getChild(index)?.let(queue::addLast)
            }
        }
        return matches
    }
}
