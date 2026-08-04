package com.yanbo.faketicket.domain.sale

import org.junit.Assert.assertEquals
import org.junit.Test

class SaleStateResolverTest {
    private val saleTimeMillis = 1785813610000L
    private val resolver = SaleStateResolver(saleTimeMillis)

    @Test
    fun `before sale time returns WAIT_SALE`() {
        val state = resolver.resolve(saleTimeMillis - 1000, true)
        assertEquals(SaleState.WAIT_SALE, state)
    }

    @Test
    fun `at sale time returns BUY_READY`() {
        val state = resolver.resolve(saleTimeMillis, true)
        assertEquals(SaleState.BUY_READY, state)
    }

    @Test
    fun `after sale time returns BUY_READY`() {
        val state = resolver.resolve(saleTimeMillis + 1000, true)
        assertEquals(SaleState.BUY_READY, state)
    }

    @Test
    fun `no inventory returns SOLD_OUT`() {
        val state = resolver.resolve(saleTimeMillis + 1000, false)
        assertEquals(SaleState.SOLD_OUT, state)
    }

    @Test
    fun `before sale time with no inventory returns SOLD_OUT`() {
        val state = resolver.resolve(saleTimeMillis - 1000, false)
        assertEquals(SaleState.SOLD_OUT, state)
    }
}

class FakeSaleClockTest {
    @Test
    fun `initial time is before sale`() {
        val clock = FakeSaleClock()
        val resolver = SaleStateResolver()
        val state = resolver.resolve(clock.currentTimeMillis, true)
        assertEquals(SaleState.WAIT_SALE, state)
    }

    @Test
    fun `advanceTo sale time changes state`() {
        val clock = FakeSaleClock()
        clock.advanceTo(1785813610000L)
        val resolver = SaleStateResolver()
        val state = resolver.resolve(clock.currentTimeMillis, true)
        assertEquals(SaleState.BUY_READY, state)
    }

    @Test
    fun `reset returns to initial time`() {
        val clock = FakeSaleClock()
        clock.advanceTo(1785813610000L)
        clock.reset()
        val resolver = SaleStateResolver()
        val state = resolver.resolve(clock.currentTimeMillis, true)
        assertEquals(SaleState.WAIT_SALE, state)
    }
}
