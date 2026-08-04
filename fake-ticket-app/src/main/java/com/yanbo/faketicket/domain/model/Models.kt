package com.yanbo.faketicket.domain.model

data class Concert(
    val id: String,
    val artist: String,
    val title: String,
    val city: String,
    val venue: String,
    val tiers: List<TicketTier>
)

data class TicketTier(
    val id: String,
    val priceYuan: Int
)

data class TicketSelection(
    val concertId: String,
    val tierId: String,
    val quantity: Int
)

data class OrderDraft(
    val concertId: String,
    val tierId: String,
    val quantity: Int,
    val unitPriceYuan: Int
) {
    val totalPriceYuan: Int get() = unitPriceYuan * quantity
}

data class FakeOrder(
    val orderId: String,
    val concertId: String,
    val tierId: String,
    val quantity: Int,
    val totalPriceYuan: Int
)

data class PaymentResult(
    val success: Boolean,
    val orderId: String
)
