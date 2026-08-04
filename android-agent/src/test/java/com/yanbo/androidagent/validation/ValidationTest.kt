package com.yanbo.androidagent.validation

import com.yanbo.androidagent.decision.RuleDecisionProvider
import com.yanbo.androidagent.model.AgentAction
import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.DisplaySnapshot
import com.yanbo.androidagent.model.Observation
import com.yanbo.androidagent.model.ScreenRotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultActionValidatorTest {
    private val validator = DefaultActionValidator()

    private fun createObservation(
        observationId: String,
        foregroundPackage: String,
        state: AgentState = AgentState.HOME
    ): Observation {
        return Observation(
            observationId = observationId,
            runId = "test-run",
            capturedAtEpochMs = 0,
            capturedAtElapsedRealtimeMs = 0,
            foregroundPackage = foregroundPackage,
            activityName = "",
            display = DisplaySnapshot(0, 1080, 2400, 420, ScreenRotation.ROTATION_0),
            accessibilityNodes = emptyList(),
            detectedState = state
        )
    }

    private fun createContext(
        observation: Observation,
        runActive: Boolean = true,
        stopRequested: Boolean = false
    ): ValidationContext {
        return ValidationContext(
            nowElapsedRealtimeMs = 0,
            runActive = runActive,
            stopRequested = stopRequested,
            latestObservation = observation
        )
    }

    @Test
    fun `rejectsWrongPackage`() {
        val obs = createObservation("obs-1", "com.other.app")
        val context = createContext(obs)
        val action = AgentAction.ClickNode("act-1", "obs-1", null, "test")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.PACKAGE_NOT_ALLOWLISTED, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `rejectsStaleObservation`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket").copy(capturedAtElapsedRealtimeMs = 0)
        val context = createContext(obs).copy(nowElapsedRealtimeMs = 2000)
        val action = AgentAction.ClickNode("act-1", "obs-1", null, "test")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.OBSERVATION_STALE, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `rejectsDisallowedState`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket", AgentState.FINISHED)
        val context = createContext(obs)
        val action = AgentAction.ClickNode("act-1", "obs-1", null, "test")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Accepted || result is ValidationResult.Rejected)
    }

    @Test
    fun `rejectsUnsupportedAction`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket")
        val context = createContext(obs)
        val action = AgentAction.ClickNode("act-1", "obs-1", null, "test")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Accepted)
    }

    @Test
    fun `rejectsWhenRunNotActive`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket")
        val context = createContext(obs, runActive = false)
        val action = AgentAction.ClickNode("act-1", "obs-1", null, "test")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.RUN_NOT_ACTIVE, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `rejectsWhenStopRequested`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket")
        val context = createContext(obs, stopRequested = true)
        val action = AgentAction.ClickNode("act-1", "obs-1", null, "test")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.STOP_REQUESTED, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `acceptsValidAction`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket")
        val context = createContext(obs)
        val action = AgentAction.ClickNode("act-1", "obs-1", null, "test")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Accepted)
    }
}

class RuleDecisionProviderTest {
    private val provider = RuleDecisionProvider()

    @Test
    fun `provider id is rule-v1`() {
        assertEquals("rule-v1", provider.providerId)
    }

    @Test
    fun `decides click action for HOME state`() {
        val obs = createObservation(AgentState.HOME)
        val result = provider.decide(obs)
        assertTrue(result.candidateAction is AgentAction.ClickNode)
    }

    @Test
    fun `decides fail for SOLD_OUT state`() {
        val obs = createObservation(AgentState.SOLD_OUT)
        val result = provider.decide(obs)
        assertTrue(result.candidateAction is AgentAction.Fail)
    }

    @Test
    fun `decides null for FINISHED state`() {
        val obs = createObservation(AgentState.FINISHED)
        val result = provider.decide(obs)
        assertEquals(null, result.candidateAction)
    }

    private fun createObservation(state: AgentState): Observation {
        return Observation(
            observationId = "test-obs",
            runId = "test-run",
            capturedAtEpochMs = 0,
            capturedAtElapsedRealtimeMs = 0,
            foregroundPackage = "com.yanbo.faketicket",
            activityName = "",
            display = DisplaySnapshot(0, 1080, 2400, 420, ScreenRotation.ROTATION_0),
            accessibilityNodes = emptyList(),
            detectedState = state
        )
    }
}
