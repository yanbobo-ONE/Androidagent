package com.yanbo.androidagent.capture

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import com.yanbo.androidagent.model.DisplaySnapshot
import com.yanbo.androidagent.model.ScreenFrame
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

sealed interface ScreenCaptureResult {
    data class Success(val frame: ScreenFrame) : ScreenCaptureResult
    data class Rejected(val reason: String, val message: String) : ScreenCaptureResult
    data class Failure(val code: String, val recoverable: Boolean, val message: String) : ScreenCaptureResult
}

interface ScreenCaptureSource {
    suspend fun capture(observationId: String, display: DisplaySnapshot): ScreenCaptureResult
    fun close() {}
}

class AccessibilityScreenshotSource(
    private val service: AccessibilityService
) : ScreenCaptureSource {

    @Volatile
    private var closed = false

    override suspend fun capture(observationId: String, display: DisplaySnapshot): ScreenCaptureResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return ScreenCaptureResult.Rejected("API_LEVEL", "Accessibility 截图需要 API 30+")
        }
        if (closed) {
            return ScreenCaptureResult.Failure("CLOSED", false, "Source 已关闭")
        }

        return try {
            val bitmap = captureViaAccessibility() ?: return ScreenCaptureResult.Failure(
                "TAKE_SCREENSHOT_FAILED",
                true,
                "Accessibility 截图失败"
            )
            encodeFrame(observationId, bitmap, display, "ACCESSIBILITY")
        } catch (e: Exception) {
            ScreenCaptureResult.Failure("CAPTURE_EXCEPTION", true, "截图异常: ${e.message}")
        }
    }

    private fun captureViaAccessibility(): Bitmap? {
        var result: Bitmap? = null
        val latch = java.util.concurrent.CountDownLatch(1)
        val mainHandler = Handler(Looper.getMainLooper())

        try {
            mainHandler.post {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        @Suppress("DEPRECATION")
                        service.takeScreenshot(
                            Display.DEFAULT_DISPLAY,
                            service.mainExecutor,
                            @Suppress("DEPRECATION")
                            object : AccessibilityService.TakeScreenshotCallback {
                                override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                                    try {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                            val hardwareBuffer = screenshot.hardwareBuffer
                                            val colorSpace = screenshot.colorSpace
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                result = Bitmap.wrapHardwareBuffer(hardwareBuffer, colorSpace)
                                            }
                                        }
                                    } catch (_: Exception) {
                                        result = null
                                    } finally {
                                        latch.countDown()
                                    }
                                }

                                override fun onFailure(errorCode: Int) {
                                    result = null
                                    latch.countDown()
                                }
                            }
                        )
                    } else {
                        latch.countDown()
                    }
                } catch (_: Exception) {
                    latch.countDown()
                }
            }
        } catch (_: Exception) {
            latch.countDown()
        }

        latch.await(5, java.util.concurrent.TimeUnit.SECONDS)
        return result
    }

    private fun encodeFrame(
        observationId: String,
        bitmap: Bitmap,
        display: DisplaySnapshot,
        source: String
    ): ScreenCaptureResult {
        return try {
            val frameId = UUID.randomUUID().toString()
            val file = File(createTempDir(), "$frameId.webp")

            FileOutputStream(file).use { out ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSLESS, 100, out)
                } else {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }

            val sha256 = computeSha256(file)

            val frame = ScreenFrame(
                frameId = frameId,
                display = display,
                capturedAtEpochMs = System.currentTimeMillis(),
                capturedAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime(),
                captureMethod = source,
                privateRelativePath = file.absolutePath,
                sha256 = sha256,
                isValid = true
            )

            ScreenCaptureResult.Success(frame)
        } catch (e: Exception) {
            ScreenCaptureResult.Failure("ENCODE_FAILED", true, "编码失败: ${e.message}")
        } finally {
            bitmap.recycle()
        }
    }

    private fun createTempDir(): File {
        val dir = File(service.filesDir, "temp_screenshots")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    override fun close() {
        closed = true
    }
}
