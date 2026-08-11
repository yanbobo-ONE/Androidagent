package com.yanbo.androidagent.ui.console

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yanbo.androidagent.accessibility.ActionResult
import com.yanbo.androidagent.accessibility.AgentAccessibilityService
import com.yanbo.androidagent.capture.AccessibilityScreenshotSource
import com.yanbo.androidagent.capture.MediaProjectionScreenshotSource
import com.yanbo.androidagent.capture.ScreenCaptureCoordinator
import com.yanbo.androidagent.capture.ScreenCaptureResult
import com.yanbo.androidagent.capture.ScreenFrameStore
import com.yanbo.androidagent.decision.DecisionProvider
import com.yanbo.androidagent.decision.RuleDecisionProvider
import com.yanbo.androidagent.domain.capability.AndroidCapabilityChecker
import com.yanbo.androidagent.domain.config.AgentTaskConfig
import com.yanbo.androidagent.domain.config.ConfigValidationResult
import com.yanbo.androidagent.domain.config.TaskConfigValidator
import com.yanbo.androidagent.domain.task.StartEligibility
import com.yanbo.androidagent.domain.task.StartEligibilityChecker
import com.yanbo.androidagent.logging.FailureSnapshotCollector
import com.yanbo.androidagent.logging.JsonlEventLogger
import com.yanbo.androidagent.logging.RunArtifactStore
import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.DisplaySnapshot
import com.yanbo.androidagent.model.Observation
import com.yanbo.androidagent.model.ScreenRotation
import com.yanbo.androidagent.recovery.RecoveryCoordinator
import com.yanbo.androidagent.recovery.RecoveryStep
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class AgentConsoleViewModel(
    private val capabilityChecker: AndroidCapabilityChecker,
    private val appContext: Context,
    private val decisionProvider: DecisionProvider = RuleDecisionProvider()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AgentConsoleUiState())
    val uiState: StateFlow<AgentConsoleUiState> = _uiState.asStateFlow()

    private val _taskStatus = MutableStateFlow<TaskStatus>(TaskStatus.Idle)
    val taskStatus: StateFlow<TaskStatus> = _taskStatus.asStateFlow()

    private var screenshotCoordinator: ScreenCaptureCoordinator? = null

    // Stage 13: Logging, failure snapshots, replay, and recovery
    private var eventLogger: JsonlEventLogger? = null
    private var artifactStore: RunArtifactStore? = null
    private var failureSnapshotCollector: FailureSnapshotCollector? = null
    private var recoveryCoordinator: RecoveryCoordinator? = null
    private var currentRunId: String? = null
    private val actionHistory = mutableListOf<Map<String, Any?>>()

    init {
        refreshCapabilities()
        initLoggingInfrastructure()
    }

    private fun initLoggingInfrastructure() {
        artifactStore = RunArtifactStore(appContext.filesDir)
        artifactStore?.collectOrphanedTempFiles()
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
        if (_taskStatus.value == TaskStatus.Running) return

        currentRunId = "run-${UUID.randomUUID()}"
        actionHistory.clear()

        initializeRunLogging(currentRunId!!)

        _taskStatus.value = TaskStatus.Running
        _uiState.update { it.copy(startRequested = true, startBlockReason = "任务执行中...", startReasons = emptyList()) }

        viewModelScope.launch {
            try {
                runTaskLoop()
            } catch (e: Exception) {
                currentRunId?.let { runId ->
                    eventLogger?.logRunFinished(runId, AgentState.FAILED.name, "ERROR", 0, mapOf("error" to (e.message ?: "unknown")))
                }
                _taskStatus.value = TaskStatus.Error(e.message ?: "未知错误")
            } finally {
                finalizeRunLogging()
            }
        }
    }

    private fun initializeRunLogging(runId: String) {
        val store = artifactStore ?: return
        store.createRunDir(runId)
        eventLogger = JsonlEventLogger(store.getRunDir(runId))
        failureSnapshotCollector = FailureSnapshotCollector(store, eventLogger!!)
        recoveryCoordinator = RecoveryCoordinator(eventLogger)
        recoveryCoordinator?.initialize(runId)

        eventLogger?.logRunStarted(
            runId = runId,
            taskId = "task-${System.currentTimeMillis()}",
            ruleVersion = "rule-v1",
            appVersion = "1.0.0",
            deviceSummary = android.os.Build.MODEL
        )
    }

    private suspend fun finalizeRunLogging() {
        eventLogger?.close()
        eventLogger = null
        failureSnapshotCollector = null
        recoveryCoordinator = null
        currentRunId = null
    }

    private fun initScreenshotCoordinator(service: AgentAccessibilityService) {
        if (screenshotCoordinator != null) return
        val runId = "run-${System.currentTimeMillis()}"
        val baseDir = File(appContext.filesDir, "runs/$runId/screenshots")
        if (!baseDir.exists()) baseDir.mkdirs()
        val store = ScreenFrameStore(baseDir = baseDir, maxFrames = 50, maxBytes = 100 * 1024 * 1024)
        val accessibilitySource = AccessibilityScreenshotSource(service)
        val mediaProjectionSource = MediaProjectionScreenshotSource(appContext)
        screenshotCoordinator = ScreenCaptureCoordinator(
            sources = listOf(accessibilitySource, mediaProjectionSource),
            store = store
        )
    }

    private suspend fun runTaskLoop() {
        var completed = false
        var stepCount = 0

        _uiState.update { it.copy(startBlockReason = "等待无障碍服务连接...") }
        var service: AgentAccessibilityService? = null
        for (i in 0..30) {
            service = AgentAccessibilityService.instance
            if (service != null) break
            _uiState.update { it.copy(startBlockReason = "等待无障碍服务连接... (${i + 1}/30)") }
            delay(1000)
        }

        if (service == null) {
            _uiState.update { it.copy(startBlockReason = "无障碍服务未连接，请在系统设置中启用") }
            _taskStatus.value = TaskStatus.Error("无障碍服务未连接")
            return
        }

        initScreenshotCoordinator(service)

        _uiState.update { it.copy(startBlockReason = "服务已连接，正在启动 FakeTicketApp...") }

        val launched = launchFakeTicketApp()
        if (!launched) {
            _uiState.update { it.copy(startBlockReason = "无法启动 FakeTicketApp，请确认已安装") }
            _taskStatus.value = TaskStatus.Error("无法启动 FakeTicketApp")
            return
        }

        delay(2000)

        val foregroundOk = waitForFakeTicketForeground(service)
        if (!foregroundOk) {
            _uiState.update { it.copy(startBlockReason = "FakeTicketApp 未能进入前台，请检查应用状态") }
            _taskStatus.value = TaskStatus.Error("FakeTicketApp 未进入前台")
            return
        }

        _uiState.update { it.copy(startBlockReason = "FakeTicketApp 已就绪，开始自动化...") }
        delay(1000)

        while (!completed && stepCount < 50) {
            stepCount++

            try {
                val root = service.rootInActiveWindow
                if (root == null) {
                    _uiState.update { it.copy(startBlockReason = "步骤 $stepCount: 等待屏幕内容...") }
                    delay(2000)
                    continue
                }

                val currentPackage = root.packageName?.toString()
                if (currentPackage != "com.yanbo.faketicket") {
                    _uiState.update { it.copy(startBlockReason = "步骤 $stepCount: 目标应用不在前台，重新启动...") }
                    root.recycle()
                    launchFakeTicketApp()
                    delay(2000)
                    continue
                }

                try {
                    val snapshot = service.mapRootToSnapshots(root)
                    val detectedState = detectPageState(snapshot)

                    val display = DisplaySnapshot(
                        displayId = 0,
                        widthPx = 1080,
                        heightPx = 2400,
                        densityDpi = 420,
                        rotation = ScreenRotation.ROTATION_0
                    )

                    val observationId = "obs-${UUID.randomUUID()}"
                    val runId = currentRunId ?: "run-${System.currentTimeMillis()}"
                    if (currentRunId == null) {
                        currentRunId = runId
                        initializeRunLogging(runId)
                    }

                    // Screenshot capture with graceful degradation
                    val screenFrame = try {
                        screenshotCoordinator?.capture(observationId, display)?.let { result ->
                            when (result) {
                                is ScreenCaptureResult.Success -> {
                                    android.util.Log.d("AgentVM", "Screenshot captured: ${result.frame.frameId}, method=${result.frame.captureMethod}")
                                    result.frame
                                }
                                is ScreenCaptureResult.Rejected -> {
                                    android.util.Log.w("AgentVM", "Screenshot rejected: ${result.reason}")
                                    null
                                }
                                is ScreenCaptureResult.Failure -> {
                                    android.util.Log.w("AgentVM", "Screenshot failed: ${result.code}, recoverable=${result.recoverable}")
                                    null
                                }
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("AgentVM", "Screenshot exception: ${e.message}")
                        null
                    }

                    val observation = Observation(
                        observationId = observationId,
                        runId = runId,
                        capturedAtEpochMs = System.currentTimeMillis(),
                        capturedAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime(),
                        foregroundPackage = currentPackage,
                        activityName = null,
                        display = display,
                        accessibilityNodes = snapshot,
                        screenFrame = screenFrame,
                        ocrTextBlocks = emptyList(),
                        detectedState = detectedState
                    )

                    // Stage 13: Log observation and state detection
                    val previousState = if (actionHistory.isNotEmpty()) {
                        actionHistory.last()["state"]?.toString() ?: AgentState.UNKNOWN.name
                    } else AgentState.UNKNOWN.name

                    eventLogger?.logObservation(observation, snapshot.size, screenFrame?.frameId, 0)
                    eventLogger?.logStateDetected(observation, AgentState.valueOf(previousState), 1f, listOf("semantic_id"))

                    val decision = decisionProvider.decide(observation)

                    // Stage 13: Log decision
                    val actionType = when (decision.candidateAction) {
                        is com.yanbo.androidagent.model.AgentAction.ClickNode -> "CLICK_NODE"
                        is com.yanbo.androidagent.model.AgentAction.ClickBounds -> "CLICK_BOUNDS"
                        is com.yanbo.androidagent.model.AgentAction.InputText -> "INPUT_TEXT"
                        is com.yanbo.androidagent.model.AgentAction.Swipe -> "SWIPE"
                        is com.yanbo.androidagent.model.AgentAction.Back -> "BACK"
                        is com.yanbo.androidagent.model.AgentAction.Wait -> "WAIT"
                        is com.yanbo.androidagent.model.AgentAction.StartRapidClick -> "START_RAPID_CLICK"
                        is com.yanbo.androidagent.model.AgentAction.StopRapidClick -> "STOP_RAPID_CLICK"
                        is com.yanbo.androidagent.model.AgentAction.Fail -> "FAIL"
                        null -> "none"
                    }
                    eventLogger?.logDecision(observation, decision.decisionId, decision.providerId, decision.reasonCode, actionType)

                    android.util.Log.d("AgentVM", "Step $stepCount: state=$detectedState, action=${decision.candidateAction}, reason=${decision.reason}")
                    if (decision.candidateAction != null) {
                        val action = decision.candidateAction
                        val actionId = action.actionId

                        // Stage 13: Log action dispatched
                        val targetSemanticId = when (action) {
                            is com.yanbo.androidagent.model.AgentAction.ClickNode -> action.expectedSemanticId
                            is com.yanbo.androidagent.model.AgentAction.StartRapidClick -> action.expectedSemanticId
                            else -> null
                        }
                        eventLogger?.logActionDispatched(observation, actionId, actionType, targetSemanticId)

                        val actionStartTime = android.os.SystemClock.elapsedRealtime()
                        val result = service.executeAction(action)
                        val actionDuration = android.os.SystemClock.elapsedRealtime() - actionStartTime

                        // Stage 13: Log action completed
                        val outcomeStr = when (result) {
                            is ActionResult.Success -> "SUCCEEDED"
                            is ActionResult.Rejected -> "REJECTED"
                            is ActionResult.Failed -> "FAILED"
                        }
                        eventLogger?.logActionCompleted(observation, actionId, outcomeStr, actionDuration, result.toString())

                        // Record action history for failure snapshots
                        actionHistory.add(mapOf(
                            "actionId" to actionId,
                            "actionType" to actionType,
                            "outcome" to outcomeStr,
                            "state" to detectedState.name,
                            "timestamp" to System.currentTimeMillis()
                        ))

                        android.util.Log.d("AgentVM", "Step $stepCount: result=$result")
                        _uiState.update {
                            it.copy(
                                startBlockReason = "步骤 $stepCount [$detectedState]: ${decision.reason}"
                            )
                        }
                        when (result) {
                            is ActionResult.Success -> delay(2000)
                            is ActionResult.Rejected -> {
                                _uiState.update {
                                    it.copy(startBlockReason = "步骤 $stepCount: 动作被拒绝 - ${result.message}")
                                }
                                delay(1000)
                            }

                            is ActionResult.Failed -> {
                                _uiState.update {
                                    it.copy(startBlockReason = "步骤 $stepCount: 动作失败 - ${result.message}")
                                }
                                delay(1000)
                            }
                        }
                    } else {
                        _uiState.update {
                            it.copy(startBlockReason = "步骤 $stepCount [$detectedState]: ${decision.reason}")
                        }
                        delay(1000)
                    }

                    if (detectedState == AgentState.SUCCESS) {
                        completed = true
                        eventLogger?.logRunFinished(runId, AgentState.SUCCESS.name, "COMPLETED", 0, mapOf("steps" to stepCount))
                        _taskStatus.value = TaskStatus.Completed
                    } else if (detectedState == AgentState.SOLD_OUT
                        || detectedState == AgentState.NETWORK_ERROR
                        || detectedState == AgentState.LOGIN_REQUIRED
                        || detectedState == AgentState.UNKNOWN
                    ) {
                        completed = true
                        handleAbnormalTermination(runId, detectedState, observation)
                        _taskStatus.value = TaskStatus.Error("异常页面: $detectedState")
                        _uiState.update {
                            it.copy(startBlockReason = "步骤 $stepCount: 遇到异常页面 $detectedState，任务终止")
                        }
                    }
                } finally {
                    root.recycle()
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(startBlockReason = "步骤 $stepCount: 错误 - ${e.message}") }
                delay(1000)
            }
        }

        if (!completed) {
            _taskStatus.value = TaskStatus.Completed
            _uiState.update { it.copy(startBlockReason = "任务结束（达到最大步数）") }
        }
    }

    private suspend fun handleAbnormalTermination(runId: String, state: AgentState, observation: Observation) {
        eventLogger?.logRunFinished(runId, state.name, "ABNORMAL_TERMINATION", 0, mapOf("finalState" to state.name))

        // Stage 13: Save failure snapshot
        failureSnapshotCollector?.captureFailureSnapshot(
            runId = runId,
            observation = observation,
            screenshotBytes = null,
            decision = mapOf("reason" to "abnormal_state", "state" to state.name),
            recoveryCounts = recoveryCoordinator?.getCounts() ?: emptyMap(),
            deviceInfo = android.os.Build.MODEL
        )

        failureSnapshotCollector?.writeFailureManifest(
            runId = runId,
            finalState = state.name,
            reasonCode = "ABNORMAL_STATE",
            reason = "Encountered abnormal state: $state",
            screenshotRefs = emptyList(),
            snapshotRefs = listOf(observation.observationId),
            actionHistory = actionHistory.toList(),
            recoveryCounts = recoveryCoordinator?.getCounts() ?: emptyMap(),
            deviceInfo = android.os.Build.MODEL
        )
    }

    fun stopTask() {
        val runId = currentRunId ?: return

        // Stage 13: Log stop requested
        eventLogger?.logStopRequested(runId, "USER_BUTTON")

        // Stage 13: Log run finished with stopped status
        eventLogger?.logRunFinished(runId, AgentState.FAILED.name, "USER_STOPPED", 0, mapOf("reason" to "user_stop"))

        _taskStatus.value = TaskStatus.Idle
        _uiState.update { it.copy(startBlockReason = "任务已停止") }
    }

    private fun isFakeTicketRunning(): Boolean {
        return try {
            val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            val runningApps = am?.runningAppProcesses ?: return false
            runningApps.any { it.processName == "com.yanbo.faketicket" }
        } catch (_: Exception) {
            false
        }
    }

    private fun launchFakeTicketApp(): Boolean {
        if (isFakeTicketRunning()) return true
        return try {
            val intent = Intent().apply {
                setClassName("com.yanbo.faketicket", "com.yanbo.faketicket.MainActivity")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    private suspend fun waitForFakeTicketForeground(service: AgentAccessibilityService): Boolean {
        for (i in 0..20) {
            val root = service.rootInActiveWindow
            val pkg = root?.packageName?.toString()
            root?.recycle()
            if (pkg == "com.yanbo.faketicket") return true
            _uiState.update { it.copy(startBlockReason = "等待 FakeTicketApp 进入前台... (${i + 1}/20)") }
            delay(1000)
        }
        return false
    }

    private fun detectPageState(snapshot: List<com.yanbo.androidagent.model.AccessibilityNodeSnapshot>): com.yanbo.androidagent.model.AgentState {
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

    override fun onCleared() {
        super.onCleared()
        screenshotCoordinator?.close()
        screenshotCoordinator = null
    }
}

sealed interface TaskStatus {
    object Idle : TaskStatus
    object Running : TaskStatus
    object Completed : TaskStatus
    data class Error(val message: String) : TaskStatus
}
