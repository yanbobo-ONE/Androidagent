package com.yanbo.faketicket.data

import com.yanbo.faketicket.domain.model.TicketTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InMemoryTicketRepositoryTest {
    @Test
    fun `empty query returns empty list`() {
        val repository = InMemoryTicketRepository()
        assertEquals(0, repository.search("").size)
    }

    @Test
    fun `whitespace query returns empty list`() {
        val repository = InMemoryTicketRepository()
        assertEquals(0, repository.search("   ").size)
    }

    @Test
    fun `search for jay chou returns only jay concert`() {
        val repository = InMemoryTicketRepository()
        val results = repository.search("周杰伦")
        assertEquals(1, results.size)
        assertEquals("jay-2026-shanghai", results[0].id)
    }

    @Test
    fun `search by title returns concert`() {
        val repository = InMemoryTicketRepository()
        val results = repository.search("嘉年华")
        assertEquals(1, results.size)
        assertEquals("jay-2026-shanghai", results[0].id)
    }

    @Test
    fun `search for unknown returns empty`() {
        val repository = InMemoryTicketRepository()
        val results = repository.search("未知演出")
        assertEquals(0, results.size)
    }

    @Test
    fun `findById returns concert for valid id`() {
        val repository = InMemoryTicketRepository()
        val concert = repository.findById("jay-2026-shanghai")
        assertNotNull(concert)
        assertEquals("jay-2026-shanghai", concert?.id)
        assertEquals("周杰伦", concert?.artist)
        assertEquals("上海体育场", concert?.venue)
    }

    @Test
    fun `findById returns null for invalid id`() {
        val repository = InMemoryTicketRepository()
        assertNull(repository.findById("non-existent"))
    }

    @Test
    fun `concert has two tiers`() {
        val repository = InMemoryTicketRepository()
        val concert = repository.findById("jay-2026-shanghai")
        assertEquals(2, concert?.tiers?.size)
    }

    @Test
    fun `order id increments sequentially`() {
        val repository = InMemoryTicketRepository()
        val concert = repository.findById("jay-2026-shanghai")!!
        val tier = concert.tiers[0]
        val draft1 = com.yanbo.faketicket.domain.model.OrderDraft(
            concertId = concert.id,
            tierId = tier.id,
            quantity = 1,
            unitPriceYuan = tier.priceYuan
        )
        val draft2 = com.yanbo.faketicket.domain.model.OrderDraft(
            concertId = concert.id,
            tierId = tier.id,
            quantity = 1,
            unitPriceYuan = tier.priceYuan
        )
        val order1 = repository.submitOrder(draft1)
        val order2 = repository.submitOrder(draft2)
        assertEquals("FT-000001", order1.orderId)
        assertEquals("FT-000002", order2.orderId)
    }

    @Test
    fun `next order id increments`() {
        val repository = InMemoryTicketRepository()
        assertEquals("FT-000001", repository.nextOrderId)
        val concert = repository.findById("jay-2026-shanghai")!!
        val tier = concert.tiers[0]
        repository.submitOrder(
            com.yanbo.faketicket.domain.model.OrderDraft(
                concertId = concert.id,
                tierId = tier.id,
                quantity = 1,
                unitPriceYuan = tier.priceYuan
            )
        )
        assertEquals("FT-000002", repository.nextOrderId)
    }
}
