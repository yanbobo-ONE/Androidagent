package com.yanbo.androidagent.data.local

import androidx.room.*

@Dao
interface TaskRunDao {
    @Query("SELECT * FROM task_run WHERE runId = :runId")
    suspend fun getByRunId(runId: String): TaskRunEntity?

    @Query("SELECT * FROM task_run WHERE startedAtEpochMs >= :since ORDER BY startedAtEpochMs DESC")
    suspend fun getRecent(since: Long): List<TaskRunEntity>

    @Query("SELECT * FROM task_run WHERE status = :status ORDER BY startedAtEpochMs DESC")
    suspend fun getByStatus(status: String): List<TaskRunEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TaskRunEntity)

    @Update
    suspend fun update(entity: TaskRunEntity)

    @Query("DELETE FROM task_run WHERE startedAtEpochMs < :before")
    suspend fun deleteOlderThan(before: Long)
}

@Dao
interface RunArtifactDao {
    @Query("SELECT * FROM run_artifact WHERE runId = :runId")
    suspend fun getByRunId(runId: String): List<RunArtifactEntity>

    @Query("SELECT * FROM run_artifact WHERE artifactId = :artifactId")
    suspend fun getById(artifactId: String): RunArtifactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RunArtifactEntity)

    @Query("DELETE FROM run_artifact WHERE runId = :runId")
    suspend fun deleteByRunId(runId: String)

    @Query("DELETE FROM run_artifact WHERE retentionExpiresAtEpochMs < :now")
    suspend fun deleteExpired(now: Long)
}
