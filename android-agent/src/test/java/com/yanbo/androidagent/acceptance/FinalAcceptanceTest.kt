package com.yanbo.androidagent.acceptance

import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.DisplaySnapshot
import com.yanbo.androidagent.model.Observation
import com.yanbo.androidagent.model.ScreenRotation
import com.yanbo.androidagent.orchestration.OrchestratorResult
import com.yanbo.androidagent.orchestration.PurchaseTaskOrchestrator
import org.junit.Assert.assertTrue
import org.junit.Test

class FinalAcceptanceTest {
    private val orchestrator = PurchaseTaskOrchestrator()

    @Test
    fun `normal flow processes all states correctly`() {
        val states = listOf(
            AgentState.HOME,
            AgentState.SEARCH,
            AgentState.SEARCH_RESULTS,
            AgentState.DETAIL,
            AgentState.BUY_READY,
            AgentState.TICKET_SELECT,
            AgentState.ORDER_CONFIRM,
            AgentState.PAYMENT,
            AgentState.SUCCESS
        )

        states.forEach { state ->
            val obs = createObservation(state)
            val result = orchestrator.processObservation(obs, 0)
            assertTrue("State $state should produce a result", result is OrchestratorResult.ActionReady || result is OrchestratorResult.NoAction)
        }
    }

    @Test
    fun `wrong package is rejected`() {
        val obs = createObservation(AgentState.HOME, foregroundPackage = "com.other.app")
        val result = orchestrator.processObservation(obs, 0)
        assertTrue(result is OrchestratorResult.Rejected || result is OrchestratorResult.NoAction)
    }

    private fun createObservation(state: AgentState, foregroundPackage: String = "com.yanbo.faketicket"): Observation {
        return Observation(
            observationId = "acceptance-test",
            runId = "acceptance-run",
            capturedAtEpochMs = 0,
            capturedAtElapsedRealtimeMs = 0,
            foregroundPackage = foregroundPackage,
            activityName = "",
            display = DisplaySnapshot(0, 1080, 2400, 420, ScreenRotation.ROTATION_0),
            accessibilityNodes = emptyList(),
            detectedState = state
        )
    }
}
