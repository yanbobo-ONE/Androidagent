package com.yanbo.androidagent.ui.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.yanbo.androidagent.domain.capability.CapabilityStatus
import com.yanbo.androidagent.domain.config.AgentTaskConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentConsoleScreen(
    modifier: Modifier = Modifier,
    viewModel: AgentConsoleViewModel,
    onOpenAccessibilitySettings: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
            .testTag("page_agent_console"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Agent 控制台",
            style = MaterialTheme.typography.headlineMedium
        )

        // Target package (read-only)
        OutlinedTextField(
            value = state.config.targetPackage,
            onValueChange = {},
            label = { Text("目标包名") },
            enabled = false,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("text_target_package")
        )

        // Query
        OutlinedTextField(
            value = state.config.query,
            onValueChange = {
                viewModel.updateConfig(state.config.copy(query = it))
            },
            label = { Text("搜索关键词") },
            isError = state.validationResult is com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid
                    && (state.validationResult as com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid).errors.containsKey("query"),
            supportingText = {
                val error = (state.validationResult as? com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid)?.errors?.get("query")
                if (error != null) Text(error) else null
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("field_query")
        )

        // Concert ID
        OutlinedTextField(
            value = state.config.concertId,
            onValueChange = {
                viewModel.updateConfig(state.config.copy(concertId = it))
            },
            label = { Text("演唱会 ID") },
            isError = state.validationResult is com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid
                    && (state.validationResult as com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid).errors.containsKey("concertId"),
            supportingText = {
                val error = (state.validationResult as? com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid)?.errors?.get("concertId")
                if (error != null) Text(error) else null
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("field_concert_id")
        )

        // Ticket tier dropdown
        var tierExpanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = tierExpanded,
            onExpandedChange = { tierExpanded = it },
            modifier = Modifier.testTag("field_ticket_tier")
        ) {
            OutlinedTextField(
                value = state.config.ticketTierId,
                onValueChange = {},
                readOnly = true,
                label = { Text("票档") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tierExpanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = tierExpanded,
                onDismissRequest = { tierExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("tier-580 (580元)") },
                    onClick = {
                        viewModel.updateConfig(state.config.copy(ticketTierId = "tier-580"))
                        tierExpanded = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("tier-880 (880元)") },
                    onClick = {
                        viewModel.updateConfig(state.config.copy(ticketTierId = "tier-880"))
                        tierExpanded = false
                    }
                )
            }
        }

        // Quantity
        OutlinedTextField(
            value = state.config.quantity.toString(),
            onValueChange = {
                val qty = it.toIntOrNull()
                if (qty != null) {
                    viewModel.updateConfig(state.config.copy(quantity = qty))
                }
            },
            label = { Text("数量") },
            isError = state.validationResult is com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid
                    && (state.validationResult as com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid).errors.containsKey("quantity"),
            supportingText = {
                val error = (state.validationResult as? com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid)?.errors?.get("quantity")
                if (error != null) Text(error) else null
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("field_quantity")
        )

        // Rapid click settings
        Text("连续点击设置", style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(
            value = state.config.rapidClickIntervalMs.toString(),
            onValueChange = {
                val v = it.toIntOrNull()
                if (v != null) {
                    viewModel.updateConfig(state.config.copy(rapidClickIntervalMs = v))
                }
            },
            label = { Text("点击间隔 (ms)") },
            isError = state.validationResult is com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid
                    && (state.validationResult as com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid).errors.containsKey("rapidClickIntervalMs"),
            supportingText = {
                val error = (state.validationResult as? com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid)?.errors?.get("rapidClickIntervalMs")
                if (error != null) Text(error) else null
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("field_click_interval")
        )

        OutlinedTextField(
            value = state.config.maxRapidClicks.toString(),
            onValueChange = {
                val v = it.toIntOrNull()
                if (v != null) {
                    viewModel.updateConfig(state.config.copy(maxRapidClicks = v))
                }
            },
            label = { Text("最大点击次数") },
            isError = state.validationResult is com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid
                    && (state.validationResult as com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid).errors.containsKey("maxRapidClicks"),
            supportingText = {
                val error = (state.validationResult as? com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid)?.errors?.get("maxRapidClicks")
                if (error != null) Text(error) else null
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("field_max_clicks")
        )

        OutlinedTextField(
            value = state.config.maxRapidClickDurationMs.toString(),
            onValueChange = {
                val v = it.toIntOrNull()
                if (v != null) {
                    viewModel.updateConfig(state.config.copy(maxRapidClickDurationMs = v))
                }
            },
            label = { Text("最大点击持续时间 (ms)") },
            isError = state.validationResult is com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid
                    && (state.validationResult as com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid).errors.containsKey("maxRapidClickDurationMs"),
            supportingText = {
                val error = (state.validationResult as? com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid)?.errors?.get("maxRapidClickDurationMs")
                if (error != null) Text(error) else null
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("field_click_duration")
        )

        OutlinedTextField(
            value = state.config.taskTimeoutMs.toString(),
            onValueChange = {
                val v = it.toIntOrNull()
                if (v != null) {
                    viewModel.updateConfig(state.config.copy(taskTimeoutMs = v))
                }
            },
            label = { Text("任务超时 (ms)") },
            isError = state.validationResult is com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid
                    && (state.validationResult as com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid).errors.containsKey("taskTimeoutMs"),
            supportingText = {
                val error = (state.validationResult as? com.yanbo.androidagent.domain.config.ConfigValidationResult.Invalid)?.errors?.get("taskTimeoutMs")
                if (error != null) Text(error) else null
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("field_task_timeout")
        )

        // Capability status
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("能力状态", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("无障碍: ")
                    Text(
                        when (state.capabilitySnapshot.statusOf(com.yanbo.androidagent.domain.capability.AgentCapability.ACCESSIBILITY)) {
                            CapabilityStatus.GRANTED -> "已授权"
                            CapabilityStatus.REQUIRED -> "需要授权"
                            CapabilityStatus.NOT_AVAILABLE_YET -> "暂不可用"
                        },
                        modifier = Modifier.testTag("status_accessibility")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("屏幕截图: ")
                    Text(
                        when (state.capabilitySnapshot.statusOf(com.yanbo.androidagent.domain.capability.AgentCapability.SCREEN_CAPTURE)) {
                            CapabilityStatus.GRANTED -> "已授权"
                            CapabilityStatus.REQUIRED -> "需要授权"
                            CapabilityStatus.NOT_AVAILABLE_YET -> "暂不可用"
                        },
                        modifier = Modifier.testTag("status_screen_capture")
                    )
                }
            }
        }

        // Action buttons
        Button(
            onClick = { viewModel.refreshCapabilities() },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("action_refresh_capabilities")
        ) {
            Text("刷新能力状态")
        }

        Button(
            onClick = onOpenAccessibilitySettings,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("action_open_accessibility_settings")
        ) {
            Text("打开无障碍设置")
        }

        Button(
            onClick = { viewModel.startTask() },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("action_start_task")
        ) {
            Text("启动任务")
        }

        Button(
            onClick = { viewModel.stopTask() },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("action_stop_task")
        ) {
            Text("停止任务")
        }

        val blockReason = state.startBlockReason
        if (blockReason != null) {
            Text(
                text = blockReason,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("text_start_block_reason")
            )
        }
    }
}
