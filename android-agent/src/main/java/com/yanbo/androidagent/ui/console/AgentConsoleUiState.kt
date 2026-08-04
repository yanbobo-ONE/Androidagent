package com.yanbo.androidagent.ui.console

import com.yanbo.androidagent.domain.capability.CapabilitySnapshot
import com.yanbo.androidagent.domain.config.AgentTaskConfig
import com.yanbo.androidagent.domain.config.ConfigValidationResult

data class AgentConsoleUiState(
    val config: AgentTaskConfig = AgentTaskConfig(),
    val validationResult: ConfigValidationResult = ConfigValidationResult.Valid,
    val capabilitySnapshot: CapabilitySnapshot = CapabilitySnapshot(emptyMap()),
    val startReasons: List<String> = emptyList(),
    val canStart: Boolean = false,
    val startRequested: Boolean = false,
    val startBlockReason: String? = null
)
