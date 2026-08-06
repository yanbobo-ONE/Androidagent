package com.yanbo.androidagent.domain.capability

import android.content.Context
import android.provider.Settings
import android.text.TextUtils.SimpleStringSplitter

enum class AgentCapability {
    ACCESSIBILITY,
    SCREEN_CAPTURE
}

enum class CapabilityStatus {
    GRANTED,
    REQUIRED,
    NOT_AVAILABLE_YET
}

data class CapabilitySnapshot(
    val capabilities: Map<AgentCapability, CapabilityStatus>
) {
    fun statusOf(capability: AgentCapability): CapabilityStatus =
        capabilities[capability] ?: CapabilityStatus.REQUIRED
}

interface CapabilityChecker {
    fun check(): CapabilitySnapshot
}

class AndroidCapabilityChecker(
    private val context: Context
) : CapabilityChecker {

    private val targetPackage = "com.yanbo.androidagent"

    override fun check(): CapabilitySnapshot {
        val capabilities = mapOf(
            AgentCapability.ACCESSIBILITY to checkAccessibility(),
            AgentCapability.SCREEN_CAPTURE to CapabilityStatus.NOT_AVAILABLE_YET
        )
        return CapabilitySnapshot(capabilities)
    }

    private fun checkAccessibility(): CapabilityStatus {
        return try {
            val enabled = isAccessibilityEnabled()
            val hasOurService = isOurServiceEnabled()
            if (enabled && hasOurService) {
                CapabilityStatus.GRANTED
            } else {
                CapabilityStatus.REQUIRED
            }
        } catch (_: Exception) {
            CapabilityStatus.REQUIRED
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED, 0
        )
        return enabled == 1
    }

    private fun isOurServiceEnabled(): Boolean {
        val raw = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = SimpleStringSplitter(':')
        splitter.setString(raw)
        while (splitter.hasNext()) {
            val name = splitter.next()
            if (name.equals("$targetPackage/$targetPackage.accessibility.AgentAccessibilityService", ignoreCase = true)) {
                return true
            }
        }
        return false
    }
}
