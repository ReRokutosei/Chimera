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
