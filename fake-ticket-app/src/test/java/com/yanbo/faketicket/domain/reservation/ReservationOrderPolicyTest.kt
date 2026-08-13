package com.yanbo.faketicket.domain.reservation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReservationOrderPolicyTest {
    private val policy = ReservationOrderPolicy()

    @Test
    fun `fixture exposes three exact sessions and matches date plus time uniquely`() {
        assertEquals(
            listOf(
                "2026-12-18 19:30",
                "2026-12-19 19:30",
                "2026-12-20 19:30",
            ),
            ReservationFixture.sessions.map { "${it.dateIso} ${it.time24Hour}" },
        )

        assertEquals(
            "session-2026-12-19-1930",
            policy.matchSession(dateIso = "2026-12-19", time24Hour = "19:30")?.id,
        )
        assertNull(policy.matchSession(dateIso = "2026-12-19", time24Hour = "20:00"))
    }

    @Test
    fun `fixture exposes seven tiers in stable low to high price order`() {
        assertEquals(
            listOf(580, 780, 980, 1280, 1680, 1980, 2380),
            ReservationFixture.ticketTiers.map { it.priceYuan },
        )
    }

    @Test
    fun `preferred tier falls back in configured order`() {
        val preference = TicketTierPreference(
            preferredTierId = "tier-1680",
            backupTierIds = listOf("tier-1280", "tier-980"),
        )

        assertEquals(
            "tier-1280",
            policy.resolveTier(
                preference = preference,
                availableTierIds = setOf("tier-580", "tier-980", "tier-1280"),
            )?.id,
        )
        assertNull(policy.resolveTier(preference, availableTierIds = setOf("tier-580")))
    }

    @Test
    fun `confirmation stays disabled until session tier and one attendee are selected`() {
        assertFalse(policy.evaluate(ReservationSelection()).canConfirm)
        assertEquals(
            ReservationBlockReason.SESSION_REQUIRED,
            policy.evaluate(ReservationSelection()).reason,
        )

        val complete = ReservationSelection(
            sessionId = "session-2026-12-18-1930",
            tierId = "tier-980",
            quantity = 1,
            attendeeProfileIds = listOf("attendee-fixture-a"),
        )
        assertTrue(policy.evaluate(complete).canConfirm)
    }

    @Test
    fun `order total includes explicit service fee`() {
        val selection = ReservationSelection(
            sessionId = "session-2026-12-18-1930",
            tierId = "tier-980",
            quantity = 2,
            attendeeProfileIds = listOf("attendee-fixture-a", "attendee-fixture-b"),
        )

        val draft = policy.createDraft(selection)!!

        assertEquals(1960, draft.ticketSubtotalYuan)
        assertEquals(20, draft.serviceFeeYuan)
        assertEquals(1980, draft.totalPriceYuan)
    }

    @Test
    fun `quantity outside one to two is rejected`() {
        val selection = completeSelection(quantity = 3)

        assertEquals(
            ReservationBlockReason.QUANTITY_OUT_OF_RANGE,
            policy.evaluate(selection).reason,
        )
    }

    @Test
    fun `total above fixture limit is rejected`() {
        val selection = completeSelection(
            tierId = "tier-2380",
            quantity = 2,
            attendeeProfileIds = listOf("attendee-fixture-a", "attendee-fixture-b"),
        )

        val result = policy.evaluate(selection)

        assertEquals(4780, result.totalPriceYuan)
        assertEquals(ReservationBlockReason.TOTAL_LIMIT_EXCEEDED, result.reason)
        assertFalse(result.canConfirm)
    }

    @Test
    fun `missing or ambiguous attendee selection is rejected`() {
        assertEquals(
            ReservationBlockReason.ATTENDEE_REQUIRED,
            policy.evaluate(completeSelection(attendeeProfileIds = emptyList())).reason,
        )
        assertEquals(
            ReservationBlockReason.ATTENDEE_AMBIGUOUS,
            policy.evaluate(
                completeSelection(
                    attendeeProfileIds = listOf("attendee-fixture-a", "attendee-fixture-b"),
                ),
            ).reason,
        )
    }

    private fun completeSelection(
        tierId: String = "tier-980",
        quantity: Int = 1,
        attendeeProfileIds: List<String> = listOf("attendee-fixture-a"),
    ) = ReservationSelection(
        sessionId = "session-2026-12-18-1930",
        tierId = tierId,
        quantity = quantity,
        attendeeProfileIds = attendeeProfileIds,
    )
}
