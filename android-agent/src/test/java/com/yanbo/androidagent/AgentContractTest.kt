package com.yanbo.androidagent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    @Test
    fun `debug build contains a sha256 signing certificate allowlist value`() {
        assertTrue(
            BuildConfig.ALLOWED_FAKE_TICKET_SIGNING_CERT_SHA256.matches(
                Regex("[0-9A-F]{64}")
            )
        )
    }
}
