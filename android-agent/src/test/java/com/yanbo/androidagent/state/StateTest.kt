package com.yanbo.androidagent.state

import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.DisplaySnapshot
import com.yanbo.androidagent.model.Observation
import com.yanbo.androidagent.model.ScreenRotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeTicketPageStateDetectorTest {
    private val detector = FakeTicketPageStateDetector()

    private fun createObservation(packageName: String, vararg nodeIds: String): Observation {
        return Observation(
            observationId = "test-id",
            runId = "test-run",
            capturedAtEpochMs = 0,
            capturedAtElapsedRealtimeMs = 0,
            foregroundPackage = packageName,
            activityName = "",
            display = DisplaySnapshot(0, 1080, 2400, 420, ScreenRotation.ROTATION_0),
            accessibilityNodes = nodeIds.mapIndexed { index, id ->
                com.yanbo.androidagent.model.AccessibilityNodeSnapshot(
                    nodeId = "node-$index",
                    parentNodeId = null,
                    childIndex = index,
                    windowId = 0,
                    viewIdResourceName = id,
                    semanticId = id,
                    className = "android.view.View",
                    packageName = packageName,
                    rawText = null,
                    normalizedText = null,
                    contentDescription = null,
                    boundsInScreen = com.yanbo.androidagent.model.ScreenRect(0, 0, 100, 100),
                    visibleToUser = true,
                    enabled = true,
                    clickable = false,
                    editable = false,
                    scrollable = false,
                    supportedActions = emptySet(),
                    observedAtElapsedRealtimeMs = 0
                )
            }
        )
    }

    @Test
    fun `detects home page`() {
        val obs = createObservation("com.yanbo.faketicket", "page_home")
        val result = detector.detect(obs)
        assertEquals(AgentState.HOME, result.state)
    }

    @Test
    fun `detects search page`() {
        val obs = createObservation("com.yanbo.faketicket", "page_search")
        val result = detector.detect(obs)
        assertEquals(AgentState.SEARCH, result.state)
    }

    @Test
    fun `detects sold out page`() {
        val obs = createObservation("com.yanbo.faketicket", "page_sold_out")
        val result = detector.detect(obs)
        assertEquals(AgentState.SOLD_OUT, result.state)
    }

    @Test
    fun `returns unknown for wrong package`() {
        val obs = createObservation("com.other.app", "page_home")
        val result = detector.detect(obs)
        assertEquals(AgentState.UNKNOWN, result.state)
    }
}

class DeterministicAgentStateMachineTest {
    @Test
    fun `initial state is INIT`() {
        val fsm = DeterministicAgentStateMachine()
        assertEquals(AgentState.INIT, fsm.currentState)
    }

    @Test
    fun `valid transition from INIT to APP_LAUNCHING`() {
        val fsm = DeterministicAgentStateMachine()
        val transition = fsm.transitionTo(AgentState.APP_LAUNCHING)
        assertTrue(transition.accepted)
        assertEquals(AgentState.APP_LAUNCHING, fsm.currentState)
    }

    @Test
    fun `invalid transition from INIT to SUCCESS`() {
        val fsm = DeterministicAgentStateMachine()
        val transition = fsm.transitionTo(AgentState.SUCCESS)
        assertFalse(transition.accepted)
        assertEquals(AgentState.INIT, fsm.currentState)
    }

    @Test
    fun `full normal flow`() {
        val fsm = DeterministicAgentStateMachine()
        assertTrue(fsm.transitionTo(AgentState.APP_LAUNCHING).accepted)
        assertTrue(fsm.transitionTo(AgentState.HOME).accepted)
        assertTrue(fsm.transitionTo(AgentState.SEARCH).accepted)
        assertTrue(fsm.transitionTo(AgentState.SEARCH_RESULTS).accepted)
        assertTrue(fsm.transitionTo(AgentState.DETAIL).accepted)
        assertTrue(fsm.transitionTo(AgentState.BUY_READY).accepted)
        assertTrue(fsm.transitionTo(AgentState.TICKET_SELECT).accepted)
        assertTrue(fsm.transitionTo(AgentState.ORDER_CONFIRM).accepted)
        assertTrue(fsm.transitionTo(AgentState.PAYMENT).accepted)
        assertTrue(fsm.transitionTo(AgentState.SUCCESS).accepted)
        assertTrue(fsm.transitionTo(AgentState.FINISHED).accepted)
    }

    @Test
    fun `reset returns to INIT`() {
        val fsm = DeterministicAgentStateMachine()
        fsm.transitionTo(AgentState.APP_LAUNCHING)
        fsm.reset()
        assertEquals(AgentState.INIT, fsm.currentState)
    }
}
