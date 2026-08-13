package com.yanbo.faketicket.support

import android.graphics.Bitmap
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileInputStream

object ShellTestDevice {
    fun run(command: String): String {
        val descriptor = InstrumentationRegistry.getInstrumentation()
            .uiAutomation
            .executeShellCommand(command)
        return descriptor.use {
            FileInputStream(it.fileDescriptor).bufferedReader().use { reader -> reader.readText() }
        }
    }

    fun launchFakeTicket(scenario: String? = null) {
        val scenarioArgument = scenario?.let { " --es scenario $it" }.orEmpty()
        val output = run(
            "am start -W -a android.intent.action.MAIN " +
                "-c android.intent.category.LAUNCHER -f 0x10008000 " +
                "--windowingMode 1 " +
                "-n com.yanbo.faketicket/.MainActivity" + scenarioArgument,
        )
        check("Status: ok" in output) { "FakeTicket launch failed: $output" }
        waitForFakeTicketForeground()
    }

    fun waitForRotation(expectedRotation: Int, timeoutMillis: Long = 10_000) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            val windowState = run("dumpsys window displays")
            if ("mRotation=$expectedRotation" in windowState) return
            Thread.sleep(100)
        }
        error("Display did not reach rotation $expectedRotation")
    }

    fun capturePrivatePng(
        fileName: String,
        privateDirectoryName: String = "stage-v2-02",
    ): File {
        waitForUiStable()
        waitForFakeTicketForeground()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val directory = File(instrumentation.targetContext.filesDir, privateDirectoryName)
        check(directory.exists() || directory.mkdirs()) {
            "Unable to create private screenshot directory: $directory"
        }
        val output = File(directory, fileName)
        output.outputStream().use { stream ->
            check(instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                "Unable to encode screenshot: $output"
            }
        }
        return output
    }

    fun waitForUiStable() {
        InstrumentationRegistry.getInstrumentation().uiAutomation.waitForIdle(500, 5_000)
        Thread.sleep(500)
    }

    fun waitForKeyboardHidden(timeoutMillis: Long = 10_000) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            val inputMethodState = run("dumpsys input_method")
            if ("mInputShown=false" in inputMethodState) return
            Thread.sleep(100)
        }
        error("Input method did not become hidden")
    }

    fun assertCurrentUiContains(
        vararg expectedValues: String,
        timeoutMillis: Long = 10_000,
    ) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        var observedValues = emptyList<String>()
        while (System.currentTimeMillis() < deadline) {
            val root = currentAccessibilityRoot()
            try {
                observedValues = buildList { collectAccessibilityValues(root, this) }
                if (expectedValues.all { expected -> observedValues.any { expected in it } }) {
                    return
                }
            } finally {
                root.recycle()
            }
            Thread.sleep(100)
        }
        val missing = expectedValues.filterNot { expected -> observedValues.any { expected in it } }
        error("Current UI does not contain: ${missing.joinToString()}")
    }

    private fun waitForFakeTicketForeground(timeoutMillis: Long = 10_000) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            val activityState = run("dumpsys activity activities")
            val topResumedLine = activityState.lineSequence()
                .firstOrNull { "topResumedActivity=" in it }
                .orEmpty()
            if ("com.yanbo.faketicket/.MainActivity" in topResumedLine) return
            Thread.sleep(100)
        }
        error("FakeTicket did not become the top resumed activity")
    }

    private fun currentAccessibilityRoot(): AccessibilityNodeInfo {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        repeat(20) {
            automation.rootInActiveWindow?.let { return it }
            Thread.sleep(100)
        }
        error("Current accessibility root is unavailable")
    }

    private fun collectAccessibilityValues(
        node: AccessibilityNodeInfo,
        values: MutableList<String>,
    ) {
        node.viewIdResourceName?.let(values::add)
        node.text?.toString()?.let(values::add)
        node.contentDescription?.toString()?.let(values::add)
        repeat(node.childCount) { index ->
            node.getChild(index)?.let { child ->
                try {
                    collectAccessibilityValues(child, values)
                } finally {
                    child.recycle()
                }
            }
        }
    }

    fun exportEvidence(privateScreenshots: List<File>, directoryName: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val externalRoot = checkNotNull(context.getExternalFilesDir(null)) {
            "External app files directory is unavailable"
        }
        val directory = File(externalRoot, directoryName)
        directory.deleteRecursively()
        check(directory.mkdirs()) { "Unable to create selected evidence directory: $directory" }
        privateScreenshots.forEach { source ->
            source.copyTo(File(directory, source.name), overwrite = true)
        }
    }
}
