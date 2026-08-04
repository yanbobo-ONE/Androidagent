package com.yanbo.faketicket.ui

import com.yanbo.faketicket.domain.model.Concert
import com.yanbo.faketicket.domain.model.FakeOrder
import com.yanbo.faketicket.domain.model.PaymentResult

data class FakeTicketUiState(
    val currentRoute: String = "home",
    val query: String = "",
    val searchResults: List<Concert> = emptyList(),
    val selectedConcert: Concert? = null,
    val selectedTierId: String? = null,
    val quantity: Int = 1,
    val order: FakeOrder? = null,
    val paymentResult: PaymentResult? = null,
    val errorMessage: String? = null
)

sealed interface FakeTicketUiEvent {
    data object OpenSearch : FakeTicketUiEvent
    data class UpdateQuery(val query: String) : FakeTicketUiEvent
    data object SubmitSearch : FakeTicketUiEvent
    data class SelectConcert(val concertId: String) : FakeTicketUiEvent
    data object EnterSale : FakeTicketUiEvent
    data object EnterBuyReady : FakeTicketUiEvent
    data class SelectTier(val tierId: String) : FakeTicketUiEvent
    data object DecreaseQuantity : FakeTicketUiEvent
    data object IncreaseQuantity : FakeTicketUiEvent
    data object ConfirmTicket : FakeTicketUiEvent
    data object SubmitOrder : FakeTicketUiEvent
    data object Pay : FakeTicketUiEvent
    data object BackHome : FakeTicketUiEvent
    data object Back : FakeTicketUiEvent
}
