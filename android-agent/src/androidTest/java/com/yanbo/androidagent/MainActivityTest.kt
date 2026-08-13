package com.yanbo.androidagent

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.FileInputStream
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun showsAgentConsoleAfterLaunch() {
        launchFromShell("com.yanbo.androidagent/.MainActivity")

        composeRule.onNodeWithText("Agent 控制台").assertIsDisplayed()
    }

    private fun launchFromShell(component: String) {
        val descriptor = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(
            "am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER " +
                "-f 0x10008000 -n $component",
        )
        val output = FileInputStream(descriptor.fileDescriptor).bufferedReader().use { it.readText() }
        descriptor.close()

        check("Status: ok" in output) { "Failed to launch $component: $output" }
    }
}
