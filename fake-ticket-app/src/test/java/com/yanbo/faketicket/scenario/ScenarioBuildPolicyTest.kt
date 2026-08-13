package com.yanbo.faketicket.scenario

import com.yanbo.faketicket.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScenarioBuildPolicyTest {
    @Test
    fun `scenario injection availability follows build type`() {
        assertEquals(BuildConfig.DEBUG, ScenarioBuildPolicy.allowInjection)
        val parsed = ScenarioInjectionPolicy(ScenarioBuildPolicy.allowInjection).parse("CAPTCHA")
        if (BuildConfig.DEBUG) {
            assertEquals(FakeTicketScenario.CAPTCHA, parsed)
        } else {
            assertNull(parsed)
        }
    }
}
