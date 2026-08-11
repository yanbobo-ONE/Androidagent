package com.yanbo.androidagent.model

sealed interface AgentAction {
    val actionId: String
    val observationId: String
    val expectedPackage: String
    val createdAtElapsedRealtimeMs: Long
    val expiresAtElapsedRealtimeMs: Long

    data class ClickNode(
        override val actionId: String,
        override val observationId: String,
        override val expectedPackage: String,
        override val createdAtElapsedRealtimeMs: Long,
        override val expiresAtElapsedRealtimeMs: Long,
        val nodeId: String?,
        val expectedSemanticId: String?
    ) : AgentAction

    data class ClickBounds(
        override val actionId: String,
        override val observationId: String,
        override val expectedPackage: String,
        override val createdAtElapsedRealtimeMs: Long,
        override val expiresAtElapsedRealtimeMs: Long,
        val point: ScreenPoint,
        val expectedBounds: ScreenRect,
        val sourceFrameId: String?
    ) : AgentAction

    data class InputText(
        override val actionId: String,
        override val observationId: String,
        override val expectedPackage: String,
        override val createdAtElapsedRealtimeMs: Long,
        override val expiresAtElapsedRealtimeMs: Long,
        val nodeId: String,
        val expectedSemanticId: String,
        val text: String
    ) : AgentAction

    data class Swipe(
        override val actionId: String,
        override val observationId: String,
        override val expectedPackage: String,
        override val createdAtElapsedRealtimeMs: Long,
        override val expiresAtElapsedRealtimeMs: Long,
        val start: ScreenPoint,
        val end: ScreenPoint,
        val durationMs: Long
    ) : AgentAction

    data class Back(
        override val actionId: String,
        override val observationId: String,
        override val expectedPackage: String,
        override val createdAtElapsedRealtimeMs: Long,
        override val expiresAtElapsedRealtimeMs: Long
    ) : AgentAction

    data class Wait(
        override val actionId: String,
        override val observationId: String,
        override val expectedPackage: String,
        override val createdAtElapsedRealtimeMs: Long,
        override val expiresAtElapsedRealtimeMs: Long,
        val durationMs: Long
    ) : AgentAction

    data class StartRapidClick(
        override val actionId: String,
        override val observationId: String,
        override val expectedPackage: String,
        override val createdAtElapsedRealtimeMs: Long,
        override val expiresAtElapsedRealtimeMs: Long,
        val expectedSemanticId: String,
        val point: ScreenPoint,
        val expectedBounds: ScreenRect,
        val intervalMs: Long,
        val maxClicks: Int,
        val maxDurationMs: Long
    ) : AgentAction

    data class StopRapidClick(
        override val actionId: String,
        override val observationId: String,
        override val expectedPackage: String,
        override val createdAtElapsedRealtimeMs: Long,
        override val expiresAtElapsedRealtimeMs: Long,
        val reasonCode: String
    ) : AgentAction

    data class Fail(
        override val actionId: String,
        override val observationId: String,
        override val expectedPackage: String,
        override val createdAtElapsedRealtimeMs: Long,
        override val expiresAtElapsedRealtimeMs: Long,
        val reasonCode: String,
        val message: String
    ) : AgentAction
}
