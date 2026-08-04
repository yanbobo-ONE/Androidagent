package com.yanbo.androidagent.domain.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskConfigValidatorTest {
    @Test
    fun `valid config passes validation`() {
        val config = AgentTaskConfig()
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Valid)
    }

    @Test
    fun `empty query fails validation`() {
        val config = AgentTaskConfig(query = "")
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Invalid)
        assertTrue((result as ConfigValidationResult.Invalid).errors.containsKey("query"))
    }

    @Test
    fun `whitespace query fails validation`() {
        val config = AgentTaskConfig(query = "   ")
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Invalid)
        assertTrue((result as ConfigValidationResult.Invalid).errors.containsKey("query"))
    }

    @Test
    fun `unknown ticket tier fails validation`() {
        val config = AgentTaskConfig(ticketTierId = "tier-999")
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Invalid)
        assertTrue((result as ConfigValidationResult.Invalid).errors.containsKey("ticketTierId"))
    }

    @Test
    fun `quantity below minimum fails validation`() {
        val config = AgentTaskConfig(quantity = 0)
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Invalid)
        assertTrue((result as ConfigValidationResult.Invalid).errors.containsKey("quantity"))
    }

    @Test
    fun `quantity above maximum fails validation`() {
        val config = AgentTaskConfig(quantity = 3)
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Invalid)
        assertTrue((result as ConfigValidationResult.Invalid).errors.containsKey("quantity"))
    }

    @Test
    fun `rapid click interval below minimum fails validation`() {
        val config = AgentTaskConfig(rapidClickIntervalMs = 99)
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Invalid)
        assertTrue((result as ConfigValidationResult.Invalid).errors.containsKey("rapidClickIntervalMs"))
    }

    @Test
    fun `rapid click interval at minimum passes validation`() {
        val config = AgentTaskConfig(rapidClickIntervalMs = 100)
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Valid)
    }

    @Test
    fun `max rapid clicks above maximum fails validation`() {
        val config = AgentTaskConfig(maxRapidClicks = 101)
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Invalid)
        assertTrue((result as ConfigValidationResult.Invalid).errors.containsKey("maxRapidClicks"))
    }

    @Test
    fun `max rapid clicks at maximum passes validation`() {
        val config = AgentTaskConfig(maxRapidClicks = 100)
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Valid)
    }

    @Test
    fun `max duration above maximum fails validation`() {
        val config = AgentTaskConfig(maxRapidClickDurationMs = 15001)
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Invalid)
        assertTrue((result as ConfigValidationResult.Invalid).errors.containsKey("maxRapidClickDurationMs"))
    }

    @Test
    fun `max duration at maximum passes validation`() {
        val config = AgentTaskConfig(maxRapidClickDurationMs = 15000)
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Valid)
    }

    @Test
    fun `task timeout below minimum fails validation`() {
        val config = AgentTaskConfig(taskTimeoutMs = 29999)
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Invalid)
        assertTrue((result as ConfigValidationResult.Invalid).errors.containsKey("taskTimeoutMs"))
    }

    @Test
    fun `task timeout above maximum fails validation`() {
        val config = AgentTaskConfig(taskTimeoutMs = 300001)
        val result = TaskConfigValidator.validate(config)
        assertTrue(result is ConfigValidationResult.Invalid)
        assertTrue((result as ConfigValidationResult.Invalid).errors.containsKey("taskTimeoutMs"))
    }
}
