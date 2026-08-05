package com.yanbo.androidagent.replay

import org.json.JSONObject
import java.io.File

data class ReplayEvent(
    val schemaVersion: Int,
    val sequence: Long,
    val runId: String,
    val timestampEpochMs: Long,
    val elapsedRealtimeMs: Long,
    val eventType: String,
    val foregroundPackage: String?,
    val state: String?,
    val data: Map<String, Any?>
)

data class ReplayReport(
    val runId: String,
    val eventCount: Int,
    val valid: Boolean,
    val errors: List<String>
)

class RunReplayReader {
    fun read(eventsFile: File): ReplayReport {
        val errors = mutableListOf<String>()
        val events = mutableListOf<ReplayEvent>()
        var maxSequence = 0L

        if (!eventsFile.exists()) {
            return ReplayReport("", 0, false, listOf("File not found: ${eventsFile.absolutePath}"))
        }

        eventsFile.readLines()
            .filter { it.isNotBlank() }
            .forEachIndexed { index, line ->
                try {
                    val json = JSONObject(line)
                    val seq = json.getLong("sequence")
                    if (seq <= maxSequence) {
                        errors.add("Sequence gap at line ${index + 1}: expected > $maxSequence, got $seq")
                    }
                    maxSequence = seq
                    events.add(parseEvent(json))
                } catch (e: Exception) {
                    errors.add("Parse error at line ${index + 1}: ${e.message}")
                }
            }

        return ReplayReport(
            runId = events.firstOrNull()?.runId ?: "",
            eventCount = events.size,
            valid = errors.isEmpty(),
            errors = errors
        )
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
            sequence = json.optLong("sequence"),
            runId = json.optString("runId", ""),
            timestampEpochMs = json.optLong("timestampEpochMs", 0),
            elapsedRealtimeMs = json.optLong("elapsedRealtimeMs", 0),
            eventType = json.optString("eventType", ""),
            foregroundPackage = if (json.has("foregroundPackage") && !json.isNull("foregroundPackage")) json.optString("foregroundPackage") else null,
            state = if (json.has("state") && !json.isNull("state")) json.optString("state") else null,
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

        return mapOf<String, Any>(
            "totalEvents" to events.size,
            "stateTransitions" to stateTransitions,
            "actionsDispatched" to actionsDispatched,
            "actionOutcomes" to actionOutcomes,
            "recoverySteps" to recoverySteps,
            "finalState" to finalState,
            "durationMs" to durationMs
        )
    }
}
