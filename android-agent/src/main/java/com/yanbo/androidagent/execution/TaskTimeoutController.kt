package com.yanbo.androidagent.execution

class TaskTimeoutController(private val timeoutMs: Long) {
    private val startTimeMs: Long = System.currentTimeMillis()

    fun isWithinTimeout(): Boolean {
        return System.currentTimeMillis() - startTimeMs < timeoutMs
    }

    fun remainingMs(): Long {
        val remaining = timeoutMs - (System.currentTimeMillis() - startTimeMs)
        return if (remaining > 0) remaining else 0
    }
}