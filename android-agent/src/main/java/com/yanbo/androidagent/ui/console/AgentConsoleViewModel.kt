package com.yanbo.androidagent.ui.console

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yanbo.androidagent.accessibility.ActionResult
import com.yanbo.androidagent.accessibility.AgentAccessibilityService
import com.yanbo.androidagent.decision.DecisionProvider
import com.yanbo.androidagent.decision.RuleDecisionProvider
import com.yanbo.androidagent.domain.capability.AndroidCapabilityChecker
import com.yanbo.androidagent.domain.config.AgentTaskConfig
import com.yanbo.androidagent.domain.config.ConfigValidationResult
import com.yanbo.androidagent.domain.config.TaskConfigValidator
import com.yanbo.androidagent.domain.task.StartEligibility
import com.yanbo.androidagent.domain.task.StartEligibilityChecker
import com.yanbo.androidagent.model.Observation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AgentConsoleViewModel(
    private val capabilityChecker: AndroidCapabilityChecker,
    private val decisionProvider: DecisionProvider = RuleDecisionProvider()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AgentConsoleUiState())
    val uiState: StateFlow<AgentConsoleUiState> = _uiState.asStateFlow()

    private val _taskStatus = MutableStateFlow<TaskStatus>(TaskStatus.Idle)
    val taskStatus: StateFlow<TaskStatus> = _taskStatus.asStateFlow()

    init {
        refreshCapabilities()
    }

    fun updateConfig(config: AgentTaskConfig) {
        val validation = TaskConfigValidator.validate(config)
        val eligibility = StartEligibilityChecker.check(
            config,
            _uiState.value.capabilitySnapshot,
            validation
        )
        _uiState.update {
            it.copy(
                config = config,
                validationResult = validation,
                canStart = eligibility is StartEligibility.Eligible,
                startReasons = if (eligibility is StartEligibility.Ineligible) eligibility.reasons else emptyList()
            )
        }
    }

    fun refreshCapabilities() {
        viewModelScope.launch {
            try {
                val snapshot = capabilityChecker.check()
                val validation = TaskConfigValidator.validate(_uiState.value.config)
                val eligibility = StartEligibilityChecker.check(_uiState.value.config, snapshot, validation)
                _uiState.update {
                    it.copy(
                        capabilitySnapshot = snapshot,
                        canStart = eligibility is StartEligibility.Eligible,
                        startReasons = if (eligibility is StartEligibility.Ineligible) eligibility.reasons else emptyList()
                    )
                }
            } catch (_: Exception) {
                // Ignore refresh errors
            }
        }
    }

    fun startTask() {
        _taskStatus.value = TaskStatus.Running
        _uiState.update { it.copy(startRequested = true, startBlockReason = "任务执行中...") }

        viewModelScope.launch {
            try {
                runTaskLoop()
            } catch (e: Exception) {
                _taskStatus.value = TaskStatus.Error(e.message ?: "未知错误")
            }
        }
    }

    private suspend fun runTaskLoop() {
        var completed = false
        var stepCount = 0

        _uiState.update { it.copy(startBlockReason = "等待无障碍服务连接...") }
        var service: AgentAccessibilityService? = null
        for (i in 0..30) {
            service = AgentAccessibilityService.instance
            if (service != null) break
            _uiState.update { it.copy(startBlockReason = "等待无障碍服务连接... (${i+1}/30)") }
            delay(1000)
        }

        if (service == null) {
            _uiState.update { it.copy(startBlockReason = "无障碍服务未连接，请在系统设置中启用") }
            _taskStatus.value = TaskStatus.Error("无障碍服务未连接")
            return
        }

        _uiState.update { it.copy(startBlockReason = "服务已连接，开始自动化...") }
        delay(500)

        while (!completed && stepCount < 50) {
            stepCount++

            try {
                val root = service.rootInActiveWindow
                if (root == null) {
                    _uiState.update { it.copy(startBlockReason = "步骤 $stepCount: 等待屏幕内容...") }
                    delay(2000)
                    continue
                }

                try {
                    val snapshot = service.mapRootToSnapshots(root)
                    val detectedState = detectPageState(snapshot, root.packageName?.toString())
                    val foregroundPackage = root.packageName?.toString()

                    val observation = Observation(
                        observationId = "obs-$stepCount",
                        runId = "run-${System.currentTimeMillis()}",
                        capturedAtEpochMs = System.currentTimeMillis(),
                        capturedAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime(),
                        foregroundPackage = foregroundPackage,
                        activityName = "",
                        display = com.yanbo.androidagent.model.DisplaySnapshot(
                            displayId = 0,
                            widthPx = 1080,
                            heightPx = 2400,
                            densityDpi = 420,
                            rotation = com.yanbo.androidagent.model.ScreenRotation.ROTATION_0
                        ),
                        accessibilityNodes = snapshot,
                        ocrTextBlocks = emptyList(),
                        detectedState = detectedState
                    )

                    val decision = decisionProvider.decide(observation)
                    if (decision.candidateAction != null) {
                        val result = service.executeAction(decision.candidateAction)
                        _uiState.update {
                            it.copy(startBlockReason = "步骤 $stepCount: ${decision.reason} [$foregroundPackage]")
                        }
                        when (result) {
                            is ActionResult.Success -> delay(1500)
                            is ActionResult.Rejected -> delay(500)
                            is ActionResult.Failed -> delay(500)
                            else -> delay(500)
                        }
                    } else {
                        _uiState.update {
                            it.copy(startBlockReason = "步骤 $stepCount: ${decision.reason} [$detectedState]")
                        }
                        delay(1000)
                    }
                } finally {
                    root.recycle()
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(startBlockReason = "步骤 $stepCount: 错误 - ${e.message}") }
                delay(1000)
            }

            if (stepCount >= 50) {
                completed = true
                _taskStatus.value = TaskStatus.Completed
            }
        }

        if (completed) {
            _taskStatus.value = TaskStatus.Completed
            _uiState.update { it.copy(startBlockReason = "任务完成") }
        }
    }

    private fun detectPageState(snapshot: List<com.yanbo.androidagent.model.AccessibilityNodeSnapshot>, packageName: String?): com.yanbo.androidagent.model.AgentState {
        val ids = snapshot.mapNotNull { it.semanticId }.toSet()
        return when {
            ids.contains("page_home") -> com.yanbo.androidagent.model.AgentState.HOME
            ids.contains("page_search") -> com.yanbo.androidagent.model.AgentState.SEARCH
            ids.contains("page_search_results") -> com.yanbo.androidagent.model.AgentState.SEARCH_RESULTS
            ids.contains("page_detail") -> com.yanbo.androidagent.model.AgentState.DETAIL
            ids.contains("page_wait_sale") -> com.yanbo.androidagent.model.AgentState.WAIT_SALE
            ids.contains("page_buy_ready") -> com.yanbo.androidagent.model.AgentState.BUY_READY
            ids.contains("page_ticket_select") -> com.yanbo.androidagent.model.AgentState.TICKET_SELECT
            ids.contains("page_order_confirm") -> com.yanbo.androidagent.model.AgentState.ORDER_CONFIRM
            ids.contains("page_payment") -> com.yanbo.androidagent.model.AgentState.PAYMENT
            ids.contains("page_success") -> com.yanbo.androidagent.model.AgentState.SUCCESS
            ids.contains("page_sold_out") -> com.yanbo.androidagent.model.AgentState.SOLD_OUT
            ids.contains("page_network_error") -> com.yanbo.androidagent.model.AgentState.NETWORK_ERROR
            ids.contains("page_login_required") -> com.yanbo.androidagent.model.AgentState.LOGIN_REQUIRED
            else -> com.yanbo.androidagent.model.AgentState.UNKNOWN
        }
    }
}

sealed interface TaskStatus {
    object Idle : TaskStatus
    object Running : TaskStatus
    object Completed : TaskStatus
    data class Error(val message: String) : TaskStatus
}
