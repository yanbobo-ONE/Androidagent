package com.yanbo.androidagent.orchestration

import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.DisplaySnapshot
import com.yanbo.androidagent.model.Observation
import com.yanbo.androidagent.model.ScreenRotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PurchaseTaskOrchestratorTest {
    private val orchestrator = PurchaseTaskOrchestrator()

    @Test
    fun `processes HOME observation and returns action`() {
        val obs = createObservation(AgentState.HOME)
        val result = orchestrator.processObservation(obs, 0)
        assertTrue(result is OrchestratorResult.ActionReady)
    }

    @Test
    fun `stopped orchestrator returns Stopped`() {
        orchestrator.stop()
        val obs = createObservation(AgentState.HOME)
        val result = orchestrator.processObservation(obs, 0)
        assertTrue(result is OrchestratorResult.Stopped)
    }

    @Test
    fun `reset returns to idle`() {
        orchestrator.stop()
        orchestrator.reset()
        val obs = createObservation(AgentState.HOME)
        val result = orchestrator.processObservation(obs, 0)
        assertTrue(result is OrchestratorResult.ActionReady)
    }

    private fun createObservation(state: AgentState): Observation {
        return Observation(
            observationId = "test-obs",
            runId = "test-run",
            capturedAtEpochMs = 0,
            capturedAtElapsedRealtimeMs = 0,
            foregroundPackage = "com.yanbo.faketicket",
            activityName = "",
            display = DisplaySnapshot(0, 1080, 2400, 420, ScreenRotation.ROTATION_0),
            accessibilityNodes = emptyList(),
            detectedState = state
        )
    }
}

class RecoveryManagerTest {
    @Test
    fun `can recover initially`() {
        val manager = RecoveryManager()
        assertTrue(manager.canRecover())
    }

    @Test
    fun `getNextRecoveryAction returns Reobserve first`() {
        val manager = RecoveryManager()
        assertEquals(RecoveryAction.Reobserve, manager.getNextRecoveryAction())
    }

    @Test
    fun `getNextRecoveryAction returns GoBack second`() {
        val manager = RecoveryManager()
        manager.getNextRecoveryAction() // Reobserve
        assertEquals(RecoveryAction.GoBack, manager.getNextRecoveryAction())
    }

    @Test
    fun `getNextRecoveryAction returns Fail after all attempts`() {
        val manager = RecoveryManager()
        manager.getNextRecoveryAction() // Reobserve
        manager.getNextRecoveryAction() // GoBack
        manager.getNextRecoveryAction() // ColdStart
        assertEquals(RecoveryAction.Fail, manager.getNextRecoveryAction())
    }

    @Test
    fun `reset clears attempts`() {
        val manager = RecoveryManager()
        manager.getNextRecoveryAction()
        manager.reset()
        assertEquals(RecoveryAction.Reobserve, manager.getNextRecoveryAction())
    }
}
