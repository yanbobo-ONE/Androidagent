package com.yanbo.androidagent.recovery

import com.yanbo.androidagent.model.AgentState
import org.junit.Assert.*
import org.junit.Test

class RecoveryCoordinatorTest {
    @Test
    fun `getNextRecoveryAction returns Reobserve first`() {
        val coordinator = RecoveryCoordinator()
        coordinator.initialize("run-1")
        val step = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step is RecoveryStep.Reobserve)
    }

    @Test
    fun `getNextRecoveryAction returns SafeBack second`() {
        val coordinator = RecoveryCoordinator()
        coordinator.initialize("run-1")
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        val step = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step is RecoveryStep.SafeBack)
    }

    @Test
    fun `getNextRecoveryAction returns ColdStart third`() {
        val coordinator = RecoveryCoordinator()
        coordinator.initialize("run-1")
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        val step = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step is RecoveryStep.ColdStart)
    }

    @Test
    fun `getNextRecoveryAction returns MarkFailed after all attempts`() {
        val coordinator = RecoveryCoordinator()
        coordinator.initialize("run-1")
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        val step = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step is RecoveryStep.MarkFailed)
    }

    @Test
    fun `getNextRecoveryAction returns None after failed`() {
        val coordinator = RecoveryCoordinator()
        coordinator.initialize("run-1")
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        val step = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step is RecoveryStep.None)
    }

    @Test
    fun `exact recovery chain reobserve 1 safeback 1 coldstart 1 failed`() {
        val coordinator = RecoveryCoordinator()
        coordinator.initialize("run-1")

        val step1 = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step1 is RecoveryStep.Reobserve)

        val step2 = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step2 is RecoveryStep.SafeBack)

        val step3 = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step3 is RecoveryStep.ColdStart)

        val step4 = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step4 is RecoveryStep.MarkFailed)

        val step5 = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step5 is RecoveryStep.None)
    }

    @Test
    fun `getCounts returns correct counts`() {
        val coordinator = RecoveryCoordinator()
        coordinator.initialize("run-1")
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)

        val counts = coordinator.getCounts()
        assertEquals(1, counts["observationAttempts"])
        assertEquals(1, counts["backAttempts"])
        assertEquals(0, counts["coldStartAttempts"])
    }

    @Test
    fun `canRecover returns true initially`() {
        val coordinator = RecoveryCoordinator()
        coordinator.initialize("run-1")
        assertTrue(coordinator.canRecover())
    }

    @Test
    fun `canRecover returns false after all attempts`() {
        val coordinator = RecoveryCoordinator()
        coordinator.initialize("run-1")
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertFalse(coordinator.canRecover())
    }

    @Test
    fun `isFailed returns true after MarkFailed`() {
        val coordinator = RecoveryCoordinator()
        coordinator.initialize("run-1")
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(coordinator.isFailed())
    }

    @Test
    fun `reset clears all attempts`() {
        val coordinator = RecoveryCoordinator()
        coordinator.initialize("run-1")
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.reset()

        val counts = coordinator.getCounts()
        assertEquals(0, counts["observationAttempts"])
        assertEquals(0, counts["backAttempts"])
        assertEquals(0, counts["coldStartAttempts"])
        assertTrue(coordinator.canRecover())
        assertFalse(coordinator.isFailed())
    }

    @Test
    fun `second reobserve attempt is not allowed`() {
        val coordinator = RecoveryCoordinator()
        coordinator.initialize("run-1")
        val step1 = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step1 is RecoveryStep.Reobserve)

        val step2 = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step2 is RecoveryStep.SafeBack)
        assertFalse(step2 is RecoveryStep.Reobserve)
    }

    @Test
    fun `second safeback attempt is not allowed`() {
        val coordinator = RecoveryCoordinator()
        coordinator.initialize("run-1")
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        val step2 = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step2 is RecoveryStep.SafeBack)

        val step3 = coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        assertTrue(step3 is RecoveryStep.ColdStart)
        assertFalse(step3 is RecoveryStep.SafeBack)
    }

    @Test
    fun `logs recovery steps when logger provided`() {
        val baseDir = java.io.File(System.getProperty("java.io.tmpdir"), "test-recovery-${System.currentTimeMillis()}")
        baseDir.mkdirs()
        val logger = com.yanbo.androidagent.logging.JsonlEventLogger(baseDir)
        val coordinator = RecoveryCoordinator(logger)
        coordinator.initialize("run-1")
        coordinator.getNextRecoveryAction(AgentState.UNKNOWN)
        coordinator.recordRecoveryResult("REOBSERVE", 1, "COMPLETED")
        logger.close()

        val logFile = java.io.File(baseDir, "events.jsonl")
        assertTrue(logFile.exists())
        val lines = logFile.readLines()
        assertTrue(lines.isNotEmpty())
        assertTrue(lines.any { it.contains("RECOVERY_STEP") })

        baseDir.deleteRecursively()
    }
}
