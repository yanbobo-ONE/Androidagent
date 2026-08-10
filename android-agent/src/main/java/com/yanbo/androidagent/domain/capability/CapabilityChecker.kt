package com.yanbo.androidagent.domain.capability

import android.content.Context
import android.os.Build
import android.provider.Settings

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

    override fun check(): CapabilitySnapshot {
        val capabilities = mapOf(
            AgentCapability.ACCESSIBILITY to checkAccessibility(),
            AgentCapability.SCREEN_CAPTURE to checkScreenCapture()
        )
        return CapabilitySnapshot(capabilities)
    }

    private fun checkAccessibility(): CapabilityStatus {
        return try {
            val raw = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
            if (raw.isNullOrBlank()) return CapabilityStatus.REQUIRED

            val services = raw.split(":").map { it.trim().lowercase() }
            val found = services.any { it.contains("androidagent") }

            if (found) CapabilityStatus.GRANTED else CapabilityStatus.REQUIRED
        } catch (_: Exception) {
            CapabilityStatus.REQUIRED
        }
    }

    private fun checkScreenCapture(): CapabilityStatus {
        return try {
            val raw = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
            if (raw.isNullOrBlank()) return CapabilityStatus.REQUIRED

            val services = raw.split(":").map { it.trim().lowercase() }
            val hasAccessibility = services.any { it.contains("androidagent") }

            if (!hasAccessibility) return CapabilityStatus.REQUIRED

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                CapabilityStatus.GRANTED
            } else {
                CapabilityStatus.NOT_AVAILABLE_YET
            }
        } catch (_: Exception) {
            CapabilityStatus.REQUIRED
        }
    }
}
