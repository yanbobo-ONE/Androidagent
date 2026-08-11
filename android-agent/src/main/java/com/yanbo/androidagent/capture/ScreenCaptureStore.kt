package com.yanbo.androidagent.capture

import com.yanbo.androidagent.model.CaptureMethod
import com.yanbo.androidagent.model.ScreenFrame
import java.io.File

sealed interface ScreenCaptureRejection {
    data object PermissionRequired : ScreenCaptureRejection
    data object WrongForegroundPackage : ScreenCaptureRejection
    data object NoDisplay : ScreenCaptureRejection
}

sealed interface ScreenCaptureResult {
    data class Success(val frame: ScreenFrame) : ScreenCaptureResult
    data class Rejected(val reason: ScreenCaptureRejection) : ScreenCaptureResult
    data class Failure(val code: String, val recoverable: Boolean) : ScreenCaptureResult
}

interface ScreenCaptureSource : AutoCloseable {
    suspend fun capture(observationId: String, display: com.yanbo.androidagent.model.DisplaySnapshot): ScreenCaptureResult
}

class ScreenCaptureCoordinator(
    private val sources: List<ScreenCaptureSource> = emptyList(),
    private val store: ScreenFrameStore
) {
    private val capturing = java.util.concurrent.atomic.AtomicBoolean(false)

    suspend fun capture(observationId: String, display: com.yanbo.androidagent.model.DisplaySnapshot): ScreenCaptureResult {
        if (!capturing.compareAndSet(false, true)) {
            return ScreenCaptureResult.Rejected(ScreenCaptureRejection.NoDisplay)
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
            return ScreenCaptureResult.Failure("ALL_SOURCES_FAILED", false)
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

        var totalBytes = frames.sumOf { File(it.privateRelativePath ?: "").length() }
        while (totalBytes > maxBytes && frames.isNotEmpty()) {
            val oldest = frames.firstOrNull { !it.isValid } ?: frames.firstOrNull()
            if (oldest != null) {
                frames.remove(oldest)
                val path = oldest.privateRelativePath
                if (path != null) {
                    totalBytes -= File(path).length()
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
