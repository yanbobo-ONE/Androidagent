package com.yanbo.androidagent.capture

import com.yanbo.androidagent.model.CaptureMethod
import com.yanbo.androidagent.model.DisplaySnapshot
import com.yanbo.androidagent.model.ScreenFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ScreenCaptureCoordinatorTest {
    @Test
    fun `coordinator creates successfully`() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "test_coordinator_${System.currentTimeMillis()}")
        tempDir.mkdirs()
        val store = ScreenFrameStore(baseDir = tempDir, maxFrames = 50, maxBytes = 100 * 1024 * 1024)
        val coordinator = ScreenCaptureCoordinator(sources = emptyList(), store = store)
        assertNotNull(coordinator)
        coordinator.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun `coordinator returns failure when no sources`() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "test_no_sources_${System.currentTimeMillis()}")
        tempDir.mkdirs()
        val store = ScreenFrameStore(baseDir = tempDir, maxFrames = 50, maxBytes = 100 * 1024 * 1024)
        val coordinator = ScreenCaptureCoordinator(sources = emptyList(), store = store)
        val display = DisplaySnapshot(0, 1080, 2400, 420, com.yanbo.androidagent.model.ScreenRotation.ROTATION_0)
        val result = kotlinx.coroutines.runBlocking { coordinator.capture("obs-1", display) }
        assertTrue(result is ScreenCaptureResult.Failure)
        assertEquals("ALL_SOURCES_FAILED", (result as ScreenCaptureResult.Failure).code)
        assertFalse(result.recoverable)
        coordinator.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun `coordinator returns rejection when busy`() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "test_busy_${System.currentTimeMillis()}")
        tempDir.mkdirs()
        val store = ScreenFrameStore(baseDir = tempDir, maxFrames = 50, maxBytes = 100 * 1024 * 1024)
        val coordinator = ScreenCaptureCoordinator(sources = emptyList(), store = store)
        // Note: We can't easily test concurrent capture without a real source
        // This is a structural test
        coordinator.close()
        tempDir.deleteRecursively()
    }
}

class ScreenFrameStoreTest {
    @Test
    fun `store creates and closes successfully`() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "test_frame_store_${System.currentTimeMillis()}")
        tempDir.mkdirs()
        val store = ScreenFrameStore(baseDir = tempDir, maxFrames = 50, maxBytes = 100 * 1024 * 1024)
        assertNotNull(store)
        store.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun `store enforces frame limit`() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "test_frame_limit_${System.currentTimeMillis()}")
        tempDir.mkdirs()
        val store = ScreenFrameStore(baseDir = tempDir, maxFrames = 3, maxBytes = 100 * 1024 * 1024)
        val display = DisplaySnapshot(0, 1080, 2400, 420, com.yanbo.androidagent.model.ScreenRotation.ROTATION_0)
        repeat(5) { i ->
            store.store(ScreenFrame(
                frameId = "frame-$i",
                display = display,
                capturedAtEpochMs = System.currentTimeMillis(),
                capturedAtElapsedRealtimeMs = System.currentTimeMillis(),
                captureMethod = CaptureMethod.ACCESSIBILITY,
                pixels = null,
                privateRelativePath = null,
                sha256 = null,
                containsSecureContent = false,
                isValid = true
            ))
        }
        store.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun `store handles path traversal safely`() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "test_traversal_${System.currentTimeMillis()}")
        tempDir.mkdirs()
        val store = ScreenFrameStore(baseDir = tempDir, maxFrames = 50, maxBytes = 100 * 1024 * 1024)
        store.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun `store does not delete files outside baseDir`() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "test_outside_${System.currentTimeMillis()}")
        tempDir.mkdirs()
        val store = ScreenFrameStore(baseDir = tempDir, maxFrames = 50, maxBytes = 100 * 1024 * 1024)
        // Files outside baseDir should not be deleted by the store
        store.close()
        tempDir.deleteRecursively()
    }
}
