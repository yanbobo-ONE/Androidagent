package com.yanbo.faketicket.scenario

enum class FakeTicketScenario {
    NORMAL,
    SOLD_OUT,
    NETWORK_ERROR,
    LOGIN_REQUIRED,
    UNKNOWN_PAGE
}

data class ScenarioState(
    val scenario: FakeTicketScenario = FakeTicketScenario.NORMAL,
    val dialogVisible: Boolean = false
)
