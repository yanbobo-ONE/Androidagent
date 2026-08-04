package com.yanbo.androidagent.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class AgentAccessibilityService : AccessibilityService() {
    companion object {
        var instance: AgentAccessibilityService? = null
            private set
    }

    lateinit var snapshotMapper: AccessibilitySnapshotMapper
        private set
    lateinit var actionExecutor: AccessibilityActionExecutor
        private set

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        snapshotMapper = AccessibilitySnapshotMapper()
        actionExecutor = AccessibilityActionExecutor(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Events are handled by the observation source
    }

    override fun onInterrupt() {
        // Service interrupted
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }
}
