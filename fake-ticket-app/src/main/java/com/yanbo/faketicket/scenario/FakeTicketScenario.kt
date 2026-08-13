package com.yanbo.faketicket.scenario

import com.yanbo.faketicket.BuildConfig

enum class FakeTicketScenario {
    NORMAL,
    WAIT_SALE,
    BUY_READY,
    QUEUE_SUCCESS,
    QUEUE_FAILURE,
    QUEUE_TIMEOUT,
    SOLD_OUT,
    NETWORK_ERROR,
    BLOCKING_DIALOG,
    LOGIN_REQUIRED,
    RISK_CONTROL,
    CAPTCHA,
    UNKNOWN_PAGE
}

enum class QueueState {
    IDLE,
    WAITING,
    SUCCESS,
    FAILURE,
    TIMEOUT,
}

enum class QueueFixtureResult(val finalState: QueueState) {
    SUCCESS(QueueState.SUCCESS),
    FAILURE(QueueState.FAILURE),
    TIMEOUT(QueueState.TIMEOUT),
}

data class ScenarioState(
    val scenario: FakeTicketScenario = FakeTicketScenario.NORMAL,
    val dialogVisible: Boolean = false,
    val dialogMessage: String? = null,
    val queueState: QueueState = QueueState.IDLE,
    val pendingQueueResult: QueueFixtureResult? = null,
)

class ScenarioInjectionPolicy(private val allowInjection: Boolean) {
    fun parse(rawScenario: String?): FakeTicketScenario? {
        if (!allowInjection || rawScenario == null) return null
        return FakeTicketScenario.entries.singleOrNull {
            it.name.equals(rawScenario.trim(), ignoreCase = true)
        }
    }
}

object ScenarioBuildPolicy {
    val allowInjection: Boolean
        get() = BuildConfig.DEBUG
}
