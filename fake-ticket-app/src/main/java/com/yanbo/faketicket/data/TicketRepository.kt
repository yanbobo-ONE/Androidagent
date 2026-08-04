package com.yanbo.faketicket.data

import com.yanbo.faketicket.domain.model.Concert
import com.yanbo.faketicket.domain.model.FakeOrder
import com.yanbo.faketicket.domain.model.OrderDraft

interface TicketRepository {
    fun search(query: String): List<Concert>
    fun findById(id: String): Concert?
    fun submitOrder(draft: OrderDraft): FakeOrder
    val nextOrderId: String
}

class InMemoryTicketRepository : TicketRepository {
    private val concert = Concert(
        id = "jay-2026-shanghai",
        artist = "周杰伦",
        title = "周杰伦 2026 嘉年华世界巡回演唱会-上海站",
        city = "上海",
        venue = "上海体育场",
        tiers = listOf(
            com.yanbo.faketicket.domain.model.TicketTier("tier-580", 580),
            com.yanbo.faketicket.domain.model.TicketTier("tier-880", 880)
        )
    )

    private var orderCounter = 0

    override fun search(query: String): List<Concert> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return if (concert.title.contains(trimmed) || concert.artist.contains(trimmed)) {
            listOf(concert)
        } else {
            emptyList()
        }
    }

    override fun findById(id: String): Concert? =
        if (concert.id == id) concert else null

    override fun submitOrder(draft: OrderDraft): FakeOrder {
        orderCounter++
        return FakeOrder(
            orderId = String.format("FT-%06d", orderCounter),
            concertId = draft.concertId,
            tierId = draft.tierId,
            quantity = draft.quantity,
            totalPriceYuan = draft.totalPriceYuan
        )
    }

    override val nextOrderId: String
        get() = String.format("FT-%06d", orderCounter + 1)
}
