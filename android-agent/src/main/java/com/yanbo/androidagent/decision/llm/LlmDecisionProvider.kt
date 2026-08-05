package com.yanbo.androidagent.decision.llm

import com.yanbo.androidagent.decision.DecisionProvider
import com.yanbo.androidagent.decision.DecisionResult
import com.yanbo.androidagent.model.AgentAction
import com.yanbo.androidagent.model.Observation

class LlmDecisionProvider : DecisionProvider {
    override val providerId: String = "llm-v1"

    override fun decide(observation: Observation): DecisionResult {
        return DecisionResult(
            decisionId = java.util.UUID.randomUUID().toString(),
            providerId = providerId,
            observationId = observation.observationId,
            candidateAction = null,
            confidence = 0f,
            reasonCode = "LLM_NOT_CONFIGURED",
            reason = "LLM provider is not configured"
        )
    }
}
