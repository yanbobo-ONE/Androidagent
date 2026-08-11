package com.yanbo.androidagent.accessibility

import android.accessibilityservice.AccessibilityService
import android.graphics.Path
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.yanbo.androidagent.model.ScreenPoint
import com.yanbo.androidagent.model.ScreenRect

class AccessibilityActionExecutor(private val service: AccessibilityService) {

    fun clickNode(targetPackage: String, semanticId: String?): ActionResult {
        if (!isTargetPackageForeground(targetPackage)) {
            return ActionResult.Rejected("NOT_TARGET_PACKAGE", "当前前台不是目标包")
        }
        val root = service.rootInActiveWindow ?: return ActionResult.Failed("NO_ROOT", "无法获取根节点")
        val node = findNodeBySemanticId(root, semanticId)
            ?: return ActionResult.Rejected("NODE_NOT_FOUND", "未找到目标节点")
        val success = node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        if (!success) {
            val rect = android.graphics.Rect()
            node.getBoundsInScreen(rect)
            val centerX = (rect.left + rect.right) / 2
            val centerY = (rect.top + rect.bottom) / 2
            node.recycle()
            root.recycle()
            return dispatchClick(ScreenPoint(centerX, centerY))
        }
        node.recycle()
        root.recycle()
        return ActionResult.Success
    }

    fun clickBounds(targetPackage: String, bounds: ScreenRect, display: com.yanbo.androidagent.model.DisplaySnapshot): ActionResult {
        if (!isTargetPackageForeground(targetPackage)) {
            return ActionResult.Rejected("NOT_TARGET_PACKAGE", "当前前台不是目标包")
        }
        if (!isBoundsValid(bounds, display)) {
            return ActionResult.Rejected("BOUNDS_INVALID", "边界无效或超出屏幕")
        }
        val centerX = (bounds.leftPx + bounds.rightPxExclusive) / 2
        val centerY = (bounds.topPx + bounds.bottomPxExclusive) / 2
        return dispatchClick(ScreenPoint(centerX, centerY))
    }

    fun inputText(targetPackage: String, nodeId: String, text: String): ActionResult {
        if (!isTargetPackageForeground(targetPackage)) {
            return ActionResult.Rejected("NOT_TARGET_PACKAGE", "当前前台不是目标包")
        }
        val root = service.rootInActiveWindow ?: return ActionResult.Failed("NO_ROOT", "无法获取根节点")
        val node = findNodeBySemanticId(root, nodeId)
            ?: return ActionResult.Rejected("NODE_NOT_FOUND", "未找到目标节点")
        if (!node.isEditable) {
            node.recycle()
            root.recycle()
            return ActionResult.Rejected("NOT_EDITABLE", "目标节点不可编辑")
        }
        node.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val args = android.os.Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        val success = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        node.recycle()
        root.recycle()
        return if (success) ActionResult.Success else ActionResult.Failed("INPUT_FAILED", "输入失败")
    }

    fun swipe(targetPackage: String, start: ScreenPoint, end: ScreenPoint, durationMs: Long, display: com.yanbo.androidagent.model.DisplaySnapshot): ActionResult {
        if (!isTargetPackageForeground(targetPackage)) {
            return ActionResult.Rejected("NOT_TARGET_PACKAGE", "当前前台不是目标包")
        }
        if (durationMs < 100 || durationMs > 2000) {
            return ActionResult.Rejected("DURATION_INVALID", "滑动时长必须在 100-2000 ms 之间")
        }
        if (!isPointOnScreen(start, display) || !isPointOnScreen(end, display)) {
            return ActionResult.Rejected("POINT_OUT_OF_BOUNDS", "坐标超出屏幕")
        }
        return dispatchSwipe(start, end, durationMs)
    }

    fun goBack(targetPackage: String): ActionResult {
        if (!isTargetPackageForeground(targetPackage)) {
            return ActionResult.Rejected("NOT_TARGET_PACKAGE", "当前前台不是目标包")
        }
        val success = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
        return if (success) ActionResult.Success else ActionResult.Failed("BACK_FAILED", "返回失败")
    }

    private fun isTargetPackageForeground(targetPackage: String): Boolean {
        val root = service.rootInActiveWindow ?: return false
        val pkg = root.packageName?.toString()
        root.recycle()
        return pkg == targetPackage
    }

    private fun findNodeBySemanticId(root: AccessibilityNodeInfo, semanticId: String?): AccessibilityNodeInfo? {
        if (semanticId == null) return null
        // First try exact resource-id match (works when testTagsAsResourceId is true)
        val byId = root.findAccessibilityNodeInfosByViewId(semanticId)
        if (byId != null && byId.isNotEmpty()) {
            val found = byId.firstOrNull()
            byId.drop(1).forEach { it.recycle() }
            return found
        }
        // Fallback: walk the tree and match viewIdResourceName
        return findNodeByViewIdRecursive(root, semanticId)
    }

    private fun findNodeByViewIdRecursive(root: AccessibilityNodeInfo, viewId: String?): AccessibilityNodeInfo? {
        if (viewId == null) return null
        if (root.viewIdResourceName == viewId) return root
        for (i in 0 until root.childCount) {
            val child = root.getChild(i) ?: continue
            val found = findNodeByViewIdRecursive(child, viewId)
            if (found != null) return found
            child.recycle()
        }
        return null
    }

    private fun isBoundsValid(bounds: ScreenRect, display: com.yanbo.androidagent.model.DisplaySnapshot): Boolean {
        if (bounds.leftPx >= bounds.rightPxExclusive || bounds.topPx >= bounds.bottomPxExclusive) return false
        if (bounds.leftPx < 0 || bounds.topPx < 0) return false
        if (bounds.rightPxExclusive > display.widthPx || bounds.bottomPxExclusive > display.heightPx) return false

        return true
    }

    private fun isPointOnScreen(point: ScreenPoint, display: com.yanbo.androidagent.model.DisplaySnapshot): Boolean {
        return point.xPx in 0 until display.widthPx && point.yPx in 0 until display.heightPx
    }

    private fun dispatchClick(point: ScreenPoint): ActionResult {
        val path = Path()
        path.moveTo(point.xPx.toFloat(), point.yPx.toFloat())
        val gesture = android.accessibilityservice.GestureDescription.Builder()
            .addStroke(android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, 50))
            .build()
        var success = false
        service.dispatchGesture(gesture, object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(gestureDescription: android.accessibilityservice.GestureDescription?) {
                success = true
            }
            override fun onCancelled(gestureDescription: android.accessibilityservice.GestureDescription?) {
                success = false
            }
        }, null)
        Thread.sleep(100)
        return if (success) ActionResult.Success else ActionResult.Failed("GESTURE_FAILED", "手势执行失败")
    }

    private fun dispatchSwipe(start: ScreenPoint, end: ScreenPoint, durationMs: Long): ActionResult {
        val path = Path()
        path.moveTo(start.xPx.toFloat(), start.yPx.toFloat())
        path.lineTo(end.xPx.toFloat(), end.yPx.toFloat())
        val gesture = android.accessibilityservice.GestureDescription.Builder()
            .addStroke(android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, durationMs))
            .build()
        var success = false
        service.dispatchGesture(gesture, object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(gestureDescription: android.accessibilityservice.GestureDescription?) {
                success = true
            }
            override fun onCancelled(gestureDescription: android.accessibilityservice.GestureDescription?) {
                success = false
            }
        }, null)
        Thread.sleep(100)
        return if (success) ActionResult.Success else ActionResult.Failed("GESTURE_FAILED", "手势执行失败")
    }
}

sealed interface ActionResult {
    data object Success : ActionResult
    data class Rejected(val reasonCode: String, val message: String) : ActionResult
    data class Failed(val reasonCode: String, val message: String) : ActionResult
}
