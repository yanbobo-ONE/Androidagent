package com.yanbo.androidagent.capture

import java.io.File

class ScreenCaptureCoordinator(
    private val sources: List<ScreenCaptureSource> = emptyList(),
    private val store: ScreenFrameStore
) {
    private val capturing = java.util.concurrent.atomic.AtomicBoolean(false)

    suspend fun capture(observationId: String, display: com.yanbo.androidagent.model.DisplaySnapshot): ScreenCaptureResult {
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
    private val frames = mutableListOf<com.yanbo.androidagent.model.ScreenFrame>()
    private var closed = false

    fun store(frame: com.yanbo.androidagent.model.ScreenFrame) {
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
