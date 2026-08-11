package com.yanbo.androidagent.capture

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.yanbo.androidagent.model.CaptureMethod
import com.yanbo.androidagent.model.DisplaySnapshot
import com.yanbo.androidagent.model.FramePixelSource
import com.yanbo.androidagent.model.ScreenFrame
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

class AccessibilityScreenshotSource(
    private val service: AccessibilityService
) : ScreenCaptureSource {

    @Volatile
    private var closed = false

    override suspend fun capture(observationId: String, display: DisplaySnapshot): ScreenCaptureResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return ScreenCaptureResult.Rejected(ScreenCaptureRejection.NoDisplay)
        }
        if (closed) {
            return ScreenCaptureResult.Failure("CLOSED", false)
        }

        return try {
            val bitmap = captureViaAccessibility() ?: return ScreenCaptureResult.Failure(
                "TAKE_SCREENSHOT_FAILED",
                true
            )
            encodeFrame(observationId, bitmap, display, CaptureMethod.ACCESSIBILITY)
        } catch (e: Exception) {
            ScreenCaptureResult.Failure("CAPTURE_EXCEPTION", true)
        }
    }

    @SuppressLint("NewApi")
    private fun captureViaAccessibility(): Bitmap? {
        var result: Bitmap? = null
        val latch = java.util.concurrent.CountDownLatch(1)
        val mainHandler = Handler(Looper.getMainLooper())

        mainHandler.post {
            try {
                service.takeScreenshot(
                    android.view.Display.DEFAULT_DISPLAY,
                    service.mainExecutor,
                    object : AccessibilityService.TakeScreenshotCallback {
                        override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                            try {
                                result = Bitmap.wrapHardwareBuffer(screenshot.hardwareBuffer, screenshot.colorSpace)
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
            } catch (_: Exception) {
                latch.countDown()
            }
        }

        latch.await(5, java.util.concurrent.TimeUnit.SECONDS)
        return result
    }

    private fun encodeFrame(observationId: String, bitmap: Bitmap, display: DisplaySnapshot, method: CaptureMethod): ScreenCaptureResult {
        return try {
            val frameId = UUID.randomUUID().toString()
            val file = File(createTempDir(), "$frameId.webp")

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSLESS, 100, out)
            }

            val frame = ScreenFrame(
                frameId = frameId,
                display = display,
                capturedAtEpochMs = System.currentTimeMillis(),
                capturedAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime(),
                captureMethod = method,
                pixels = null,
                privateRelativePath = file.absolutePath,
                sha256 = computeSha256(file),
                containsSecureContent = false,
                isValid = true
            )

            ScreenCaptureResult.Success(frame)
        } catch (e: Exception) {
            ScreenCaptureResult.Failure("ENCODE_FAILED", true)
        } finally {
            bitmap.recycle()
        }
    }

    private fun createTempDir(): File {
        val dir = File(service.filesDir, "screenshots")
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
