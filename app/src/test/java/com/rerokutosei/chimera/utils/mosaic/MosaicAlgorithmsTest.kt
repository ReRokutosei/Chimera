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

package com.rerokutosei.chimera.utils.mosaic

import com.rerokutosei.chimera.data.model.NormalizedRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MosaicAlgorithmsTest {

    @Test
    fun applyPixelMosaic_averagesEachBlockUniformly() {
        val width = 4
        val height = 4
        val pixels = IntArray(width * height) { idx ->
            val x = idx % width
            val y = idx / width
            when {
                x < 2 && y < 2 -> if (x == 0 && y == 0) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
                else -> 0xFF102030.toInt()
            }
        }

        MosaicAlgorithms.applyPixelMosaic(pixels, width, height, blockSize = 2)

        val topLeftAvg = pixels[0]
        assertEquals(topLeftAvg, pixels[1])
        assertEquals(topLeftAvg, pixels[width])
        assertEquals(topLeftAvg, pixels[width + 1])
        assertEquals(0xFF3F3F3F.toInt(), topLeftAvg)
        assertEquals(0xFF102030.toInt(), pixels[width * 3 + 3])
    }

    @Test
    fun stackBlur_softensSharpImpulseAndPreservesAlpha() {
        val width = 9
        val height = 9
        val pixels = IntArray(width * height) { 0x80000000.toInt() }
        val center = 4 * width + 4
        pixels[center] = 0x80FFFFFF.toInt()

        MosaicAlgorithms.stackBlur(pixels, width, height, radius = 2)

        val centerRed = (pixels[center] ushr 16) and 0xFF
        val neighborRed = (pixels[4 * width + 3] ushr 16) and 0xFF
        val alpha = (pixels[center] ushr 24) and 0xFF
        assertTrue("Center should be dimmed after blur", centerRed in 1..254)
        assertTrue("Neighbor should receive blurred energy", neighborRed > 0)
        assertEquals(0x80, alpha)
    }

    @Test
    fun stackBlur_largeRadiusDirectDivisionPreservesUniformColorAndAlpha() {
        val width = 16
        val height = 16
        val uniform = 0xCC4488BB.toInt()
        val pixels = IntArray(width * height) { uniform }

        MosaicAlgorithms.stackBlur(pixels, width, height, radius = 64)

        assertEquals(uniform, pixels[0])
        assertEquals(uniform, pixels[width * height / 2])
    }

    @Test
    fun stackBlur_largeRadiusDirectDivisionDiffusesImpulseAndPreservesAlpha() {
        val width = 33
        val height = 33
        val bgAlpha = 0x40
        val fgAlpha = 0xA5
        val pixels = IntArray(width * height) { idx ->
            val x = idx % width
            val y = idx / width
            if (x in 9..23 && y in 9..23) {
                (fgAlpha shl 24) or 0xFF8000
            } else {
                bgAlpha shl 24
            }
        }

        // radius = 64 => divSum = 65 * 65 = 4225 (> 1024), exercising the direct-division branch.
        MosaicAlgorithms.stackBlur(pixels, width, height, radius = 64)

        val center = pixels[16 * width + 16]
        val outside = pixels[16 * width + 4]
        val corner = pixels[0]

        val centerRed = (center ushr 16) and 0xFF
        val centerGreen = (center ushr 8) and 0xFF
        val outsideRed = (outside ushr 16) and 0xFF
        val cornerRed = (corner ushr 16) and 0xFF
        val cornerGreen = (corner ushr 8) and 0xFF

        assertTrue("Center red should be attenuated by large-radius blur", centerRed in 1..254)
        assertTrue("Center green should be attenuated by large-radius blur", centerGreen in 1..127)
        assertTrue("Outside pixel should receive diffused energy", outsideRed > 0)
        assertTrue("Corner red should smoothly decay below center", cornerRed in 1 until centerRed)
        assertTrue("Corner green should smoothly decay below center", cornerGreen in 1 until centerGreen)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = pixels[y * width + x]
                val expectedAlpha = if (x in 9..23 && y in 9..23) fgAlpha else bgAlpha
                assertEquals("Alpha must be preserved at ($x, $y)", expectedAlpha, (pixel ushr 24) and 0xFF)
                assertEquals("Blue channel must remain zero without overflow at ($x, $y)", 0, pixel and 0xFF)
            }
        }
    }

    @Test
    fun stackBlur_tinyDimensionsDoNotCrashAndPreserveAlpha() {
        val singleOriginal = 0x7F123456
        for (radius in intArrayOf(0, 4, 64)) {
            val single = intArrayOf(singleOriginal)
            MosaicAlgorithms.stackBlur(single, width = 1, height = 1, radius = radius)
            assertEquals("1x1 pixel must remain unchanged for radius=$radius", singleOriginal, single[0])
        }

        val twoByTwoAlphas = intArrayOf(0x80, 0x40, 0xC0, 0xFF)
        for (radius in intArrayOf(4, 64)) {
            val pixels = intArrayOf(
                0x80FF0000.toInt(),
                0x4000FF00.toInt(),
                0xC00000FF.toInt(),
                0xFF808080.toInt()
            )
            MosaicAlgorithms.stackBlur(pixels, width = 2, height = 2, radius = radius)

            val topLeftRed = (pixels[0] ushr 16) and 0xFF
            assertTrue("2x2 top-left red should blend for radius=$radius", topLeftRed in 1..254)
            for (i in pixels.indices) {
                assertEquals(
                    "2x2 alpha must be preserved at index=$i for radius=$radius",
                    twoByTwoAlphas[i],
                    (pixels[i] ushr 24) and 0xFF
                )
            }
        }
    }

    @Test
    fun sampleBorderColorArgb_picksMedianOuterBorderColor() {
        val width = 10
        val height = 10
        val bg = 0xFF224466.toInt()
        val fg = 0xFFEE1122.toInt()
        val pixels = IntArray(width * height) { bg }
        for (y in 3..6) {
            for (x in 3..6) {
                pixels[y * width + x] = fg
            }
        }

        val sampled = MosaicAlgorithms.sampleBorderColorArgb(
            pixels = pixels,
            width = width,
            height = height,
            left = 3,
            top = 3,
            right = 6,
            bottom = 6
        )
        assertEquals(bg, sampled)
    }

    @Test
    fun generateLowPolyTriangles_producesDeterministicNonEmptyMesh() {
        val width = 32
        val height = 24
        val pixels = IntArray(width * height) { idx ->
            val x = idx % width
            if (x < width / 2) 0xFFFF0000.toInt() else 0xFF0000FF.toInt()
        }

        val meshA = MosaicAlgorithms.generateLowPolyTriangles(pixels, width, height, pointCount = 40, seed = 7)
        val meshB = MosaicAlgorithms.generateLowPolyTriangles(pixels, width, height, pointCount = 40, seed = 7)

        assertTrue("Expected non-empty triangle list", meshA.isNotEmpty())
        assertEquals(meshA, meshB)
    }

    @Test
    fun normalizedRect_normalizesAndValidatesBounds() {
        val rect = NormalizedRect(left = 0.8f, top = 0.9f, right = 0.2f, bottom = 0.3f).normalized()
        assertEquals(0.2f, rect.left, 1e-5f)
        assertEquals(0.3f, rect.top, 1e-5f)
        assertEquals(0.8f, rect.right, 1e-5f)
        assertEquals(0.9f, rect.bottom, 1e-5f)
        assertTrue(rect.isValid())

        val tiny = NormalizedRect(left = 0.5f, top = 0.5f, right = 0.502f, bottom = 0.502f)
        assertFalse(tiny.isValid())
    }
}
