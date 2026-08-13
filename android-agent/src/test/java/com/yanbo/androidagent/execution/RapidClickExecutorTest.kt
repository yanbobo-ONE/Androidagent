package com.yanbo.androidagent.execution

import com.yanbo.androidagent.model.AgentAction
import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.DisplaySnapshot
import com.yanbo.androidagent.model.Observation
import com.yanbo.androidagent.model.ScreenPoint
import com.yanbo.androidagent.model.ScreenRotation
import com.yanbo.androidagent.validation.ActionValidator
import com.yanbo.androidagent.validation.DefaultActionValidator
import com.yanbo.androidagent.validation.ValidationContext
import com.yanbo.androidagent.validation.ValidationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class RapidClickExecutorTest {

    private val validator = DefaultActionValidator()
    private val elapsedRealtimeMs = { System.nanoTime() / 1_000_000L }

    private fun createObservation(
        observationId: String,
        state: AgentState = AgentState.WAIT_SALE,
        foregroundPackage: String = "com.yanbo.faketicket"
    ): Observation {
        return Observation(
            observationId = observationId,
            runId = "test-run",
            capturedAtEpochMs = 0,
            capturedAtElapsedRealtimeMs = elapsedRealtimeMs(),
            foregroundPackage = foregroundPackage,
            activityName = "",
            display = DisplaySnapshot(0, 1080, 2400, 420, ScreenRotation.ROTATION_0),
            accessibilityNodes = emptyList(),
            detectedState = state
        )
    }

    private fun createStartRapidClickAction(observationId: String): AgentAction.StartRapidClick {
        return AgentAction.StartRapidClick(
            actionId = "act-1",
            observationId = observationId,
            expectedPackage = "com.yanbo.faketicket",
            createdAtElapsedRealtimeMs = 0,
            expiresAtElapsedRealtimeMs = 1000,
            expectedSemanticId = "action_buy",
            point = ScreenPoint(500, 500),
            expectedBounds = com.yanbo.androidagent.model.ScreenRect(0, 0, 100, 100),
            intervalMs = 200,
            maxClicks = 50,
            maxDurationMs = 10000
        )
    }

    @Test
    fun `respects minIntervalMs`() = kotlinx.coroutines.runBlocking {
        val clickCount = AtomicInteger(0)
        val observation = createObservation("obs-1")
        val action = createStartRapidClickAction("obs-1")

        val executor = RapidClickExecutor(
            actionValidator = validator,
            isForegroundPackage = { true },
            currentObservation = { observation },
            elapsedRealtimeMs = elapsedRealtimeMs,
        )

        val config = RapidClickConfig(minIntervalMs = 100, maxClickCount = 5, maxDurationMs = 5000)
        val startTime = System.currentTimeMillis()

        executor.start(config, observation, action, this) { }
        withTimeoutOrNull(3000) {
            while (executor.state.value is RapidClickState.Running) {
                delay(10)
            }
        }

        val elapsed = System.currentTimeMillis() - startTime
        // 5 clicks at 100ms interval = at least 400ms
        assertTrue("Elapsed: $elapsed", elapsed >= 400)
    }

    @Test
    fun `stops at maxClickCount`() = kotlinx.coroutines.runBlocking {
        val observation = createObservation("obs-1", AgentState.BUY_READY)
        val action = createStartRapidClickAction("obs-1")

        val executor = RapidClickExecutor(
            actionValidator = validator,
            isForegroundPackage = { true },
            currentObservation = { observation },
            elapsedRealtimeMs = elapsedRealtimeMs,
        )

        val config = RapidClickConfig(minIntervalMs = 100, maxClickCount = 5, maxDurationMs = 10000)
        var stopReason: RapidClickStopReason? = null

        executor.start(config, observation, action, this) { result ->
            stopReason = result.stopReason
        }
        withTimeoutOrNull(3000) {
            while (executor.state.value is RapidClickState.Running) {
                delay(10)
            }
        }

        assertEquals(RapidClickStopReason.MAX_COUNT, stopReason)
    }

    @Test
    fun `stops at maxDuration`() = kotlinx.coroutines.runBlocking {
        val observation = createObservation("obs-1", AgentState.BUY_READY)
        val action = createStartRapidClickAction("obs-1")

        val executor = RapidClickExecutor(
            actionValidator = validator,
            isForegroundPackage = { true },
            currentObservation = { observation },
            elapsedRealtimeMs = elapsedRealtimeMs,
        )

        val config = RapidClickConfig(minIntervalMs = 100, maxClickCount = 100, maxDurationMs = 1000)
        var stopReason: RapidClickStopReason? = null

        executor.start(config, observation, action, this) { result ->
            stopReason = result.stopReason
        }
        withTimeoutOrNull(3000) {
            while (executor.state.value is RapidClickState.Running) {
                delay(10)
            }
        }

        assertEquals(RapidClickStopReason.MAX_DURATION, stopReason)
    }

    @Test
    fun `stops on user stop`() = kotlinx.coroutines.runBlocking {
        val observation = createObservation("obs-1", AgentState.BUY_READY)
        val action = createStartRapidClickAction("obs-1")

        val executor = RapidClickExecutor(
            actionValidator = validator,
            isForegroundPackage = { true },
            currentObservation = { observation },
            elapsedRealtimeMs = elapsedRealtimeMs,
        )

        val config = RapidClickConfig(minIntervalMs = 100, maxClickCount = 50, maxDurationMs = 5000)
        var stopReason: RapidClickStopReason? = null

        executor.start(config, observation, action, this) { result ->
            stopReason = result.stopReason
        }
        delay(150)
        executor.stop()

        withTimeoutOrNull(3000) {
            while (executor.state.value is RapidClickState.Running) {
                delay(10)
            }
        }

        assertEquals(RapidClickStopReason.USER_STOP, stopReason)
    }

    @Test
    fun `stops on app focus lost`() = kotlinx.coroutines.runBlocking {
        val observation = createObservation("obs-1", AgentState.BUY_READY)
        val action = createStartRapidClickAction("obs-1")
        var foreground = true

        val executor = RapidClickExecutor(
            actionValidator = validator,
            isForegroundPackage = { foreground },
            currentObservation = { observation },
            elapsedRealtimeMs = elapsedRealtimeMs,
        )

        val config = RapidClickConfig(minIntervalMs = 100, maxClickCount = 50, maxDurationMs = 5000)
        var stopReason: RapidClickStopReason? = null

        executor.start(config, observation, action, this) { result ->
            stopReason = result.stopReason
        }
        delay(150)
        foreground = false

        withTimeoutOrNull(3000) {
            while (executor.state.value is RapidClickState.Running) {
                delay(10)
            }
        }

        assertEquals(RapidClickStopReason.APP_FOCUS_LOST, stopReason)
    }

    @Test
    fun `stops on state changed`() = kotlinx.coroutines.runBlocking {
        val observation = createObservation("obs-1", AgentState.BUY_READY)
        val action = createStartRapidClickAction("obs-1")
        var currentState: AgentState = AgentState.BUY_READY

        val executor = RapidClickExecutor(
            actionValidator = validator,
            isForegroundPackage = { true },
            currentObservation = {
                observation.copy(
                    capturedAtElapsedRealtimeMs = elapsedRealtimeMs(),
                    detectedState = currentState,
                )
            },
            elapsedRealtimeMs = elapsedRealtimeMs,
        )

        val config = RapidClickConfig(minIntervalMs = 100, maxClickCount = 50, maxDurationMs = 5000)
        var stopReason: RapidClickStopReason? = null

        executor.start(config, observation, action, this) { result ->
            stopReason = result.stopReason
        }
        delay(150)
        currentState = AgentState.TICKET_SELECT

        withTimeoutOrNull(3000) {
            while (executor.state.value is RapidClickState.Running) {
                delay(10)
            }
        }

        assertEquals(RapidClickStopReason.STATE_CHANGED, stopReason)
    }

    @Test
    fun `stops on action rejected`() = kotlinx.coroutines.runBlocking {
        val observation = createObservation("obs-1", AgentState.BUY_READY)
        val action = createStartRapidClickAction("obs-1")

        val rejectingValidator = object : ActionValidator {
            override fun validate(context: ValidationContext, candidate: AgentAction): ValidationResult {
                return ValidationResult.Rejected(candidate.actionId, com.yanbo.androidagent.validation.ValidationReasonCode.CONTRACT_VIOLATION, "rejected")
            }
        }

        val executor = RapidClickExecutor(
            actionValidator = rejectingValidator,
            isForegroundPackage = { true },
            currentObservation = { observation },
            elapsedRealtimeMs = elapsedRealtimeMs,
        )

        val config = RapidClickConfig(minIntervalMs = 100, maxClickCount = 50, maxDurationMs = 5000)
        var stopReason: RapidClickStopReason? = null

        executor.start(config, observation, action, this) { result ->
            stopReason = result.stopReason
        }
        withTimeoutOrNull(3000) {
            while (executor.state.value is RapidClickState.Running) {
                delay(10)
            }
        }

        assertEquals(com.yanbo.androidagent.execution.RapidClickStopReason.ACTION_REJECTED, stopReason)
    }

    @Test
    fun `single instance only`() {
        val observation = createObservation("obs-1", AgentState.BUY_READY)
        val action = createStartRapidClickAction("obs-1")

        val executor = RapidClickExecutor(
            actionValidator = validator,
            isForegroundPackage = { true },
            currentObservation = { observation },
            elapsedRealtimeMs = elapsedRealtimeMs,
        )

        val config = RapidClickConfig(minIntervalMs = 100, maxClickCount = 50, maxDurationMs = 5000)

        val started1 = executor.start(config, observation, action, kotlinx.coroutines.GlobalScope) { }
        val started2 = executor.start(config, observation, action, kotlinx.coroutines.GlobalScope) { }

        assertTrue(started1)
        assertTrue(!started2)

        executor.stop()
    }
}

class TaskTimeoutControllerTest {
    @Test
    fun `within timeout returns true`() {
        val controller = TaskTimeoutController(5000)
        assertTrue(controller.isWithinTimeout())
    }

    @Test
    fun `exceeds timeout returns false`() {
        val controller = TaskTimeoutController(100)
        Thread.sleep(200)
        assertTrue(!controller.isWithinTimeout())
    }

    @Test
    fun `remaining time is positive`() {
        val controller = TaskTimeoutController(5000)
        assertTrue(controller.remainingMs() > 0)
    }
}
