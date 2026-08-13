package com.yanbo.faketicket.scenario

import com.yanbo.faketicket.data.InventoryStore
import com.yanbo.faketicket.domain.sale.FakeSaleClock
import com.yanbo.faketicket.domain.sale.SaleClock
import com.yanbo.faketicket.domain.sale.SaleState
import com.yanbo.faketicket.domain.sale.SaleStateResolver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ScenarioController(
    private val inventoryStore: InventoryStore = InventoryStore(),
    private val saleClock: SaleClock = FakeSaleClock(),
    private val saleStateResolver: SaleStateResolver = SaleStateResolver()
) {
    private val _scenarioState = MutableStateFlow(ScenarioState())
    val scenarioState: StateFlow<ScenarioState> = _scenarioState.asStateFlow()

    fun setScenario(scenario: FakeTicketScenario) {
        when (scenario) {
            FakeTicketScenario.WAIT_SALE -> saleClock.reset()
            FakeTicketScenario.BUY_READY -> advanceClockToSaleTime()
            FakeTicketScenario.SOLD_OUT -> kotlinx.coroutines.runBlocking { inventoryStore.clear() }
            FakeTicketScenario.QUEUE_SUCCESS -> {
                startQueue(QueueFixtureResult.SUCCESS)
                return
            }
            FakeTicketScenario.QUEUE_FAILURE -> {
                startQueue(QueueFixtureResult.FAILURE)
                return
            }
            FakeTicketScenario.QUEUE_TIMEOUT -> {
                startQueue(QueueFixtureResult.TIMEOUT)
                return
            }
            else -> Unit
        }
        _scenarioState.update {
            it.copy(
                scenario = scenario,
                dialogVisible = scenario == FakeTicketScenario.BLOCKING_DIALOG,
                dialogMessage = if (scenario == FakeTicketScenario.BLOCKING_DIALOG) {
                    "存在阻断弹窗"
                } else {
                    null
                },
                queueState = QueueState.IDLE,
                pendingQueueResult = null,
            )
        }
    }

    fun showDialog(message: String = "加载中...") {
        _scenarioState.update {
            it.copy(dialogVisible = true, dialogMessage = message)
        }
    }

    fun dismissDialog() {
        _scenarioState.update {
            it.copy(dialogVisible = false, dialogMessage = null)
        }
    }

    fun startQueue(result: QueueFixtureResult) {
        _scenarioState.update {
            it.copy(
                scenario = when (result) {
                    QueueFixtureResult.SUCCESS -> FakeTicketScenario.QUEUE_SUCCESS
                    QueueFixtureResult.FAILURE -> FakeTicketScenario.QUEUE_FAILURE
                    QueueFixtureResult.TIMEOUT -> FakeTicketScenario.QUEUE_TIMEOUT
                },
                queueState = QueueState.WAITING,
                pendingQueueResult = result,
                dialogVisible = false,
                dialogMessage = null,
            )
        }
    }

    fun resolveQueue() {
        _scenarioState.update { state ->
            state.pendingQueueResult?.let { result ->
                state.copy(queueState = result.finalState)
            } ?: state
        }
    }

    fun getCurrentSaleState(): SaleState {
        val hasInventory = inventoryStore.getAll().values.any { it > 0 }
        return saleStateResolver.resolve(saleClock.currentTimeMillis, hasInventory)
    }

    fun advanceClockToSaleTime() {
        saleClock.advanceTo(1785813610000L)
    }

    fun reset() {
        _scenarioState.update { ScenarioState() }
        saleClock.reset()
        kotlinx.coroutines.runBlocking {
            inventoryStore.reset()
        }
    }

    fun getInventoryStore(): InventoryStore = inventoryStore
    fun getSaleClock(): SaleClock = saleClock
}
