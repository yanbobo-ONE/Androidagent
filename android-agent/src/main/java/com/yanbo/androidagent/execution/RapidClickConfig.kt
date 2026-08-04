package com.yanbo.androidagent.execution

data class RapidClickConfig(
    val minIntervalMs: Long = 200,
    val maxClickCount: Int = 50,
    val maxDurationMs: Long = 10_000,
    val taskTimeoutMs: Long = 120_000,
    val targetFreshnessMs: Long = 500
) {
    init {
        require(minIntervalMs >= 100) { "minIntervalMs must be >= 100" }
        require(maxClickCount in 1..100) { "maxClickCount must be in 1..100" }
        require(maxDurationMs in 1_000..15_000) { "maxDurationMs must be in 1000..15000" }
        require(taskTimeoutMs in 30_000..300_000) { "taskTimeoutMs must be in 30000..300000" }
        require(targetFreshnessMs in 100..1_000) { "targetFreshnessMs must be in 100..1000" }
    }
}

enum class RapidClickStopReason {
    USER_STOP,
    APP_FOCUS_LOST,
    STATE_CHANGED,
    TARGET_DISAPPEARED,
    TARGET_STALE,
    MAX_COUNT,
    MAX_DURATION,
    TASK_TIMEOUT,
    ACTION_REJECTED,
    COMPLETED
}

data class RapidClickResult(
    val taskId: String,
    val targetId: String?,
    val startedAtMs: Long,
    val endedAtMs: Long,
    val requestedClicks: Int,
    val successfulClicks: Int,
    val stopReason: RapidClickStopReason
)
