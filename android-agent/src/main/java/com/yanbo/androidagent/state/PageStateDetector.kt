package com.yanbo.androidagent.state

import com.yanbo.androidagent.model.AgentState
import com.yanbo.androidagent.model.Observation

data class StateDetection(
    val state: AgentState,
    val confidence: Float,
    val evidence: List<String>
)

interface PageStateDetector {
    fun detect(observation: Observation): StateDetection
}

class FakeTicketPageStateDetector : PageStateDetector {
    override fun detect(observation: Observation): StateDetection {
        if (observation.foregroundPackage != "com.yanbo.faketicket") {
            return StateDetection(AgentState.UNKNOWN, 0f, listOf("包名不匹配: ${observation.foregroundPackage}"))
        }

        val evidence = mutableListOf<String>()

        for (node in observation.accessibilityNodes) {
            when (node.viewIdResourceName) {
                "fake_ticket_app_root" -> evidence.add("root")
                "page_home" -> return StateDetection(AgentState.HOME, 1f, evidence + "page_home")
                "page_search" -> return StateDetection(AgentState.SEARCH, 1f, evidence + "page_search")
                "page_search_results" -> return StateDetection(AgentState.SEARCH_RESULTS, 1f, evidence + "page_search_results")
                "page_detail" -> return StateDetection(AgentState.DETAIL, 1f, evidence + "page_detail")
                "page_wait_sale" -> return StateDetection(AgentState.WAIT_SALE, 1f, evidence + "page_wait_sale")
                "page_buy_ready" -> return StateDetection(AgentState.BUY_READY, 1f, evidence + "page_buy_ready")
                "page_ticket_select" -> return StateDetection(AgentState.TICKET_SELECT, 1f, evidence + "page_ticket_select")
                "page_order_confirm" -> return StateDetection(AgentState.ORDER_CONFIRM, 1f, evidence + "page_order_confirm")
                "page_payment" -> return StateDetection(AgentState.PAYMENT, 1f, evidence + "page_payment")
                "page_success" -> return StateDetection(AgentState.SUCCESS, 1f, evidence + "page_success")
                "page_sold_out" -> return StateDetection(AgentState.SOLD_OUT, 1f, evidence + "page_sold_out")
                "page_network_error" -> return StateDetection(AgentState.NETWORK_ERROR, 1f, evidence + "page_network_error")
                "page_login_required" -> return StateDetection(AgentState.LOGIN_REQUIRED, 1f, evidence + "page_login_required")
            }
        }

        return StateDetection(AgentState.UNKNOWN, 0f, listOf("未找到匹配的页面标识"))
    }
}
