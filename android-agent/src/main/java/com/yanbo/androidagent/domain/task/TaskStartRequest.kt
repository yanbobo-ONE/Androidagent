package com.yanbo.androidagent.domain.task

import com.yanbo.androidagent.domain.config.AgentTaskConfig

data class TaskStartRequest(
    val config: AgentTaskConfig,
    val timestampMs: Long
)

sealed interface StartEligibility {
    data object Eligible : StartEligibility
    data class Ineligible(val reasons: List<String>) : StartEligibility
}

object StartEligibilityChecker {
    fun check(
        config: AgentTaskConfig,
        capabilitySnapshot: com.yanbo.androidagent.domain.capability.CapabilitySnapshot,
        validationResult: com.yanbo.androidagent.domain.config.ConfigValidationResult
    ): StartEligibility {
        val reasons = mutableListOf<String>()

        if (validationResult is com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid) {
            reasons.addAll(validationResult.errors.values)
        }

        val accessibilityStatus = capabilitySnapshot.statusOf(
            com.yanbo.androidagent.domain.capability.AgentCapability.ACCESSIBILITY
        )
        if (accessibilityStatus != com.yanbo.androidagent.domain.capability.CapabilityStatus.GRANTED) {
            reasons.add("无障碍服务未授权")
        }

        return if (reasons.isEmpty()) StartEligibility.Eligible else StartEligibility.Ineligible(reasons)
    }
}
