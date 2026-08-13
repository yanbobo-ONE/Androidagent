package com.yanbo.androidagent.logging

import com.yanbo.androidagent.model.AccessibilityNodeSnapshot
import com.yanbo.androidagent.model.Observation
import java.io.File
import java.util.UUID

class FailureSnapshotCollector(
    private val artifactStore: RunArtifactStore,
    private val logger: JsonlEventLogger
) {
    fun captureFailureSnapshot(
        runId: String,
        observation: Observation?,
        screenshotBytes: ByteArray?,
        decision: Map<String, Any?>,
        recoveryCounts: Map<String, Int>,
        deviceInfo: String
    ): String? {
        val observationId = observation?.observationId ?: "obs-${UUID.randomUUID()}"
        val snapshot = mapOf<String, Any?>(
            "schemaVersion" to 1,
            "snapshotId" to UUID.randomUUID().toString(),
            "runId" to runId,
            "observationId" to observationId,
            "capturedAtEpochMs" to System.currentTimeMillis(),
            "capturedAtElapsedRealtimeMs" to android.os.SystemClock.elapsedRealtime()
        )

        val snapshotFile = artifactStore.writeSnapshot(runId, observationId, snapshot)
        if (snapshotFile != null) {
            val sha256 = artifactStore.computeSha256(snapshotFile)
            logger.logArtifactSaved(runId, "snapshot", "snapshots/$observationId.json", sha256, true)
        }

        if (screenshotBytes != null) {
            val frameId = "failure-${UUID.randomUUID()}"
            val screenshotFile = artifactStore.writeScreenshot(runId, frameId, screenshotBytes)
            if (screenshotFile != null) {
                val sha256 = artifactStore.computeSha256(screenshotFile)
                logger.logArtifactSaved(runId, "screenshot", "screenshots/$frameId.webp", sha256, true)
            }
        }

        return observationId
    }

    fun writeFailureManifest(
        runId: String,
        finalState: String,
        reasonCode: String,
        reason: String,
        screenshotRefs: List<String>,
        snapshotRefs: List<String>,
        actionHistory: List<Map<String, Any?>>,
        recoveryCounts: Map<String, Int>,
        deviceInfo: String
    ): File? {
        val manifest = mapOf<String, Any?>(
            "schemaVersion" to 1,
            "runId" to runId,
            "createdAtEpochMs" to System.currentTimeMillis(),
            "createdAtElapsedRealtimeMs" to android.os.SystemClock.elapsedRealtime(),
            "finalState" to finalState,
            "reasonCode" to reasonCode,
            "reason" to reason,
            "screenshotRefs" to screenshotRefs,
            "snapshotRefs" to snapshotRefs,
            "actionHistory" to actionHistory,
            "recoveryCounts" to recoveryCounts,
            "deviceInfo" to deviceInfo
        )
        return artifactStore.writeFailureManifest(runId, manifest)
    }
}
