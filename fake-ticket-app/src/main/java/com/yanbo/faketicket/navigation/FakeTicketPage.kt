package com.yanbo.faketicket.navigation

enum class FakeTicketPage(val route: String, val tag: String) {
    HOME("home", "page_home"),
    SEARCH_RESULTS("search_results", "page_search_results"),
    PERFORMANCE_DETAIL("performance_detail", "page_performance_detail"),
    RESERVATION_SELECT("reservation_select", "page_reservation_select"),
    WAIT_SALE("wait_sale", "page_wait_sale"),
    BUY_READY("buy_ready", "page_buy_ready"),
    TICKET_SELECT("ticket_select", "page_ticket_select"),
    ORDER_CONFIRM("order_confirm", "page_order_confirm"),
    PAYMENT("payment", "page_payment"),
    SUCCESS("success", "page_success"),
    SOLD_OUT("sold_out", "page_sold_out"),
    NETWORK_ERROR("network_error", "page_network_error"),
    LOGIN_REQUIRED("login_required", "page_login_required"),
    QUEUE("queue", "page_queue"),
    BLOCKING_DIALOG("blocking_dialog", "page_blocking_dialog"),
    RISK_CONTROL("risk_control", "page_risk_control"),
    CAPTCHA("captcha", "page_captcha"),
    UNKNOWN("unknown", "page_unknown");
}
