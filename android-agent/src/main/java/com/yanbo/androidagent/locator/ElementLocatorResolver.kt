package com.yanbo.androidagent.locator

import com.yanbo.androidagent.model.AccessibilityNodeSnapshot
import com.yanbo.androidagent.model.ExecutableEligibility
import com.yanbo.androidagent.model.OcrTextBlock
import com.yanbo.androidagent.model.ScreenFrame
import com.yanbo.androidagent.ocr.TextNormalizer

data class ElementLocator(
    val resourceId: String? = null,
    val contentDescription: String? = null,
    val text: String? = null,
    val textMatchMode: TextMatchMode = TextMatchMode.EXACT,
    val allowOcrFallback: Boolean = true
)

enum class TextMatchMode { EXACT, CONTAINS }
enum class ElementSource { RESOURCE_ID, CONTENT_DESCRIPTION, ACCESSIBILITY_TEXT, OCR_TEXT }
enum class ExecutableEligibility { EXECUTABLE, AUDIT_ONLY }

data class LocatedElement(
    val source: ElementSource,
    val bounds: com.yanbo.androidagent.model.ScreenRect,
    val nodeId: String?,
    val ocrBlockId: String?,
    val sourceFrameId: String?,
    val sourceConfidence: Float?,
    val executableEligibility: ExecutableEligibility,
    val sourceEvidenceIds: List<String>
)

sealed interface ElementLocationResult {
    data class Found(val element: LocatedElement) : ElementLocationResult
    data class NotFound(val attemptedSources: List<ElementSource>) : ElementLocationResult
    data class Ambiguous(val source: ElementSource, val candidateCount: Int) : ElementLocationResult
}

class ElementLocatorResolver {
    fun resolve(
        locator: ElementLocator,
        nodes: List<AccessibilityNodeSnapshot>,
        frame: ScreenFrame?,
        ocrBlocks: List<OcrTextBlock> = emptyList()
    ): ElementLocationResult {
        val attemptedSources = mutableListOf<ElementSource>()

        if (locator.resourceId != null) {
            attemptedSources.add(ElementSource.RESOURCE_ID)
            val candidates = nodes.filter {
                it.viewIdResourceName == locator.resourceId && it.visibleToUser && it.enabled
            }
            val valid = candidates.filter { isValidBounds(it.boundsInScreen) }
            when (valid.size) {
                1 -> return ElementLocationResult.Found(valid[0].toLocatedElement(locator, frame, null))
                0 -> { /* continue */ }
                else -> return ElementLocationResult.Ambiguous(ElementSource.RESOURCE_ID, valid.size)
            }
        }

        if (locator.contentDescription != null) {
            attemptedSources.add(ElementSource.CONTENT_DESCRIPTION)
            val normalized = TextNormalizer.normalize(locator.contentDescription)
            val candidates = nodes.filter {
                it.contentDescription != null &&
                        TextNormalizer.normalize(it.contentDescription) == normalized &&
                        it.visibleToUser && it.enabled
            }
            val valid = candidates.filter { isValidBounds(it.boundsInScreen) }
            when (valid.size) {
                1 -> return ElementLocationResult.Found(valid[0].toLocatedElement(locator, frame, null))
                0 -> { /* continue */ }
                else -> return ElementLocationResult.Ambiguous(ElementSource.CONTENT_DESCRIPTION, valid.size)
            }
        }

        if (locator.text != null) {
            attemptedSources.add(ElementSource.ACCESSIBILITY_TEXT)
            val normalized = TextNormalizer.normalize(locator.text)
            val candidates = nodes.filter {
                it.normalizedText != null && TextNormalizer.normalize(it.normalizedText) == normalized &&
                        it.visibleToUser && it.enabled
            }
            val valid = candidates.filter { isValidBounds(it.boundsInScreen) }
            when (valid.size) {
                1 -> return ElementLocationResult.Found(valid[0].toLocatedElement(locator, frame, null))
                0 -> { /* continue */ }
                else -> return ElementLocationResult.Ambiguous(ElementSource.ACCESSIBILITY_TEXT, valid.size)
            }
        }

        if (locator.allowOcrFallback && frame != null) {
            attemptedSources.add(ElementSource.OCR_TEXT)
            val normalized = TextNormalizer.normalize(locator.text ?: "")
            val candidates = ocrBlocks.filter {
                TextNormalizer.normalize(it.normalizedText) == normalized && it.frameId == frame.frameId
            }
            val inBounds = candidates.filter {
                isValidBounds(it.boundingBox) && it.boundingBox.leftPx >= 0 &&
                        it.boundingBox.topPx >= 0 && it.boundingBox.rightPxExclusive <= frame.display.widthPx &&
                        it.boundingBox.bottomPxExclusive <= frame.display.heightPx
            }
            when (inBounds.size) {
                1 -> return ElementLocationResult.Found(inBounds[0].toLocatedElement(frame))
                0 -> { /* continue */ }
                else -> return ElementLocationResult.Ambiguous(ElementSource.OCR_TEXT, inBounds.size)
            }
        }

        return ElementLocationResult.NotFound(attemptedSources)
    }

    private fun matchText(haystack: String, needle: String, mode: TextMatchMode): Boolean {
        return when (mode) {
            TextMatchMode.EXACT -> haystack == needle
            TextMatchMode.CONTAINS -> haystack.contains(needle)
        }
    }

    private fun isValidBounds(bounds: com.yanbo.androidagent.model.ScreenRect): Boolean {
        return bounds.leftPx < bounds.rightPxExclusive && bounds.topPx < bounds.bottomPxExclusive
    }

    private fun AccessibilityNodeSnapshot.toLocatedElement(
        locator: ElementLocator,
        frame: ScreenFrame?,
        ocrBlockId: String?
    ): LocatedElement {
        return LocatedElement(
            source = when {
                locator.resourceId != null -> ElementSource.RESOURCE_ID
                locator.contentDescription != null -> ElementSource.CONTENT_DESCRIPTION
                else -> ElementSource.ACCESSIBILITY_TEXT
            },
            bounds = boundsInScreen,
            nodeId = nodeId,
            ocrBlockId = ocrBlockId,
            sourceFrameId = frame?.frameId,
            sourceConfidence = null,
            executableEligibility = if (clickable || editable) ExecutableEligibility.EXECUTABLE else ExecutableEligibility.AUDIT_ONLY,
            sourceEvidenceIds = listOf(nodeId)
        )
    }

    private fun OcrTextBlock.toLocatedElement(frame: ScreenFrame): LocatedElement {
        val isExecutable = confidence >= 0.85f && confidence.isFinite()
        return LocatedElement(
            source = ElementSource.OCR_TEXT,
            bounds = boundingBox,
            nodeId = null,
            ocrBlockId = blockId,
            sourceFrameId = frameId,
            sourceConfidence = confidence,
            executableEligibility = if (isExecutable) ExecutableEligibility.EXECUTABLE else ExecutableEligibility.AUDIT_ONLY,
            sourceEvidenceIds = listOf(blockId)
        )
    }
}
