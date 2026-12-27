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

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

data class LowPolyTriangle(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val x3: Float,
    val y3: Float,
    val colorArgb: Int
)

/**
 * Pure Kotlin image processing algorithms used by the Mosaic editor.
 * All functions operate on ARGB_8888 IntArrays and have no Android framework dependencies
 * so they can be verified directly with JVM unit tests.
 */
object MosaicAlgorithms {

    private const val ALPHA_SHIFT = 24
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val BYTE_MASK = 0xFF
    private const val MAX_COLOR = 255
    private const val BORDER_SAMPLE_STEP = 2
    private const val EDGE_GRADIENT_THRESHOLD = 38
    private const val SUPER_TRIANGLE_FACTOR = 20f
    private const val EPSILON = 1e-6f
    private const val MAX_LUT_DIV_SUM = 1024

    /**
     * Applies block-average pixelation mosaic in-place on [pixels].
     */
    fun applyPixelMosaic(
        pixels: IntArray,
        width: Int,
        height: Int,
        blockSize: Int
    ) {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return
        val step = blockSize.coerceAtLeast(2)

        var y = 0
        while (y < height) {
            val blockEndY = min(y + step, height)
            var x = 0
            while (x < width) {
                val blockEndX = min(x + step, width)
                val avgColor = computeBlockAverage(pixels, width, x, y, blockEndX, blockEndY)
                fillBlock(pixels, width, x, y, blockEndX, blockEndY, avgColor)
                x += step
            }
            y += step
        }
    }

    private fun computeBlockAverage(
        pixels: IntArray,
        width: Int,
        startX: Int,
        startY: Int,
        endX: Int,
        endY: Int
    ): Int {
        var sumA = 0L
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var count = 0L
        for (by in startY until endY) {
            val rowOffset = by * width
            for (bx in startX until endX) {
                val c = pixels[rowOffset + bx]
                sumA += (c ushr ALPHA_SHIFT) and BYTE_MASK
                sumR += (c ushr RED_SHIFT) and BYTE_MASK
                sumG += (c ushr GREEN_SHIFT) and BYTE_MASK
                sumB += c and BYTE_MASK
                count++
            }
        }
        if (count == 0L) return 0
        val a = (sumA / count).toInt()
        val r = (sumR / count).toInt()
        val g = (sumG / count).toInt()
        val b = (sumB / count).toInt()
        return (a shl ALPHA_SHIFT) or (r shl RED_SHIFT) or (g shl GREEN_SHIFT) or b
    }

    private fun fillBlock(
        pixels: IntArray,
        width: Int,
        startX: Int,
        startY: Int,
        endX: Int,
        endY: Int,
        color: Int
    ) {
        for (by in startY until endY) {
            val rowOffset = by * width
            for (bx in startX until endX) {
                pixels[rowOffset + bx] = color
            }
        }
    }

    /**
     * Fast in-place StackBlur (O(width * height), independent of [radius]).
     */
    @Suppress("CyclomaticComplexMethod", "LongMethod", "NestedBlockDepth")
    fun stackBlur(
        pixels: IntArray,
        width: Int,
        height: Int,
        radius: Int
    ) {
        val r = radius.coerceIn(0, 254)
        if (r < 1 || width <= 0 || height <= 0 || pixels.size < width * height) return

        val wm = width - 1
        val hm = height - 1
        val wh = width * height
        val div = r + r + 1

        val red = IntArray(wh)
        val green = IntArray(wh)
        val blue = IntArray(wh)
        val vMin = IntArray(max(width, height))

        var divSum = (div + 1) shr 1
        divSum *= divSum
        val dv = if (divSum <= MAX_LUT_DIV_SUM) IntArray(256 * divSum) { it / divSum } else null

        val stack = Array(div) { IntArray(3) }
        val r1 = r + 1

        var yw = 0
        var yi = 0
        for (y in 0 until height) {
            var rInSum = 0
            var gInSum = 0
            var bInSum = 0
            var rOutSum = 0
            var gOutSum = 0
            var bOutSum = 0
            var rSum = 0
            var gSum = 0
            var bSum = 0

            for (i in -r..r) {
                val p = pixels[yi + min(wm, max(i, 0))]
                val sir = stack[i + r]
                sir[0] = (p and 0xFF0000) shr RED_SHIFT
                sir[1] = (p and 0x00FF00) shr GREEN_SHIFT
                sir[2] = p and 0x0000FF
                val rbs = r1 - abs(i)
                rSum += sir[0] * rbs
                gSum += sir[1] * rbs
                bSum += sir[2] * rbs
                if (i > 0) {
                    rInSum += sir[0]
                    gInSum += sir[1]
                    bInSum += sir[2]
                } else {
                    rOutSum += sir[0]
                    gOutSum += sir[1]
                    bOutSum += sir[2]
                }
            }

            var stackPointer = r
            for (x in 0 until width) {
                if (dv != null) {
                    red[yi] = dv[rSum]
                    green[yi] = dv[gSum]
                    blue[yi] = dv[bSum]
                } else {
                    red[yi] = rSum / divSum
                    green[yi] = gSum / divSum
                    blue[yi] = bSum / divSum
                }

                rSum -= rOutSum
                gSum -= gOutSum
                bSum -= bOutSum

                val stackStart = stackPointer - r + div
                var sir = stack[stackStart % div]

                rOutSum -= sir[0]
                gOutSum -= sir[1]
                bOutSum -= sir[2]

                if (y == 0) {
                    vMin[x] = min(x + r + 1, wm)
                }
                val p = pixels[yw + vMin[x]]
                sir[0] = (p and 0xFF0000) shr RED_SHIFT
                sir[1] = (p and 0x00FF00) shr GREEN_SHIFT
                sir[2] = p and 0x0000FF

                rInSum += sir[0]
                gInSum += sir[1]
                bInSum += sir[2]

                rSum += rInSum
                gSum += gInSum
                bSum += bInSum

                stackPointer = (stackPointer + 1) % div
                sir = stack[stackPointer]

                rOutSum += sir[0]
                gOutSum += sir[1]
                bOutSum += sir[2]

                rInSum -= sir[0]
                gInSum -= sir[1]
                bInSum -= sir[2]

                yi++
            }
            yw += width
        }

        for (x in 0 until width) {
            var rInSum = 0
            var gInSum = 0
            var bInSum = 0
            var rOutSum = 0
            var gOutSum = 0
            var bOutSum = 0
            var rSum = 0
            var gSum = 0
            var bSum = 0
            var yp = -r * width

            for (i in -r..r) {
                yi = max(0, yp) + x
                val sir = stack[i + r]
                sir[0] = red[yi]
                sir[1] = green[yi]
                sir[2] = blue[yi]
                val rbs = r1 - abs(i)
                rSum += red[yi] * rbs
                gSum += green[yi] * rbs
                bSum += blue[yi] * rbs
                if (i > 0) {
                    rInSum += sir[0]
                    gInSum += sir[1]
                    bInSum += sir[2]
                } else {
                    rOutSum += sir[0]
                    gOutSum += sir[1]
                    bOutSum += sir[2]
                }
                if (i < hm) {
                    yp += width
                }
            }

            yi = x
            var stackPointer = r
            for (y in 0 until height) {
                val origAlpha = pixels[yi] and 0xFF000000.toInt()
                val rr = if (dv != null) dv[rSum] else rSum / divSum
                val gg = if (dv != null) dv[gSum] else gSum / divSum
                val bb = if (dv != null) dv[bSum] else bSum / divSum
                pixels[yi] = origAlpha or (rr shl RED_SHIFT) or (gg shl GREEN_SHIFT) or bb

                rSum -= rOutSum
                gSum -= gOutSum
                bSum -= bOutSum

                val stackStart = stackPointer - r + div
                var sir = stack[stackStart % div]

                rOutSum -= sir[0]
                gOutSum -= sir[1]
                bOutSum -= sir[2]

                if (x == 0) {
                    vMin[y] = min(y + r1, hm) * width
                }
                val p = x + vMin[y]
                sir[0] = red[p]
                sir[1] = green[p]
                sir[2] = blue[p]

                rInSum += sir[0]
                gInSum += sir[1]
                bInSum += sir[2]

                rSum += rInSum
                gSum += gInSum
                bSum += bInSum

                stackPointer = (stackPointer + 1) % div
                sir = stack[stackPointer]

                rOutSum += sir[0]
                gOutSum += sir[1]
                bOutSum += sir[2]

                rInSum -= sir[0]
                gInSum -= sir[1]
                bInSum -= sir[2]

                yi += width
            }
        }
    }

    /**
     * Samples pixels along the outer border of the given rectangle and returns the median RGB
     * color (with full alpha), producing a clean background-matching solid cover.
     */
    fun sampleBorderColorArgb(
        pixels: IntArray,
        width: Int,
        height: Int,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int
    ): Int {
        if (width <= 0 || height <= 0 || pixels.size < width * height) {
            return 0xFF000000.toInt()
        }
        val l = left.coerceIn(0, width - 1)
        val t = top.coerceIn(0, height - 1)
        val r = right.coerceIn(l, width - 1)
        val b = bottom.coerceIn(t, height - 1)

        val rs = ArrayList<Int>()
        val gs = ArrayList<Int>()
        val bs = ArrayList<Int>()

        fun addPixel(x: Int, y: Int) {
            val c = pixels[y * width + x]
            rs.add((c ushr RED_SHIFT) and BYTE_MASK)
            gs.add((c ushr GREEN_SHIFT) and BYTE_MASK)
            bs.add(c and BYTE_MASK)
        }

        val outerTop = (t - 1).coerceAtLeast(0)
        val outerBottom = (b + 1).coerceAtMost(height - 1)
        val outerLeft = (l - 1).coerceAtLeast(0)
        val outerRight = (r + 1).coerceAtMost(width - 1)

        val stepX = max(1, (outerRight - outerLeft) / 48)
        val stepY = max(1, (outerBottom - outerTop) / 48)

        var x = outerLeft
        while (x <= outerRight) {
            addPixel(x, outerTop)
            addPixel(x, outerBottom)
            x += stepX
        }
        var y = outerTop
        while (y <= outerBottom) {
            addPixel(outerLeft, y)
            addPixel(outerRight, y)
            y += stepY
        }

        if (rs.isEmpty()) return 0xFF000000.toInt()
        rs.sort()
        gs.sort()
        bs.sort()
        val mid = rs.size / 2
        return (MAX_COLOR shl ALPHA_SHIFT) or
            (rs[mid] shl RED_SHIFT) or
            (gs[mid] shl GREEN_SHIFT) or
            bs[mid]
    }

    /**
     * Generates a deterministic Low-Poly mesh covering `[0..width] x [0..height]`
     * using edge-gradient weighted point sampling and Bowyer-Watson Delaunay triangulation.
     */
    fun generateLowPolyTriangles(
        pixels: IntArray,
        width: Int,
        height: Int,
        pointCount: Int,
        seed: Int
    ): List<LowPolyTriangle> {
        if (width < 2 || height < 2 || pixels.size < width * height) return emptyList()
        val rng = Random(seed)
        val targetPoints = pointCount.coerceIn(20, 1500)
        val vertices = sampleFeaturePoints(pixels, width, height, targetPoints, rng)
        val rawTriangles = delaunayTriangulate(vertices, width.toFloat(), height.toFloat())
        return rawTriangles.map { tri ->
            val cx = ((tri.a.x + tri.b.x + tri.c.x) / 3f).toInt().coerceIn(0, width - 1)
            val cy = ((tri.a.y + tri.b.y + tri.c.y) / 3f).toInt().coerceIn(0, height - 1)
            val color = sampleTriangleColor(pixels, width, height, tri, cx, cy)
            LowPolyTriangle(
                x1 = tri.a.x,
                y1 = tri.a.y,
                x2 = tri.b.x,
                y2 = tri.b.y,
                x3 = tri.c.x,
                y3 = tri.c.y,
                colorArgb = color
            )
        }
    }

    private fun sampleTriangleColor(
        pixels: IntArray,
        width: Int,
        height: Int,
        tri: DelaunayTriangle,
        cx: Int,
        cy: Int
    ): Int {
        // Blend centroid and midpoints toward centroid for smoother visual representation.
        val sampleXs = intArrayOf(
            cx,
            ((tri.a.x * 0.6f + cx * 0.4f).toInt()).coerceIn(0, width - 1),
            ((tri.b.x * 0.6f + cx * 0.4f).toInt()).coerceIn(0, width - 1),
            ((tri.c.x * 0.6f + cx * 0.4f).toInt()).coerceIn(0, width - 1)
        )
        val sampleYs = intArrayOf(
            cy,
            ((tri.a.y * 0.6f + cy * 0.4f).toInt()).coerceIn(0, height - 1),
            ((tri.b.y * 0.6f + cy * 0.4f).toInt()).coerceIn(0, height - 1),
            ((tri.c.y * 0.6f + cy * 0.4f).toInt()).coerceIn(0, height - 1)
        )
        var r = 0
        var g = 0
        var b = 0
        for (i in sampleXs.indices) {
            val c = pixels[sampleYs[i] * width + sampleXs[i]]
            r += (c ushr RED_SHIFT) and BYTE_MASK
            g += (c ushr GREEN_SHIFT) and BYTE_MASK
            b += c and BYTE_MASK
        }
        val count = sampleXs.size
        return (MAX_COLOR shl ALPHA_SHIFT) or
            ((r / count) shl RED_SHIFT) or
            ((g / count) shl GREEN_SHIFT) or
            (b / count)
    }

    private fun sampleFeaturePoints(
        pixels: IntArray,
        width: Int,
        height: Int,
        targetCount: Int,
        rng: Random
    ): List<Vertex> {
        val points = ArrayList<Vertex>(targetCount + 64)
        val w = width.toFloat()
        val h = height.toFloat()

        // Always anchor corners and evenly spaced border points so the entire rectangle is covered.
        points.add(Vertex(0f, 0f))
        points.add(Vertex(w, 0f))
        points.add(Vertex(0f, h))
        points.add(Vertex(w, h))

        val borderStepsX = max(2, sqrt(targetCount * w / h).toInt() / 2)
        val borderStepsY = max(2, sqrt(targetCount * h / w).toInt() / 2)
        for (i in 1 until borderStepsX) {
            val x = w * i / borderStepsX
            points.add(Vertex(x, 0f))
            points.add(Vertex(x, h))
        }
        for (j in 1 until borderStepsY) {
            val y = h * j / borderStepsY
            points.add(Vertex(0f, y))
            points.add(Vertex(w, y))
        }

        val candidates = collectEdgeCandidates(pixels, width, height)
        val remaining = (targetCount - points.size).coerceAtLeast(0)
        val edgeBudget = (remaining * 0.65f).toInt().coerceAtMost(candidates.size)

        if (edgeBudget > 0) {
            candidates.shuffle(rng)
            for (i in 0 until edgeBudget) {
                points.add(candidates[i])
            }
        }
        val fillerCount = remaining - edgeBudget
        repeat(fillerCount) {
            points.add(
                Vertex(
                    x = rng.nextFloat() * w,
                    y = rng.nextFloat() * h
                )
            )
        }
        return points
    }

    private fun collectEdgeCandidates(
        pixels: IntArray,
        width: Int,
        height: Int
    ): MutableList<Vertex> {
        val step = max(BORDER_SAMPLE_STEP, max(width, height) / 140)
        val candidates = ArrayList<Vertex>()
        var y = step
        while (y < height - step) {
            val rowOffset = y * width
            var x = step
            while (x < width - step) {
                val gx = luminance(pixels[rowOffset + x + step]) - luminance(pixels[rowOffset + x - step])
                val gy = luminance(pixels[(y + step) * width + x]) - luminance(pixels[(y - step) * width + x])
                if (abs(gx) + abs(gy) >= EDGE_GRADIENT_THRESHOLD) {
                    candidates.add(Vertex(x.toFloat(), y.toFloat()))
                }
                x += step
            }
            y += step
        }
        return candidates
    }

    private fun luminance(color: Int): Int {
        val r = (color ushr RED_SHIFT) and BYTE_MASK
        val g = (color ushr GREEN_SHIFT) and BYTE_MASK
        val b = color and BYTE_MASK
        return (r * 77 + g * 150 + b * 29) shr 8
    }

    private data class Vertex(val x: Float, val y: Float)

    private data class Edge(val a: Vertex, val b: Vertex) {
        fun matches(other: Edge): Boolean =
            (pointsClose(a, other.a) && pointsClose(b, other.b)) ||
                (pointsClose(a, other.b) && pointsClose(b, other.a))

        private fun pointsClose(p1: Vertex, p2: Vertex): Boolean =
            abs(p1.x - p2.x) < EPSILON && abs(p1.y - p2.y) < EPSILON
    }

    private class DelaunayTriangle(val a: Vertex, val b: Vertex, val c: Vertex) {
        private val circumX: Float
        private val circumY: Float
        private val circumRadiusSq: Float
        private val degenerate: Boolean

        init {
            val ax = a.x.toDouble()
            val ay = a.y.toDouble()
            val bx = b.x.toDouble()
            val by = b.y.toDouble()
            val cx = c.x.toDouble()
            val cy = c.y.toDouble()
            val d = 2.0 * (ax * (by - cy) + bx * (cy - ay) + cx * (ay - by))
            if (abs(d) < 1e-9) {
                degenerate = true
                circumX = 0f
                circumY = 0f
                circumRadiusSq = -1f
            } else {
                degenerate = false
                val aSq = ax * ax + ay * ay
                val bSq = bx * bx + by * by
                val cSq = cx * cx + cy * cy
                val ux = (aSq * (by - cy) + bSq * (cy - ay) + cSq * (ay - by)) / d
                val uy = (aSq * (cx - bx) + bSq * (ax - cx) + cSq * (bx - ax)) / d
                circumX = ux.toFloat()
                circumY = uy.toFloat()
                val dx = ax - ux
                val dy = ay - uy
                circumRadiusSq = (dx * dx + dy * dy).toFloat()
            }
        }

        fun containsInCircumcircle(p: Vertex): Boolean {
            if (degenerate) return false
            val dx = p.x - circumX
            val dy = p.y - circumY
            return dx * dx + dy * dy <= circumRadiusSq
        }

        fun sharesVertexWith(other: DelaunayTriangle): Boolean =
            a === other.a || a === other.b || a === other.c ||
                b === other.a || b === other.b || b === other.c ||
                c === other.a || c === other.b || c === other.c

        fun edges(): Array<Edge> = arrayOf(Edge(a, b), Edge(b, c), Edge(c, a))
    }

    private fun delaunayTriangulate(
        vertices: List<Vertex>,
        width: Float,
        height: Float
    ): List<DelaunayTriangle> {
        val deltaMax = max(width, height) * SUPER_TRIANGLE_FACTOR
        val midX = width / 2f
        val midY = height / 2f
        val superTriangle = DelaunayTriangle(
            Vertex(midX - deltaMax, midY - deltaMax),
            Vertex(midX, midY + deltaMax),
            Vertex(midX + deltaMax, midY - deltaMax)
        )

        val triangulation = ArrayList<DelaunayTriangle>()
        triangulation.add(superTriangle)

        for (p in vertices) {
            val badTriangles = ArrayList<DelaunayTriangle>()
            for (t in triangulation) {
                if (t.containsInCircumcircle(p)) {
                    badTriangles.add(t)
                }
            }

            val allEdges = ArrayList<Edge>(badTriangles.size * 3)
            for (t in badTriangles) {
                allEdges.addAll(t.edges())
            }
            val polygon = ArrayList<Edge>()
            for (i in allEdges.indices) {
                val edge = allEdges[i]
                var shared = false
                for (j in allEdges.indices) {
                    if (i != j && edge.matches(allEdges[j])) {
                        shared = true
                        break
                    }
                }
                if (!shared) polygon.add(edge)
            }

            triangulation.removeAll(badTriangles.toSet())
            for (edge in polygon) {
                triangulation.add(DelaunayTriangle(edge.a, edge.b, p))
            }
        }

        return triangulation.filterNot { it.sharesVertexWith(superTriangle) }
    }
}
