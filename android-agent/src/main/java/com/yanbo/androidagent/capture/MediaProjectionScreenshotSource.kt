package com.yanbo.androidagent.capture

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.yanbo.androidagent.model.DisplaySnapshot
import com.yanbo.androidagent.model.ScreenFrame
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

class MediaProjectionScreenshotSource(
    private val context: Context
) : ScreenCaptureSource {

    @Volatile
    private var closed = false
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    override suspend fun capture(observationId: String, display: DisplaySnapshot): ScreenCaptureResult {
        if (closed) {
            return ScreenCaptureResult.Failure("CLOSED", false, "Source 已关闭")
        }

        val projection = mediaProjection ?: return ScreenCaptureResult.Rejected(
            "PERMISSION_REQUIRED",
            "需要 MediaProjection 授权"
        )

        return try {
            val bitmap = captureViaMediaProjection(display) ?: return ScreenCaptureResult.Failure(
                "MEDIA_PROJECTION_FAILED",
                true,
                "MediaProjection 截图失败"
            )
            encodeFrame(observationId, bitmap, display, "MEDIA_PROJECTION")
        } catch (e: Exception) {
            ScreenCaptureResult.Failure("CAPTURE_EXCEPTION", true, "截图异常: ${e.message}")
        }
    }

    private fun captureViaMediaProjection(display: DisplaySnapshot): Bitmap? {
        val projection = mediaProjection ?: return null
        val width = display.widthPx
        val height = display.heightPx
        val density = display.densityDpi

        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        imageReader = reader

        val virtualDisplay = projection.createVirtualDisplay(
            "AgentScreenshot",
            width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface, null, null
        )
        this.virtualDisplay = virtualDisplay

        var bitmap: Bitmap? = null
        val handler = Handler(Looper.getMainLooper())

        try {
            Thread.sleep(500)
            val image = reader.acquireLatestImage()
            if (image != null) {
                try {
                    val planes = image.planes
                    val buffer = planes[0].buffer
                    val pixelStride = planes[0].pixelStride
                    val rowStride = planes[0].rowStride
                    val rowPadding = rowStride - pixelStride * width

                    val bitmapWidth = width + rowPadding / pixelStride
                    val tempBitmap = Bitmap.createBitmap(bitmapWidth, height, Bitmap.Config.ARGB_8888)
                    tempBitmap.copyPixelsFromBuffer(buffer)

                    if (rowPadding > 0) {
                        bitmap = Bitmap.createBitmap(tempBitmap, 0, 0, width, height)
                        tempBitmap.recycle()
                    } else {
                        bitmap = tempBitmap
                    }
                } finally {
                    image.close()
                }
            }
        } catch (_: Exception) {
            bitmap = null
        } finally {
            virtualDisplay?.release()
            reader.close()
        }

        return bitmap
    }

    private fun encodeFrame(observationId: String, bitmap: Bitmap, display: DisplaySnapshot, source: String): ScreenCaptureResult {
        return try {
            val frameId = UUID.randomUUID().toString()
            val file = File(createTempDir(), "$frameId.png")

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            val frame = ScreenFrame(
                frameId = frameId,
                display = display,
                capturedAtEpochMs = System.currentTimeMillis(),
                capturedAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime(),
                captureMethod = source,
                privateRelativePath = file.absolutePath,
                sha256 = computeSha256(file),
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
        val dir = File(context.filesDir, "screenshots")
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

    fun setMediaProjection(projection: MediaProjection?) {
        this.mediaProjection = projection
    }

    override fun close() {
        closed = true
        virtualDisplay?.release()
        imageReader?.close()
        mediaProjection?.stop()
        mediaProjection = null
    }
}
