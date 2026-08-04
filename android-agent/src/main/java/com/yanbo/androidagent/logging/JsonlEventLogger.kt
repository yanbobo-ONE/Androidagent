package com.yanbo.androidagent.logging

import com.yanbo.androidagent.model.Observation
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicLong

class JsonlEventLogger(private val baseDir: File) {
    private val sequence = AtomicLong(0)
    private val logFile = File(baseDir, "events.jsonl")

    fun logEvent(eventType: String, observation: Observation?, data: Map<String, Any?> = emptyMap()) {
        val event = JSONObject().apply {
            put("schemaVersion", 1)
            put("eventId", java.util.UUID.randomUUID().toString())
            put("runId", observation?.runId ?: "none")
            put("sequence", sequence.incrementAndGet())
            put("timestampEpochMs", System.currentTimeMillis())
            put("elapsedRealtimeMs", android.os.SystemClock.elapsedRealtime())
            put("eventType", eventType)
            put("foregroundPackage", observation?.foregroundPackage ?: "none")
            put("state", observation?.detectedState?.name ?: "UNKNOWN")
            put("observationId", observation?.observationId ?: "none")
            put("payload", JSONObject(data))
        }
        logFile.appendText(event.toString() + "\n")
    }

    fun close() {
        // No resources to close for file append mode
    }
}
