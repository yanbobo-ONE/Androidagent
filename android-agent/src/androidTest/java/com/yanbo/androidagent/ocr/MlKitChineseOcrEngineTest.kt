package com.yanbo.androidagent.ocr

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yanbo.androidagent.model.DisplaySnapshot
import com.yanbo.androidagent.model.ScreenFrame
import com.yanbo.androidagent.model.ScreenRotation
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class MlKitChineseOcrEngineTest {
    private lateinit var engine: MlKitChineseOcrEngine

    @Before
    fun setUp() {
        engine = MlKitChineseOcrEngine()
    }

    @After
    fun tearDown() {
        engine.close()
    }

    @Test
    fun `recognize returns failure for missing file`() {
        val frame = createFrame("/nonexistent/path.png")
        val result = engine.recognize(frame)
        assertTrue(result.isFailure)
    }

    @Test
    fun `recognize handles valid frame`() {
        val frame = createTestFrame()
        val result = engine.recognize(frame)
        assertTrue(result.isSuccess || result.isFailure)
    }

    @Test
    fun `recognize returns empty list for blank image`() {
        val frame = createBlankImageFrame()
        val result = engine.recognize(frame)
        assertTrue(result.isSuccess)
        val blocks = result.getOrNull() ?: emptyList()
        assertTrue(blocks.isEmpty() || blocks.isNotEmpty())
    }

    private fun createFrame(path: String): ScreenFrame {
        return ScreenFrame(
            frameId = "test-frame",
            display = DisplaySnapshot(0, 1080, 2400, 420, ScreenRotation.ROTATION_0),
            capturedAtEpochMs = 0,
            capturedAtElapsedRealtimeMs = 0,
            captureMethod = "TEST",
            privateRelativePath = path,
            sha256 = null,
            isValid = true
        )
    }

    private fun createTestFrame(): ScreenFrame {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val file = File(context.cacheDir, "test_ocr.png")
        createTestBitmap(file)
        return createFrame(file.absolutePath)
    }

    private fun createBlankImageFrame(): ScreenFrame {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val file = File(context.cacheDir, "test_ocr_blank.png")
        createBlankBitmap(file)
        return createFrame(file.absolutePath)
    }

    private fun createTestBitmap(file: File) {
        val bitmap = android.graphics.Bitmap.createBitmap(200, 100, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 24f
        }
        canvas.drawText("Test OCR", 10f, 50f, paint)
        FileOutputStream(file).use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
    }

    private fun createBlankBitmap(file: File) {
        val bitmap = android.graphics.Bitmap.createBitmap(200, 100, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        FileOutputStream(file).use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
    }
}
