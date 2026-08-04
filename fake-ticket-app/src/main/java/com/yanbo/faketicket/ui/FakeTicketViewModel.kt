package com.yanbo.faketicket.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yanbo.faketicket.data.InMemoryTicketRepository
import com.yanbo.faketicket.data.InventoryStore
import com.yanbo.faketicket.data.TicketRepository
import com.yanbo.faketicket.domain.model.OrderDraft
import com.yanbo.faketicket.domain.model.PaymentResult
import com.yanbo.faketicket.scenario.FakeTicketScenario
import com.yanbo.faketicket.scenario.ScenarioController
import com.yanbo.faketicket.scenario.ScenarioState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FakeTicketViewModel(
    private val repository: TicketRepository = InMemoryTicketRepository(),
    private val inventoryStore: InventoryStore = InventoryStore(),
    private val scenarioController: ScenarioController = ScenarioController()
) : ViewModel() {

    private val _uiState = MutableStateFlow(FakeTicketUiState())
    val uiState: StateFlow<FakeTicketUiState> = _uiState.asStateFlow()

    val scenarioState: StateFlow<ScenarioState> = scenarioController.scenarioState

    fun onEvent(event: FakeTicketUiEvent) {
        when (event) {
            FakeTicketUiEvent.OpenSearch -> openSearch()
            is FakeTicketUiEvent.UpdateQuery -> updateQuery(event.query)
            FakeTicketUiEvent.SubmitSearch -> submitSearch()
            is FakeTicketUiEvent.SelectConcert -> selectConcert(event.concertId)
            FakeTicketUiEvent.EnterSale -> enterSale()
            FakeTicketUiEvent.EnterBuyReady -> enterBuyReady()
            is FakeTicketUiEvent.SelectTier -> selectTier(event.tierId)
            FakeTicketUiEvent.DecreaseQuantity -> decreaseQuantity()
            FakeTicketUiEvent.IncreaseQuantity -> increaseQuantity()
            FakeTicketUiEvent.ConfirmTicket -> confirmTicket()
            FakeTicketUiEvent.SubmitOrder -> submitOrder()
            FakeTicketUiEvent.Pay -> pay()
            FakeTicketUiEvent.BackHome -> backHome()
            FakeTicketUiEvent.Back -> back()
        }
    }

    private fun openSearch() {
        _uiState.update {
            it.copy(
                currentRoute = "search",
                query = "",
                searchResults = emptyList(),
                errorMessage = null
            )
        }
    }

    private fun updateQuery(query: String) {
        _uiState.update { it.copy(query = query, errorMessage = null) }
    }

    private fun submitSearch() {
        val query = _uiState.value.query.trim()
        if (query.isEmpty()) {
            _uiState.update {
                it.copy(
                    searchResults = emptyList(),
                    errorMessage = "请输入搜索关键词"
                )
            }
            return
        }
        val results = repository.search(query)
        _uiState.update {
            it.copy(
                searchResults = results,
                currentRoute = "search_results",
                errorMessage = null
            )
        }
    }

    private fun selectConcert(concertId: String) {
        val concert = repository.findById(concertId)
        _uiState.update {
            it.copy(
                selectedConcert = concert,
                currentRoute = "detail",
                errorMessage = null
            )
        }
    }

    private fun enterSale() {
        _uiState.update {
            it.copy(
                currentRoute = "wait_sale",
                errorMessage = null
            )
        }
    }

    private fun enterBuyReady() {
        _uiState.update {
            it.copy(
                currentRoute = "buy_ready",
                errorMessage = null
            )
        }
    }

    private fun selectTier(tierId: String) {
        _uiState.update {
            it.copy(
                selectedTierId = tierId,
                errorMessage = null
            )
        }
    }

    private fun decreaseQuantity() {
        val current = _uiState.value.quantity
        if (current <= 1) {
            _uiState.update { it.copy(errorMessage = "购买数量不能少于 1") }
            return
        }
        _uiState.update {
            it.copy(quantity = current - 1, errorMessage = null)
        }
    }

    private fun increaseQuantity() {
        val current = _uiState.value.quantity
        if (current >= 2) {
            _uiState.update { it.copy(errorMessage = "最多购买 2 张") }
            return
        }
        _uiState.update {
            it.copy(quantity = current + 1, errorMessage = null)
        }
    }

    private fun confirmTicket() {
        val state = _uiState.value
        val tierId = state.selectedTierId
        if (tierId == null) {
            _uiState.update { it.copy(errorMessage = "请选择票档") }
            return
        }
        _uiState.update {
            it.copy(
                currentRoute = "order_confirm",
                errorMessage = null
            )
        }
    }

    private fun submitOrder() {
        val state = _uiState.value
        val concert = state.selectedConcert
        val tierId = state.selectedTierId
        if (concert == null || tierId == null) {
            _uiState.update { it.copy(errorMessage = "订单信息不完整") }
            return
        }
        val tier = concert.tiers.find { it.id == tierId }
        if (tier == null) {
            _uiState.update { it.copy(errorMessage = "票档不存在") }
            return
        }
        val draft = OrderDraft(
            concertId = concert.id,
            tierId = tierId,
            quantity = state.quantity,
            unitPriceYuan = tier.priceYuan
        )
        val order = repository.submitOrder(draft)
        _uiState.update {
            it.copy(
                order = order,
                currentRoute = "payment",
                errorMessage = null
            )
        }
    }

    private fun pay() {
        val order = _uiState.value.order
        if (order == null) {
            _uiState.update { it.copy(errorMessage = "没有待支付的订单") }
            return
        }
        _uiState.update {
            it.copy(
                paymentResult = PaymentResult(success = true, orderId = order.orderId),
                currentRoute = "success",
                errorMessage = null
            )
        }
    }

    private fun backHome() {
        _uiState.update {
            FakeTicketUiState()
        }
        scenarioController.reset()
    }

    private fun back() {
        _uiState.update { state ->
            when (state.currentRoute) {
                "search_results" -> state.copy(currentRoute = "search")
                "detail" -> state.copy(currentRoute = "search_results")
                "wait_sale", "buy_ready" -> state.copy(currentRoute = "detail")
                "ticket_select" -> state.copy(currentRoute = "buy_ready")
                "order_confirm" -> state.copy(currentRoute = "ticket_select")
                "payment" -> state.copy(currentRoute = "order_confirm")
                else -> state.copy(currentRoute = "home")
            }
        }
    }

    fun setScenario(scenario: FakeTicketScenario) {
        scenarioController.setScenario(scenario)
    }

    fun resetScenario() {
        scenarioController.reset()
    }
}
