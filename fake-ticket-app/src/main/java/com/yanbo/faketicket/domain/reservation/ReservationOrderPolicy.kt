package com.yanbo.faketicket.domain.reservation

data class ReservationSession(
    val id: String,
    val dateIso: String,
    val time24Hour: String,
    val displayText: String,
)

data class ReservationTicketTier(
    val id: String,
    val priceYuan: Int,
)

data class AttendeeProfile(
    val id: String,
    val displayName: String,
)

data class TicketTierPreference(
    val preferredTierId: String,
    val backupTierIds: List<String>,
)

data class ReservationSelection(
    val sessionId: String? = null,
    val tierId: String? = null,
    val quantity: Int = 1,
    val attendeeProfileIds: List<String> = emptyList(),
)

data class ReservationOrderDraft(
    val performanceTitle: String,
    val session: ReservationSession,
    val tier: ReservationTicketTier,
    val quantity: Int,
    val attendeeProfiles: List<AttendeeProfile>,
    val serviceFeeYuan: Int,
) {
    val ticketSubtotalYuan: Int = tier.priceYuan * quantity
    val totalPriceYuan: Int = ticketSubtotalYuan + serviceFeeYuan
}

enum class ReservationBlockReason {
    SESSION_REQUIRED,
    SESSION_INVALID,
    TIER_REQUIRED,
    TIER_INVALID,
    QUANTITY_OUT_OF_RANGE,
    ATTENDEE_REQUIRED,
    ATTENDEE_AMBIGUOUS,
    TOTAL_LIMIT_EXCEEDED,
}

data class ReservationEvaluation(
    val canConfirm: Boolean,
    val reason: ReservationBlockReason?,
    val totalPriceYuan: Int?,
)

object ReservationFixture {
    const val performanceTitle = "三亚·阳光 三亚 嘉年华2026周杰伦演唱会"
    const val serviceFeePerTicketYuan = 10
    const val maximumTotalYuan = 4000

    val sessions = listOf(
        ReservationSession(
            id = "session-2026-12-18-1930",
            dateIso = "2026-12-18",
            time24Hour = "19:30",
            displayText = "12月18日 周五 19:30",
        ),
        ReservationSession(
            id = "session-2026-12-19-1930",
            dateIso = "2026-12-19",
            time24Hour = "19:30",
            displayText = "12月19日 周六 19:30",
        ),
        ReservationSession(
            id = "session-2026-12-20-1930",
            dateIso = "2026-12-20",
            time24Hour = "19:30",
            displayText = "12月20日 周日 19:30",
        ),
    )

    val ticketTiers = listOf(580, 780, 980, 1280, 1680, 1980, 2380).map { price ->
        ReservationTicketTier(id = "tier-$price", priceYuan = price)
    }

    val attendeeProfiles = listOf(
        AttendeeProfile(id = "attendee-fixture-a", displayName = "A"),
        AttendeeProfile(id = "attendee-fixture-b", displayName = "B"),
    )
}

class ReservationOrderPolicy(
    private val fixture: ReservationFixture = ReservationFixture,
) {
    fun matchSession(dateIso: String, time24Hour: String): ReservationSession? =
        fixture.sessions.singleOrNull { it.dateIso == dateIso && it.time24Hour == time24Hour }

    fun resolveTier(
        preference: TicketTierPreference,
        availableTierIds: Set<String>,
    ): ReservationTicketTier? =
        sequenceOf(preference.preferredTierId)
            .plus(preference.backupTierIds.asSequence())
            .mapNotNull { tierId -> fixture.ticketTiers.singleOrNull { it.id == tierId } }
            .firstOrNull { it.id in availableTierIds }

    fun evaluate(selection: ReservationSelection): ReservationEvaluation {
        val sessionId = selection.sessionId
            ?: return blocked(ReservationBlockReason.SESSION_REQUIRED)
        if (fixture.sessions.none { it.id == sessionId }) {
            return blocked(ReservationBlockReason.SESSION_INVALID)
        }

        val tierId = selection.tierId
            ?: return blocked(ReservationBlockReason.TIER_REQUIRED)
        val tier = fixture.ticketTiers.singleOrNull { it.id == tierId }
            ?: return blocked(ReservationBlockReason.TIER_INVALID)

        if (selection.quantity !in 1..2) {
            return blocked(ReservationBlockReason.QUANTITY_OUT_OF_RANGE)
        }
        if (selection.attendeeProfileIds.isEmpty()) {
            return blocked(ReservationBlockReason.ATTENDEE_REQUIRED)
        }
        val selectedProfiles = selection.attendeeProfileIds.mapNotNull { profileId ->
            fixture.attendeeProfiles.singleOrNull { it.id == profileId }
        }
        if (
            selectedProfiles.size != selection.quantity ||
            selectedProfiles.size != selection.attendeeProfileIds.distinct().size
        ) {
            return blocked(ReservationBlockReason.ATTENDEE_AMBIGUOUS)
        }

        val total = (tier.priceYuan + fixture.serviceFeePerTicketYuan) * selection.quantity
        if (total > fixture.maximumTotalYuan) {
            return blocked(ReservationBlockReason.TOTAL_LIMIT_EXCEEDED, total)
        }
        return ReservationEvaluation(canConfirm = true, reason = null, totalPriceYuan = total)
    }

    fun createDraft(selection: ReservationSelection): ReservationOrderDraft? {
        if (!evaluate(selection).canConfirm) return null
        val session = fixture.sessions.single { it.id == selection.sessionId }
        val tier = fixture.ticketTiers.single { it.id == selection.tierId }
        val attendees = selection.attendeeProfileIds.map { profileId ->
            fixture.attendeeProfiles.single { it.id == profileId }
        }
        return ReservationOrderDraft(
            performanceTitle = fixture.performanceTitle,
            session = session,
            tier = tier,
            quantity = selection.quantity,
            attendeeProfiles = attendees,
            serviceFeeYuan = fixture.serviceFeePerTicketYuan * selection.quantity,
        )
    }

    private fun blocked(
        reason: ReservationBlockReason,
        totalPriceYuan: Int? = null,
    ) = ReservationEvaluation(
        canConfirm = false,
        reason = reason,
        totalPriceYuan = totalPriceYuan,
    )
}
