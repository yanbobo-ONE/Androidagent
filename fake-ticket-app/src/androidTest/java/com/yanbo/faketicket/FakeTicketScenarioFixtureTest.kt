package com.yanbo.faketicket

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yanbo.faketicket.support.ShellTestDevice
import com.yanbo.faketicket.ui.components.FakeTicketTestTags
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FakeTicketScenarioFixtureTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun saleAndQueueFixturesTransitionAndResetDeterministically() {
        launchScenario("WAIT_SALE", FakeTicketTestTags.PAGE_WAIT_SALE, "等待开售")
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_ADVANCE_SALE).performClick()
        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_BUY_READY).assertIsDisplayed()
        resetToHome()

        launchScenario("BUY_READY", FakeTicketTestTags.PAGE_BUY_READY, "可购买")
        resetToHome()

        listOf(
            Triple("QUEUE_SUCCESS", "排队成功", FakeTicketTestTags.PAGE_QUEUE),
            Triple("QUEUE_FAILURE", "排队失败", FakeTicketTestTags.PAGE_QUEUE_FAILED),
            Triple("QUEUE_TIMEOUT", "排队超时", FakeTicketTestTags.PAGE_QUEUE_FAILED),
        ).forEach { (scenario, finalText, finalPageTag) ->
            launchScenario(scenario, FakeTicketTestTags.PAGE_QUEUE, "排队中")
            composeRule.onNodeWithTag(FakeTicketTestTags.TEXT_QUEUE_STATUS).assertIsDisplayed()
            composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_RESOLVE_QUEUE).performClick()
            composeRule.onNodeWithTag(finalPageTag).assertIsDisplayed()
            composeRule.onNodeWithText(finalText).assertIsDisplayed()
            resetToHome()
        }
    }

    @Test
    fun everyStopFixtureHasUniquePageAndControlledReset() {
        listOf(
            Triple("SOLD_OUT", FakeTicketTestTags.PAGE_SOLD_OUT, "已售罄"),
            Triple("NETWORK_ERROR", FakeTicketTestTags.PAGE_NETWORK_ERROR, "网络异常"),
            Triple("LOGIN_REQUIRED", FakeTicketTestTags.PAGE_LOGIN_REQUIRED, "登录已失效"),
            Triple("RISK_CONTROL", FakeTicketTestTags.PAGE_RISK_CONTROL, "触发风控"),
            Triple("CAPTCHA", FakeTicketTestTags.PAGE_CAPTCHA, "需要验证码"),
            Triple("UNKNOWN_PAGE", FakeTicketTestTags.PAGE_UNKNOWN, "未知页面"),
        ).forEach { (scenario, pageTag, text) ->
            launchScenario(scenario, pageTag, text)
            resetToHome()
        }

        launchScenario("BLOCKING_DIALOG", FakeTicketTestTags.PAGE_BLOCKING_DIALOG, "阻断弹窗场景")
        composeRule.onNodeWithTag(FakeTicketTestTags.DIALOG_BLOCKING).assertIsDisplayed()
        composeRule.onNodeWithText("存在阻断弹窗").assertIsDisplayed()
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_DISMISS_DIALOG).performClick()
        check(
            composeRule.onAllNodesWithTag(FakeTicketTestTags.DIALOG_BLOCKING)
                .fetchSemanticsNodes().isEmpty(),
        ) { "Blocking dialog should be dismissed" }
        resetToHome()
    }

    @Test
    fun capturesSelectedStage04Evidence() {
        val screenshots = mutableListOf(
            run {
                launchScenario("QUEUE_TIMEOUT", FakeTicketTestTags.PAGE_QUEUE, "排队中")
                ShellTestDevice.capturePrivatePng(
                    fileName = "01-queue-waiting.png",
                    privateDirectoryName = "stage-v2-04",
                )
            },
        )
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_RESOLVE_QUEUE).performClick()
        composeRule.onNodeWithText("排队超时").assertIsDisplayed()
        screenshots += ShellTestDevice.capturePrivatePng(
            fileName = "02-queue-timeout.png",
            privateDirectoryName = "stage-v2-04",
        )
        resetToHome()

        launchScenario("CAPTCHA", FakeTicketTestTags.PAGE_CAPTCHA, "需要验证码")
        screenshots += ShellTestDevice.capturePrivatePng(
            fileName = "03-captcha-stop.png",
            privateDirectoryName = "stage-v2-04",
        )
        ShellTestDevice.exportEvidence(
            privateScreenshots = screenshots,
            directoryName = "stage-v2-04-selected",
        )
    }

    private fun launchScenario(scenario: String, pageTag: String, text: String) {
        ShellTestDevice.launchFakeTicket(scenario)
        composeRule.onNodeWithTag(pageTag).assertIsDisplayed()
        composeRule.onNodeWithText(text).assertIsDisplayed()
    }

    private fun resetToHome() {
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_RESET_SCENARIO).performClick()
        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_HOME).assertIsDisplayed()
    }
}
