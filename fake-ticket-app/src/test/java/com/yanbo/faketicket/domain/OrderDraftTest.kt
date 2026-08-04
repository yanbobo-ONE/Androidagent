package com.yanbo.faketicket.domain

import com.yanbo.faketicket.domain.model.OrderDraft
import org.junit.Assert.assertEquals
import org.junit.Test

class OrderDraftTest {
    @Test
    fun `total price for tier 580 x 2 is 1160`() {
        val draft = OrderDraft(
            concertId = "jay-2026-shanghai",
            tierId = "tier-580",
            quantity = 2,
            unitPriceYuan = 580
        )
        assertEquals(1160, draft.totalPriceYuan)
    }

    @Test
    fun `total price for tier 880 x 1 is 880`() {
        val draft = OrderDraft(
            concertId = "jay-2026-shanghai",
            tierId = "tier-880",
            quantity = 1,
            unitPriceYuan = 880
        )
        assertEquals(880, draft.totalPriceYuan)
    }

    @Test
    fun `total price for tier 580 x 1 is 580`() {
        val draft = OrderDraft(
            concertId = "jay-2026-shanghai",
            tierId = "tier-580",
            quantity = 1,
            unitPriceYuan = 580
        )
        assertEquals(580, draft.totalPriceYuan)
    }
}
