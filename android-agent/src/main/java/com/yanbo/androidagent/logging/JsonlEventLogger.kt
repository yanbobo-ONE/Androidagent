package com.yanbo.androidagent.logging

import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.Observation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicLong

class JsonlEventLogger(
    private val baseDir: File,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {
    private val sequence = AtomicLong(0)
    private val writeMutex = Mutex()
    private val logFile = File(baseDir, "events.jsonl")
    private val tempFile = File(baseDir, "events.jsonl.tmp")
    private var writeJob: Job? = null
    private var closed = false

    init {
        baseDir.mkdirs()
        if (logFile.exists()) {
            logFile.readLines().filter { it.isNotBlank() }.forEach { line ->
                try {
                    val seqMatch = "\"sequence\":(\\d+)".toRegex().find(line)
                    val seq = seqMatch?.groupValues?.get(1)?.toLong() ?: 0L
                    if (seq > sequence.get()) sequence.set(seq)
                } catch (_: Exception) {}
            }
        }
    }

    fun logEvent(
        eventType: String,
        observation: Observation? = null,
        runId: String? = null,
        taskId: String? = null,
        level: String = "INFO",
        data: Map<String, Any?> = emptyMap()
    ) {
        if (closed) return
        val event = mapOf<String, Any?>(
            "schemaVersion" to 1,
            "eventId" to java.util.UUID.randomUUID().toString(),
            "runId" to (runId ?: observation?.runId ?: "none"),
            "taskId" to (taskId ?: "none"),
            "sequence" to sequence.incrementAndGet(),
            "timestampEpochMs" to System.currentTimeMillis(),
            "elapsedRealtimeMs" to android.os.SystemClock.elapsedRealtime(),
            "level" to level,
            "eventType" to eventType,
            "foregroundPackage" to (observation?.foregroundPackage ?: "none"),
            "state" to (observation?.detectedState?.name ?: AgentState.UNKNOWN.name),
            "observationId" to (observation?.observationId ?: "none"),
            "decisionId" to (data["decisionId"] ?: "none"),
            "actionId" to (data["actionId"] ?: "none"),
            "payload" to data
        )
        writeAsync(toJsonString(event))
    }

    fun logRunStarted(runId: String, taskId: String, ruleVersion: String, appVersion: String, deviceSummary: String) {
        logEvent(
            eventType = "RUN_STARTED",
            runId = runId,
            taskId = taskId,
            data = mapOf(
                "ruleVersion" to ruleVersion,
                "appVersion" to appVersion,
                "deviceSummary" to deviceSummary
            )
        )
    }

    fun logObservation(observation: Observation, nodeCount: Int, frameId: String?, ocrBlockCount: Int) {
        logEvent(
            eventType = "OBSERVATION_CAPTURED",
            observation = observation,
            data = mapOf(
                "source" to "ACCESSIBILITY",
                "nodeCount" to nodeCount,
                "frameId" to (frameId ?: "none"),
                "ocrBlockCount" to ocrBlockCount,
                "freshnessMs" to (android.os.SystemClock.elapsedRealtime() - observation.capturedAtElapsedRealtimeMs)
            )
        )
    }

    fun logStateDetected(observation: Observation, previousState: AgentState, confidence: Float, evidence: List<String>) {
        logEvent(
            eventType = "STATE_DETECTED",
            observation = observation,
            data = mapOf(
                "previousState" to previousState.name,
                "newState" to observation.detectedState.name,
                "confidence" to confidence,
                "evidenceCodes" to evidence
            )
        )
    }

    fun logDecision(observation: Observation, decisionId: String, providerId: String, reasonCode: String, actionType: String?) {
        logEvent(
            eventType = "DECISION_CREATED",
            observation = observation,
            data = mapOf(
                "decisionId" to decisionId,
                "providerId" to providerId,
                "reasonCode" to reasonCode,
                "candidateActionType" to (actionType ?: "none")
            )
        )
    }

    fun logActionValidated(observation: Observation, actionId: String, accepted: Boolean, reasonCode: String) {
        logEvent(
            eventType = "ACTION_VALIDATED",
            observation = observation,
            data = mapOf(
                "actionId" to actionId,
                "result" to if (accepted) "ACCEPTED" else "REJECTED",
                "reasonCode" to reasonCode
            )
        )
    }

    fun logActionDispatched(observation: Observation, actionId: String, actionType: String, targetSemanticId: String?) {
        logEvent(
            eventType = "ACTION_DISPATCHED",
            observation = observation,
            data = mapOf(
                "actionId" to actionId,
                "actionType" to actionType,
                "targetSemanticId" to (targetSemanticId ?: "none")
            )
        )
    }

    fun logActionCompleted(observation: Observation, actionId: String, outcome: String, durationMs: Long, systemResult: String) {
        logEvent(
            eventType = "ACTION_COMPLETED",
            observation = observation,
            data = mapOf(
                "actionId" to actionId,
                "outcome" to outcome,
                "durationMs" to durationMs,
                "systemResult" to systemResult
            )
        )
    }

    fun logRecoveryStep(observation: Observation?, runId: String, level: String, attempt: Int, result: String) {
        logEvent(
            eventType = "RECOVERY_STEP",
            observation = observation,
            runId = runId,
            data = mapOf(
                "level" to level,
                "attempt" to attempt,
                "result" to result
            )
        )
    }

    fun logArtifactSaved(runId: String, artifactType: String, relativePath: String, sha256: String?, desensitized: Boolean) {
        logEvent(
            eventType = "ARTIFACT_SAVED",
            runId = runId,
            data = mapOf(
                "artifactType" to artifactType,
                "relativePath" to relativePath,
                "sha256" to (sha256 ?: "none"),
                "desensitized" to desensitized
            )
        )
    }

    fun logStopRequested(runId: String, source: String) {
        logEvent(
            eventType = "STOP_REQUESTED",
            runId = runId,
            data = mapOf(
                "source" to source,
                "requestTimeMs" to android.os.SystemClock.elapsedRealtime()
            )
        )
    }

    fun logRunFinished(runId: String, finalState: String, result: String, totalDurationMs: Long, metrics: Map<String, Any?>) {
        logEvent(
            eventType = "RUN_FINISHED",
            runId = runId,
            data = mapOf(
                "finalState" to finalState,
                "result" to result,
                "totalDurationMs" to totalDurationMs,
                "metrics" to metrics
            )
        )
    }

    fun logRapidClickStopped(runId: String, reason: String, clickCount: Int, durationMs: Long) {
        logEvent(
            eventType = "RAPID_CLICK_STOPPED",
            runId = runId,
            data = mapOf(
                "reason" to reason,
                "clickCount" to clickCount,
                "durationMs" to durationMs
            )
        )
    }

    private fun writeAsync(line: String) {
        try {
            if (!baseDir.exists()) baseDir.mkdirs()
            logFile.appendText(line + "\n")
        } catch (_: Exception) {
        }
    }

    fun close() {
        closed = true
    }

    fun getEventCount(): Long = sequence.get()

    fun getLogFile(): File = logFile

    companion object {
        fun sha256(content: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val hash = digest.digest(content.toByteArray())
            return hash.joinToString("") { "%02x".format(it) }
        }

        fun sha256File(file: File): String? {
            return try {
                val digest = MessageDigest.getInstance("SHA-256")
                file.inputStream().use { input ->
                    val buffer = ByteArray(8192)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        digest.update(buffer, 0, read)
                    }
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            } catch (_: Exception) {
                null
            }
        }

        fun toJsonString(data: Map<String, Any?>): String {
            val sb = StringBuilder("{")
            var first = true
            for ((key, value) in data) {
                if (!first) sb.append(",")
                first = false
                sb.append("\"$key\":")
                sb.append(toJsonValue(value))
            }
            sb.append("}")
            return sb.toString()
        }

        private fun toJsonValue(value: Any?): String {
            return when (value) {
                null -> "null"
                is String -> "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""
                is Number -> value.toString()
                is Boolean -> value.toString()
                is Map<*, *> -> toJsonString(value as Map<String, Any?>)
                is List<*> -> "[${value.joinToString(",") { toJsonValue(it) }}]"
                else -> "\"$value\""
            }
        }
    }
}
