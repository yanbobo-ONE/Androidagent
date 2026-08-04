package com.yanbo.faketicket

import org.junit.Assert.assertEquals
import org.junit.Test

class FakeTicketContractTest {
    @Test
    fun `TARGET_PACKAGE is com yanbo faketicket`() {
        assertEquals("com.yanbo.faketicket", FakeTicketContract.TARGET_PACKAGE)
    }

    @Test
    fun `TARGET_MAIN_ACTIVITY is MainActivity`() {
        assertEquals("com.yanbo.faketicket.MainActivity", FakeTicketContract.TARGET_MAIN_ACTIVITY)
    }
}
