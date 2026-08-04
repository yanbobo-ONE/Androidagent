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
        _scenarioState.update {
            it.copy(scenario = scenario, dialogVisible = false)
        }
    }

    fun showDialog(message: String = "加载中...") {
        _scenarioState.update {
            it.copy(dialogVisible = true)
        }
    }

    fun dismissDialog() {
        _scenarioState.update {
            it.copy(dialogVisible = false)
        }
    }

    fun getCurrentSaleState(): SaleState {
        val hasInventory = true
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
