package com.yanbo.faketicket.navigation

import android.net.Uri

object FakeTicketRoute {
    const val HOME = "home"
    const val SEARCH_RESULTS = "search_results"
    const val PERFORMANCE_DETAIL = "performance_detail"
    const val RESERVATION_SELECT = "reservation_select"
    const val WAIT_SALE = "wait_sale"
    const val BUY_READY = "buy_ready"
    const val TICKET_SELECT = "ticket_select"
    const val ORDER_CONFIRM = "order_confirm"
    const val PAYMENT = "payment"
    const val SUCCESS = "success"
    const val SOLD_OUT = "sold_out"
    const val NETWORK_ERROR = "network_error"
    const val LOGIN_REQUIRED = "login_required"
    const val QUEUE = "queue"
    const val BLOCKING_DIALOG = "blocking_dialog"
    const val RISK_CONTROL = "risk_control"
    const val CAPTCHA = "captcha"
    const val UNKNOWN = "unknown"
    const val SEARCH_QUERY = "query"
    const val SEARCH_RESULTS_PATTERN = "$SEARCH_RESULTS?$SEARCH_QUERY={$SEARCH_QUERY}"

    fun searchResults(query: String): String =
        "$SEARCH_RESULTS?$SEARCH_QUERY=${Uri.encode(query)}"
}
