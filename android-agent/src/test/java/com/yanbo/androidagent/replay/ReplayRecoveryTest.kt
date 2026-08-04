package com.yanbo.androidagent.replay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReplayReducerTest {
    @Test
    fun `reduce counts events correctly`() {
        val events = listOf(
            createEvent(1, "STATE_DETECTED", "HOME"),
            createEvent(2, "ACTION_DISPATCHED", "HOME"),
            createEvent(3, "ACTION_COMPLETED", "SEARCH"),
            createEvent(4, "STATE_DETECTED", "SEARCH"),
            createEvent(5, "RECOVERY_STEP", "UNKNOWN")
        )
        val reducer = ReplayReducer()
        val result = reducer.reduce(events)

        assertEquals(5, result["totalEvents"])
        assertEquals(2, result["stateTransitions"])
        assertEquals(1, result["actionsDispatched"])
        assertEquals(1, result["actionOutcomes"])
        assertEquals(1, result["recoverySteps"])
        assertEquals("UNKNOWN", result["finalState"])
    }

    @Test
    fun `read validates correct sequence`() {
        val tempFile = File.createTempFile("test_replay", ".jsonl")
        tempFile.writeText("""
            {"schemaVersion":1,"sequence":1,"runId":"run-1","timestampEpochMs":100,"elapsedRealtimeMs":100,"eventType":"RUN_STARTED","foregroundPackage":"com.yanbo.faketicket","state":"HOME","payload":{}}
            {"schemaVersion":1,"sequence":2,"runId":"run-1","timestampEpochMs":200,"elapsedRealtimeMs":200,"eventType":"STATE_DETECTED","foregroundPackage":"com.yanbo.faketicket","state":"SEARCH","payload":{}}
        """.trimIndent())

        val reader = RunReplayReader()
        val report = reader.read(tempFile)

        assertTrue(report.valid)
        assertEquals(2, report.eventCount)
        assertEquals("run-1", report.runId)
        tempFile.delete()
    }

    @Test
    fun `read detects sequence gaps`() {
        val tempFile = File.createTempFile("test_replay_gap", ".jsonl")
        tempFile.writeText("""
            {"schemaVersion":1,"sequence":1,"runId":"run-1","timestampEpochMs":100,"elapsedRealtimeMs":100,"eventType":"RUN_STARTED","foregroundPackage":"com.yanbo.faketicket","state":"HOME","payload":{}}
            {"schemaVersion":1,"sequence":3,"runId":"run-1","timestampEpochMs":300,"elapsedRealtimeMs":300,"eventType":"STATE_DETECTED","foregroundPackage":"com.yanbo.faketicket","state":"SEARCH","payload":{}}
        """.trimIndent())

        val reader = RunReplayReader()
        val report = reader.read(tempFile)

        assertFalse(report.valid)
        assertTrue(report.errors.isNotEmpty())
        tempFile.delete()
    }

    private fun createEvent(seq: Int, type: String, state: String): ReplayEvent {
        return ReplayEvent(
            schemaVersion = 1,
            sequence = seq.toLong(),
            runId = "test-run",
            timestampEpochMs = (seq * 100).toLong(),
            elapsedRealtimeMs = (seq * 100).toLong(),
            eventType = type,
            foregroundPackage = "com.yanbo.faketicket",
            state = state,
            data = emptyMap()
        )
    }
}

class RecoveryCoordinatorTest {
    @Test
    fun `getNextRecoveryAction returns Reobserve first`() {
        val coordinator = RecoveryCoordinator()
        assertEquals(RecoveryStep.Reobserve, coordinator.getNextRecoveryAction(AgentState.UNKNOWN))
    }

    @Test
    fun `getNextRecoveryAction returns SafeBack second`() {
        val coordinator = RecoveryCoordinator()
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertEquals(RecoveryStep.SafeBack, coordinator.getNextRecoveryAction(AgentState.UNKNOWN))
    }

    @Test
    fun `getNextRecoveryAction returns ColdStart third`() {
        val coordinator = RecoveryCoordinator()
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertEquals(RecoveryStep.ColdStart, coordinator.getNextRecoveryAction(AgentState.UNKNOWN))
    }

    @Test
    fun `getNextRecoveryAction returns MarkFailed after all attempts`() {
        val coordinator = RecoveryCoordinator()
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertEquals(RecoveryStep.MarkFailed, coordinator.getNextRecoveryAction(AgentState.UNKNOWN))
    }

    @Test
    fun `getNextRecoveryAction returns None after failed`() {
        val coordinator = RecoveryCoordinator()
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertEquals(RecoveryStep.None, coordinator.getNextRecoveryAction(AgentState.UNKNOWN))
    }

    @Test
    fun `reset clears all attempts`() {
        val coordinator = RecoveryCoordinator()
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.reset()
        assertEquals(RecoveryStep.Reobserve, coordinator.getNextRecoveryAction(AgentState.UNKNOWN))
    }

    @Test
    fun `getCounts returns correct counts`() {
        val coordinator = RecoveryCoordinator()
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        val counts = coordinator.getCounts()
        assertEquals(1, counts["observationAttempts"])
        assertEquals(0, counts["backAttempts"])
        assertEquals(0, counts["coldStartAttempts"])
    }
}
