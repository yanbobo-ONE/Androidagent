package com.yanbo.faketicket

import com.yanbo.faketicket.navigation.FakeTicketPage
import com.yanbo.faketicket.navigation.FakeTicketRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class FakeTicketPageContractTest {
    @Test
    fun `FakeTicketPage has exactly 18 values`() {
        assertEquals(18, FakeTicketPage.entries.size)
    }

    @Test
    fun `all routes are unique`() {
        val routes = FakeTicketPage.entries.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
    }

    @Test
    fun `all tags are unique`() {
        val tags = FakeTicketPage.entries.map { it.tag }
        assertEquals(tags.size, tags.toSet().size)
    }

    @Test
    fun `HOME has correct route and tag`() {
        assertEquals("home", FakeTicketPage.HOME.route)
        assertEquals("page_home", FakeTicketPage.HOME.tag)
    }

    @Test
    fun `SEARCH_RESULTS has correct route and tag`() {
        assertEquals("search_results", FakeTicketPage.SEARCH_RESULTS.route)
        assertEquals("page_search_results", FakeTicketPage.SEARCH_RESULTS.tag)
    }

    @Test
    fun `PERFORMANCE_DETAIL has correct route and tag`() {
        assertEquals("performance_detail", FakeTicketPage.PERFORMANCE_DETAIL.route)
        assertEquals("page_performance_detail", FakeTicketPage.PERFORMANCE_DETAIL.tag)
    }

    @Test
    fun `RESERVATION_SELECT has correct route and tag`() {
        assertEquals("reservation_select", FakeTicketPage.RESERVATION_SELECT.route)
        assertEquals("page_reservation_select", FakeTicketPage.RESERVATION_SELECT.tag)
    }

    @Test
    fun `WAIT_SALE has correct route and tag`() {
        assertEquals("wait_sale", FakeTicketPage.WAIT_SALE.route)
        assertEquals("page_wait_sale", FakeTicketPage.WAIT_SALE.tag)
    }

    @Test
    fun `BUY_READY has correct route and tag`() {
        assertEquals("buy_ready", FakeTicketPage.BUY_READY.route)
        assertEquals("page_buy_ready", FakeTicketPage.BUY_READY.tag)
    }

    @Test
    fun `TICKET_SELECT has correct route and tag`() {
        assertEquals("ticket_select", FakeTicketPage.TICKET_SELECT.route)
        assertEquals("page_ticket_select", FakeTicketPage.TICKET_SELECT.tag)
    }

    @Test
    fun `ORDER_CONFIRM has correct route and tag`() {
        assertEquals("order_confirm", FakeTicketPage.ORDER_CONFIRM.route)
        assertEquals("page_order_confirm", FakeTicketPage.ORDER_CONFIRM.tag)
    }

    @Test
    fun `PAYMENT has correct route and tag`() {
        assertEquals("payment", FakeTicketPage.PAYMENT.route)
        assertEquals("page_payment", FakeTicketPage.PAYMENT.tag)
    }

    @Test
    fun `SUCCESS has correct route and tag`() {
        assertEquals("success", FakeTicketPage.SUCCESS.route)
        assertEquals("page_success", FakeTicketPage.SUCCESS.tag)
    }

    @Test
    fun `SOLD_OUT has correct route and tag`() {
        assertEquals("sold_out", FakeTicketPage.SOLD_OUT.route)
        assertEquals("page_sold_out", FakeTicketPage.SOLD_OUT.tag)
    }

    @Test
    fun `NETWORK_ERROR has correct route and tag`() {
        assertEquals("network_error", FakeTicketPage.NETWORK_ERROR.route)
        assertEquals("page_network_error", FakeTicketPage.NETWORK_ERROR.tag)
    }

    @Test
    fun `LOGIN_REQUIRED has correct route and tag`() {
        assertEquals("login_required", FakeTicketPage.LOGIN_REQUIRED.route)
        assertEquals("page_login_required", FakeTicketPage.LOGIN_REQUIRED.tag)
    }

    @Test
    fun `stage 04 fixture pages have stable routes and tags`() {
        assertEquals("queue", FakeTicketPage.QUEUE.route)
        assertEquals("page_queue", FakeTicketPage.QUEUE.tag)
        assertEquals("blocking_dialog", FakeTicketPage.BLOCKING_DIALOG.route)
        assertEquals("page_blocking_dialog", FakeTicketPage.BLOCKING_DIALOG.tag)
        assertEquals("risk_control", FakeTicketPage.RISK_CONTROL.route)
        assertEquals("page_risk_control", FakeTicketPage.RISK_CONTROL.tag)
        assertEquals("captcha", FakeTicketPage.CAPTCHA.route)
        assertEquals("page_captcha", FakeTicketPage.CAPTCHA.tag)
        assertEquals("unknown", FakeTicketPage.UNKNOWN.route)
        assertEquals("page_unknown", FakeTicketPage.UNKNOWN.tag)
    }

    @Test
    fun `FakeTicketRoute constants match page routes`() {
        assertEquals(FakeTicketPage.HOME.route, FakeTicketRoute.HOME)
        assertEquals(FakeTicketPage.SEARCH_RESULTS.route, FakeTicketRoute.SEARCH_RESULTS)
        assertEquals(FakeTicketPage.PERFORMANCE_DETAIL.route, FakeTicketRoute.PERFORMANCE_DETAIL)
        assertEquals(FakeTicketPage.RESERVATION_SELECT.route, FakeTicketRoute.RESERVATION_SELECT)
        assertEquals(FakeTicketPage.WAIT_SALE.route, FakeTicketRoute.WAIT_SALE)
        assertEquals(FakeTicketPage.BUY_READY.route, FakeTicketRoute.BUY_READY)
        assertEquals(FakeTicketPage.TICKET_SELECT.route, FakeTicketRoute.TICKET_SELECT)
        assertEquals(FakeTicketPage.ORDER_CONFIRM.route, FakeTicketRoute.ORDER_CONFIRM)
        assertEquals(FakeTicketPage.PAYMENT.route, FakeTicketRoute.PAYMENT)
        assertEquals(FakeTicketPage.SUCCESS.route, FakeTicketRoute.SUCCESS)
        assertEquals(FakeTicketPage.SOLD_OUT.route, FakeTicketRoute.SOLD_OUT)
        assertEquals(FakeTicketPage.NETWORK_ERROR.route, FakeTicketRoute.NETWORK_ERROR)
        assertEquals(FakeTicketPage.LOGIN_REQUIRED.route, FakeTicketRoute.LOGIN_REQUIRED)
        assertEquals(FakeTicketPage.QUEUE.route, FakeTicketRoute.QUEUE)
        assertEquals(FakeTicketPage.BLOCKING_DIALOG.route, FakeTicketRoute.BLOCKING_DIALOG)
        assertEquals(FakeTicketPage.RISK_CONTROL.route, FakeTicketRoute.RISK_CONTROL)
        assertEquals(FakeTicketPage.CAPTCHA.route, FakeTicketRoute.CAPTCHA)
        assertEquals(FakeTicketPage.UNKNOWN.route, FakeTicketRoute.UNKNOWN)
    }

    @Test
    fun `no two pages share the same route`() {
        val pages = FakeTicketPage.entries
        for (i in pages.indices) {
            for (j in i + 1 until pages.size) {
                assertNotEquals(
                    "Route collision: ${pages[i].name} and ${pages[j].name}",
                    pages[i].route,
                    pages[j].route
                )
            }
        }
    }

    @Test
    fun `no two pages share the same tag`() {
        val pages = FakeTicketPage.entries
        for (i in pages.indices) {
            for (j in i + 1 until pages.size) {
                assertNotEquals(
                    "Tag collision: ${pages[i].name} and ${pages[j].name}",
                    pages[i].tag,
                    pages[j].tag
                )
            }
        }
    }
}
