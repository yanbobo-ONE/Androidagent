package com.yanbo.androidagent.orchestration

import com.yanbo.androidagent.decision.DecisionProvider
import com.yanbo.androidagent.decision.RuleDecisionProvider
import com.yanbo.androidagent.model.AgentAction
import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.Observation
import com.yanbo.androidagent.state.DeterministicAgentStateMachine
import com.yanbo.androidagent.validation.ActionValidator
import com.yanbo.androidagent.validation.DefaultActionValidator
import com.yanbo.androidagent.validation.ValidationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking

class PurchaseTaskOrchestrator(
    private val decisionProvider: DecisionProvider = RuleDecisionProvider(),
    private val actionValidator: ActionValidator = DefaultActionValidator(),
    private val stateMachine: DeterministicAgentStateMachine = DeterministicAgentStateMachine()
) {
    private val _state = MutableStateFlow<OrchestratorState>(OrchestratorState.Idle)
    val state: StateFlow<OrchestratorState> = _state.asStateFlow()

    fun processObservation(observation: Observation, nowElapsedRealtimeMs: Long): OrchestratorResult {
        if (_state.value is OrchestratorState.Stopped) {
            return OrchestratorResult.Stopped
        }

        _state.value = OrchestratorState.Processing

        val decision = runBlocking { decisionProvider.decide(observation) }
        if (decision.candidateAction == null) {
            _state.value = OrchestratorState.Idle
            return OrchestratorResult.NoAction(decision.reasonCode, decision.reason)
        }

        val validationContext = ValidationContext(
            nowElapsedRealtimeMs = nowElapsedRealtimeMs,
            runId = observation.runId,
            runActive = true,
            stopRequested = false,
            latestObservation = observation
        )

        val validationResult = actionValidator.validate(validationContext, decision.candidateAction)
        if (validationResult is com.yanbo.androidagent.validation.ValidationResult.Rejected) {
            _state.value = OrchestratorState.Idle
            return OrchestratorResult.Rejected(validationResult.reasonCode.name, validationResult.message)
        }

        val transitionResult = stateMachine.transitionTo(observation.detectedState)

        _state.value = OrchestratorState.Idle
        return OrchestratorResult.ActionReady(decision.candidateAction, transitionResult.accepted)
    }

    fun stop() {
        _state.value = OrchestratorState.Stopped
    }

    fun reset() {
        stateMachine.reset()
        _state.value = OrchestratorState.Idle
    }
}

sealed interface OrchestratorState {
    object Idle : OrchestratorState
    object Processing : OrchestratorState
    object Stopped : OrchestratorState
}

sealed interface OrchestratorResult {
    data class ActionReady(val action: AgentAction, val transitionAccepted: Boolean) : OrchestratorResult
    data class NoAction(val reasonCode: String, val reason: String) : OrchestratorResult
    data class Rejected(val reasonCode: String, val message: String) : OrchestratorResult
    object Stopped : OrchestratorResult
}
