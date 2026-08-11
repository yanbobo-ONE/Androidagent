package com.yanbo.androidagent.replay

import org.json.JSONObject
import java.io.File

data class ReplayEvent(
    val schemaVersion: Int,
    val eventId: String,
    val sequence: Long,
    val runId: String,
    val taskId: String,
    val timestampEpochMs: Long,
    val elapsedRealtimeMs: Long,
    val level: String,
    val eventType: String,
    val foregroundPackage: String?,
    val state: String?,
    val observationId: String?,
    val decisionId: String?,
    val actionId: String?,
    val data: Map<String, Any?>
)

data class ReplayReport(
    val runId: String,
    val taskId: String,
    val eventCount: Int,
    val valid: Boolean,
    val errors: List<String>,
    val stateSequence: List<String>,
    val actionSequence: List<String>,
    val durationMs: Long
)

class RunReplayReader {
    fun read(eventsFile: File): ReplayReport {
        val errors = mutableListOf<String>()
        val events = mutableListOf<ReplayEvent>()
        var maxSequence = 0L
        var runId = ""
        var taskId = ""

        if (!eventsFile.exists()) {
            return ReplayReport("", "", 0, false, listOf("File not found: ${eventsFile.absolutePath}"), emptyList(), emptyList(), 0)
        }

        eventsFile.readLines()
            .filter { it.isNotBlank() }
            .forEachIndexed { index, line ->
                try {
                    val json = JSONObject(line)
                    val seq = json.getLong("sequence")
                    if (seq <= maxSequence && maxSequence > 0) {
                        errors.add("Sequence gap at line ${index + 1}: expected > $maxSequence, got $seq")
                    } else if (maxSequence > 0 && seq != maxSequence + 1) {
                        errors.add("Sequence gap at line ${index + 1}: expected ${maxSequence + 1}, got $seq")
                    }
                    maxSequence = seq
                    if (runId.isEmpty()) runId = json.optString("runId", "")
                    if (taskId.isEmpty()) taskId = json.optString("taskId", "")
                    events.add(parseEvent(json))
                } catch (e: Exception) {
                    errors.add("Parse error at line ${index + 1}: ${e.message}")
                }
            }

        val stateSequence = events.filter {
            it.eventType == "STATE_DETECTED" || it.eventType == "OBSERVATION_CAPTURED"
        }.map { it.state ?: "UNKNOWN" }

        val actionSequence = events.filter {
            it.eventType == "ACTION_DISPATCHED"
        }.map { it.actionId ?: "none" }

        val durationMs = if (events.size >= 2) {
            (events.last().elapsedRealtimeMs - events.first().elapsedRealtimeMs)
        } else 0L

        return ReplayReport(
            runId = runId,
            taskId = taskId,
            eventCount = events.size,
            valid = errors.isEmpty(),
            errors = errors,
            stateSequence = stateSequence,
            actionSequence = actionSequence,
            durationMs = durationMs
        )
    }

    fun readEvents(eventsFile: File): List<ReplayEvent> {
        if (!eventsFile.exists()) return emptyList()
        return eventsFile.readLines()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                try {
                    parseEvent(JSONObject(line))
                } catch (_: Exception) {
                    null
                }
            }
    }

    fun validateEvents(events: List<ReplayEvent>): List<String> {
        val errors = mutableListOf<String>()
        var maxSeq = 0L
        events.forEach { event ->
            if (event.sequence <= maxSeq && maxSeq > 0) {
                errors.add("Sequence gap: expected > $maxSeq, got ${event.sequence}")
            } else if (maxSeq > 0 && event.sequence != maxSeq + 1) {
                errors.add("Sequence gap: expected ${maxSeq + 1}, got ${event.sequence}")
            }
            maxSeq = event.sequence
            if (event.runId.isEmpty()) errors.add("Empty runId at sequence ${event.sequence}")
            if (event.eventType.isEmpty()) errors.add("Empty eventType at sequence ${event.sequence}")
        }
        return errors
    }

    private fun parseEvent(json: JSONObject): ReplayEvent {
        val payload = if (json.has("payload") && !json.isNull("payload")) json.optJSONObject("payload") else null
        val data = mutableMapOf<String, Any?>()
        if (payload != null) {
            val keys = payload.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                data[key] = payload.opt(key)
            }
        }

        return ReplayEvent(
            schemaVersion = json.optInt("schemaVersion", 1),
            eventId = json.optString("eventId", ""),
            sequence = json.optLong("sequence"),
            runId = json.optString("runId", ""),
            taskId = json.optString("taskId", ""),
            timestampEpochMs = json.optLong("timestampEpochMs", 0),
            elapsedRealtimeMs = json.optLong("elapsedRealtimeMs", 0),
            level = json.optString("level", "INFO"),
            eventType = json.optString("eventType", ""),
            foregroundPackage = if (json.has("foregroundPackage") && !json.isNull("foregroundPackage")) json.optString("foregroundPackage") else null,
            state = if (json.has("state") && !json.isNull("state")) json.optString("state") else null,
            observationId = if (json.has("observationId") && !json.isNull("observationId")) json.optString("observationId") else null,
            decisionId = if (json.has("decisionId") && !json.isNull("decisionId")) json.optString("decisionId") else null,
            actionId = if (json.has("actionId") && !json.isNull("actionId")) json.optString("actionId") else null,
            data = data
        )
    }
}

class ReplayReducer {
    fun reduce(events: List<ReplayEvent>): Map<String, Any> {
        val stateTransitions = events.count { it.eventType == "STATE_DETECTED" }
        val actionsDispatched = events.count { it.eventType == "ACTION_DISPATCHED" }
        val actionOutcomes = events.count { it.eventType == "ACTION_COMPLETED" }
        val recoverySteps = events.count { it.eventType == "RECOVERY_STEP" }
        val finalState = events.lastOrNull()?.state ?: "UNKNOWN"
        val durationMs = (events.lastOrNull()?.elapsedRealtimeMs ?: 0L) - (events.firstOrNull()?.elapsedRealtimeMs ?: 0L)
        val runFinished = events.any { it.eventType == "RUN_FINISHED" }
        val stopRequested = events.any { it.eventType == "STOP_REQUESTED" }

        val stateSequence = events.filter {
            it.eventType == "STATE_DETECTED" || it.eventType == "OBSERVATION_CAPTURED"
        }.map { it.state ?: "UNKNOWN" }

        val actionTypes = events.filter { it.eventType == "ACTION_DISPATCHED" }
            .map { it.data["actionType"]?.toString() ?: "UNKNOWN" }

        return mapOf<String, Any>(
            "totalEvents" to events.size,
            "stateTransitions" to stateTransitions,
            "actionsDispatched" to actionsDispatched,
            "actionOutcomes" to actionOutcomes,
            "recoverySteps" to recoverySteps,
            "finalState" to finalState,
            "durationMs" to durationMs,
            "runFinished" to runFinished,
            "stopRequested" to stopRequested,
            "stateSequence" to stateSequence,
            "actionTypes" to actionTypes
        )
    }

    fun extractStateSequence(events: List<ReplayEvent>): List<String> {
        return events.filter {
            it.eventType == "STATE_DETECTED" || it.eventType == "OBSERVATION_CAPTURED"
        }.map { it.state ?: "UNKNOWN" }
    }

    fun extractActionSequence(events: List<ReplayEvent>): List<Map<String, Any?>> {
        return events.filter { it.eventType == "ACTION_DISPATCHED" }.map { event ->
            mapOf(
                "actionId" to event.actionId,
                "actionType" to event.data["actionType"],
                "targetSemanticId" to event.data["targetSemanticId"],
                "timestamp" to event.timestampEpochMs
            )
        }
    }

    fun extractRecoverySteps(events: List<ReplayEvent>): List<Map<String, Any?>> {
        return events.filter { it.eventType == "RECOVERY_STEP" }.map { event ->
            mapOf(
                "level" to event.data["level"],
                "attempt" to event.data["attempt"],
                "result" to event.data["result"],
                "timestamp" to event.timestampEpochMs
            )
        }
    }
}
