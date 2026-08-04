package com.yanbo.androidagent.accessibility

import android.view.accessibility.AccessibilityNodeInfo
import com.yanbo.androidagent.model.AccessibilityNodeSnapshot
import com.yanbo.androidagent.model.ScreenRect

class AccessibilitySnapshotMapper {
    fun mapRootToSnapshots(root: AccessibilityNodeInfo?): List<AccessibilityNodeSnapshot> {
        if (root == null) return emptyList()
        val result = mutableListOf<AccessibilityNodeSnapshot>()
        traverseNode(root, null, 0, result)
        return result
    }

    private fun traverseNode(
        node: AccessibilityNodeInfo,
        parentNodeId: String?,
        childIndex: Int,
        result: MutableList<AccessibilityNodeSnapshot>
    ) {
        val nodeId = generateNodeId(node, parentNodeId, childIndex)
        val rect = android.graphics.Rect()
        node.getBoundsInScreen(rect)
        val screenRect = ScreenRect(
            leftPx = rect.left,
            topPx = rect.top,
            rightPxExclusive = rect.right,
            bottomPxExclusive = rect.bottom
        )

        val snapshot = AccessibilityNodeSnapshot(
            nodeId = nodeId,
            parentNodeId = parentNodeId,
            childIndex = childIndex,
            windowId = node.windowId,
            viewIdResourceName = node.viewIdResourceName,
            semanticId = node.viewIdResourceName,
            className = node.className?.toString() ?: "",
            packageName = node.packageName?.toString(),
            rawText = node.text?.toString(),
            normalizedText = node.text?.toString()?.trim(),
            contentDescription = node.contentDescription?.toString(),
            boundsInScreen = screenRect,
            visibleToUser = node.isVisibleToUser,
            enabled = node.isEnabled,
            clickable = node.isClickable,
            editable = node.isEditable,
            scrollable = node.isScrollable,
            supportedActions = extractSupportedActions(node),
            observedAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime()
        )
        result.add(snapshot)

        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            if (child != null) {
                traverseNode(child, nodeId, i, result)
                child.recycle()
            }
        }
    }

    private fun generateNodeId(node: AccessibilityNodeInfo, parentId: String?, index: Int): String {
        val parent = parentId ?: "root"
        return "$parent[$index]_${node.viewIdResourceName ?: node.className ?: "node"}"
    }

    private fun extractSupportedActions(node: AccessibilityNodeInfo): Set<String> {
        val actions = mutableSetOf<String>()
        val action = node.actionList
        for (i in action.indices) {
            when (action[i].id) {
                AccessibilityNodeInfo.ACTION_CLICK -> actions.add("CLICK")
                AccessibilityNodeInfo.ACTION_SET_TEXT -> actions.add("SET_TEXT")
                AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> actions.add("SCROLL_FORWARD")
                AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> actions.add("SCROLL_BACKWARD")
                AccessibilityNodeInfo.ACTION_FOCUS -> actions.add("FOCUS")
            }
        }
        return actions
    }
}
