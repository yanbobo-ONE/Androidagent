package com.yanbo.androidagent.data.repository

import com.yanbo.androidagent.data.local.AgentTaskDao
import com.yanbo.androidagent.data.local.AgentTaskEntity
import com.yanbo.androidagent.domain.config.AgentTaskConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface TaskConfigRepository {
    fun observeConfig(): Flow<AgentTaskConfig?>
    suspend fun saveConfig(config: AgentTaskConfig)
}

class RoomTaskConfigRepository(
    private val dao: AgentTaskDao
) : TaskConfigRepository {
    override fun observeConfig(): Flow<AgentTaskConfig?> =
        kotlinx.coroutines.flow.flow {
            emit(dao.getTask()?.toConfig())
        }

    override suspend fun saveConfig(config: AgentTaskConfig) {
        dao.insert(config.toEntity())
    }

    private fun AgentTaskEntity.toConfig() = AgentTaskConfig(
        targetPackage = targetPackage,
        query = query,
        concertId = concertId,
        ticketTierId = ticketTierId,
        quantity = quantity,
        rapidClickIntervalMs = rapidClickIntervalMs,
        maxRapidClicks = maxRapidClicks,
        maxRapidClickDurationMs = maxRapidClickDurationMs,
        taskTimeoutMs = taskTimeoutMs
    )

    private fun AgentTaskConfig.toEntity() = AgentTaskEntity(
        targetPackage = targetPackage,
        query = query,
        concertId = concertId,
        ticketTierId = ticketTierId,
        quantity = quantity,
        rapidClickIntervalMs = rapidClickIntervalMs,
        maxRapidClicks = maxRapidClicks,
        maxRapidClickDurationMs = maxRapidClickDurationMs,
        taskTimeoutMs = taskTimeoutMs
    )
}
