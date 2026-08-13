package com.yanbo.androidagent

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.yanbo.androidagent.accessibility.AccessibilityActionExecutor
import com.yanbo.androidagent.accessibility.AgentAccessibilityService
import com.yanbo.androidagent.capture.AccessibilityScreenshotSource
import com.yanbo.androidagent.capture.ScreenCaptureCoordinator
import com.yanbo.androidagent.capture.ScreenFrameStore
import com.yanbo.androidagent.domain.capability.AndroidCapabilityChecker
import com.yanbo.androidagent.ui.console.AgentConsoleScreen
import com.yanbo.androidagent.ui.console.AgentConsoleViewModel
import java.io.File

class MainActivity : ComponentActivity() {

    companion object {
        var instance: MainActivity? = null
            private set

        fun takeScreenshot(): Boolean {
            val service = AgentAccessibilityService.instance
            if (service == null) return false

            return try {
                var success = false
                val latch = java.util.concurrent.CountDownLatch(1)
                val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

                mainHandler.post {
                    try {
                        val bitmap = service.captureBitmap()
                        success = bitmap != null
                    } catch (_: Exception) {
                        success = false
                    } finally {
                        latch.countDown()
                    }
                }

                latch.await(5, java.util.concurrent.TimeUnit.SECONDS)
                success
            } catch (_: Exception) {
                false
            }
        }
    }

    private lateinit var viewModel: AgentConsoleViewModel

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        instance = this

        val capabilityChecker = AndroidCapabilityChecker(this)
        viewModel = AgentConsoleViewModel(capabilityChecker, this)

        enableEdgeToEdge()
        setContent {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { testTagsAsResourceId = true }
                    .testTag("android_agent_root")
            ) { innerPadding ->
                AgentConsoleScreen(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    viewModel = viewModel,
                    onOpenAccessibilitySettings = {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }
}
