package com.yanbo.androidagent.ui.console

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yanbo.androidagent.domain.capability.AndroidCapabilityChecker
import com.yanbo.androidagent.domain.capability.CapabilitySnapshot
import com.yanbo.androidagent.domain.config.AgentTaskConfig
import com.yanbo.androidagent.domain.config.ConfigValidationResult
import com.yanbo.androidagent.domain.config.TaskConfigValidator
import com.yanbo.androidagent.domain.task.StartEligibility
import com.yanbo.androidagent.domain.task.StartEligibilityChecker
import com.yanbo.androidagent.domain.task.TaskStartRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AgentConsoleViewModel(
    private val capabilityChecker: AndroidCapabilityChecker = AndroidCapabilityChecker()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AgentConsoleUiState())
    val uiState: StateFlow<AgentConsoleUiState> = _uiState.asStateFlow()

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
        }
    }

    fun startTask() {
        val state = _uiState.value
        val validation = TaskConfigValidator.validate(state.config)
        val eligibility = StartEligibilityChecker.check(state.config, state.capabilitySnapshot, validation)

        if (eligibility is StartEligibility.Ineligible) {
            _uiState.update {
                it.copy(
                    canStart = false,
                    startReasons = eligibility.reasons,
                    startBlockReason = eligibility.reasons.joinToString(", ")
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                startRequested = true,
                startBlockReason = "等待阶段 06 执行器"
            )
        }
    }
}
