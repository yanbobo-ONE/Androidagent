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
    SIGNING_CERTIFICATE_NOT_ALLOWLISTED,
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
    val runId: String,
    val runActive: Boolean,
    val stopRequested: Boolean,
    val latestObservation: Observation,
    val allowlistedPackage: String = "com.yanbo.faketicket",
    val allowlistedSigningCertificateSha256: String = "",
    val installedSigningCertificateSha256: Set<String> = emptySet(),
    val accessibilityReady: Boolean = true,
    val rapidClickActive: Boolean = false
)

class DefaultActionValidator : ActionValidator {
    override fun validate(context: ValidationContext, candidate: AgentAction): ValidationResult {
        // 1. StopRapidClick is always accepted as local cancel
        if (candidate is AgentAction.StopRapidClick) {
            return ValidationResult.Accepted(candidate, context.nowElapsedRealtimeMs)
        }

        // 2. Fail is accepted during run wrap-up
        if (candidate is AgentAction.Fail) {
            if (!context.runActive) {
                return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.RUN_NOT_ACTIVE, "运行未激活")
            }
            return ValidationResult.Accepted(candidate, context.nowElapsedRealtimeMs)
        }

        // 3. Run must be active and not stopped
        if (!context.runActive) {
            return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.RUN_NOT_ACTIVE, "运行未激活")
        }
        if (context.stopRequested) {
            return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.STOP_REQUESTED, "用户已停止")
        }

        // 4. Observation ID must match
        if (candidate.observationId != context.latestObservation.observationId) {
            return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.OBSERVATION_MISMATCH, "Observation ID 不匹配")
        }

        // 5. Package checks for screen actions
        if (candidate is AgentAction.Wait) {
            // Wait only checks state whitelist and params, not foreground package
        } else {
            // All screen actions require expectedPackage to match allowlist
            if (candidate.expectedPackage != context.allowlistedPackage) {
                return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.PACKAGE_NOT_ALLOWLISTED, "期望包名不在白名单")
            }
            // Latest observation foreground package must match
            if (context.latestObservation.foregroundPackage != context.allowlistedPackage) {
                return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.FOREGROUND_PACKAGE_MISMATCH, "前台包名不匹配")
            }
            // Signing certificate check
            if (context.allowlistedSigningCertificateSha256.isNotBlank()) {
                if (context.installedSigningCertificateSha256.isEmpty()) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.SIGNING_CERTIFICATE_NOT_ALLOWLISTED, "无法读取签名证书")
                }
                if (context.installedSigningCertificateSha256.size != 1) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.SIGNING_CERTIFICATE_NOT_ALLOWLISTED, "签名证书数量不为1")
                }
                if (!context.installedSigningCertificateSha256.contains(context.allowlistedSigningCertificateSha256)) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.SIGNING_CERTIFICATE_NOT_ALLOWLISTED, "签名证书不匹配")
                }
            }
        }

        // 6. Observation freshness (1000ms)
        val obsAge = context.nowElapsedRealtimeMs - context.latestObservation.capturedAtElapsedRealtimeMs
        if (obsAge > 1000) {
            return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.OBSERVATION_STALE, "Observation 已过期")
        }
        if (obsAge < 0) {
            return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.OBSERVATION_STALE, "Observation 来自未来")
        }

        // 7. Action expiration check
        if (context.nowElapsedRealtimeMs > candidate.expiresAtElapsedRealtimeMs) {
            return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.ACTION_EXPIRED, "动作已过期")
        }

        // 8. State whitelist check
        val state = context.latestObservation.detectedState
        if (!isStateAllowed(state, candidate)) {
            return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.STATE_NOT_ALLOWED, "状态 $state 不允许该动作")
        }

        // 9. Parameter checks
        when (candidate) {
            is AgentAction.InputText -> {
                val textBytes = candidate.text.toByteArray(Charsets.UTF_8)
                if (textBytes.size !in 1..100) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.PARAMETER_OUT_OF_RANGE, "输入文本长度必须在 1..100 字节之间")
                }
                if (candidate.expectedSemanticId != "input_search") {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.PARAMETER_OUT_OF_RANGE, "输入只允许写入 input_search")
                }
            }
            is AgentAction.Swipe -> {
                if (candidate.durationMs !in 100..2000) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.PARAMETER_OUT_OF_RANGE, "滑动时长必须在 100..2000 ms 之间")
                }
                if (candidate.start == candidate.end) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.PARAMETER_OUT_OF_RANGE, "滑动起点和终点不能相同")
                }
                if (!isPointOnScreen(candidate.start, context.latestObservation.display) ||
                    !isPointOnScreen(candidate.end, context.latestObservation.display)) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.COORDINATE_OUT_OF_BOUNDS, "滑动坐标超出屏幕")
                }
            }
            is AgentAction.Wait -> {
                if (candidate.durationMs !in 50..5000) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.PARAMETER_OUT_OF_RANGE, "等待时长必须在 50..5000 ms 之间")
                }
            }
            is AgentAction.StartRapidClick -> {
                if (candidate.intervalMs < 100) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.PARAMETER_OUT_OF_RANGE, "连续点击间隔必须 >= 100 ms")
                }
                if (candidate.maxClicks > 100) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.PARAMETER_OUT_OF_RANGE, "连续点击最大次数必须 <= 100")
                }
                if (candidate.maxDurationMs > 15000) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.PARAMETER_OUT_OF_RANGE, "连续点击最大持续时间必须 <= 15000 ms")
                }
                if (context.rapidClickActive) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.RAPID_CLICK_ALREADY_ACTIVE, "连续点击已在运行")
                }
                if (!isPointOnScreen(candidate.point, context.latestObservation.display)) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.COORDINATE_OUT_OF_BOUNDS, "点击坐标超出屏幕")
                }
            }
            is AgentAction.ClickNode -> {
                if (candidate.expectedSemanticId == null) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.SEMANTIC_ID_MISMATCH, "缺少语义 ID")
                }
            }
            is AgentAction.ClickBounds -> {
                if (!isRectOnScreen(candidate.expectedBounds, context.latestObservation.display)) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.COORDINATE_OUT_OF_BOUNDS, "边界超出屏幕")
                }
                if (candidate.sourceFrameId != null && candidate.sourceFrameId != context.latestObservation.screenFrame?.frameId) {
                    return ValidationResult.Rejected(candidate.actionId, ValidationReasonCode.FRAME_STALE, "帧 ID 不匹配")
                }
            }
            else -> {}
        }

        return ValidationResult.Accepted(candidate, context.nowElapsedRealtimeMs)
    }

    private fun isStateAllowed(state: AgentState, action: AgentAction): Boolean {
        return when (action) {
            is AgentAction.ClickNode -> when (state) {
                AgentState.HOME -> action.expectedSemanticId == "action_open_search"
                AgentState.SEARCH -> action.expectedSemanticId == "action_submit_search"
                AgentState.SEARCH_RESULTS -> action.expectedSemanticId == "result_concert_jay"
                AgentState.DETAIL -> action.expectedSemanticId == "action_enter_sale"
                AgentState.WAIT_SALE, AgentState.BUY_READY -> action.expectedSemanticId == "action_buy"
                AgentState.TICKET_SELECT -> action.expectedSemanticId in setOf("option_price_580", "option_price_880", "quantity_increase", "quantity_decrease", "action_confirm_ticket")
                AgentState.ORDER_CONFIRM -> action.expectedSemanticId == "action_submit_order"
                AgentState.PAYMENT -> action.expectedSemanticId == "action_pay"
                AgentState.SUCCESS -> action.expectedSemanticId == "action_back_home"
                AgentState.SOLD_OUT -> action.expectedSemanticId == "action_back"
                AgentState.NETWORK_ERROR -> action.expectedSemanticId == "action_retry_network"
                AgentState.LOGIN_REQUIRED -> action.expectedSemanticId == "action_relogin"
                else -> false
            }
            is AgentAction.ClickBounds -> when (state) {
                AgentState.HOME, AgentState.SEARCH, AgentState.SEARCH_RESULTS, AgentState.DETAIL,
                AgentState.WAIT_SALE, AgentState.BUY_READY, AgentState.TICKET_SELECT,
                AgentState.ORDER_CONFIRM, AgentState.PAYMENT, AgentState.SUCCESS -> true
                else -> false
            }
            is AgentAction.InputText -> when (state) {
                AgentState.SEARCH -> action.expectedSemanticId == "input_search"
                else -> false
            }
            is AgentAction.Swipe -> when (state) {
                AgentState.TICKET_SELECT -> true
                else -> false
            }
            is AgentAction.Back -> when (state) {
                AgentState.SEARCH, AgentState.SEARCH_RESULTS, AgentState.DETAIL, AgentState.WAIT_SALE,
                AgentState.BUY_READY, AgentState.TICKET_SELECT, AgentState.ORDER_CONFIRM,
                AgentState.PAYMENT, AgentState.SOLD_OUT -> true
                else -> false
            }
            is AgentAction.Wait -> when (state) {
                AgentState.INIT, AgentState.PERMISSION_REQUIRED, AgentState.APP_LAUNCHING,
                AgentState.HOME, AgentState.SEARCH, AgentState.SEARCH_RESULTS, AgentState.DETAIL,
                AgentState.WAIT_SALE, AgentState.BUY_READY, AgentState.TICKET_SELECT,
                AgentState.ORDER_CONFIRM, AgentState.PAYMENT, AgentState.SUCCESS,
                AgentState.SOLD_OUT, AgentState.NETWORK_ERROR, AgentState.LOGIN_REQUIRED -> true
                else -> false
            }
            is AgentAction.StartRapidClick -> when (state) {
                AgentState.WAIT_SALE, AgentState.BUY_READY -> true
                else -> false
            }
            is AgentAction.StopRapidClick -> true
            is AgentAction.Fail -> state != AgentState.FINISHED
        }
    }

    private fun isPointOnScreen(point: com.yanbo.androidagent.model.ScreenPoint, display: com.yanbo.androidagent.model.DisplaySnapshot): Boolean {
        return point.xPx in 0 until display.widthPx && point.yPx in 0 until display.heightPx
    }

    private fun isRectOnScreen(rect: com.yanbo.androidagent.model.ScreenRect, display: com.yanbo.androidagent.model.DisplaySnapshot): Boolean {
        return rect.leftPx >= 0 && rect.topPx >= 0 &&
                rect.rightPxExclusive <= display.widthPx && rect.bottomPxExclusive <= display.heightPx &&
                rect.leftPx < rect.rightPxExclusive && rect.topPx < rect.bottomPxExclusive
    }
}
