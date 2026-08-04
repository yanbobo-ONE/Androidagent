package com.yanbo.androidagent.data.local

import androidx.room.*

@Database(
    entities = [
        AgentTaskEntity::class,
        TaskRunEntity::class,
        RunArtifactEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AgentDatabaseV2 : RoomDatabase() {
    abstract fun taskDao(): AgentTaskDao
    abstract fun taskRunDao(): TaskRunDao
    abstract fun runArtifactDao(): RunArtifactDao

    companion object {
        const val DATABASE_NAME = "agent_database"
    }
}

@Entity(tableName = "agent_task")
data class AgentTaskEntity(
    @PrimaryKey val id: Int = 1,
    val targetPackage: String,
    val query: String,
    val concertId: String,
    val ticketTierId: String,
    val quantity: Int,
    val rapidClickIntervalMs: Int,
    val maxRapidClicks: Int,
    val maxRapidClickDurationMs: Int,
    val taskTimeoutMs: Int
)

@Dao
interface AgentTaskDao {
    @Query("SELECT * FROM agent_task WHERE id = 1")
    suspend fun getTask(): AgentTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AgentTaskEntity)

    @Query("DELETE FROM agent_task")
    suspend fun deleteAll()
}
