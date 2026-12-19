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

import com.rerokutosei.chimera.data.model.NormalizedRect
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CtcDecodeResult(
    val text: String,
    val confidence: Float
)

/**
 * Pure Kotlin pre/post-processing aligned with eSearch-OCR (PaddleOCR ONNX models).
 * Note: eSearch-OCR feeds channels in [B, G, R] NCHW order and appends/replaces the
 * trailing dictionary newline with a space character.
 */
object OcrPrePostProcessor {

    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val BYTE_MASK = 0xFF
    private const val INV_255 = 1f / 255f

    const val DEFAULT_DET_THRESHOLD = 0.3f
    const val DEFAULT_DET_MIN_SCORE = 0.45f
    const val DEFAULT_DET_MIN_SIDE = 3
    const val DEFAULT_DET_UNCLIP_RATIO = 1.5f
    const val DEFAULT_DET_MAX_EDGE = 960
    const val DEFAULT_REC_HEIGHT = 48

    val DET_MEAN = floatArrayOf(0.485f, 0.456f, 0.406f)
    val DET_STD = floatArrayOf(0.229f, 0.224f, 0.225f)
    val REC_MEAN = floatArrayOf(0.5f, 0.5f, 0.5f)
    val REC_STD = floatArrayOf(0.5f, 0.5f, 0.5f)

    fun computeDetInputSize(
        width: Int,
        height: Int,
        maxLongEdge: Int = DEFAULT_DET_MAX_EDGE
    ): Pair<Int, Int> {
        val maxSide = max(width, height).coerceAtLeast(1)
        val ratio = if (maxSide > maxLongEdge) maxLongEdge.toFloat() / maxSide else 1f
        val resizeW = max(32, ((width * ratio) / 32f).roundToInt() * 32)
        val resizeH = max(32, ((height * ratio) / 32f).roundToInt() * 32)
        return resizeW to resizeH
    }

    /**
     * Converts ARGB_8888 pixels into NCHW FloatArray in **[B, G, R]** channel order,
     * applying per-channel `[mean]` and `[std]` indexed as `[R, G, B]`.
     */
    fun buildPaddleNchwInput(
        pixels: IntArray,
        width: Int,
        height: Int,
        mean: FloatArray,
        std: FloatArray
    ): FloatArray {
        val planeSize = width * height
        val output = FloatArray(planeSize * 3)
        val blueOffset = 0
        val greenOffset = planeSize
        val redOffset = planeSize * 2

        val invStdR = 1f / std[0]
        val invStdG = 1f / std[1]
        val invStdB = 1f / std[2]

        for (i in 0 until planeSize) {
            val c = pixels[i]
            val r = ((c ushr RED_SHIFT) and BYTE_MASK) * INV_255
            val g = ((c ushr GREEN_SHIFT) and BYTE_MASK) * INV_255
            val b = (c and BYTE_MASK) * INV_255
            output[blueOffset + i] = (b - mean[2]) * invStdB
            output[greenOffset + i] = (g - mean[1]) * invStdG
            output[redOffset + i] = (r - mean[0]) * invStdR
        }
        return output
    }

    /**
     * Extracts normalized `[0..1]` axis-aligned text bounding boxes from a DBNet probability map
     * using iterative BFS connected components and unclip expansion matching eSearch-OCR.
     */
    @Suppress("LongParameterList", "CyclomaticComplexMethod")
    fun extractDbNetBoxes(
        probMap: FloatArray,
        mapWidth: Int,
        mapHeight: Int,
        threshold: Float = DEFAULT_DET_THRESHOLD,
        minScore: Float = DEFAULT_DET_MIN_SCORE,
        minSide: Int = DEFAULT_DET_MIN_SIDE,
        unclipRatio: Float = DEFAULT_DET_UNCLIP_RATIO
    ): List<NormalizedRect> {
        if (mapWidth <= 0 || mapHeight <= 0 || probMap.size < mapWidth * mapHeight) return emptyList()
        val total = mapWidth * mapHeight
        val visited = BooleanArray(total)
        val queue = IntArray(total)
        val boxes = ArrayList<NormalizedRect>()

        for (y in 0 until mapHeight) {
            val rowOffset = y * mapWidth
            for (x in 0 until mapWidth) {
                val startIdx = rowOffset + x
                if (!visited[startIdx] && probMap[startIdx] > threshold) {
                    val component = collectComponent(probMap, visited, queue, mapWidth, mapHeight, startIdx, threshold)
                    componentToNormalizedRect(component, mapWidth, mapHeight, minScore, minSide, unclipRatio)
                        ?.let(boxes::add)
                }
            }
        }

        return boxes.sortedWith(compareBy({ (it.top * 40f).roundToInt() }, { it.left }))
    }

    @Suppress("LongParameterList")
    private fun componentToNormalizedRect(
        component: ComponentStats,
        mapWidth: Int,
        mapHeight: Int,
        minScore: Float,
        minSide: Int,
        unclipRatio: Float
    ): NormalizedRect? {
        if (component.boxWidth < minSide || component.boxHeight < minSide) return null
        if (component.meanScore < minScore) return null

        val area = (component.boxWidth * component.boxHeight).toFloat()
        val perimeter = 2f * (component.boxWidth + component.boxHeight)
        val expand = if (perimeter > 0f) (area * unclipRatio) / perimeter else 0f

        val left = ((component.minX - expand) / mapWidth).coerceIn(0f, 1f)
        val top = ((component.minY - expand) / mapHeight).coerceIn(0f, 1f)
        val right = ((component.maxX + 1f + expand) / mapWidth).coerceIn(0f, 1f)
        val bottom = ((component.maxY + 1f + expand) / mapHeight).coerceIn(0f, 1f)

        val rect = NormalizedRect(left, top, right, bottom).normalized()
        val expandedMinSide = min(rect.width * mapWidth, rect.height * mapHeight)
        return rect.takeIf { expandedMinSide >= minSide + 2 && it.isValid(minSize = 0.004f) }
    }

    private data class ComponentStats(
        val minX: Int,
        val minY: Int,
        val maxX: Int,
        val maxY: Int,
        val meanScore: Float
    ) {
        val boxWidth: Int get() = maxX - minX + 1
        val boxHeight: Int get() = maxY - minY + 1
    }

    private fun collectComponent(
        probMap: FloatArray,
        visited: BooleanArray,
        queue: IntArray,
        width: Int,
        height: Int,
        startIdx: Int,
        threshold: Float
    ): ComponentStats {
        var head = 0
        var tail = 0
        queue[tail++] = startIdx
        visited[startIdx] = true

        var minX = startIdx % width
        var maxX = minX
        var minY = startIdx / width
        var maxY = minY
        var scoreSum = 0f
        var count = 0

        while (head < tail) {
            val idx = queue[head++]
            val cx = idx % width
            val cy = idx / width
            scoreSum += probMap[idx]
            count++
            if (cx < minX) minX = cx
            if (cx > maxX) maxX = cx
            if (cy < minY) minY = cy
            if (cy > maxY) maxY = cy

            if (cx > 0) {
                val n = idx - 1
                if (!visited[n] && probMap[n] > threshold) {
                    visited[n] = true
                    queue[tail++] = n
                }
            }
            if (cx + 1 < width) {
                val n = idx + 1
                if (!visited[n] && probMap[n] > threshold) {
                    visited[n] = true
                    queue[tail++] = n
                }
            }
            if (cy > 0) {
                val n = idx - width
                if (!visited[n] && probMap[n] > threshold) {
                    visited[n] = true
                    queue[tail++] = n
                }
            }
            if (cy + 1 < height) {
                val n = idx + width
                if (!visited[n] && probMap[n] > threshold) {
                    visited[n] = true
                    queue[tail++] = n
                }
            }
        }
        return ComponentStats(minX, minY, maxX, maxY, if (count > 0) scoreSum / count else 0f)
    }

    /**
     * Parses a PaddleOCR dictionary file following eSearch-OCR's trailing-space rule.
     */
    fun parseDictionary(rawText: String): List<String> {
        val lines = rawText.split(Regex("\\r\\n|\\r|\\n")).toMutableList()
        if (lines.isNotEmpty() && lines.last().isEmpty()) {
            lines[lines.lastIndex] = " "
        } else {
            lines.add(" ")
        }
        return lines
    }

    /**
     * Greedy CTC decoder: skips blank index `0`, collapses consecutive duplicates,
     * maps index `i` to `dictionary[i - 1]`.
     */
    fun decodeCtcGreedy(
        logits: FloatArray,
        timeSteps: Int,
        vocabSize: Int,
        dictionary: List<String>
    ): CtcDecodeResult {
        if (timeSteps <= 0 || vocabSize <= 1 || logits.size < timeSteps * vocabSize) {
            return CtcDecodeResult("", 0f)
        }
        val sb = StringBuilder()
        var prevIndex = -1
        var confSum = 0f
        var charCount = 0

        for (t in 0 until timeSteps) {
            val base = t * vocabSize
            var bestIdx = 0
            var bestVal = logits[base]
            for (v in 1 until vocabSize) {
                val score = logits[base + v]
                if (score > bestVal) {
                    bestVal = score
                    bestIdx = v
                }
            }
            if (bestIdx != 0 && bestIdx != prevIndex) {
                val dictIdx = bestIdx - 1
                if (dictIdx in dictionary.indices) {
                    sb.append(dictionary[dictIdx])
                    confSum += bestVal
                    charCount++
                }
            }
            prevIndex = bestIdx
        }
        val meanConf = if (charCount > 0) confSum / charCount else 0f
        return CtcDecodeResult(sb.toString().trim(), meanConf)
    }
}
