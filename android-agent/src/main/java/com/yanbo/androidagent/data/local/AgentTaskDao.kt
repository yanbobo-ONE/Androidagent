package com.yanbo.androidagent.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AgentTaskDao {
    @Query("SELECT * FROM agent_task WHERE id = 1")
    fun observeTask(): Flow<AgentTaskEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTask(entity: AgentTaskEntity)
}
