package com.yanbo.androidagent.replay

import org.junit.Assert.assertEquals
import org.junit.Test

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
