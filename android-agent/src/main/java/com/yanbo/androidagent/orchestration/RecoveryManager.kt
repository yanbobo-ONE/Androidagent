package com.yanbo.androidagent.orchestration

import com.yanbo.androidagent.model.AgentState

class RecoveryManager {
    private var observationAttempts = 0
    private var backAttempts = 0
    private var coldStartAttempts = 0

    fun canRecover(): Boolean {
        return observationAttempts < 1 && backAttempts < 1 && coldStartAttempts < 1
    }

    fun getNextRecoveryAction(): RecoveryAction {
        return when {
            observationAttempts < 1 -> {
                observationAttempts++
                RecoveryAction.Reobserve
            }
            backAttempts < 1 -> {
                backAttempts++
                RecoveryAction.GoBack
            }
            coldStartAttempts < 1 -> {
                coldStartAttempts++
                RecoveryAction.ColdStart
            }
            else -> RecoveryAction.Fail
        }
    }

    fun reset() {
        observationAttempts = 0
        backAttempts = 0
        coldStartAttempts = 0
    }
}

sealed interface RecoveryAction {
    object Reobserve : RecoveryAction
    object GoBack : RecoveryAction
    object ColdStart : RecoveryAction
    object Fail : RecoveryAction
}
