package com.yanbo.androidagent.domain.config

data class AgentTaskConfig(
    val targetPackage: String = "com.yanbo.faketicket",
    val query: String = "周杰伦",
    val concertId: String = "jay-2026-shanghai",
    val ticketTierId: String = "tier-580",
    val quantity: Int = 1,
    val rapidClickIntervalMs: Int = 200,
    val maxRapidClicks: Int = 50,
    val maxRapidClickDurationMs: Int = 10000,
    val taskTimeoutMs: Int = 120000
)

sealed interface ConfigValidationResult {
    data object Valid : ConfigValidationResult
    data class Invalid(val errors: Map<String, String>) : ConfigValidationResult
}

object TaskConfigValidator {
    fun validate(config: AgentTaskConfig): ConfigValidationResult {
        val errors = mutableMapOf<String, String>()

        if (config.targetPackage != "com.yanbo.faketicket") {
            errors["targetPackage"] = "目标包名必须为 com.yanbo.faketicket"
        }

        if (config.query.trim().isEmpty()) {
            errors["query"] = "查询词不能为空"
        }

        if (config.concertId.trim().isEmpty()) {
            errors["concertId"] = "演唱会 ID 不能为空"
        }

        if (config.ticketTierId !in listOf("tier-580", "tier-880")) {
            errors["ticketTierId"] = "票档必须为 tier-580 或 tier-880"
        }

        if (config.quantity !in 1..2) {
            errors["quantity"] = "数量必须为 1 或 2"
        }

        if (config.rapidClickIntervalMs < 100 || config.rapidClickIntervalMs > 1000) {
            errors["rapidClickIntervalMs"] = "点击间隔必须在 100-1000 ms 之间"
        }

        if (config.maxRapidClicks < 1 || config.maxRapidClicks > 100) {
            errors["maxRapidClicks"] = "最大点击次数必须在 1-100 之间"
        }

        if (config.maxRapidClickDurationMs < 1000 || config.maxRapidClickDurationMs > 15000) {
            errors["maxRapidClickDurationMs"] = "最大点击持续时间必须在 1000-15000 ms 之间"
        }

        if (config.taskTimeoutMs < 30000 || config.taskTimeoutMs > 300000) {
            errors["taskTimeoutMs"] = "任务超时必须在 30000-300000 ms 之间"
        }

        return if (errors.isEmpty()) ConfigValidationResult.Valid else ConfigValidationResult.Invalid(errors)
    }
}
