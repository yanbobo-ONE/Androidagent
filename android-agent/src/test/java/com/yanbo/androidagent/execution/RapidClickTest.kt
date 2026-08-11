package com.yanbo.androidagent.execution

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RapidClickConfigTest {
    @Test
    fun `valid config passes validation`() {
        val config = RapidClickConfig()
        assertEquals(200, config.minIntervalMs)
        assertEquals(50, config.maxClickCount)
    }

    @Test
    fun `minIntervalMs below 100 fails`() {
        assertThrows(IllegalArgumentException::class.java) {
            RapidClickConfig(minIntervalMs = 99)
        }
    }

    @Test
    fun `minIntervalMs at 100 passes`() {
        val config = RapidClickConfig(minIntervalMs = 100)
        assertEquals(100, config.minIntervalMs)
    }

    @Test
    fun `maxClickCount above 100 fails`() {
        assertThrows(IllegalArgumentException::class.java) {
            RapidClickConfig(maxClickCount = 101)
        }
    }

    @Test
    fun `maxClickCount at 100 passes`() {
        val config = RapidClickConfig(maxClickCount = 100)
        assertEquals(100, config.maxClickCount)
    }

    @Test
    fun `maxDurationMs above 15000 fails`() {
        assertThrows(IllegalArgumentException::class.java) {
            RapidClickConfig(maxDurationMs = 15001)
        }
    }

    @Test
    fun `maxDurationMs at 15000 passes`() {
        val config = RapidClickConfig(maxDurationMs = 15000)
        assertEquals(15000, config.maxDurationMs)
    }

    @Test
    fun `taskTimeoutMs out of range fails`() {
        assertThrows(IllegalArgumentException::class.java) {
            RapidClickConfig(taskTimeoutMs = 29999)
        }
    }

    @Test
    fun `targetFreshnessMs out of range fails`() {
        assertThrows(IllegalArgumentException::class.java) {
            RapidClickConfig(targetFreshnessMs = 50)
        }
    }

    @Test
    fun `maxClickCount below 1 fails`() {
        assertThrows(IllegalArgumentException::class.java) {
            RapidClickConfig(maxClickCount = 0)
        }
    }

    @Test
    fun `maxDurationMs below 1000 fails`() {
        assertThrows(IllegalArgumentException::class.java) {
            RapidClickConfig(maxDurationMs = 999)
        }
    }

    @Test
    fun `taskTimeoutMs above 300000 fails`() {
        assertThrows(IllegalArgumentException::class.java) {
            RapidClickConfig(taskTimeoutMs = 300001)
        }
    }

    @Test
    fun `targetFreshnessMs above 1000 fails`() {
        assertThrows(IllegalArgumentException::class.java) {
            RapidClickConfig(targetFreshnessMs = 1001)
        }
    }
}
