package com.yanbo.androidagent.state

import com.yanbo.androidagent.model.AgentState

data class StateTransition(
    val from: AgentState,
    val to: AgentState,
    val accepted: Boolean,
    val reason: String
)

interface AgentStateMachine {
    val currentState: AgentState
    fun canTransitionTo(newState: AgentState): Boolean
    fun transitionTo(newState: AgentState): StateTransition
    fun reset()
}

class DeterministicAgentStateMachine : AgentStateMachine {
    override var currentState: AgentState = AgentState.INIT
        private set

    private val validTransitions = mapOf(
        AgentState.INIT to setOf(AgentState.PERMISSION_REQUIRED, AgentState.APP_LAUNCHING, AgentState.FAILED),
        AgentState.PERMISSION_REQUIRED to setOf(AgentState.APP_LAUNCHING, AgentState.FAILED),
        AgentState.APP_LAUNCHING to setOf(AgentState.HOME, AgentState.SEARCH, AgentState.DETAIL, AgentState.UNKNOWN, AgentState.FAILED),
        AgentState.HOME to setOf(AgentState.SEARCH, AgentState.UNKNOWN, AgentState.RECOVERY),
        AgentState.SEARCH to setOf(AgentState.SEARCH_RESULTS, AgentState.UNKNOWN, AgentState.RECOVERY),
        AgentState.SEARCH_RESULTS to setOf(AgentState.DETAIL, AgentState.SEARCH, AgentState.UNKNOWN, AgentState.RECOVERY),
        AgentState.DETAIL to setOf(AgentState.WAIT_SALE, AgentState.BUY_READY, AgentState.SOLD_OUT, AgentState.UNKNOWN),
        AgentState.WAIT_SALE to setOf(AgentState.WAIT_SALE, AgentState.BUY_READY, AgentState.SOLD_OUT, AgentState.UNKNOWN),
        AgentState.BUY_READY to setOf(AgentState.BUY_READY, AgentState.TICKET_SELECT, AgentState.SOLD_OUT, AgentState.NETWORK_ERROR, AgentState.UNKNOWN),
        AgentState.TICKET_SELECT to setOf(AgentState.ORDER_CONFIRM, AgentState.SOLD_OUT, AgentState.NETWORK_ERROR, AgentState.UNKNOWN),
        AgentState.ORDER_CONFIRM to setOf(AgentState.PAYMENT, AgentState.SOLD_OUT, AgentState.NETWORK_ERROR, AgentState.LOGIN_REQUIRED, AgentState.UNKNOWN),
        AgentState.PAYMENT to setOf(AgentState.SUCCESS, AgentState.NETWORK_ERROR, AgentState.LOGIN_REQUIRED, AgentState.UNKNOWN),
        AgentState.SUCCESS to setOf(AgentState.FINISHED),
        AgentState.SOLD_OUT to setOf(AgentState.RECOVERY, AgentState.FAILED, AgentState.FINISHED),
        AgentState.NETWORK_ERROR to setOf(AgentState.RECOVERY, AgentState.FAILED, AgentState.FINISHED),
        AgentState.LOGIN_REQUIRED to setOf(AgentState.RECOVERY, AgentState.FAILED, AgentState.FINISHED),
        AgentState.UNKNOWN to setOf(AgentState.RECOVERY, AgentState.FAILED),
        AgentState.RECOVERY to setOf(AgentState.HOME, AgentState.APP_LAUNCHING, AgentState.FAILED),
        AgentState.FAILED to setOf(),
        AgentState.FINISHED to setOf()
    )

    override fun canTransitionTo(newState: AgentState): Boolean {
        return validTransitions[currentState]?.contains(newState) == true
    }

    override fun transitionTo(newState: AgentState): StateTransition {
        return if (canTransitionTo(newState)) {
            val from = currentState
            currentState = newState
            StateTransition(from, newState, true, "转换成功")
        } else {
            StateTransition(currentState, newState, false, "不允许的转换: $currentState -> $newState")
        }
    }

    override fun reset() {
        currentState = AgentState.INIT
    }
}
