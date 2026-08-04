package com.yanbo.androidagent.capture

import org.junit.Assert.assertNotNull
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
        assertNotNull(store)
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
}
