package com.yanbo.faketicket.ui.reservation

import androidx.lifecycle.ViewModel
import com.yanbo.faketicket.domain.reservation.ReservationBlockReason
import com.yanbo.faketicket.domain.reservation.ReservationEvaluation
import com.yanbo.faketicket.domain.reservation.ReservationFixture
import com.yanbo.faketicket.domain.reservation.ReservationOrderDraft
import com.yanbo.faketicket.domain.reservation.ReservationOrderPolicy
import com.yanbo.faketicket.domain.reservation.ReservationSelection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ReservationUiState(
    val selection: ReservationSelection = ReservationSelection(),
    val canConfirm: Boolean = false,
    val blockReason: ReservationBlockReason? = ReservationBlockReason.SESSION_REQUIRED,
    val totalPriceYuan: Int? = null,
    val orderDraft: ReservationOrderDraft? = null,
)

sealed interface ReservationUiEvent {
    data class SelectSession(val sessionId: String) : ReservationUiEvent
    data class SelectTier(val tierId: String) : ReservationUiEvent
    data object DecreaseQuantity : ReservationUiEvent
    data object IncreaseQuantity : ReservationUiEvent
    data class ToggleAttendee(val attendeeProfileId: String) : ReservationUiEvent
    data object ConfirmReservation : ReservationUiEvent
}

class ReservationFlowViewModel(
    private val policy: ReservationOrderPolicy = ReservationOrderPolicy(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(ReservationUiState())
    val uiState: StateFlow<ReservationUiState> = _uiState.asStateFlow()

    fun onEvent(event: ReservationUiEvent) {
        when (event) {
            is ReservationUiEvent.SelectSession -> updateSelection {
                copy(sessionId = event.sessionId)
            }
            is ReservationUiEvent.SelectTier -> updateSelection {
                copy(tierId = event.tierId)
            }
            ReservationUiEvent.DecreaseQuantity -> updateSelection {
                copy(
                    quantity = (quantity - 1).coerceAtLeast(1),
                    attendeeProfileIds = attendeeProfileIds.take((quantity - 1).coerceAtLeast(1)),
                )
            }
            ReservationUiEvent.IncreaseQuantity -> updateSelection {
                copy(quantity = (quantity + 1).coerceAtMost(2))
            }
            is ReservationUiEvent.ToggleAttendee -> updateSelection {
                val toggled = if (event.attendeeProfileId in attendeeProfileIds) {
                    attendeeProfileIds - event.attendeeProfileId
                } else {
                    attendeeProfileIds + event.attendeeProfileId
                }
                copy(attendeeProfileIds = toggled.filter { profileId ->
                    ReservationFixture.attendeeProfiles.any { it.id == profileId }
                })
            }
            ReservationUiEvent.ConfirmReservation -> confirmReservation()
        }
    }

    private fun updateSelection(transform: ReservationSelection.() -> ReservationSelection) {
        _uiState.update { current ->
            val selection = current.selection.transform()
            current.withEvaluation(selection, policy.evaluate(selection)).copy(orderDraft = null)
        }
    }

    private fun confirmReservation() {
        _uiState.update { current ->
            val draft = policy.createDraft(current.selection)
            current.copy(orderDraft = draft)
        }
    }

    private fun ReservationUiState.withEvaluation(
        selection: ReservationSelection,
        evaluation: ReservationEvaluation,
    ) = copy(
        selection = selection,
        canConfirm = evaluation.canConfirm,
        blockReason = evaluation.reason,
        totalPriceYuan = evaluation.totalPriceYuan,
    )
}
