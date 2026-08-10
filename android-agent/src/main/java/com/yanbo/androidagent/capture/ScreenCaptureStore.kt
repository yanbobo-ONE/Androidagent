package com.yanbo.androidagent.capture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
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

sealed interface ScreenCaptureRejection {
    data object PermissionRequired : ScreenCaptureRejection
    data object WrongForegroundPackage : ScreenCaptureRejection
    data object NoDisplay : ScreenCaptureRejection
}

interface ScreenCaptureSource : AutoCloseable {
    suspend fun capture(observationId: String, display: DisplaySnapshot): ScreenCaptureResult
}

class ScreenCaptureCoordinator(
    private val sources: List<ScreenCaptureSource> = emptyList(),
    private val store: ScreenFrameStore
) {
    private val capturing = java.util.concurrent.atomic.AtomicBoolean(false)

    suspend fun capture(observationId: String, display: DisplaySnapshot): ScreenCaptureResult {
        if (!capturing.compareAndSet(false, true)) {
            return ScreenCaptureResult.Rejected("BUSY", "已有截图请求进行中")
        }

        try {
            for (source in sources) {
                val result = source.capture(observationId, display)
                if (result is ScreenCaptureResult.Success) {
                    store.store(result.frame)
                    return result
                }
                if (result is ScreenCaptureResult.Failure && !result.recoverable) {
                    return result
                }
            }
            return ScreenCaptureResult.Failure("ALL_SOURCES_FAILED", false, "所有截图源均失败")
        } finally {
            capturing.set(false)
        }
    }

    fun close() {
        sources.forEach { it.close() }
        store.close()
    }
}

class ScreenFrameStore(
    private val baseDir: File,
    private val maxFrames: Int = 50,
    private val maxBytes: Long = 100 * 1024 * 1024
) {
    private val frames = mutableListOf<ScreenFrame>()
    private var closed = false

    fun store(frame: ScreenFrame) {
        if (closed) return
        synchronized(frames) {
            frames.add(frame)
            enforceLimits()
        }
    }

    private fun enforceLimits() {
        while (frames.size > maxFrames) {
            val oldest = frames.firstOrNull { !it.isValid } ?: frames.firstOrNull()
            if (oldest != null) {
                frames.remove(oldest)
                deleteFile(oldest.privateRelativePath)
            } else break
        }

        var totalBytes = frames.sumOf { it.privateRelativePath?.length?.toLong() ?: 0L }
        while (totalBytes > maxBytes && frames.isNotEmpty()) {
            val oldest = frames.firstOrNull { !it.isValid } ?: frames.firstOrNull()
            if (oldest != null) {
                frames.remove(oldest)
                val path = oldest.privateRelativePath
                if (path != null) {
                    totalBytes -= path.length.toLong()
                    deleteFile(path)
                }
            } else break
        }
    }

    private fun deleteFile(path: String?) {
        if (path == null) return
        try {
            val file = File(path)
            if (file.exists() && file.parentFile?.canonicalPath?.startsWith(baseDir.canonicalPath) == true) {
                file.delete()
            }
        } catch (_: Exception) {}
    }

    fun close() {
        closed = true
        synchronized(frames) {
            frames.forEach { deleteFile(it.privateRelativePath) }
            frames.clear()
        }
    }
}
