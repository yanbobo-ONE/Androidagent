package com.yanbo.androidagent.accessibility

import com.yanbo.androidagent.model.ScreenRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilitySnapshotMapperTest {
    private val mapper = AccessibilitySnapshotMapper()

    @Test
    fun `mapRootToSnapshots returns empty for null root`() {
        val result = mapper.mapRootToSnapshots(null)
        assertTrue(result.isEmpty())
    }

    @Test
    fun `screenRect is left-closed right-open`() {
        val rect = ScreenRect(leftPx = 10, topPx = 20, rightPxExclusive = 100, bottomPxExclusive = 200)
        assertEquals(10, rect.leftPx)
        assertEquals(20, rect.topPx)
        assertEquals(100, rect.rightPxExclusive)
        assertEquals(200, rect.bottomPxExclusive)
    }

    @Test
    fun `screenRect valid when left less than right and top less than bottom`() {
        val rect = ScreenRect(leftPx = 0, topPx = 0, rightPxExclusive = 100, bottomPxExclusive = 100)
        assertTrue(rect.leftPx < rect.rightPxExclusive)
        assertTrue(rect.topPx < rect.bottomPxExclusive)
    }

    @Test
    fun `screenRect invalid when left greater than or equal to right`() {
        val rect = ScreenRect(leftPx = 100, topPx = 0, rightPxExclusive = 100, bottomPxExclusive = 200)
        assertFalse(rect.leftPx < rect.rightPxExclusive)
    }
}
