package com.yanbo.androidagent.execution

import com.yanbo.androidagent.model.AgentAction
import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.DisplaySnapshot
import com.yanbo.androidagent.model.Observation
import com.yanbo.androidagent.model.ScreenPoint
import com.yanbo.androidagent.model.ScreenRotation
import com.yanbo.androidagent.validation.ActionValidator
import com.yanbo.androidagent.validation.ValidationContext
import com.yanbo.androidagent.validation.ValidationResult
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RapidClickExecutor(
    private val actionValidator: ActionValidator,
    private val isForegroundPackage: () -> Boolean,
    private val currentObservation: () -> Observation?
) {
    private val _state = MutableStateFlow<RapidClickState>(RapidClickState.Idle)
    val state: StateFlow<RapidClickState> = _state.asStateFlow()

    private var currentJob: Job? = null
    @Volatile private var stopRequested = false

    fun start(
        config: RapidClickConfig,
        observation: Observation,
        action: AgentAction.StartRapidClick,
        scope: CoroutineScope,
        onStop: (RapidClickResult) -> Unit
    ): Boolean {
        if (_state.value is RapidClickState.Running) return false

        stopRequested = false
        val startTime = System.currentTimeMillis()
        var clickCount = 0
        var successfulClicks = 0

        currentJob = scope.launch {
            _state.value = RapidClickState.Running

            while (!stopRequested && clickCount < config.maxClickCount) {
                val elapsed = System.currentTimeMillis() - startTime
                if (elapsed >= config.maxDurationMs) {
                    onStop(createResult(observation, action, clickCount, successfulClicks, RapidClickStopReason.MAX_DURATION))
                    break
                }

                // Check foreground package before each click
                if (!isForegroundPackage()) {
                    onStop(createResult(observation, action, clickCount, successfulClicks, RapidClickStopReason.APP_FOCUS_LOST))
                    break
                }

                // Check target freshness
                val currentObs = currentObservation()
                if (currentObs == null || currentObs.observationId != observation.observationId) {
                    onStop(createResult(observation, action, clickCount, successfulClicks, RapidClickStopReason.TARGET_STALE))
                    break
                }

                // Check state change
                if (currentObs.detectedState !in setOf(AgentState.WAIT_SALE, AgentState.BUY_READY)) {
                    onStop(createResult(observation, action, clickCount, successfulClicks, RapidClickStopReason.STATE_CHANGED))
                    break
                }

                // Validate each click via ActionValidator
                val clickAction = AgentAction.ClickNode(
                    actionId = java.util.UUID.randomUUID().toString(),
                    observationId = currentObs.observationId,
                    expectedPackage = "com.yanbo.faketicket",
                    createdAtElapsedRealtimeMs = System.currentTimeMillis(),
                    expiresAtElapsedRealtimeMs = System.currentTimeMillis() + 1000,
                    nodeId = "",
                    expectedSemanticId = action.expectedSemanticId
                )

                val validationContext = ValidationContext(
                    nowElapsedRealtimeMs = System.currentTimeMillis(),
                    runId = observation.runId,
                    runActive = true,
                    stopRequested = stopRequested,
                    latestObservation = currentObs,
                    allowlistedPackage = "com.yanbo.faketicket",
                    accessibilityReady = true,
                    rapidClickActive = true
                )

                val validationResult = actionValidator.validate(validationContext, clickAction)
                if (validationResult is ValidationResult.Rejected) {
                    onStop(createResult(observation, action, clickCount, successfulClicks, RapidClickStopReason.ACTION_REJECTED))
                    break
                }

                clickCount++
                successfulClicks++

                delay(config.minIntervalMs)
            }

            if (stopRequested) {
                onStop(createResult(observation, action, clickCount, successfulClicks, RapidClickStopReason.USER_STOP))
            } else if (clickCount >= config.maxClickCount) {
                onStop(createResult(observation, action, clickCount, successfulClicks, RapidClickStopReason.MAX_COUNT))
            }

            _state.value = RapidClickState.Idle
        }

        return true
    }

    fun stop() {
        stopRequested = true
        currentJob?.cancel()
    }

    private fun createResult(
        observation: Observation,
        action: AgentAction.StartRapidClick,
        clickCount: Int,
        successfulClicks: Int,
        reason: RapidClickStopReason
    ): RapidClickResult {
        return RapidClickResult(
            taskId = observation.runId,
            targetId = action.expectedSemanticId,
            startedAtMs = System.currentTimeMillis(),
            endedAtMs = System.currentTimeMillis(),
            requestedClicks = clickCount,
            successfulClicks = successfulClicks,
            stopReason = reason
        )
    }
}

sealed interface RapidClickState {
    object Idle : RapidClickState
    object Running : RapidClickState
}

typealias AgentNodeAction = AgentAction.ClickNode
