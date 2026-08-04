package com.yanbo.faketicket.scenario

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenarioControllerTest {
    @Test
    fun `initial state is NORMAL`() = runBlocking {
        val controller = ScenarioController()
        val state = controller.scenarioState.first()
        assertEquals(FakeTicketScenario.NORMAL, state.scenario)
        assertFalse(state.dialogVisible)
    }

    @Test
    fun `setScenario changes scenario`() = runBlocking {
        val controller = ScenarioController()
        controller.setScenario(FakeTicketScenario.SOLD_OUT)
        val state = controller.scenarioState.first()
        assertEquals(FakeTicketScenario.SOLD_OUT, state.scenario)
    }

    @Test
    fun `showDialog sets dialog visible`() = runBlocking {
        val controller = ScenarioController()
        controller.showDialog()
        val state = controller.scenarioState.first()
        assertTrue(state.dialogVisible)
    }

    @Test
    fun `dismissDialog hides dialog`() = runBlocking {
        val controller = ScenarioController()
        controller.showDialog()
        controller.dismissDialog()
        val state = controller.scenarioState.first()
        assertFalse(state.dialogVisible)
    }

    @Test
    fun `reset restores initial state`() = runBlocking {
        val controller = ScenarioController()
        controller.setScenario(FakeTicketScenario.SOLD_OUT)
        controller.showDialog()
        controller.reset()
        val state = controller.scenarioState.first()
        assertEquals(FakeTicketScenario.NORMAL, state.scenario)
        assertFalse(state.dialogVisible)
    }

    @Test
    fun `multiple resets are idempotent`() = runBlocking {
        val controller = ScenarioController()
        controller.setScenario(FakeTicketScenario.SOLD_OUT)
        controller.reset()
        controller.reset()
        val state = controller.scenarioState.first()
        assertEquals(FakeTicketScenario.NORMAL, state.scenario)
    }

    @Test
    fun `UNKNOWN_PAGE scenario can be set`() = runBlocking {
        val controller = ScenarioController()
        controller.setScenario(FakeTicketScenario.UNKNOWN_PAGE)
        val state = controller.scenarioState.first()
        assertEquals(FakeTicketScenario.UNKNOWN_PAGE, state.scenario)
    }
}
