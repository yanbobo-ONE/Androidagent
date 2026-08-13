package com.yanbo.faketicket

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yanbo.faketicket.support.ShellTestDevice
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun showsHomeScreenAfterLaunch() {
        ShellTestDevice.launchFakeTicket()

        composeRule.onNodeWithText("首页").assertIsDisplayed()
    }
}
