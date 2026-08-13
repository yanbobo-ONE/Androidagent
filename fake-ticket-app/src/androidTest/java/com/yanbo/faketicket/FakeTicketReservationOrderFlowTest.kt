package com.yanbo.faketicket

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yanbo.faketicket.support.ShellTestDevice
import com.yanbo.faketicket.ui.components.FakeTicketTestTags
import com.yanbo.faketicket.ui.discovery.DiscoveryContent
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FakeTicketReservationOrderFlowTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Before
    fun launch() = ShellTestDevice.launchFakeTicket()

    @Test
    fun exactReservationCreatesSummaryAndStopsWithoutPaymentAction() {
        openReservationSelect()

        listOf(
            "12月18日 周五 19:30",
            "12月19日 周六 19:30",
            "12月20日 周日 19:30",
        ).forEach { composeRule.onNodeWithText(it).assertExists() }
        listOf(580, 780, 980, 1280, 1680, 1980, 2380).forEach { price ->
            composeRule.onNodeWithTag(FakeTicketTestTags.LIST_RESERVATION_OPTIONS)
                .performScrollToNode(hasTestTag(FakeTicketTestTags.tier("tier-$price")))
            composeRule.onNodeWithText("¥$price").assertExists()
        }

        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_CONFIRM_RESERVATION)
            .assertIsNotEnabled()
        composeRule.onNodeWithTag(FakeTicketTestTags.LIST_RESERVATION_OPTIONS)
            .performScrollToNode(hasTestTag(FakeTicketTestTags.SESSION_2026_12_19_1930))
        composeRule.onNodeWithTag(FakeTicketTestTags.SESSION_2026_12_19_1930).performClick()
        composeRule.onNodeWithTag(FakeTicketTestTags.LIST_RESERVATION_OPTIONS)
            .performScrollToNode(hasTestTag(FakeTicketTestTags.TIER_980))
        composeRule.onNodeWithTag(FakeTicketTestTags.TIER_980).performClick()
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_CONFIRM_RESERVATION)
            .assertIsNotEnabled()
        composeRule.onNodeWithTag(FakeTicketTestTags.LIST_RESERVATION_OPTIONS)
            .performScrollToNode(hasTestTag(FakeTicketTestTags.ATTENDEE_FIXTURE_A))
        composeRule.onNodeWithTag(FakeTicketTestTags.ATTENDEE_FIXTURE_A).performClick()
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_CONFIRM_RESERVATION)
            .assertIsEnabled()
        val screenshots = mutableListOf(
            ShellTestDevice.capturePrivatePng(
                fileName = "01-reservation-selected.png",
                privateDirectoryName = "stage-v2-03",
            ),
        )
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_CONFIRM_RESERVATION)
            .performClick()

        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_ORDER_CONFIRM).assertIsDisplayed()
        composeRule.onNodeWithText("12月19日 周六 19:30").assertExists()
        composeRule.onNodeWithText("票款 ¥980").assertExists()
        composeRule.onNodeWithText("服务费 ¥10").assertExists()
        composeRule.onNodeWithText("合计 ¥990").assertExists()
        composeRule.onNodeWithText("观演人 A").assertExists()
        screenshots += ShellTestDevice.capturePrivatePng(
            fileName = "02-order-summary.png",
            privateDirectoryName = "stage-v2-03",
        )
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_SUBMIT_ORDER).performClick()

        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_PAYMENT).assertIsDisplayed()
        composeRule.onNodeWithText("支付请由用户本人处理").assertIsDisplayed()
        composeRule.onAllNodesWithTag(FakeTicketTestTags.ACTION_PAY).assertCountEquals(0)
        screenshots += ShellTestDevice.capturePrivatePng(
            fileName = "03-payment-stop.png",
            privateDirectoryName = "stage-v2-03",
        )
        ShellTestDevice.exportEvidence(screenshots, directoryName = "stage-v2-03-selected")
    }

    private fun openReservationSelect() {
        composeRule.onNodeWithTag(FakeTicketTestTags.INPUT_HOME_SEARCH)
            .performTextInput(DiscoveryContent.performanceTitle)
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_HOME_SEARCH).performClick()
        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_SEARCH_RESULTS).assertIsDisplayed()
        ShellTestDevice.waitForKeyboardHidden()
        composeRule.onNode(
            hasTestTag(FakeTicketTestTags.CARD_TARGET_PERFORMANCE) and
                hasAnyDescendant(hasTestTag(FakeTicketTestTags.CITY_SANYA)),
        ).assertExists()
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_CITY_RESERVE).performClick()
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_RESERVE_OR_BUY).performClick()
        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_RESERVATION_SELECT).assertIsDisplayed()
    }
}
