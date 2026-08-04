package com.yanbo.androidagent.domain.capability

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
    private val enabledServices: List<String> = emptyList(),
    private val screenCaptureGranted: Boolean = false
) : CapabilityChecker {
    private val targetComponent = "com.yanbo.androidagent/com.yanbo.androidagent.accessibility.AgentAccessibilityService"

    override fun check(): CapabilitySnapshot {
        val capabilities = mapOf(
            AgentCapability.ACCESSIBILITY to checkAccessibility(),
            AgentCapability.SCREEN_CAPTURE to checkScreenCapture()
        )
        return CapabilitySnapshot(capabilities)
    }

    private fun checkAccessibility(): CapabilityStatus {
        return if (enabledServices.contains(targetComponent)) {
            CapabilityStatus.GRANTED
        } else {
            CapabilityStatus.REQUIRED
        }
    }

    private fun checkScreenCapture(): CapabilityStatus {
        return if (screenCaptureGranted) {
            CapabilityStatus.GRANTED
        } else {
            CapabilityStatus.REQUIRED
        }
    }
}
