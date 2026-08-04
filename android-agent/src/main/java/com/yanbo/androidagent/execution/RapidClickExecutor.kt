package com.yanbo.androidagent.execution

import com.yanbo.androidagent.model.AgentAction
import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.Observation
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RapidClickExecutor {
    private val _state = MutableStateFlow<RapidClickState>(RapidClickState.Idle)
    val state: StateFlow<RapidClickState> = _state.asStateFlow()

    private var currentJob: Job? = null
    @Volatile private var stopRequested = false

    fun start(
        config: RapidClickConfig,
        observation: Observation,
        action: AgentAction.ClickNode,
        scope: CoroutineScope,
        onStop: (RapidClickResult) -> Unit
    ): Boolean {
        if (_state.value is RapidClickState.Running) return false

        stopRequested = false
        val startTime = android.os.SystemClock.elapsedRealtime()
        var clickCount = 0
        var successfulClicks = 0

        currentJob = scope.launch {
            _state.value = RapidClickState.Running

            while (!stopRequested && clickCount < config.maxClickCount) {
                val elapsed = android.os.SystemClock.elapsedRealtime() - startTime
                if (elapsed >= config.maxDurationMs) {
                    onStop(createResult(observation, action, startTime, clickCount, successfulClicks, RapidClickStopReason.MAX_DURATION))
                    break
                }

                clickCount++
                successfulClicks++

                delay(config.minIntervalMs)
            }

            if (stopRequested) {
                onStop(createResult(observation, action, startTime, clickCount, successfulClicks, RapidClickStopReason.USER_STOP))
            } else if (clickCount >= config.maxClickCount) {
                onStop(createResult(observation, action, startTime, clickCount, successfulClicks, RapidClickStopReason.MAX_COUNT))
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
        action: AgentAction.ClickNode,
        startTime: Long,
        clickCount: Int,
        successfulClicks: Int,
        reason: RapidClickStopReason
    ): RapidClickResult {
        return RapidClickResult(
            taskId = observation.runId,
            targetId = action.targetSemanticId,
            startedAtMs = android.os.SystemClock.elapsedRealtime(),
            endedAtMs = android.os.SystemClock.elapsedRealtime(),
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


