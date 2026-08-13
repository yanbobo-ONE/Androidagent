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
        stopRequested: Boolean = false,
        runId: String = "test-run",
        allowlistedSigningCertificateSha256: String = "",
        installedSigningCertificateSha256: Set<String> = emptySet()
    ): ValidationContext {
        return ValidationContext(
            nowElapsedRealtimeMs = 0,
            runId = runId,
            runActive = runActive,
            stopRequested = stopRequested,
            latestObservation = observation,
            allowlistedSigningCertificateSha256 = allowlistedSigningCertificateSha256,
            installedSigningCertificateSha256 = installedSigningCertificateSha256
        )
    }

    private fun createClickNodeAction(observationId: String, semanticId: String): AgentAction.ClickNode {
        return AgentAction.ClickNode(
            actionId = "act-1",
            observationId = observationId,
            expectedPackage = "com.yanbo.faketicket",
            createdAtElapsedRealtimeMs = 0,
            expiresAtElapsedRealtimeMs = 1000,
            nodeId = "",
            expectedSemanticId = semanticId
        )
    }

    @Test
    fun `rejectsWrongPackage`() {
        val obs = createObservation("obs-1", "com.other.app")
        val context = createContext(obs)
        val action = createClickNodeAction("obs-1", "action_open_search")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.FOREGROUND_PACKAGE_MISMATCH, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `rejectsWrongExpectedPackage`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket")
        val context = createContext(obs)
        val action = AgentAction.ClickNode(
            actionId = "act-1",
            observationId = "obs-1",
            expectedPackage = "com.other.app",
            createdAtElapsedRealtimeMs = 0,
            expiresAtElapsedRealtimeMs = 1000,
            nodeId = "",
            expectedSemanticId = "action_open_search"
        )
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.PACKAGE_NOT_ALLOWLISTED, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `rejectsStaleObservation`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket").copy(capturedAtElapsedRealtimeMs = 0)
        val context = createContext(obs).copy(nowElapsedRealtimeMs = 2000)
        val action = createClickNodeAction("obs-1", "action_open_search")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.OBSERVATION_STALE, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `rejectsOutOfBounds`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket", AgentState.HOME)
        val context = createContext(obs)
        val action = AgentAction.ClickBounds(
            actionId = "act-1",
            observationId = "obs-1",
            expectedPackage = "com.yanbo.faketicket",
            createdAtElapsedRealtimeMs = 0,
            expiresAtElapsedRealtimeMs = 1000,
            point = com.yanbo.androidagent.model.ScreenPoint(2000, 2000),
            expectedBounds = com.yanbo.androidagent.model.ScreenRect(0, 0, 2000, 2000),
            sourceFrameId = null
        )
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.COORDINATE_OUT_OF_BOUNDS, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `rejectsDisallowedState`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket", AgentState.FINISHED)
        val context = createContext(obs)
        val action = createClickNodeAction("obs-1", "action_open_search")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.STATE_NOT_ALLOWED, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `rejectsUnsupportedAction`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket")
        val context = createContext(obs)
        // Using ClickNode with invalid semantic ID for HOME state
        val action = createClickNodeAction("obs-1", "action_buy")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.STATE_NOT_ALLOWED, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `rejectsWhenRunNotActive`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket")
        val context = createContext(obs, runActive = false)
        val action = createClickNodeAction("obs-1", "action_open_search")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.RUN_NOT_ACTIVE, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `rejectsWhenStopRequested`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket")
        val context = createContext(obs, stopRequested = true)
        val action = createClickNodeAction("obs-1", "action_open_search")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.STOP_REQUESTED, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `acceptsValidAction`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket", AgentState.HOME)
        val context = createContext(obs)
        val action = createClickNodeAction("obs-1", "action_open_search")
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Accepted)
    }

    @Test
    fun `acceptsStopRapidClickInAnyState`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket", AgentState.FINISHED)
        val context = createContext(obs)
        val action = AgentAction.StopRapidClick(
            actionId = "act-1",
            observationId = "obs-1",
            expectedPackage = "com.yanbo.faketicket",
            createdAtElapsedRealtimeMs = 0,
            expiresAtElapsedRealtimeMs = 1000,
            reasonCode = "USER_STOP"
        )
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Accepted)
    }

    @Test
    fun `rejectsStartRapidClickNotInWaitSaleOrBuyReady`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket", AgentState.HOME)
        val context = createContext(obs)
        val action = AgentAction.StartRapidClick(
            actionId = "act-1",
            observationId = "obs-1",
            expectedPackage = "com.yanbo.faketicket",
            createdAtElapsedRealtimeMs = 0,
            expiresAtElapsedRealtimeMs = 1000,
            expectedSemanticId = "action_buy",
            point = com.yanbo.androidagent.model.ScreenPoint(500, 500),
            expectedBounds = com.yanbo.androidagent.model.ScreenRect(0, 0, 100, 100),
            intervalMs = 200,
            maxClicks = 50,
            maxDurationMs = 10000
        )
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.STATE_NOT_ALLOWED, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `rejectsExpiredAction`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket", AgentState.HOME)
        val context = createContext(obs).copy(nowElapsedRealtimeMs = 2000)
        val action = createClickNodeAction("obs-1", "action_open_search").copy(
            createdAtElapsedRealtimeMs = 0,
            expiresAtElapsedRealtimeMs = 1000
        )
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.OBSERVATION_STALE, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `rejectsInputTextOutOfRange`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket", AgentState.SEARCH)
        val context = createContext(obs)
        val longText = "a".repeat(101)
        val action = AgentAction.InputText(
            actionId = "act-1",
            observationId = "obs-1",
            expectedPackage = "com.yanbo.faketicket",
            createdAtElapsedRealtimeMs = 0,
            expiresAtElapsedRealtimeMs = 1000,
            nodeId = "",
            expectedSemanticId = "input_search",
            text = longText
        )
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.PARAMETER_OUT_OF_RANGE, (result as ValidationResult.Rejected).reasonCode)
    }

    @Test
    fun `rejectsSwipeInvalidDuration`() {
        val obs = createObservation("obs-1", "com.yanbo.faketicket", AgentState.TICKET_SELECT)
        val context = createContext(obs)
        val action = AgentAction.Swipe(
            actionId = "act-1",
            observationId = "obs-1",
            expectedPackage = "com.yanbo.faketicket",
            createdAtElapsedRealtimeMs = 0,
            expiresAtElapsedRealtimeMs = 1000,
            start = com.yanbo.androidagent.model.ScreenPoint(100, 100),
            end = com.yanbo.androidagent.model.ScreenPoint(200, 200),
            durationMs = 50
        )
        val result = validator.validate(context, action)
        assertTrue(result is ValidationResult.Rejected)
        assertEquals(ValidationReasonCode.PARAMETER_OUT_OF_RANGE, (result as ValidationResult.Rejected).reasonCode)
    }
}

class RuleDecisionProviderTest {
    private val provider = RuleDecisionProvider()

    @Test
    fun `provider id is rule-v1`() {
        assertEquals("rule-v1", provider.providerId)
    }

    @Test
    fun `decides click action for HOME state`() = kotlinx.coroutines.runBlocking {
        val obs = createObservation(AgentState.HOME)
        val result = provider.decide(obs)
        assertTrue(result.candidateAction is AgentAction.ClickNode)
    }

    @Test
    fun `decides fail for SOLD_OUT state`() = kotlinx.coroutines.runBlocking {
        val obs = createObservation(AgentState.SOLD_OUT)
        val result = provider.decide(obs)
        assertTrue(result.candidateAction is AgentAction.Fail)
    }

    @Test
    fun `decides null for FINISHED state`() = kotlinx.coroutines.runBlocking {
        val obs = createObservation(AgentState.FINISHED)
        val result = provider.decide(obs)
        assertEquals(null, result.candidateAction)
    }

    @Test
    fun `DETAIL only proposes action_enter_sale`() = kotlinx.coroutines.runBlocking {
        val obs = createObservation(AgentState.DETAIL)
        val result = provider.decide(obs)
        assertTrue(result.candidateAction is AgentAction.ClickNode)
        assertEquals("action_enter_sale", (result.candidateAction as AgentAction.ClickNode).expectedSemanticId)
    }

    @Test
    fun `WAIT_SALE proposes action_buy`() = kotlinx.coroutines.runBlocking {
        val obs = createObservation(AgentState.WAIT_SALE)
        val result = provider.decide(obs)
        assertTrue(result.candidateAction is AgentAction.ClickNode)
        assertEquals("action_buy", (result.candidateAction as AgentAction.ClickNode).expectedSemanticId)
    }

    @Test
    fun `BUY_READY proposes action_buy`() = kotlinx.coroutines.runBlocking {
        val obs = createObservation(AgentState.BUY_READY)
        val result = provider.decide(obs)
        assertTrue(result.candidateAction is AgentAction.ClickNode)
        assertEquals("action_buy", (result.candidateAction as AgentAction.ClickNode).expectedSemanticId)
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
