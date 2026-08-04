package com.yanbo.androidagent.recovery

import com.yanbo.androidagent.model.AgentState

class RecoveryCoordinator {
    private var observationAttempts = 0
    private var backAttempts = 0
    private var coldStartAttempts = 0
    private var failed = false

    fun getNextRecoveryAction(currentState: AgentState): RecoveryStep {
        return when {
            failed -> RecoveryStep.None
            observationAttempts < MAX_OBSERVATION_ATTEMPTS -> {
                observationAttempts++
                RecoveryStep.Reobserve
            }
            backAttempts < MAX_BACK_ATTEMPTS -> {
                backAttempts++
                RecoveryStep.SafeBack
            }
            coldStartAttempts < MAX_COLD_START_ATTEMPTS -> {
                coldStartAttempts++
                RecoveryStep.ColdStart
            }
            else -> {
                failed = true
                RecoveryStep.MarkFailed
            }
        }
    }

    fun getCounts(): Map<String, Int> = mapOf(
        "observationAttempts" to observationAttempts,
        "backAttempts" to backAttempts,
        "coldStartAttempts" to coldStartAttempts
    )

    fun reset() {
        observationAttempts = 0
        backAttempts = 0
        coldStartAttempts = 0
        failed = false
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
