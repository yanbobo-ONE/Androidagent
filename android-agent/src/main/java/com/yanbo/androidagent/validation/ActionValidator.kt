package com.yanbo.androidagent.validation

import com.yanbo.androidagent.model.AgentAction
import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.Observation

sealed interface ValidationResult {
    data class Accepted(val action: AgentAction, val validatedAtElapsedRealtimeMs: Long) : ValidationResult
    data class Rejected(val actionId: String, val reasonCode: ValidationReasonCode, val message: String) : ValidationResult
}

enum class ValidationReasonCode {
    RUN_NOT_ACTIVE,
    STOP_REQUESTED,
    PACKAGE_NOT_ALLOWLISTED,
    FOREGROUND_PACKAGE_MISMATCH,
    OBSERVATION_MISMATCH,
    OBSERVATION_STALE,
    ACTION_EXPIRED,
    STATE_NOT_ALLOWED,
    NODE_NOT_FOUND,
    NODE_NOT_ACTIONABLE,
    SEMANTIC_ID_MISMATCH,
    DISPLAY_CHANGED,
    FRAME_STALE,
    COORDINATE_OUT_OF_BOUNDS,
    PARAMETER_OUT_OF_RANGE,
    ACCESSIBILITY_UNAVAILABLE,
    RAPID_CLICK_ALREADY_ACTIVE,
    UNSUPPORTED_ACTION,
    CONTRACT_VIOLATION
}

interface ActionValidator {
    fun validate(context: ValidationContext, candidate: AgentAction): ValidationResult
}

data class ValidationContext(
    val nowElapsedRealtimeMs: Long,
    val runActive: Boolean,
    val stopRequested: Boolean,
    val latestObservation: Observation,
    val allowlistedPackage: String = "com.yanbo.faketicket",
    val rapidClickActive: Boolean = false
)

class DefaultActionValidator : ActionValidator {
    override fun validate(context: ValidationContext, candidate: AgentAction): ValidationResult {
        if (!context.runActive) {
            return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.RUN_NOT_ACTIVE, "运行未激活")
        }
        if (context.stopRequested) {
            return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.STOP_REQUESTED, "用户已停止")
        }
        if (context.latestObservation.foregroundPackage != context.allowlistedPackage) {
            return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.PACKAGE_NOT_ALLOWLISTED, "包名不在白名单")
        }
        if (candidate.observationId != context.latestObservation.observationId) {
            return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.OBSERVATION_MISMATCH, "Observation ID 不匹配")
        }
        val age = context.nowElapsedRealtimeMs - context.latestObservation.capturedAtElapsedRealtimeMs
        if (age > 1000) {
            return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.OBSERVATION_STALE, "Observation 已过期")
        }
        return ValidationResult.Accepted(candidate, context.nowElapsedRealtimeMs)
    }
}
