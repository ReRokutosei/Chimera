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

import com.rerokutosei.chimera.data.model.OcrSensitiveCategory
import com.rerokutosei.chimera.data.model.OcrSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrPipelineTest {

    @Test
    fun buildPaddleNchwInput_usesBgrChannelOrderAndPerChannelNorm() {
        // Pure red pixel (R=255, G=0, B=0)
        val pixels = intArrayOf(0xFFFF0000.toInt())
        val out = OcrPrePostProcessor.buildPaddleNchwInput(
            pixels = pixels,
            width = 1,
            height = 1,
            mean = floatArrayOf(0.5f, 0.5f, 0.5f),
            std = floatArrayOf(0.5f, 0.5f, 0.5f)
        )
        // Expected [B, G, R] -> [-1, -1, +1]
        assertEquals(-1f, out[0], 1e-4f)
        assertEquals(-1f, out[1], 1e-4f)
        assertEquals(1f, out[2], 1e-4f)
    }

    @Test
    fun computeDetInputSize_roundsToMultipleOf32AndCapsLongEdge() {
        val (w, h) = OcrPrePostProcessor.computeDetInputSize(1920, 1080, maxLongEdge = 960)
        assertEquals(0, w % 32)
        assertEquals(0, h % 32)
        assertEquals(960, w)
    }

    @Test
    fun extractDbNetBoxes_findsNormalizedComponentAndUnclips() {
        val w = 40
        val h = 40
        val map = FloatArray(w * h) { 0f }
        for (y in 10..15) {
            for (x in 8..24) {
                map[y * w + x] = 0.9f
            }
        }
        val boxes = OcrPrePostProcessor.extractDbNetBoxes(map, w, h)
        assertEquals(1, boxes.size)
        val box = boxes.first()
        assertTrue(box.left < 8f / w)
        assertTrue(box.right > 25f / w)
        assertTrue(box.top < 10f / h)
        assertTrue(box.bottom > 16f / h)
    }

    @Test
    fun parseDictionary_andDecodeCtcGreedy_followESearchRules() {
        val dic = OcrPrePostProcessor.parseDictionary("a\nb\nc\n")
        assertEquals(listOf("a", "b", "c", " "), dic)

        // Timesteps: [a, a, blank, b, c, space]
        val vocab = 5 // 0=blank, 1=a, 2=b, 3=c, 4=" "
        val logits = FloatArray(6 * vocab) { 0f }
        val indices = intArrayOf(1, 1, 0, 2, 3, 4)
        for (t in indices.indices) {
            logits[t * vocab + indices[t]] = 0.95f
        }
        val result = OcrPrePostProcessor.decodeCtcGreedy(logits, 6, vocab, dic)
        assertEquals("abc", result.text)
        assertTrue(result.confidence > 0.9f)
    }

    @Test
    fun sensitiveTextMatcher_detectsConfiguredCategories() {
        val settings = OcrSettings(
            enabledCategories = OcrSensitiveCategory.entries.toSet(),
            customKeywords = "秘密, SecretCode"
        )
        assertTrue(OcrSensitiveCategory.PHONE in SensitiveTextMatcher.matchCategories("联系 138-1234-5678", settings))
        assertTrue(OcrSensitiveCategory.ID_CARD in SensitiveTextMatcher.matchCategories("11010519900101123X", settings))
        assertTrue(OcrSensitiveCategory.EMAIL in SensitiveTextMatcher.matchCategories("hi@example.com", settings))
        assertTrue(OcrSensitiveCategory.BANK_CARD in SensitiveTextMatcher.matchCategories("6222 0210 0012 3456 789", settings))
        assertTrue(OcrSensitiveCategory.URL_IP in SensitiveTextMatcher.matchCategories("http://192.168.1.1/test", settings))
        assertTrue(OcrSensitiveCategory.LONG_NUMBER in SensitiveTextMatcher.matchCategories("订单号 2026121900123", settings))
        assertTrue(OcrSensitiveCategory.CUSTOM_KEYWORD in SensitiveTextMatcher.matchCategories("这是秘密信息", settings))
    }
}
