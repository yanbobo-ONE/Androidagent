package com.yanbo.androidagent.recovery

import com.yanbo.androidagent.logging.JsonlEventLogger
import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.Observation

class RecoveryCoordinator(
    private val logger: JsonlEventLogger? = null
) {
    private var observationAttempts = 0
    private var backAttempts = 0
    private var coldStartAttempts = 0
    private var failed = false
    private var currentRunId: String? = null

    fun initialize(runId: String) {
        currentRunId = runId
        observationAttempts = 0
        backAttempts = 0
        coldStartAttempts = 0
        failed = false
    }

    fun getNextRecoveryAction(currentState: AgentState, observation: Observation? = null): RecoveryStep {
        val runId = currentRunId ?: "none"
        return when {
            failed -> {
                RecoveryStep.None
            }
            observationAttempts < MAX_OBSERVATION_ATTEMPTS -> {
                observationAttempts++
                logger?.logRecoveryStep(observation, runId, "REOBSERVE", observationAttempts, "INITIATED")
                RecoveryStep.Reobserve
            }
            backAttempts < MAX_BACK_ATTEMPTS -> {
                backAttempts++
                logger?.logRecoveryStep(observation, runId, "SAFE_BACK", backAttempts, "INITIATED")
                RecoveryStep.SafeBack
            }
            coldStartAttempts < MAX_COLD_START_ATTEMPTS -> {
                coldStartAttempts++
                logger?.logRecoveryStep(observation, runId, "COLD_RESTART", coldStartAttempts, "INITIATED")
                RecoveryStep.ColdStart
            }
            else -> {
                failed = true
                logger?.logRecoveryStep(observation, runId, "FAILED", 1, "ALL_RECOVERY_EXHAUSTED")
                RecoveryStep.MarkFailed
            }
        }
    }

    fun recordRecoveryResult(level: String, attempt: Int, result: String) {
        val runId = currentRunId ?: "none"
        logger?.logRecoveryStep(null, runId, level, attempt, result)
    }

    fun getCounts(): Map<String, Int> = mapOf(
        "observationAttempts" to observationAttempts,
        "backAttempts" to backAttempts,
        "coldStartAttempts" to coldStartAttempts
    )

    fun isFailed(): Boolean = failed

    fun reset() {
        observationAttempts = 0
        backAttempts = 0
        coldStartAttempts = 0
        failed = false
    }

    fun canRecover(): Boolean {
        return !failed &&
                (observationAttempts < MAX_OBSERVATION_ATTEMPTS ||
                        backAttempts < MAX_BACK_ATTEMPTS ||
                        coldStartAttempts < MAX_COLD_START_ATTEMPTS)
    }

    companion object {
        const val MAX_OBSERVATION_ATTEMPTS = 1
        const val MAX_BACK_ATTEMPTS = 1
        const val MAX_COLD_START_ATTEMPTS = 1
    }
}

sealed interface RecoveryStep {
    object Reobserve : RecoveryStep
    object SafeBack : RecoveryStep
    object ColdStart : RecoveryStep
    object MarkFailed : RecoveryStep
    object None : RecoveryStep
}
