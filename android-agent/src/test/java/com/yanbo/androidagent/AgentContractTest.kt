package com.yanbo.androidagent

import org.junit.Assert.assertEquals
import org.junit.Test

class AgentContractTest {
    @Test
    fun `APPLICATION_PACKAGE is com yanbo androidagent`() {
        assertEquals("com.yanbo.androidagent", AgentContract.APPLICATION_PACKAGE)
    }

    @Test
    fun `TARGET_PACKAGE is com yanbo faketicket`() {
        assertEquals("com.yanbo.faketicket", AgentContract.TARGET_PACKAGE)
    }
}
