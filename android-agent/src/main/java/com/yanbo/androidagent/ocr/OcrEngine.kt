package com.yanbo.androidagent.ocr

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.yanbo.androidagent.model.OcrTextBlock
import com.yanbo.androidagent.model.ScreenFrame
import com.yanbo.androidagent.model.ScreenRect
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume

interface OcrEngine : AutoCloseable {
    suspend fun recognize(frame: ScreenFrame): Result<List<OcrTextBlock>>
}

class MlKitChineseOcrEngine : OcrEngine {
    private val recognizer = TextRecognition.getClient(
        ChineseTextRecognizerOptions.Builder().build()
    )

    override suspend fun recognize(frame: ScreenFrame): Result<List<OcrTextBlock>> {
        return try {
            val path = frame.privateRelativePath ?: return Result.failure(Exception("No frame path"))
            val file = File(path)
            if (!file.exists()) return Result.failure(Exception("Frame file not found"))

            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                ?: return Result.failure(Exception("Failed to decode frame"))

            val inputImage = InputImage.fromBitmap(bitmap, 0)
            val text = recognizeText(inputImage)
            bitmap.recycle()

            val blocks = text.map { block ->
                OcrTextBlock(
                    blockId = UUID.randomUUID().toString(),
                    frameId = frame.frameId,
                    rawText = block.text,
                    normalizedText = TextNormalizer.normalize(block.text),
                    confidence = 0.0f,
                    boundingBox = ScreenRect(
                        leftPx = block.boundingBox?.left ?: 0,
                        topPx = block.boundingBox?.top ?: 0,
                        rightPxExclusive = block.boundingBox?.right ?: 0,
                        bottomPxExclusive = block.boundingBox?.bottom ?: 0
                    ),
                    recognizedAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime()
                )
            }

            Result.success(blocks)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun recognizeText(inputImage: InputImage): List<com.google.mlkit.vision.text.Text.TextBlock> {
        return suspendCancellableCoroutine { continuation ->
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    continuation.resume(visionText.textBlocks)
                }
                .addOnFailureListener { e ->
                    continuation.resume(emptyList())
                }
        }
    }

    override fun close() {
        recognizer.close()
    }
}
