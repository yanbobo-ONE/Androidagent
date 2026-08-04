package com.yanbo.faketicket.domain.sale

enum class SaleState {
    WAIT_SALE,
    BUY_READY,
    SOLD_OUT
}

interface SaleClock {
    val currentTimeMillis: Long
    fun advanceTo(timeMillis: Long)
    fun reset()
}

class FakeSaleClock(
    private val saleTimeMillis: Long = 1785813610000L
) : SaleClock {
    private var currentTime: Long = 1785813600000L

    override val currentTimeMillis: Long get() = currentTime

    override fun advanceTo(timeMillis: Long) {
        currentTime = timeMillis
    }

    override fun reset() {
        currentTime = 1785813600000L
    }
}

class SaleStateResolver(
    private val saleTimeMillis: Long = 1785813610000L
) {
    fun resolve(currentTimeMillis: Long, hasInventory: Boolean): SaleState {
        if (!hasInventory) return SaleState.SOLD_OUT
        return if (currentTimeMillis >= saleTimeMillis) {
            SaleState.BUY_READY
        } else {
            SaleState.WAIT_SALE
        }
    }
}
