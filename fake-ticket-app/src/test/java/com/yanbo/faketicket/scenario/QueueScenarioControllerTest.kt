package com.yanbo.faketicket.scenario

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class QueueScenarioControllerTest {
    @Test
    fun `queue result transitions deterministically through waiting`() {
        QueueFixtureResult.entries.forEach { result ->
            val controller = ScenarioController()

            controller.startQueue(result)
            assertEquals(QueueState.WAITING, controller.scenarioState.value.queueState)
            assertEquals(result, controller.scenarioState.value.pendingQueueResult)

            controller.resolveQueue()
            assertEquals(result.finalState, controller.scenarioState.value.queueState)
        }
    }

    @Test
    fun `all stop fixtures can be selected without network time or randomness`() {
        val fixtures = listOf(
            FakeTicketScenario.SOLD_OUT,
            FakeTicketScenario.NETWORK_ERROR,
            FakeTicketScenario.BLOCKING_DIALOG,
            FakeTicketScenario.LOGIN_REQUIRED,
            FakeTicketScenario.RISK_CONTROL,
            FakeTicketScenario.CAPTCHA,
            FakeTicketScenario.UNKNOWN_PAGE,
        )

        fixtures.forEach { fixture ->
            val controller = ScenarioController()
            controller.setScenario(fixture)
            assertEquals(fixture, controller.scenarioState.value.scenario)
        }
    }

    @Test
    fun `reset clears queue dialog sale clock and inventory`() {
        val controller = ScenarioController()
        controller.advanceClockToSaleTime()
        controller.startQueue(QueueFixtureResult.TIMEOUT)
        controller.showDialog("fixture")
        controller.resolveQueue()
        controller.reset()

        val state = controller.scenarioState.value
        assertEquals(FakeTicketScenario.NORMAL, state.scenario)
        assertEquals(QueueState.IDLE, state.queueState)
        assertEquals(null, state.pendingQueueResult)
        assertFalse(state.dialogVisible)
        assertEquals(com.yanbo.faketicket.domain.sale.SaleState.WAIT_SALE, controller.getCurrentSaleState())
        assertEquals(2, kotlinx.coroutines.runBlocking { controller.getInventoryStore().getStock("tier-580") })
    }

    @Test
    fun `sold out fixture clears every tier and reset restores inventory`() = kotlinx.coroutines.runBlocking {
        val controller = ScenarioController()

        controller.setScenario(FakeTicketScenario.SOLD_OUT)
        assertEquals(com.yanbo.faketicket.domain.sale.SaleState.SOLD_OUT, controller.getCurrentSaleState())
        assertEquals(setOf(0), controller.getInventoryStore().getAll().values.toSet())

        controller.reset()
        assertEquals(setOf(2), controller.getInventoryStore().getAll().values.toSet())
    }
}
