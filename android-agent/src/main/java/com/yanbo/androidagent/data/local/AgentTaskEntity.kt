package com.yanbo.androidagent.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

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
