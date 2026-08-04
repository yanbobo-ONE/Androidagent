package com.yanbo.faketicket.ui

import com.yanbo.faketicket.domain.model.OrderDraft
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FakeTicketViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Test
    fun `initial state has home route`() = runTest(testDispatcher) {
        val viewModel = FakeTicketViewModel()
        val state = viewModel.uiState.first()
        assertEquals("home", state.currentRoute)
    }

    @Test
    fun `openSearch sets search route`() = runTest(testDispatcher) {
        val viewModel = FakeTicketViewModel()
        viewModel.onEvent(FakeTicketUiEvent.OpenSearch)
        val state = viewModel.uiState.first()
        assertEquals("search", state.currentRoute)
    }

    @Test
    fun `submitSearch with empty query shows error`() = runTest(testDispatcher) {
        val viewModel = FakeTicketViewModel()
        viewModel.onEvent(FakeTicketUiEvent.OpenSearch)
        viewModel.onEvent(FakeTicketUiEvent.SubmitSearch)
        val state = viewModel.uiState.first()
        assertNotNull(state.errorMessage)
        assertEquals(emptyList<com.yanbo.faketicket.domain.model.Concert>(), state.searchResults)
    }

    @Test
    fun `submitSearch with jay chou returns results`() = runTest(testDispatcher) {
        val viewModel = FakeTicketViewModel()
        viewModel.onEvent(FakeTicketUiEvent.OpenSearch)
        viewModel.onEvent(FakeTicketUiEvent.UpdateQuery("周杰伦"))
        viewModel.onEvent(FakeTicketUiEvent.SubmitSearch)
        val state = viewModel.uiState.first()
        assertEquals(1, state.searchResults.size)
        assertEquals("jay-2026-shanghai", state.searchResults[0].id)
        assertEquals("search_results", state.currentRoute)
    }

    @Test
    fun `selectConcert sets detail route`() = runTest(testDispatcher) {
        val viewModel = FakeTicketViewModel()
        viewModel.onEvent(FakeTicketUiEvent.OpenSearch)
        viewModel.onEvent(FakeTicketUiEvent.UpdateQuery("周杰伦"))
        viewModel.onEvent(FakeTicketUiEvent.SubmitSearch)
        viewModel.onEvent(FakeTicketUiEvent.SelectConcert("jay-2026-shanghai"))
        val state = viewModel.uiState.first()
        assertEquals("detail", state.currentRoute)
        assertNotNull(state.selectedConcert)
        assertEquals("jay-2026-shanghai", state.selectedConcert?.id)
    }

    @Test
    fun `enterSale sets wait sale route`() = runTest(testDispatcher) {
        val viewModel = FakeTicketViewModel()
        viewModel.onEvent(FakeTicketUiEvent.EnterSale)
        val state = viewModel.uiState.first()
        assertEquals("wait_sale", state.currentRoute)
    }

    @Test
    fun `enterBuyReady sets buy ready route`() = runTest(testDispatcher) {
        val viewModel = FakeTicketViewModel()
        viewModel.onEvent(FakeTicketUiEvent.EnterBuyReady)
        val state = viewModel.uiState.first()
        assertEquals("buy_ready", state.currentRoute)
    }

    @Test
    fun `selectTier updates selected tier`() = runTest(testDispatcher) {
        val viewModel = FakeTicketViewModel()
        viewModel.onEvent(FakeTicketUiEvent.SelectTier("tier-580"))
        val state = viewModel.uiState.first()
        assertEquals("tier-580", state.selectedTierId)
    }

    @Test
    fun `increaseQuantity works`() = runTest(testDispatcher) {
        val viewModel = FakeTicketViewModel()
        viewModel.onEvent(FakeTicketUiEvent.IncreaseQuantity)
        val state = viewModel.uiState.first()
        assertEquals(2, state.quantity)
    }

    @Test
    fun `decreaseQuantity at minimum shows error`() = runTest(testDispatcher) {
        val viewModel = FakeTicketViewModel()
        viewModel.onEvent(FakeTicketUiEvent.DecreaseQuantity)
        val state = viewModel.uiState.first()
        assertNotNull(state.errorMessage)
        assertEquals(1, state.quantity)
    }

    @Test
    fun `increaseQuantity beyond max shows error`() = runTest(testDispatcher) {
        val viewModel = FakeTicketViewModel()
        viewModel.onEvent(FakeTicketUiEvent.IncreaseQuantity)
        viewModel.onEvent(FakeTicketUiEvent.IncreaseQuantity)
        val state = viewModel.uiState.first()
        assertNotNull(state.errorMessage)
        assertEquals(2, state.quantity)
    }

    @Test
    fun `confirmTicket without tier shows error`() = runTest(testDispatcher) {
        val viewModel = FakeTicketViewModel()
        viewModel.onEvent(FakeTicketUiEvent.ConfirmTicket)
        val state = viewModel.uiState.first()
        assertNotNull(state.errorMessage)
    }

    @Test
    fun `backHome resets state`() = runTest(testDispatcher) {
        val viewModel = FakeTicketViewModel()
        viewModel.onEvent(FakeTicketUiEvent.OpenSearch)
        viewModel.onEvent(FakeTicketUiEvent.BackHome)
        val state = viewModel.uiState.first()
        assertEquals("home", state.currentRoute)
        assertNull(state.selectedConcert)
        assertNull(state.order)
    }
}
