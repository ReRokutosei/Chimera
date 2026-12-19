/*
 * Chimera is an image stitching tool
 * Copyright (c) 2025 ReRokutosei
 *
 * Licensed under the GNU General Public License v3.0 (the "License");
 * you may redistribute and/or modify this program under the terms of the GNU
 * General Public License as published by the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.en.html>.
 */

package com.rerokutosei.chimera.utils.ocr

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtException
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import android.graphics.Matrix
import com.rerokutosei.chimera.data.local.ResolvedOcrModelFiles
import com.rerokutosei.chimera.data.model.NormalizedRect
import com.rerokutosei.chimera.data.model.OcrDetectedBox
import com.rerokutosei.chimera.data.model.OcrModelException
import com.rerokutosei.chimera.data.model.OcrSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.nio.FloatBuffer
import java.util.UUID
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Runs PaddleOCR-compatible ONNX models locally via ONNX Runtime Android.
 * Automatically falls back to detection-only mode when rec/dic files are absent.
 */
class OcrEngine {

    companion object {
        const val IS_AVAILABLE: Boolean = true
    }

    private var activeModelId: String? = null
    private var detSession: OrtSession? = null
    private var recSession: OrtSession? = null
    private var dictionary: List<String>? = null

    suspend fun runOcr(
        bitmap: Bitmap,
        modelFiles: ResolvedOcrModelFiles,
        settings: OcrSettings,
        onRecognizingProgress: (current: Int, total: Int) -> Unit
    ): Pair<List<OcrDetectedBox>, Boolean> = withContext(Dispatchers.Default) {
        try {
            ensureSessionsLoaded(modelFiles)
            currentCoroutineContext().ensureActive()

            val detBoxes = runDetection(bitmap)
            currentCoroutineContext().ensureActive()

            val rec = recSession
            val dic = dictionary
            val canRecognize = rec != null && !dic.isNullOrEmpty()
            if (!canRecognize) {
                val boxes = detBoxes.map { rect ->
                    OcrDetectedBox(
                        id = UUID.randomUUID().toString(),
                        rect = rect,
                        isSelected = false
                    )
                }
                return@withContext boxes to false
            }

            val results = ArrayList<OcrDetectedBox>(detBoxes.size)
            val total = detBoxes.size
            for (i in detBoxes.indices) {
                currentCoroutineContext().ensureActive()
                onRecognizingProgress(i + 1, total)
                val rect = detBoxes[i]
                val decoded = runRecognition(bitmap, rect, rec, dic)
                val categories = SensitiveTextMatcher.matchCategories(decoded.text, settings)
                results.add(
                    OcrDetectedBox(
                        id = UUID.randomUUID().toString(),
                        rect = rect,
                        text = decoded.text,
                        confidence = decoded.confidence,
                        matchedCategories = categories,
                        isSelected = categories.isNotEmpty()
                    )
                )
            }
            results to true
        } catch (e: OrtException) {
            throw OcrModelException("ONNX Runtime inference failed", e)
        }
    }

    private fun ensureSessionsLoaded(modelFiles: ResolvedOcrModelFiles) {
        if (activeModelId == modelFiles.info.id && detSession != null) return
        close()

        val env = OrtEnvironment.getEnvironment()
        val sessionOptions = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(max(2, Runtime.getRuntime().availableProcessors() / 2).coerceAtMost(4))
        }
        try {
            detSession = env.createSession(modelFiles.detFile.absolutePath, sessionOptions)
            if (modelFiles.recFile != null && modelFiles.dicFile != null) {
                recSession = env.createSession(modelFiles.recFile.absolutePath, sessionOptions)
                dictionary = OcrPrePostProcessor.parseDictionary(modelFiles.dicFile.readText(Charsets.UTF_8))
            }
            activeModelId = modelFiles.info.id
        } catch (e: OrtException) {
            close()
            throw e
        } finally {
            sessionOptions.close()
        }
    }

    private fun runDetection(source: Bitmap): List<NormalizedRect> {
        val session = detSession ?: return emptyList()
        val env = OrtEnvironment.getEnvironment()
        val (targetW, targetH) = OcrPrePostProcessor.computeDetInputSize(source.width, source.height)
        val resized = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        val pixels = IntArray(targetW * targetH)
        try {
            resized.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
        } finally {
            if (resized !== source) resized.recycle()
        }

        val inputData = OcrPrePostProcessor.buildPaddleNchwInput(
            pixels = pixels,
            width = targetW,
            height = targetH,
            mean = OcrPrePostProcessor.DET_MEAN,
            std = OcrPrePostProcessor.DET_STD
        )
        val inputName = session.inputNames.first()
        val shape = longArrayOf(1L, 3L, targetH.toLong(), targetW.toLong())

        OnnxTensor.createTensor(env, FloatBuffer.wrap(inputData), shape).use { inputTensor ->
            session.run(mapOf(inputName to inputTensor)).use { result ->
                val outTensor = result[0] as OnnxTensor
                val outShape = outTensor.info.shape
                val outH = outShape[2].toInt()
                val outW = outShape[3].toInt()
                val fb = outTensor.floatBuffer
                val probMap = FloatArray(fb.remaining())
                fb.get(probMap)
                return OcrPrePostProcessor.extractDbNetBoxes(probMap, outW, outH)
            }
        }
    }

    private fun runRecognition(
        source: Bitmap,
        rect: NormalizedRect,
        session: OrtSession,
        dictionary: List<String>
    ): CtcDecodeResult {
        val crop = cropNormalizedRect(source, rect) ?: return CtcDecodeResult("", 0f)
        val oriented = if (crop.width < crop.height) {
            val matrix = Matrix().apply { postRotate(-90f) }
            val rotated = Bitmap.createBitmap(crop, 0, 0, crop.width, crop.height, matrix, true)
            if (rotated !== crop) crop.recycle()
            rotated
        } else {
            crop
        }

        val targetH = OcrPrePostProcessor.DEFAULT_REC_HEIGHT
        val targetW = max(8, floor(targetH * (oriented.width.toFloat() / oriented.height.coerceAtLeast(1))).toInt())
        val resized = Bitmap.createScaledBitmap(oriented, targetW, targetH, true)
        val pixels = IntArray(targetW * targetH)
        try {
            resized.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
        } finally {
            if (resized !== oriented) resized.recycle()
            if (oriented !== source && !oriented.isRecycled) oriented.recycle()
        }

        val inputData = OcrPrePostProcessor.buildPaddleNchwInput(
            pixels = pixels,
            width = targetW,
            height = targetH,
            mean = OcrPrePostProcessor.REC_MEAN,
            std = OcrPrePostProcessor.REC_STD
        )
        val env = OrtEnvironment.getEnvironment()
        val inputName = session.inputNames.first()
        val shape = longArrayOf(1L, 3L, targetH.toLong(), targetW.toLong())

        return OnnxTensor.createTensor(env, FloatBuffer.wrap(inputData), shape).use { inputTensor ->
            session.run(mapOf(inputName to inputTensor)).use { result ->
                val outTensor = result[0] as OnnxTensor
                val outShape = outTensor.info.shape
                val timeSteps = outShape[1].toInt()
                val vocabSize = outShape[2].toInt()
                val fb = outTensor.floatBuffer
                val logits = FloatArray(fb.remaining())
                fb.get(logits)
                OcrPrePostProcessor.decodeCtcGreedy(logits, timeSteps, vocabSize, dictionary)
            }
        }
    }

    private fun cropNormalizedRect(source: Bitmap, rect: NormalizedRect): Bitmap? {
        val norm = rect.normalized()
        val left = (norm.left * source.width).roundToInt().coerceIn(0, source.width - 1)
        val top = (norm.top * source.height).roundToInt().coerceIn(0, source.height - 1)
        val right = (norm.right * source.width).roundToInt().coerceIn(left + 1, source.width)
        val bottom = (norm.bottom * source.height).roundToInt().coerceIn(top + 1, source.height)
        val w = (right - left).coerceAtLeast(1)
        val h = (bottom - top).coerceAtLeast(1)
        return Bitmap.createBitmap(source, left, top, w, h)
    }

    fun close() {
        try {
            detSession?.close()
        } catch (_: OrtException) {
            // Best-effort cleanup
        }
        try {
            recSession?.close()
        } catch (_: OrtException) {
            // Best-effort cleanup
        }
        detSession = null
        recSession = null
        dictionary = null
        activeModelId = null
    }
}
