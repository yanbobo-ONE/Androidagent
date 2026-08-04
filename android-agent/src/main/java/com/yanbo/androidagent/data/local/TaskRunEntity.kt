package com.yanbo.androidagent.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "task_run")
data class TaskRunEntity(
    @PrimaryKey val runId: String,
    val taskId: String,
    val startedAtEpochMs: Long,
    val finishedAtEpochMs: Long? = null,
    val status: String,
    val finalState: String? = null,
    val deviceSummary: String? = null,
    val clickCount: Int = 0,
    val successCount: Int = 0,
    val failureCount: Int = 0,
    val durationMs: Long = 0
)

@Entity(tableName = "run_artifact")
data class RunArtifactEntity(
    @PrimaryKey val artifactId: String,
    val runId: String,
    val type: String,
    val relativePath: String,
    val sha256: String? = null,
    val createdAtEpochMs: Long,
    val retentionExpiresAtEpochMs: Long? = null
)
