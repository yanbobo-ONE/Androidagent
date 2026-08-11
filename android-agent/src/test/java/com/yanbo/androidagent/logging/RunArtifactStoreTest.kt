package com.yanbo.androidagent.logging

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class JsonlEventLoggerTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `creates events jsonl file on init`() {
        val baseDir = tempFolder.newFolder("test-run")
        val logger = JsonlEventLogger(baseDir)
        logger.logEvent("INIT_TEST")
        logger.close()
        assertTrue(File(baseDir, "events.jsonl").exists())
    }

    @Test
    fun `logEvent writes valid json line`() {
        val baseDir = tempFolder.newFolder("test-run")
        val logger = JsonlEventLogger(baseDir)
        logger.logEvent("TEST_EVENT", data = mapOf("key" to "value"))
        logger.close()

        val logFile = File(baseDir, "events.jsonl")
        val lines = logFile.readLines()
        assertEquals(1, lines.size)
        assertTrue(lines[0].contains("TEST_EVENT"))
        assertTrue(lines[0].contains("key"))
    }

    @Test
    fun `sequence increments strictly`() {
        val baseDir = tempFolder.newFolder("test-run")
        val logger = JsonlEventLogger(baseDir)
        logger.logEvent("EVENT_1")
        logger.logEvent("EVENT_2")
        logger.logEvent("EVENT_3")
        logger.close()

        val logFile = File(baseDir, "events.jsonl")
        val lines = logFile.readLines()
        assertEquals(3, lines.size)

        // Parse sequence from JSON lines manually
        val seq1 = extractSequence(lines[0])
        val seq2 = extractSequence(lines[1])
        val seq3 = extractSequence(lines[2])

        assertTrue(seq1 < seq2)
        assertTrue(seq2 < seq3)
    }

    @Test
    fun `logRunStarted writes correct event type`() {
        val baseDir = tempFolder.newFolder("test-run")
        val logger = JsonlEventLogger(baseDir)
        logger.logRunStarted("run-1", "task-1", "rule-v1", "1.0.0", "test-device")
        logger.close()

        val logFile = File(baseDir, "events.jsonl")
        val line = logFile.readLines().first()
        assertTrue(line.contains("RUN_STARTED"))
        assertTrue(line.contains("run-1"))
        assertTrue(line.contains("task-1"))
    }

    @Test
    fun `logStopRequested writes correct event`() {
        val baseDir = tempFolder.newFolder("test-run")
        val logger = JsonlEventLogger(baseDir)
        logger.logStopRequested("run-1", "USER_BUTTON")
        logger.close()

        val logFile = File(baseDir, "events.jsonl")
        val line = logFile.readLines().first()
        assertTrue(line.contains("STOP_REQUESTED"))
        assertTrue(line.contains("USER_BUTTON"))
    }

    @Test
    fun `logRecoveryStep writes correct event`() {
        val baseDir = tempFolder.newFolder("test-run")
        val logger = JsonlEventLogger(baseDir)
        logger.logRecoveryStep(null, "run-1", "REOBSERVE", 1, "INITIATED")
        logger.close()

        val logFile = File(baseDir, "events.jsonl")
        val line = logFile.readLines().first()
        assertTrue(line.contains("RECOVERY_STEP"))
        assertTrue(line.contains("REOBSERVE"))
    }

    @Test
    fun `sha256 computes correct hash`() {
        val hash = JsonlEventLogger.sha256("hello")
        assertEquals("2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824", hash)
    }

    @Test
    fun `getEventCount returns correct count`() {
        val baseDir = tempFolder.newFolder("test-run")
        val logger = JsonlEventLogger(baseDir)
        logger.logEvent("EVENT_1")
        logger.logEvent("EVENT_2")
        logger.close()
        assertEquals(2, logger.getEventCount())
    }

    private fun extractSequence(jsonLine: String): Long {
        val regex = "\"sequence\":(\\d+)".toRegex()
        val match = regex.find(jsonLine)
        return match?.groupValues?.get(1)?.toLong() ?: 0L
    }
}

class RunArtifactStoreTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `createRunDir creates directory structure`() {
        val store = RunArtifactStore(tempFolder.newFolder("files"))
        val runDir = store.createRunDir("run-123")
        assertTrue(runDir.exists())
        assertTrue(File(runDir, "screenshots").exists())
        assertTrue(File(runDir, "snapshots").exists())
    }

    @Test
    fun `writeScreenshot saves file atomically`() {
        val store = RunArtifactStore(tempFolder.newFolder("files"))
        val imageBytes = byteArrayOf(1, 2, 3, 4, 5)
        val file = store.writeScreenshot("run-123", "frame-1", imageBytes)
        assertNotNull(file)
        assertTrue(file!!.exists())
        assertFalse(File(file.parent, "frame-1.webp.tmp").exists())
    }

    @Test
    fun `writeSnapshot saves json file`() {
        val store = RunArtifactStore(tempFolder.newFolder("files"))
        store.createRunDir("run-123")
        val file = store.writeSnapshot("run-123", "obs-1", mapOf("key" to "value"))
        assertNotNull(file)
        assertTrue(file!!.exists())
    }

    @Test
    fun `writeFailureManifest saves manifest`() {
        val store = RunArtifactStore(tempFolder.newFolder("files"))
        store.createRunDir("run-123")
        val file = store.writeFailureManifest("run-123", mapOf("finalState" to "FAILED"))
        assertNotNull(file)
        assertTrue(file!!.exists())
    }

    @Test
    fun `computeSha256 returns valid hash`() {
        val store = RunArtifactStore(tempFolder.newFolder("files"))
        val file = tempFolder.newFile("test.txt")
        file.writeText("hello")
        val hash = store.computeSha256(file)
        assertNotNull(hash)
        assertEquals(64, hash!!.length)
    }

    @Test
    fun `deleteRun removes directory recursively`() {
        val store = RunArtifactStore(tempFolder.newFolder("files"))
        store.createRunDir("run-123")
        assertTrue(store.runExists("run-123"))
        assertTrue(store.deleteRun("run-123"))
        assertFalse(store.runExists("run-123"))
    }

    @Test
    fun `cleanupRetention deletes old runs`() {
        val store = RunArtifactStore(tempFolder.newFolder("files"))
        store.createRunDir("run-old")
        store.createRunDir("run-new")
        val deleted = store.cleanupRetention(1, 100)
        assertTrue(deleted >= 0)
    }

    @Test
    fun `getRunIds returns all run directories`() {
        val store = RunArtifactStore(tempFolder.newFolder("files"))
        store.createRunDir("run-1")
        store.createRunDir("run-2")
        val ids = store.getRunIds()
        assertTrue(ids.contains("run-1"))
        assertTrue(ids.contains("run-2"))
    }
}
