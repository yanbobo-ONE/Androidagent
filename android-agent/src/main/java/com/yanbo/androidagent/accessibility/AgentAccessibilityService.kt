package com.yanbo.androidagent.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.yanbo.androidagent.model.AccessibilityNodeSnapshot
import com.yanbo.androidagent.model.AgentAction

class AgentAccessibilityService : AccessibilityService() {

    companion object {
        var instance: AgentAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun mapRootToSnapshots(root: AccessibilityNodeInfo): List<AccessibilityNodeSnapshot> {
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
        val rect = Rect()
        node.getBoundsInScreen(rect)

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
            boundsInScreen = com.yanbo.androidagent.model.ScreenRect(
                leftPx = rect.left,
                topPx = rect.top,
                rightPxExclusive = rect.right,
                bottomPxExclusive = rect.bottom
            ),
            visibleToUser = node.isVisibleToUser,
            enabled = node.isEnabled,
            clickable = node.isClickable,
            editable = node.isEditable,
            scrollable = node.isScrollable,
            supportedActions = emptySet(),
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

    fun executeAction(action: AgentAction): ActionResult {
        val executor = AccessibilityActionExecutor(this)
        return when (action) {
            is AgentAction.ClickNode -> executor.clickNode("com.yanbo.faketicket", action.targetSemanticId)
            is AgentAction.ClickBounds -> executor.clickBounds("com.yanbo.faketicket", action.expectedBounds, com.yanbo.androidagent.model.DisplaySnapshot(0, 1080, 2400, 420, com.yanbo.androidagent.model.ScreenRotation.ROTATION_0))
            is AgentAction.InputText -> executor.inputText("com.yanbo.faketicket", action.targetNodeId, action.text)
            is AgentAction.Swipe -> executor.swipe("com.yanbo.faketicket", action.start, action.end, action.durationMs, com.yanbo.androidagent.model.DisplaySnapshot(0, 1080, 2400, 420, com.yanbo.androidagent.model.ScreenRotation.ROTATION_0))
            is AgentAction.Back -> executor.goBack("com.yanbo.faketicket")
            is AgentAction.Wait -> ActionResult.Success
            is AgentAction.StartRapidClick -> ActionResult.Success
            is AgentAction.StopRapidClick -> ActionResult.Success
            is AgentAction.Fail -> ActionResult.Success
        }
    }

    fun captureBitmap(): android.graphics.Bitmap? {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R) return null
        var result: android.graphics.Bitmap? = null
        val latch = java.util.concurrent.CountDownLatch(1)
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

        mainHandler.post {
            try {
                takeScreenshot(
                    android.view.Display.DEFAULT_DISPLAY,
                    mainExecutor,
                    object : AccessibilityService.TakeScreenshotCallback {
                        override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                            try {
                                result = android.graphics.Bitmap.wrapHardwareBuffer(
                                    screenshot.hardwareBuffer,
                                    screenshot.colorSpace
                                )
                            } catch (_: Exception) {
                                result = null
                            } finally {
                                latch.countDown()
                            }
                        }
                        override fun onFailure(errorCode: Int) {
                            result = null
                            latch.countDown()
                        }
                    }
                )
            } catch (_: Exception) {
                latch.countDown()
            }
        }

        latch.await(5, java.util.concurrent.TimeUnit.SECONDS)
        return result
    }
}
