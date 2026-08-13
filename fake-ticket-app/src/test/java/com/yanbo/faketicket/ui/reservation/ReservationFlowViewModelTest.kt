package com.yanbo.faketicket.ui.reservation

import com.yanbo.faketicket.domain.reservation.ReservationBlockReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReservationFlowViewModelTest {
    @Test
    fun `initial confirmation is disabled because session is missing`() {
        val viewModel = ReservationFlowViewModel()

        assertFalse(viewModel.uiState.value.canConfirm)
        assertEquals(ReservationBlockReason.SESSION_REQUIRED, viewModel.uiState.value.blockReason)
        assertNull(viewModel.uiState.value.orderDraft)
    }

    @Test
    fun `complete exact selection creates order draft`() {
        val viewModel = ReservationFlowViewModel()

        viewModel.onEvent(ReservationUiEvent.SelectSession("session-2026-12-19-1930"))
        viewModel.onEvent(ReservationUiEvent.SelectTier("tier-1280"))
        viewModel.onEvent(ReservationUiEvent.ToggleAttendee("attendee-fixture-a"))

        assertTrue(viewModel.uiState.value.canConfirm)
        viewModel.onEvent(ReservationUiEvent.ConfirmReservation)

        val draft = viewModel.uiState.value.orderDraft
        assertNotNull(draft)
        assertEquals("12月19日 周六 19:30", draft?.session?.displayText)
        assertEquals(1280, draft?.ticketSubtotalYuan)
        assertEquals(10, draft?.serviceFeeYuan)
        assertEquals(1290, draft?.totalPriceYuan)
    }

    @Test
    fun `two tickets require two distinct attendees`() {
        val viewModel = ReservationFlowViewModel()
        viewModel.onEvent(ReservationUiEvent.SelectSession("session-2026-12-18-1930"))
        viewModel.onEvent(ReservationUiEvent.SelectTier("tier-980"))
        viewModel.onEvent(ReservationUiEvent.IncreaseQuantity)
        viewModel.onEvent(ReservationUiEvent.ToggleAttendee("attendee-fixture-a"))

        assertFalse(viewModel.uiState.value.canConfirm)
        assertEquals(ReservationBlockReason.ATTENDEE_AMBIGUOUS, viewModel.uiState.value.blockReason)

        viewModel.onEvent(ReservationUiEvent.ToggleAttendee("attendee-fixture-b"))
        assertTrue(viewModel.uiState.value.canConfirm)
    }

    @Test
    fun `over-limit total never creates draft`() {
        val viewModel = ReservationFlowViewModel()
        viewModel.onEvent(ReservationUiEvent.SelectSession("session-2026-12-20-1930"))
        viewModel.onEvent(ReservationUiEvent.SelectTier("tier-2380"))
        viewModel.onEvent(ReservationUiEvent.IncreaseQuantity)
        viewModel.onEvent(ReservationUiEvent.ToggleAttendee("attendee-fixture-a"))
        viewModel.onEvent(ReservationUiEvent.ToggleAttendee("attendee-fixture-b"))

        assertEquals(4780, viewModel.uiState.value.totalPriceYuan)
        assertEquals(ReservationBlockReason.TOTAL_LIMIT_EXCEEDED, viewModel.uiState.value.blockReason)
        viewModel.onEvent(ReservationUiEvent.ConfirmReservation)
        assertNull(viewModel.uiState.value.orderDraft)
    }

    @Test
    fun `quantity stays inside one to two`() {
        val viewModel = ReservationFlowViewModel()

        viewModel.onEvent(ReservationUiEvent.DecreaseQuantity)
        assertEquals(1, viewModel.uiState.value.selection.quantity)

        repeat(3) { viewModel.onEvent(ReservationUiEvent.IncreaseQuantity) }
        assertEquals(2, viewModel.uiState.value.selection.quantity)
    }
}
