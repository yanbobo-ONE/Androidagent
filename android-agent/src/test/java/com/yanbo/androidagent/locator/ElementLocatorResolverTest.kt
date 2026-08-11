package com.yanbo.androidagent.locator

import com.yanbo.androidagent.model.AccessibilityNodeSnapshot
import com.yanbo.androidagent.model.DisplaySnapshot
import com.yanbo.androidagent.model.ExecutableEligibility
import com.yanbo.androidagent.model.OcrTextBlock
import com.yanbo.androidagent.model.ScreenFrame
import com.yanbo.androidagent.model.ScreenRect
import com.yanbo.androidagent.model.ScreenRotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ElementLocatorResolverTest {
    private val resolver = ElementLocatorResolver()

    private val defaultDisplay = DisplaySnapshot(0, 1080, 2400, 420, ScreenRotation.ROTATION_0)

    private fun createNode(
        nodeId: String,
        resourceId: String? = null,
        contentDescription: String? = null,
        text: String? = null,
        visibleToUser: Boolean = true,
        enabled: Boolean = true,
        clickable: Boolean = true,
        editable: Boolean = false,
        bounds: ScreenRect = ScreenRect(0, 0, 100, 100)
    ): AccessibilityNodeSnapshot {
        return AccessibilityNodeSnapshot(
            nodeId = nodeId,
            parentNodeId = null,
            childIndex = 0,
            windowId = 0,
            viewIdResourceName = resourceId,
            semanticId = resourceId,
            className = "android.view.View",
            packageName = "com.yanbo.faketicket",
            rawText = text,
            normalizedText = text?.trim(),
            contentDescription = contentDescription,
            boundsInScreen = bounds,
            visibleToUser = visibleToUser,
            enabled = enabled,
            clickable = clickable,
            editable = editable,
            scrollable = false,
            supportedActions = emptySet(),
            observedAtElapsedRealtimeMs = 0
        )
    }

    private fun createOcrBlock(
        blockId: String,
        frameId: String,
        text: String,
        confidence: Float,
        bounds: ScreenRect = ScreenRect(0, 0, 100, 100)
    ): OcrTextBlock {
        return OcrTextBlock(
            blockId = blockId,
            frameId = frameId,
            rawText = text,
            normalizedText = text,
            confidence = confidence,
            boundingBox = bounds,
            recognizedAtElapsedRealtimeMs = 0
        )
    }

    private fun createFrame(frameId: String): ScreenFrame {
        return ScreenFrame(
            frameId = frameId,
            display = defaultDisplay,
            capturedAtEpochMs = 0,
            capturedAtElapsedRealtimeMs = 0,
            captureMethod = com.yanbo.androidagent.model.CaptureMethod.ACCESSIBILITY,
            pixels = null,
            privateRelativePath = "/test/path.png",
            sha256 = "abc123",
            containsSecureContent = false,
            isValid = true
        )
    }

    @Test
    fun `resourceId takes priority over other sources`() {
        val nodes = listOf(
            createNode("node1", resourceId = "action_buy", text = "Buy Button")
        )
        val locator = ElementLocator(resourceId = "action_buy")
        val result = resolver.resolve(locator, nodes, null)

        assertTrue(result is ElementLocationResult.Found)
        val element = (result as ElementLocationResult.Found).element
        assertEquals(ElementSource.RESOURCE_ID, element.source)
        assertEquals("node1", element.nodeId)
        assertNull(element.sourceConfidence)
    }

    @Test
    fun `contentDescription is second priority`() {
        val nodes = listOf(
            createNode("node1", contentDescription = "Buy Now")
        )
        val locator = ElementLocator(contentDescription = "Buy Now")
        val result = resolver.resolve(locator, nodes, null)

        assertTrue(result is ElementLocationResult.Found)
        val element = (result as ElementLocationResult.Found).element
        assertEquals(ElementSource.CONTENT_DESCRIPTION, element.source)
        assertEquals("node1", element.nodeId)
    }

    @Test
    fun `accessibility text beats OCR`() {
        val nodes = listOf(
            createNode("node1", text = "Confirm")
        )
        val frame = createFrame("frame1")
        val ocrBlocks = listOf(
            createOcrBlock("ocr1", "frame1", "Confirm", 0.95f)
        )
        val locator = ElementLocator(text = "Confirm")
        val result = resolver.resolve(locator, nodes, frame, ocrBlocks)

        assertTrue(result is ElementLocationResult.Found)
        val element = (result as ElementLocationResult.Found).element
        assertEquals(ElementSource.ACCESSIBILITY_TEXT, element.source)
        assertEquals("node1", element.nodeId)
    }

    @Test
    fun `OCR fallback works when accessibility fails`() {
        val nodes = emptyList<AccessibilityNodeSnapshot>()
        val frame = createFrame("frame1")
        val ocrBlocks = listOf(
            createOcrBlock("ocr1", "frame1", "Submit", 0.90f)
        )
        val locator = ElementLocator(text = "Submit")
        val result = resolver.resolve(locator, nodes, frame, ocrBlocks)

        assertTrue(result is ElementLocationResult.Found)
        val element = (result as ElementLocationResult.Found).element
        assertEquals(ElementSource.OCR_TEXT, element.source)
        assertEquals("ocr1", element.ocrBlockId)
        assertEquals("frame1", element.sourceFrameId)
        assertEquals(0.90f, element.sourceConfidence)
        assertEquals(ExecutableEligibility.EXECUTABLE, element.executableEligibility)
    }

    @Test
    fun `OCR fallback with multiple candidates returns Ambiguous`() {
        val nodes = emptyList<AccessibilityNodeSnapshot>()
        val frame = createFrame("frame1")
        val ocrBlocks = listOf(
            createOcrBlock("ocr1", "frame1", "Click", 0.90f),
            createOcrBlock("ocr2", "frame1", "Click", 0.92f)
        )
        val locator = ElementLocator(text = "Click")
        val result = resolver.resolve(locator, nodes, frame, ocrBlocks)

        assertTrue(result is ElementLocationResult.Ambiguous)
        assertEquals(ElementSource.OCR_TEXT, (result as ElementLocationResult.Ambiguous).source)
        assertEquals(2, result.candidateCount)
    }

    @Test
    fun `disabled nodes are ignored`() {
        val nodes = listOf(
            createNode("node1", resourceId = "action_buy", enabled = false)
        )
        val locator = ElementLocator(resourceId = "action_buy")
        val result = resolver.resolve(locator, nodes, null)

        assertTrue(result is ElementLocationResult.NotFound)
    }

    @Test
    fun `invisible nodes are ignored`() {
        val nodes = listOf(
            createNode("node1", resourceId = "action_buy", visibleToUser = false)
        )
        val locator = ElementLocator(resourceId = "action_buy")
        val result = resolver.resolve(locator, nodes, null)

        assertTrue(result is ElementLocationResult.NotFound)
    }

    @Test
    fun `OCR fallback disabled when allowOcrFallback is false`() {
        val nodes = emptyList<AccessibilityNodeSnapshot>()
        val frame = createFrame("frame1")
        val ocrBlocks = listOf(
            createOcrBlock("ocr1", "frame1", "Submit", 0.90f)
        )
        val locator = ElementLocator(text = "Submit", allowOcrFallback = false)
        val result = resolver.resolve(locator, nodes, frame, ocrBlocks)

        assertTrue(result is ElementLocationResult.NotFound)
    }

    @Test
    fun `OCR block with mismatched frameId is rejected`() {
        val nodes = emptyList<AccessibilityNodeSnapshot>()
        val frame = createFrame("frame1")
        val ocrBlocks = listOf(
            createOcrBlock("ocr1", "frame2", "Submit", 0.90f)
        )
        val locator = ElementLocator(text = "Submit")
        val result = resolver.resolve(locator, nodes, frame, ocrBlocks)

        assertTrue(result is ElementLocationResult.NotFound)
    }

    @Test
    fun `OCR block with out of bounds coordinates is rejected`() {
        val nodes = emptyList<AccessibilityNodeSnapshot>()
        val frame = createFrame("frame1")
        val ocrBlocks = listOf(
            createOcrBlock("ocr1", "frame1", "Submit", 0.90f, ScreenRect(0, 0, 2000, 2000))
        )
        val locator = ElementLocator(text = "Submit")
        val result = resolver.resolve(locator, nodes, frame, ocrBlocks)

        assertTrue(result is ElementLocationResult.NotFound)
    }

    @Test
    fun `OCR confidence exactly 0_85f is EXECUTABLE`() {
        val nodes = emptyList<AccessibilityNodeSnapshot>()
        val frame = createFrame("frame1")
        val ocrBlocks = listOf(
            createOcrBlock("ocr1", "frame1", "Submit", 0.85f)
        )
        val locator = ElementLocator(text = "Submit")
        val result = resolver.resolve(locator, nodes, frame, ocrBlocks)

        assertTrue(result is ElementLocationResult.Found)
        val element = (result as ElementLocationResult.Found).element
        assertEquals(ExecutableEligibility.EXECUTABLE, element.executableEligibility)
    }

    @Test
    fun `OCR confidence 0_849f is AUDIT_ONLY`() {
        val nodes = emptyList<AccessibilityNodeSnapshot>()
        val frame = createFrame("frame1")
        val ocrBlocks = listOf(
            createOcrBlock("ocr1", "frame1", "Submit", 0.849f)
        )
        val locator = ElementLocator(text = "Submit")
        val result = resolver.resolve(locator, nodes, frame, ocrBlocks)

        assertTrue(result is ElementLocationResult.Found)
        val element = (result as ElementLocationResult.Found).element
        assertEquals(ExecutableEligibility.AUDIT_ONLY, element.executableEligibility)
    }

    @Test
    fun `OCR confidence 0_0f is AUDIT_ONLY`() {
        val nodes = emptyList<AccessibilityNodeSnapshot>()
        val frame = createFrame("frame1")
        val ocrBlocks = listOf(
            createOcrBlock("ocr1", "frame1", "Submit", 0.0f)
        )
        val locator = ElementLocator(text = "Submit")
        val result = resolver.resolve(locator, nodes, frame, ocrBlocks)

        assertTrue(result is ElementLocationResult.Found)
        val element = (result as ElementLocationResult.Found).element
        assertEquals(ExecutableEligibility.AUDIT_ONLY, element.executableEligibility)
    }

    @Test
    fun `OCR confidence NaN is AUDIT_ONLY`() {
        val nodes = emptyList<AccessibilityNodeSnapshot>()
        val frame = createFrame("frame1")
        val ocrBlocks = listOf(
            createOcrBlock("ocr1", "frame1", "Submit", Float.NaN)
        )
        val locator = ElementLocator(text = "Submit")
        val result = resolver.resolve(locator, nodes, frame, ocrBlocks)

        assertTrue(result is ElementLocationResult.Found)
        val element = (result as ElementLocationResult.Found).element
        assertEquals(ExecutableEligibility.AUDIT_ONLY, element.executableEligibility)
    }

    @Test
    fun `OCR confidence Infinity is AUDIT_ONLY`() {
        val nodes = emptyList<AccessibilityNodeSnapshot>()
        val frame = createFrame("frame1")
        val ocrBlocks = listOf(
            createOcrBlock("ocr1", "frame1", "Submit", Float.POSITIVE_INFINITY)
        )
        val locator = ElementLocator(text = "Submit")
        val result = resolver.resolve(locator, nodes, frame, ocrBlocks)

        assertTrue(result is ElementLocationResult.Found)
        val element = (result as ElementLocationResult.Found).element
        assertEquals(ExecutableEligibility.AUDIT_ONLY, element.executableEligibility)
    }

    @Test
    fun `empty locator returns NotFound`() {
        val nodes = listOf(createNode("node1"))
        val locator = ElementLocator()
        val result = resolver.resolve(locator, nodes, null)

        assertTrue(result is ElementLocationResult.NotFound)
    }

    @Test
    fun `multiple resourceId candidates returns Ambiguous`() {
        val nodes = listOf(
            createNode("node1", resourceId = "action_buy"),
            createNode("node2", resourceId = "action_buy")
        )
        val locator = ElementLocator(resourceId = "action_buy")
        val result = resolver.resolve(locator, nodes, null)

        assertTrue(result is ElementLocationResult.Ambiguous)
        assertEquals(ElementSource.RESOURCE_ID, (result as ElementLocationResult.Ambiguous).source)
        assertEquals(2, result.candidateCount)
    }

    @Test
    fun `OCR result has non empty sourceEvidenceIds`() {
        val nodes = emptyList<AccessibilityNodeSnapshot>()
        val frame = createFrame("frame1")
        val ocrBlocks = listOf(
            createOcrBlock("ocr1", "frame1", "Submit", 0.90f)
        )
        val locator = ElementLocator(text = "Submit")
        val result = resolver.resolve(locator, nodes, frame, ocrBlocks)

        assertTrue(result is ElementLocationResult.Found)
        val element = (result as ElementLocationResult.Found).element
        assertTrue(element.sourceEvidenceIds.isNotEmpty())
        assertEquals("ocr1", element.sourceEvidenceIds.first())
    }

    @Test
    fun `OCR result has null nodeId`() {
        val nodes = emptyList<AccessibilityNodeSnapshot>()
        val frame = createFrame("frame1")
        val ocrBlocks = listOf(
            createOcrBlock("ocr1", "frame1", "Submit", 0.90f)
        )
        val locator = ElementLocator(text = "Submit")
        val result = resolver.resolve(locator, nodes, frame, ocrBlocks)

        assertTrue(result is ElementLocationResult.Found)
        val element = (result as ElementLocationResult.Found).element
        assertNull(element.nodeId)
    }

    @Test
    fun `accessibility source has null sourceConfidence`() {
        val nodes = listOf(
            createNode("node1", resourceId = "action_buy")
        )
        val locator = ElementLocator(resourceId = "action_buy")
        val result = resolver.resolve(locator, nodes, null)

        assertTrue(result is ElementLocationResult.Found)
        val element = (result as ElementLocationResult.Found).element
        assertNull(element.sourceConfidence)
    }

    @Test
    fun `invalid bounds are rejected`() {
        val nodes = listOf(
            createNode("node1", resourceId = "action_buy", bounds = ScreenRect(0, 0, 0, 0))
        )
        val locator = ElementLocator(resourceId = "action_buy")
        val result = resolver.resolve(locator, nodes, null)

        assertTrue(result is ElementLocationResult.NotFound)
    }
}
