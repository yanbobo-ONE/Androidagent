package com.yanbo.androidagent.decision

import com.yanbo.androidagent.model.AgentAction
import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.Observation

interface DecisionProvider {
    val providerId: String
    fun decide(observation: Observation): DecisionResult
}

data class DecisionResult(
    val decisionId: String,
    val providerId: String,
    val observationId: String,
    val candidateAction: AgentAction?,
    val confidence: Float,
    val reasonCode: String,
    val reason: String
)

class RuleDecisionProvider : DecisionProvider {
    override val providerId: String = "rule-v1"

    override fun decide(observation: Observation): DecisionResult {
        val state = observation.detectedState
        val action = when (state) {
            AgentState.HOME -> createClickAction(observation, "action_open_search")
            AgentState.SEARCH -> createClickAction(observation, "action_submit_search")
            AgentState.SEARCH_RESULTS -> createClickAction(observation, "result_concert_jay")
            AgentState.DETAIL -> createClickAction(observation, "action_enter_sale")
            AgentState.WAIT_SALE, AgentState.BUY_READY -> createClickAction(observation, "action_buy")
            AgentState.TICKET_SELECT -> createClickAction(observation, "action_confirm_ticket")
            AgentState.ORDER_CONFIRM -> createClickAction(observation, "action_submit_order")
            AgentState.PAYMENT -> createClickAction(observation, "action_pay")
            AgentState.SUCCESS -> createClickAction(observation, "action_back_home")
            AgentState.SOLD_OUT, AgentState.NETWORK_ERROR, AgentState.LOGIN_REQUIRED ->
                AgentAction.Fail(actionId = java.util.UUID.randomUUID().toString(), observationId = observation.observationId, reasonCode = state.name, message = state.name)
            AgentState.UNKNOWN, AgentState.RECOVERY, AgentState.FAILED, AgentState.FINISHED,
            AgentState.INIT, AgentState.PERMISSION_REQUIRED, AgentState.APP_LAUNCHING -> null
        }

        return DecisionResult(
            decisionId = java.util.UUID.randomUUID().toString(),
            providerId = providerId,
            observationId = observation.observationId,
            candidateAction = action,
            confidence = if (action != null) 1f else 0f,
            reasonCode = if (action != null) "RULE_MATCH" else "NO_RULE_MATCH",
            reason = "State: $state"
        )
    }

    private fun createClickAction(observation: Observation, semanticId: String): AgentAction {
        val node = observation.accessibilityNodes.find { it.semanticId == semanticId }
        return if (node != null) {
            AgentAction.ClickNode(
                actionId = java.util.UUID.randomUUID().toString(),
                observationId = observation.observationId,
                targetNodeId = node.nodeId,
                targetSemanticId = node.semanticId
            )
        } else {
            AgentAction.ClickNode(
                actionId = java.util.UUID.randomUUID().toString(),
                observationId = observation.observationId,
                targetNodeId = null,
                targetSemanticId = semanticId
            )
        }
    }
}
