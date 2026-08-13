package com.yanbo.faketicket.scenario

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScenarioInjectionPolicyTest {
    @Test
    fun `debug accepts known scenario case insensitively`() {
        val policy = ScenarioInjectionPolicy(allowInjection = true)

        assertEquals(FakeTicketScenario.CAPTCHA, policy.parse("captcha"))
        assertEquals(FakeTicketScenario.QUEUE_SUCCESS, policy.parse("QUEUE_SUCCESS"))
    }

    @Test
    fun `unknown scenario is rejected`() {
        assertNull(ScenarioInjectionPolicy(allowInjection = true).parse("not-a-fixture"))
    }

    @Test
    fun `release rejects every scenario including known values`() {
        val policy = ScenarioInjectionPolicy(allowInjection = false)

        FakeTicketScenario.entries.forEach { scenario ->
            assertNull(policy.parse(scenario.name))
        }
    }
}
