package com.yanbo.androidagent.model

sealed interface AgentAction {
    val actionId: String
    val observationId: String

    data class ClickNode(
        override val actionId: String,
        override val observationId: String,
        val targetNodeId: String?,
        val targetSemanticId: String?
    ) : AgentAction

    data class ClickBounds(
        override val actionId: String,
        override val observationId: String,
        val point: ScreenPoint,
        val expectedBounds: ScreenRect,
        val sourceFrameId: String?
    ) : AgentAction

    data class InputText(
        override val actionId: String,
        override val observationId: String,
        val targetNodeId: String,
        val text: String
    ) : AgentAction

    data class Swipe(
        override val actionId: String,
        override val observationId: String,
        val start: ScreenPoint,
        val end: ScreenPoint,
        val durationMs: Long
    ) : AgentAction

    data class Back(
        override val actionId: String,
        override val observationId: String
    ) : AgentAction

    data class Wait(
        override val actionId: String,
        override val observationId: String,
        val durationMs: Long
    ) : AgentAction

    data class StartRapidClick(
        override val actionId: String,
        override val observationId: String,
        val targetSemanticId: String,
        val intervalMs: Long,
        val maxClicks: Int,
        val maxDurationMs: Long
    ) : AgentAction

    data class StopRapidClick(
        override val actionId: String,
        override val observationId: String,
        val reasonCode: String
    ) : AgentAction

    data class Fail(
        override val actionId: String,
        override val observationId: String,
        val reasonCode: String,
        val message: String
    ) : AgentAction
}

typealias AgentNodeAction = AgentAction.ClickNode
