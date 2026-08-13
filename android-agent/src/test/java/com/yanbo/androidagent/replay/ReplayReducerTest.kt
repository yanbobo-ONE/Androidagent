package com.yanbo.androidagent.replay

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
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
    }

    @Test
    fun `reduce detects run finished`() {
        val events = listOf(
            createEvent(1, "RUN_STARTED", "INIT"),
            createEvent(2, "STATE_DETECTED", "HOME"),
            createEvent(3, "RUN_FINISHED", "SUCCESS")
        )
        val reducer = ReplayReducer()
        val result = reducer.reduce(events)

        assertEquals(true, result["runFinished"])
        assertEquals("SUCCESS", result["finalState"])
    }

    @Test
    fun `reduce detects stop requested`() {
        val events = listOf(
            createEvent(1, "RUN_STARTED", "INIT"),
            createEvent(2, "STOP_REQUESTED", "INIT"),
            createEvent(3, "RUN_FINISHED", "FAILED")
        )
        val reducer = ReplayReducer()
        val result = reducer.reduce(events)

        assertEquals(true, result["stopRequested"])
    }

    @Test
    fun `extractStateSequence returns ordered states`() {
        val events = listOf(
            createEvent(1, "STATE_DETECTED", "HOME"),
            createEvent(2, "ACTION_DISPATCHED", "HOME"),
            createEvent(3, "STATE_DETECTED", "SEARCH"),
            createEvent(4, "STATE_DETECTED", "DETAIL")
        )
        val reducer = ReplayReducer()
        val sequence = reducer.extractStateSequence(events)

        assertEquals(listOf("HOME", "SEARCH", "DETAIL"), sequence)
    }

    @Test
    fun `extractActionSequence returns action details`() {
        val events = listOf(
            createEvent(1, "ACTION_DISPATCHED", "HOME", mapOf("actionType" to "CLICK_NODE", "targetSemanticId" to "action_buy")),
            createEvent(2, "ACTION_DISPATCHED", "SEARCH", mapOf("actionType" to "INPUT_TEXT", "targetSemanticId" to "input_search"))
        )
        val reducer = ReplayReducer()
        val sequence = reducer.extractActionSequence(events)

        assertEquals(2, sequence.size)
        assertEquals("CLICK_NODE", sequence[0]["actionType"])
        assertEquals("action_buy", sequence[0]["targetSemanticId"])
    }

    @Test
    fun `extractRecoverySteps returns recovery details`() {
        val events = listOf(
            createEvent(1, "RECOVERY_STEP", "UNKNOWN", mapOf("level" to "REOBSERVE", "attempt" to 1, "result" to "INITIATED")),
            createEvent(2, "RECOVERY_STEP", "UNKNOWN", mapOf("level" to "SAFE_BACK", "attempt" to 1, "result" to "INITIATED"))
        )
        val reducer = ReplayReducer()
        val steps = reducer.extractRecoverySteps(events)

        assertEquals(2, steps.size)
        assertEquals("REOBSERVE", steps[0]["level"])
        assertEquals("SAFE_BACK", steps[1]["level"])
    }

    private fun createEvent(seq: Int, type: String, state: String, data: Map<String, Any?> = emptyMap()): ReplayEvent {
        return ReplayEvent(
            schemaVersion = 1,
            eventId = "event-$seq",
            sequence = seq.toLong(),
            runId = "test-run",
            taskId = "test-task",
            timestampEpochMs = (seq * 100).toLong(),
            elapsedRealtimeMs = (seq * 100).toLong(),
            level = "INFO",
            eventType = type,
            foregroundPackage = "com.yanbo.faketicket",
            state = state,
            observationId = "obs-$seq",
            decisionId = "dec-$seq",
            actionId = "act-$seq",
            data = data
        )
    }
}

class RunReplayReaderTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `read returns valid report for correct jsonl`() {
        val eventsFile = tempFolder.newFile("events.jsonl")
        eventsFile.writeText("""
            {"schemaVersion":1,"eventId":"e1","runId":"run-1","taskId":"task-1","sequence":1,"timestampEpochMs":100,"elapsedRealtimeMs":100,"level":"INFO","eventType":"RUN_STARTED","foregroundPackage":"com.yanbo.faketicket","state":"INIT","observationId":"none","decisionId":"none","actionId":"none","payload":{}}
            {"schemaVersion":1,"eventId":"e2","runId":"run-1","taskId":"task-1","sequence":2,"timestampEpochMs":200,"elapsedRealtimeMs":200,"level":"INFO","eventType":"STATE_DETECTED","foregroundPackage":"com.yanbo.faketicket","state":"HOME","observationId":"obs-1","decisionId":"none","actionId":"none","payload":{}}
            {"schemaVersion":1,"eventId":"e3","runId":"run-1","taskId":"task-1","sequence":3,"timestampEpochMs":300,"elapsedRealtimeMs":300,"level":"INFO","eventType":"RUN_FINISHED","foregroundPackage":"com.yanbo.faketicket","state":"SUCCESS","observationId":"none","decisionId":"none","actionId":"none","payload":{}}
        """.trimIndent())

        val reader = RunReplayReader()
        val report = reader.read(eventsFile)

        assertEquals("run-1", report.runId)
        assertEquals("task-1", report.taskId)
        assertEquals(3, report.eventCount)
        assertTrue(report.valid)
        assertTrue(report.errors.isEmpty())
        assertEquals(200, report.durationMs)
    }

    @Test
    fun `read detects sequence gaps`() {
        val eventsFile = tempFolder.newFile("events.jsonl")
        eventsFile.writeText("""
            {"schemaVersion":1,"eventId":"e1","runId":"run-1","taskId":"task-1","sequence":1,"timestampEpochMs":100,"elapsedRealtimeMs":100,"level":"INFO","eventType":"RUN_STARTED","foregroundPackage":"com.yanbo.faketicket","state":"INIT","observationId":"none","decisionId":"none","actionId":"none","payload":{}}
            {"schemaVersion":1,"eventId":"e3","runId":"run-1","taskId":"task-1","sequence":3,"timestampEpochMs":300,"elapsedRealtimeMs":300,"level":"INFO","eventType":"RUN_FINISHED","foregroundPackage":"com.yanbo.faketicket","state":"SUCCESS","observationId":"none","decisionId":"none","actionId":"none","payload":{}}
        """.trimIndent())

        val reader = RunReplayReader()
        val report = reader.read(eventsFile)

        assertFalse(report.valid)
        assertTrue(report.errors.isNotEmpty())
    }

    @Test
    fun `read returns error for missing file`() {
        val reader = RunReplayReader()
        val report = reader.read(File("/nonexistent/events.jsonl"))

        assertFalse(report.valid)
        assertTrue(report.errors.isNotEmpty())
        assertEquals(0, report.eventCount)
    }

    @Test
    fun `readEvents returns parsed events`() {
        val eventsFile = tempFolder.newFile("events.jsonl")
        eventsFile.writeText("""
            {"schemaVersion":1,"eventId":"e1","runId":"run-1","taskId":"task-1","sequence":1,"timestampEpochMs":100,"elapsedRealtimeMs":100,"level":"INFO","eventType":"RUN_STARTED","foregroundPackage":"com.yanbo.faketicket","state":"INIT","observationId":"none","decisionId":"none","actionId":"none","payload":{}}
        """.trimIndent())

        val reader = RunReplayReader()
        val events = reader.readEvents(eventsFile)

        assertEquals(1, events.size)
        assertEquals("run-1", events[0].runId)
        assertEquals("RUN_STARTED", events[0].eventType)
    }

    @Test
    fun `validateEvents detects sequence gaps`() {
        val events = listOf(
            ReplayEvent(1, "e1", 1, "run-1", "task-1", 100, 100, "INFO", "RUN_STARTED", "com.yanbo.faketicket", "INIT", "none", "none", "none", emptyMap()),
            ReplayEvent(1, "e3", 3, "run-1", "task-1", 300, 300, "INFO", "RUN_FINISHED", "com.yanbo.faketicket", "SUCCESS", "none", "none", "none", emptyMap())
        )

        val reader = RunReplayReader()
        val errors = reader.validateEvents(events)

        assertTrue(errors.isNotEmpty())
    }

    @Test
    fun `validateEvents passes for valid sequence`() {
        val events = listOf(
            ReplayEvent(1, "e1", 1, "run-1", "task-1", 100, 100, "INFO", "RUN_STARTED", "com.yanbo.faketicket", "INIT", "none", "none", "none", emptyMap()),
            ReplayEvent(1, "e2", 2, "run-1", "task-1", 200, 200, "INFO", "STATE_DETECTED", "com.yanbo.faketicket", "HOME", "obs-1", "none", "none", emptyMap()),
            ReplayEvent(1, "e3", 3, "run-1", "task-1", 300, 300, "INFO", "RUN_FINISHED", "com.yanbo.faketicket", "SUCCESS", "none", "none", "none", emptyMap())
        )

        val reader = RunReplayReader()
        val errors = reader.validateEvents(events)

        assertTrue(errors.isEmpty())
    }
}
