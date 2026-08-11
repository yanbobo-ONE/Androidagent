package com.yanbo.androidagent.model

import android.graphics.Bitmap
import java.io.Closeable

data class ScreenPoint(val xPx: Int, val yPx: Int)

data class ScreenRect(
    val leftPx: Int,
    val topPx: Int,
    val rightPxExclusive: Int,
    val bottomPxExclusive: Int
)

enum class ScreenRotation { ROTATION_0, ROTATION_90, ROTATION_180, ROTATION_270 }

data class DisplaySnapshot(
    val displayId: Int,
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val rotation: ScreenRotation
)

data class AccessibilityNodeSnapshot(
    val nodeId: String,
    val parentNodeId: String?,
    val childIndex: Int,
    val windowId: Int,
    val viewIdResourceName: String?,
    val semanticId: String?,
    val className: String,
    val packageName: String?,
    val rawText: String?,
    val normalizedText: String?,
    val contentDescription: String?,
    val boundsInScreen: ScreenRect,
    val visibleToUser: Boolean,
    val enabled: Boolean,
    val clickable: Boolean,
    val editable: Boolean,
    val scrollable: Boolean,
    val supportedActions: Set<String>,
    val observedAtElapsedRealtimeMs: Long
)

enum class CaptureMethod { ACCESSIBILITY, MEDIA_PROJECTION }

interface FramePixelSource : Closeable {
    val isClosed: Boolean
    fun bitmap(): Bitmap
}

data class ScreenFrame(
    val frameId: String,
    val display: DisplaySnapshot,
    val capturedAtEpochMs: Long,
    val capturedAtElapsedRealtimeMs: Long,
    val captureMethod: CaptureMethod,
    val pixels: FramePixelSource?,
    val privateRelativePath: String?,
    val sha256: String?,
    val containsSecureContent: Boolean,
    val isValid: Boolean
)

data class Observation(
    val schemaVersion: Int = 1,
    val observationId: String,
    val runId: String,
    val capturedAtEpochMs: Long,
    val capturedAtElapsedRealtimeMs: Long,
    val foregroundPackage: String?,
    val activityName: String?,
    val display: DisplaySnapshot,
    val accessibilityNodes: List<AccessibilityNodeSnapshot>,
    val screenFrame: ScreenFrame? = null,
    val ocrTextBlocks: List<OcrTextBlock> = emptyList(),
    val detectedState: AgentState = AgentState.UNKNOWN,
    val stateConfidence: Float = 0f,
    val stateEvidence: List<String> = emptyList(),
    val recentActions: List<ActionSummary> = emptyList()
)

data class OcrTextBlock(
    val blockId: String,
    val frameId: String,
    val rawText: String,
    val normalizedText: String,
    val confidence: Float,
    val boundingBox: ScreenRect,
    val recognizedAtElapsedRealtimeMs: Long
)

enum class AgentState {
    INIT, PERMISSION_REQUIRED, APP_LAUNCHING, HOME, SEARCH, SEARCH_RESULTS,
    DETAIL, WAIT_SALE, BUY_READY, TICKET_SELECT, ORDER_CONFIRM, PAYMENT,
    SUCCESS, SOLD_OUT, NETWORK_ERROR, LOGIN_REQUIRED, UNKNOWN, RECOVERY,
    FAILED, FINISHED
}

enum class ExecutableEligibility { EXECUTABLE, AUDIT_ONLY }

const val MIN_EXECUTABLE_OCR_CONFIDENCE: Float = 0.85f

enum class ActionOutcome { SUCCEEDED, REJECTED, FAILED, TIMED_OUT, CANCELLED }

data class ActionSummary(
    val actionId: String,
    val type: String,
    val startedAtElapsedRealtimeMs: Long,
    val finishedAtElapsedRealtimeMs: Long?,
    val outcome: ActionOutcome,
    val reasonCode: String
)
