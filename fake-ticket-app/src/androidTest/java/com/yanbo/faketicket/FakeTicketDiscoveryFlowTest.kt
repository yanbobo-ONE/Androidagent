package com.yanbo.faketicket

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
class FakeTicketDiscoveryFlowTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Before
    fun launch() = ShellTestDevice.launchFakeTicket()

    @Test
    fun userCanReachSanyaReservationFromHome() {
        openReservationSelect()

        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_RESERVATION_SELECT).assertIsDisplayed()
    }

    @Test
    fun incompleteTitleDoesNotExposeTheTargetCardOrSanyaAction() {
        composeRule.onNodeWithTag(FakeTicketTestTags.INPUT_HOME_SEARCH)
            .performTextInput("周杰伦")
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_HOME_SEARCH).performClick()

        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_SEARCH_RESULTS).assertIsDisplayed()
        composeRule.onAllNodesWithTag(FakeTicketTestTags.CARD_TARGET_PERFORMANCE)
            .assertCountEquals(0)
        composeRule.onAllNodesWithTag(FakeTicketTestTags.ACTION_CITY_RESERVE)
            .assertCountEquals(0)
    }

    @Test
    fun SanyaIsNotExposedOutsideTheTargetPerformanceCard() {
        openSearchResults()

        composeRule.onAllNodesWithTag(FakeTicketTestTags.CITY_SANYA).assertCountEquals(1)
        composeRule.onNode(
            hasTestTag(FakeTicketTestTags.CARD_TARGET_PERFORMANCE) and
                hasAnyDescendant(hasTestTag(FakeTicketTestTags.ACTION_CITY_RESERVE)),
        ).assertExists()
    }

    @Test
    fun systemBackReturnsReservationToDetailThenResultsThenHome() {
        openReservationSelect()

        ShellTestDevice.run("input keyevent KEYCODE_BACK")
        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_PERFORMANCE_DETAIL).assertIsDisplayed()
        ShellTestDevice.run("input keyevent KEYCODE_BACK")
        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_SEARCH_RESULTS).assertIsDisplayed()
        ShellTestDevice.run("input keyevent KEYCODE_BACK")
        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_HOME).assertIsDisplayed()
    }

    @Test
    fun searchResultsSurviveLandscapeRotation() {
        val originalAuto = ShellTestDevice.run("settings get system accelerometer_rotation").trim()
        val originalRotation = ShellTestDevice.run("settings get system user_rotation").trim()
        val originalFixedRotation = ShellTestDevice.run("wm fixed-to-user-rotation").trim()

        try {
            openSearchResults()
            rotateToLandscape()
            ShellTestDevice.assertCurrentUiContains(
                FakeTicketTestTags.PAGE_SEARCH_RESULTS,
                FakeTicketTestTags.CITY_SANYA,
                DiscoveryContent.performanceTitle,
            )
            ShellTestDevice.capturePrivatePng("05-search-results-landscape.png")
        } finally {
            restoreRotation(originalAuto, originalRotation, originalFixedRotation)
        }
    }

    @Test
    fun performanceDetailSurvivesLandscapeRotation() {
        val originalAuto = ShellTestDevice.run("settings get system accelerometer_rotation").trim()
        val originalRotation = ShellTestDevice.run("settings get system user_rotation").trim()
        val originalFixedRotation = ShellTestDevice.run("wm fixed-to-user-rotation").trim()

        try {
            openSearchResults()
            composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_CITY_RESERVE).performClick()
            composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_PERFORMANCE_DETAIL).assertIsDisplayed()
            rotateToLandscape()
            ShellTestDevice.assertCurrentUiContains(
                FakeTicketTestTags.PAGE_PERFORMANCE_DETAIL,
                DiscoveryContent.detailTitle,
                DiscoveryContent.venue,
                FakeTicketTestTags.ACTION_RESERVE_OR_BUY,
            )
            ShellTestDevice.capturePrivatePng("06-performance-detail-landscape.png")
        } finally {
            restoreRotation(originalAuto, originalRotation, originalFixedRotation)
        }
    }

    @Test
    fun capturesFourDiscoveryPagesInAppPrivateStorage() {
        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_HOME).assertIsDisplayed()
        val screenshots = mutableListOf(
            ShellTestDevice.capturePrivatePng("01-home-portrait.png"),
        )

        openSearchResults()
        screenshots += ShellTestDevice.capturePrivatePng("02-search-results-portrait.png")

        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_CITY_RESERVE).performClick()
        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_PERFORMANCE_DETAIL).assertIsDisplayed()
        screenshots += ShellTestDevice.capturePrivatePng("03-performance-detail-portrait.png")

        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_RESERVE_OR_BUY).performClick()
        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_RESERVATION_SELECT).assertIsDisplayed()
        screenshots += ShellTestDevice.capturePrivatePng("04-reservation-select-portrait.png")

        ShellTestDevice.exportEvidence(
            privateScreenshots = screenshots,
            directoryName = "stage-v2-02-selected",
        )
    }

    private fun openSearchResults() {
        composeRule.onNodeWithTag(FakeTicketTestTags.INPUT_HOME_SEARCH)
            .performTextInput(DiscoveryContent.performanceTitle)
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_HOME_SEARCH).performClick()
        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_SEARCH_RESULTS).assertIsDisplayed()
        ShellTestDevice.waitForKeyboardHidden()
    }

    private fun openReservationSelect() {
        openSearchResults()
        composeRule.onNode(
            hasTestTag(FakeTicketTestTags.CARD_TARGET_PERFORMANCE) and
                hasAnyDescendant(hasTestTag(FakeTicketTestTags.CITY_SANYA)),
        ).assertExists()
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_CITY_RESERVE).performClick()
        composeRule.onNodeWithTag(FakeTicketTestTags.PAGE_PERFORMANCE_DETAIL).assertIsDisplayed()
        composeRule.onNodeWithText(DiscoveryContent.fullDateRange).assertIsDisplayed()
        composeRule.onNodeWithTag(FakeTicketTestTags.ACTION_RESERVE_OR_BUY).performClick()
    }

    private fun rotateToLandscape() {
        ShellTestDevice.run("wm fixed-to-user-rotation enabled")
        ShellTestDevice.run("wm user-rotation lock 1")
        ShellTestDevice.waitForRotation(1)
        ShellTestDevice.waitForUiStable()
    }

    private fun restoreRotation(
        originalAuto: String,
        originalRotation: String,
        originalFixedRotation: String,
    ) {
        ShellTestDevice.run("wm user-rotation lock $originalRotation")
        ShellTestDevice.run("wm fixed-to-user-rotation $originalFixedRotation")
        ShellTestDevice.run("settings put system accelerometer_rotation $originalAuto")
        ShellTestDevice.run("settings put system user_rotation $originalRotation")
        ShellTestDevice.waitForRotation(originalRotation.toInt())
        ShellTestDevice.waitForUiStable()
    }
}
