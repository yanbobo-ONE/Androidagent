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
    private val currentObservation: () -> Observation?,
    private val elapsedRealtimeMs: () -> Long = { android.os.SystemClock.elapsedRealtime() },
) {
    private val _state = MutableStateFlow<RapidClickState>(RapidClickState.Idle)
    val state: StateFlow<RapidClickState> = _state.asStateFlow()

    private var currentJob: Job? = null
    @Volatile private var stopRequested = false

    @Synchronized
    fun start(
        config: RapidClickConfig,
        observation: Observation,
        action: AgentAction.StartRapidClick,
        scope: CoroutineScope,
        onStop: (RapidClickResult) -> Unit
    ): Boolean {
        if (_state.value is RapidClickState.Running) return false

        stopRequested = false
        val startTime = elapsedRealtimeMs()
        var clickCount = 0
        var successfulClicks = 0
        _state.value = RapidClickState.Running

        currentJob = scope.launch {
            var stopReason: RapidClickStopReason? = null
            try {
                while (!stopRequested && clickCount < config.maxClickCount) {
                    val now = elapsedRealtimeMs()
                    if (now - startTime >= config.maxDurationMs) {
                        stopReason = RapidClickStopReason.MAX_DURATION
                        break
                    }

                    if (!isForegroundPackage()) {
                        stopReason = RapidClickStopReason.APP_FOCUS_LOST
                        break
                    }

                    val currentObs = currentObservation()
                    if (currentObs == null || currentObs.observationId != observation.observationId) {
                        stopReason = RapidClickStopReason.TARGET_STALE
                        break
                    }

                    if (currentObs.detectedState !in setOf(AgentState.WAIT_SALE, AgentState.BUY_READY)) {
                        stopReason = RapidClickStopReason.STATE_CHANGED
                        break
                    }

                    val clickAction = AgentAction.ClickNode(
                        actionId = java.util.UUID.randomUUID().toString(),
                        observationId = currentObs.observationId,
                        expectedPackage = "com.yanbo.faketicket",
                        createdAtElapsedRealtimeMs = now,
                        expiresAtElapsedRealtimeMs = now + 1000,
                        nodeId = "",
                        expectedSemanticId = action.expectedSemanticId
                    )

                    val validationContext = ValidationContext(
                        nowElapsedRealtimeMs = now,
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
                        stopReason = RapidClickStopReason.ACTION_REJECTED
                        break
                    }

                    clickCount++
                    successfulClicks++

                    delay(config.minIntervalMs)
                }

                if (stopReason == null) {
                    stopReason = when {
                        stopRequested -> RapidClickStopReason.USER_STOP
                        clickCount >= config.maxClickCount -> RapidClickStopReason.MAX_COUNT
                        else -> null
                    }
                }
            } catch (cancelled: CancellationException) {
                if (stopRequested) {
                    stopReason = RapidClickStopReason.USER_STOP
                } else {
                    throw cancelled
                }
            } finally {
                stopReason?.let { reason ->
                    onStop(
                        createResult(
                            observation = observation,
                            action = action,
                            startedAtMs = startTime,
                            clickCount = clickCount,
                            successfulClicks = successfulClicks,
                            reason = reason,
                        ),
                    )
                }
                _state.value = RapidClickState.Idle
                currentJob = null
            }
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
        startedAtMs: Long,
        clickCount: Int,
        successfulClicks: Int,
        reason: RapidClickStopReason
    ): RapidClickResult {
        return RapidClickResult(
            taskId = observation.runId,
            targetId = action.expectedSemanticId,
            startedAtMs = startedAtMs,
            endedAtMs = elapsedRealtimeMs(),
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
