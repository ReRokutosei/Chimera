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

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import com.rerokutosei.chimera.data.model.EraseTarget
import com.rerokutosei.chimera.data.model.HighlightMode
import com.rerokutosei.chimera.data.model.MosaicEffect
import com.rerokutosei.chimera.data.model.MosaicOperation
import com.rerokutosei.chimera.data.model.MosaicToolSettings
import com.rerokutosei.chimera.data.model.NormalizedPoint
import com.rerokutosei.chimera.data.model.NormalizedRect
import kotlinx.coroutines.CancellationException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Renders a non-destructive [MosaicOperation] stack onto a source [Bitmap].
 * All normalized coordinates and reference-scaled parameters produce visually
 * consistent output between the interactive preview and full-resolution export.
 */
class MosaicRenderer {

    private companion object {
        const val REFERENCE_DIMENSION = 1080f
        const val MAX_LOW_POLY_WORKING_DIM = 900
        const val MAX_BLUR_WORKING_DIM = 1440
        const val MIN_LOW_POLY_REGION_PX = 24
        const val MIN_HIGHLIGHT_BLUR_RADIUS = 16
        const val MAX_HIGHLIGHT_BLUR_RADIUS = 64
    }

    /**
     * Renders [operations] on top of [source], returning a newly allocated ARGB_8888 [Bitmap].
     * Caller owns the returned bitmap and is responsible for recycling it.
     *
     * When [previewCache] is provided, expensive per-layer bitmaps (e.g. Low-Poly or blur layers)
     * are cached across renders for smooth interactive drawing.
     */
    fun render(
        source: Bitmap,
        operations: List<MosaicOperation>,
        previewCache: MosaicRenderCache? = null,
        isCancelled: () -> Boolean = { false }
    ): Bitmap {
        checkNotCancelled(isCancelled)
        val width = source.width
        val height = source.height
        val output = source.copy(Bitmap.Config.ARGB_8888, true)
            ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        if (operations.isEmpty()) return output

        val canvas = Canvas(output)
        val scaleFactor = min(width, height) / REFERENCE_DIMENSION

        val hasRedactionBrushOps = operations.any {
            it is MosaicOperation.BrushOp && it.effect != MosaicEffect.HIGHLIGHT
        }
        val highlightOps = operations.filter {
            (it is MosaicOperation.RectOp && it.effect == MosaicEffect.HIGHLIGHT) ||
                (it is MosaicOperation.BrushOp && it.effect == MosaicEffect.HIGHLIGHT)
        }
        val hasHighlightOps = highlightOps.isNotEmpty()

        val brushLayer = if (hasRedactionBrushOps) {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        } else {
            null
        }
        val brushCanvas = brushLayer?.let { Canvas(it) }

        val highlightMaskLayer = if (hasHighlightOps) {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        } else {
            null
        }
        val highlightMaskCanvas = highlightMaskLayer?.let { Canvas(it) }

        var completed = false
        try {
            val ctx = RenderPassContext(
                canvas = canvas,
                brushCanvas = brushCanvas,
                highlightMaskCanvas = highlightMaskCanvas,
                source = source,
                width = width,
                height = height,
                scaleFactor = scaleFactor,
                previewCache = previewCache
            )
            for (op in operations) {
                checkNotCancelled(isCancelled)
                applyOperation(ctx, op)
            }

            checkNotCancelled(isCancelled)
            if (brushLayer != null) {
                canvas.drawBitmap(brushLayer, 0f, 0f, null)
            }

            if (highlightMaskLayer != null) {
                drawUnifiedHighlightLayer(
                    canvas = canvas,
                    source = source,
                    highlightOps = highlightOps,
                    maskLayer = highlightMaskLayer,
                    width = width,
                    height = height,
                    scaleFactor = scaleFactor,
                    cache = previewCache
                )
            }
            checkNotCancelled(isCancelled)
            completed = true
            return output
        } finally {
            brushLayer?.recycle()
            highlightMaskLayer?.recycle()
            if (!completed && !output.isRecycled) {
                output.recycle()
            }
        }
    }

    private fun checkNotCancelled(isCancelled: () -> Boolean) {
        if (isCancelled()) throw CancellationException("Mosaic render cancelled")
    }

    private class RenderPassContext(
        val canvas: Canvas,
        val brushCanvas: Canvas?,
        val highlightMaskCanvas: Canvas?,
        val source: Bitmap,
        val width: Int,
        val height: Int,
        val scaleFactor: Float,
        val previewCache: MosaicRenderCache?
    )

    private fun applyOperation(ctx: RenderPassContext, op: MosaicOperation) {
        when (op) {
            is MosaicOperation.FullLowPolyOp -> applyFullLowPolyOp(ctx, op)
            is MosaicOperation.RectOp -> applyRectOp(ctx, op)
            is MosaicOperation.BrushOp -> applyBrushOp(ctx, op)
            is MosaicOperation.EraseBrushOp -> applyEraseBrushOp(ctx, op)
        }
    }

    private fun applyFullLowPolyOp(ctx: RenderPassContext, op: MosaicOperation.FullLowPolyOp) {
        val poly = getOrBuildLowPolyBitmap(
            source = ctx.source,
            pointCount = op.pointCount,
            seed = op.seed,
            cacheKey = "full_${op.pointCount}_${op.seed}",
            cache = ctx.previewCache
        )
        ctx.canvas.drawBitmap(poly, null, Rect(0, 0, ctx.width, ctx.height), null)
        if (ctx.previewCache == null) poly.recycle()
    }

    private fun applyRectOp(ctx: RenderPassContext, op: MosaicOperation.RectOp) {
        if (op.effect == MosaicEffect.HIGHLIGHT) {
            ctx.highlightMaskCanvas?.let { drawRectHighlightMask(it, op, ctx.width, ctx.height) }
        } else {
            drawRectOp(ctx.canvas, ctx.source, op, ctx.width, ctx.height, ctx.scaleFactor, ctx.previewCache)
        }
    }

    private fun applyBrushOp(ctx: RenderPassContext, op: MosaicOperation.BrushOp) {
        if (op.effect == MosaicEffect.HIGHLIGHT) {
            ctx.highlightMaskCanvas?.let { drawBrushHighlightMask(it, op, ctx.width, ctx.height) }
        } else {
            ctx.brushCanvas?.let {
                drawBrushOp(it, ctx.source, op, ctx.width, ctx.height, ctx.scaleFactor, ctx.previewCache)
            }
        }
    }

    private fun applyEraseBrushOp(ctx: RenderPassContext, op: MosaicOperation.EraseBrushOp) {
        val targetCanvas = when (op.target) {
            EraseTarget.REDACTION -> ctx.brushCanvas
            EraseTarget.HIGHLIGHT -> ctx.highlightMaskCanvas
        }
        targetCanvas?.let { eraseBrushOp(it, op, ctx.width, ctx.height) }
    }

    /**
     * Samples the median border color around [rect] from [source] for smart background-matching
     * solid coverage.
     */
    fun sampleBorderColor(source: Bitmap, rect: NormalizedRect): Int {
        val norm = rect.normalized()
        val w = source.width
        val h = source.height
        val l = (norm.left * w).roundToInt().coerceIn(0, w - 1)
        val t = (norm.top * h).roundToInt().coerceIn(0, h - 1)
        val r = (norm.right * w).roundToInt().coerceIn(l, w - 1)
        val b = (norm.bottom * h).roundToInt().coerceIn(t, h - 1)

        // Downsample large bitmaps when sampling just border colors to keep it instantaneous.
        val sampleScale = max(1, max(w, h) / 640)
        val sw = max(1, w / sampleScale)
        val sh = max(1, h / sampleScale)
        val working = if (sampleScale > 1) {
            Bitmap.createScaledBitmap(source, sw, sh, false)
        } else {
            source
        }
        return try {
            val pixels = IntArray(sw * sh)
            working.getPixels(pixels, 0, sw, 0, 0, sw, sh)
            MosaicAlgorithms.sampleBorderColorArgb(
                pixels = pixels,
                width = sw,
                height = sh,
                left = l / sampleScale,
                top = t / sampleScale,
                right = r / sampleScale,
                bottom = b / sampleScale
            )
        } finally {
            if (working !== source) working.recycle()
        }
    }

    private fun drawRectOp(
        canvas: Canvas,
        source: Bitmap,
        op: MosaicOperation.RectOp,
        width: Int,
        height: Int,
        scaleFactor: Float,
        cache: MosaicRenderCache?
    ) {
        val norm = op.rect.normalized()
        if (!norm.isValid(minSize = 0.002f)) return

        val rectF = RectF(
            norm.left * width,
            norm.top * height,
            norm.right * width,
            norm.bottom * height
        )
        val cornerPx = min(rectF.width(), rectF.height()) * op.cornerRadiusRatio.coerceIn(0f, 0.45f)
        val clipPath = Path().apply {
            addRoundRect(rectF, cornerPx, cornerPx, Path.Direction.CW)
        }

        if (op.effect == MosaicEffect.SOLID) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = op.solidColorArgb
            }
            canvas.drawRoundRect(rectF, cornerPx, cornerPx, paint)
            return
        }

        val effectBitmap = getOrBuildEffectBitmap(
            source = source,
            effect = op.effect,
            intensity = op.intensity,
            scaleFactor = scaleFactor,
            seed = op.seed,
            cache = cache
        ) ?: return

        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(effectBitmap, null, Rect(0, 0, width, height), null)
        canvas.restore()

        if (cache == null) {
            effectBitmap.recycle()
        }
    }

    private fun drawRectHighlightMask(
        maskCanvas: Canvas,
        op: MosaicOperation.RectOp,
        width: Int,
        height: Int
    ) {
        val norm = op.rect.normalized()
        if (!norm.isValid(minSize = 0.002f)) return
        val rectF = RectF(
            norm.left * width,
            norm.top * height,
            norm.right * width,
            norm.bottom * height
        )
        val cornerPx = min(rectF.width(), rectF.height()) * op.cornerRadiusRatio.coerceIn(0f, 0.45f)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        maskCanvas.drawRoundRect(rectF, cornerPx, cornerPx, maskPaint)
    }

    private fun drawBrushHighlightMask(
        maskCanvas: Canvas,
        op: MosaicOperation.BrushOp,
        width: Int,
        height: Int
    ) {
        if (op.points.isEmpty()) return
        val strokePx = (min(width, height) * op.brushWidthRatio).coerceAtLeast(6f)
        val path = buildStrokePath(op.points, width, height)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = Color.WHITE
        }
        maskCanvas.drawPath(path, maskPaint)
    }

    private fun drawUnifiedHighlightLayer(
        canvas: Canvas,
        source: Bitmap,
        highlightOps: List<MosaicOperation>,
        maskLayer: Bitmap,
        width: Int,
        height: Int,
        scaleFactor: Float,
        cache: MosaicRenderCache?
    ) {
        val lastHighlight = highlightOps.last()
        val (mode, intensity) = when (lastHighlight) {
            is MosaicOperation.RectOp -> lastHighlight.highlightMode to lastHighlight.intensity
            is MosaicOperation.BrushOp -> lastHighlight.highlightMode to lastHighlight.intensity
            else -> return
        }

        val saved = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        when (mode) {
            HighlightMode.DIM -> {
                canvas.drawColor(Color.argb(intensity.coerceIn(0, 255), 0, 0, 0))
            }

            HighlightMode.BLUR -> {
                val minAlpha = MosaicToolSettings.MIN_HIGHLIGHT_DIM_ALPHA
                val maxAlpha = MosaicToolSettings.MAX_HIGHLIGHT_DIM_ALPHA
                val fraction = ((intensity - minAlpha).toFloat() / (maxAlpha - minAlpha)).coerceIn(0f, 1f)
                val radius = (MIN_HIGHLIGHT_BLUR_RADIUS +
                    fraction * (MAX_HIGHLIGHT_BLUR_RADIUS - MIN_HIGHLIGHT_BLUR_RADIUS)).roundToInt()
                val blurred = getOrBuildBlurBitmap(
                    source = source,
                    radiusPx = (radius * scaleFactor).roundToInt().coerceAtLeast(3),
                    cacheKey = "hl_blur_$radius",
                    cache = cache
                )
                canvas.drawBitmap(blurred, null, Rect(0, 0, width, height), null)
                if (cache == null) blurred.recycle()
            }
        }
        val cutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
        }
        canvas.drawBitmap(maskLayer, 0f, 0f, cutoutPaint)
        canvas.restoreToCount(saved)
    }

    private fun drawBrushOp(
        brushCanvas: Canvas,
        source: Bitmap,
        op: MosaicOperation.BrushOp,
        width: Int,
        height: Int,
        scaleFactor: Float,
        cache: MosaicRenderCache?
    ) {
        if (op.points.isEmpty()) return
        val strokePx = (min(width, height) * op.brushWidthRatio).coerceAtLeast(6f)
        val path = buildStrokePath(op.points, width, height)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = Color.WHITE
        }

        if (op.effect == MosaicEffect.SOLID) {
            maskPaint.color = op.solidColorArgb
            brushCanvas.drawPath(path, maskPaint)
            return
        }

        val effectBitmap = getOrBuildEffectBitmap(
            source = source,
            effect = op.effect,
            intensity = op.intensity,
            scaleFactor = scaleFactor,
            seed = op.seed,
            cache = cache
        ) ?: return

        val saved = brushCanvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        brushCanvas.drawPath(path, maskPaint)
        val srcInPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        brushCanvas.drawBitmap(effectBitmap, null, Rect(0, 0, width, height), srcInPaint)
        brushCanvas.restoreToCount(saved)

        if (cache == null) {
            effectBitmap.recycle()
        }
    }

    private fun eraseBrushOp(
        brushCanvas: Canvas,
        op: MosaicOperation.EraseBrushOp,
        width: Int,
        height: Int
    ) {
        if (op.points.isEmpty()) return
        val strokePx = (min(width, height) * op.brushWidthRatio).coerceAtLeast(6f)
        val path = buildStrokePath(op.points, width, height)
        val erasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        brushCanvas.drawPath(path, erasePaint)
    }

    private fun buildStrokePath(
        points: List<NormalizedPoint>,
        width: Int,
        height: Int
    ): Path {
        val path = Path()
        val first = points.first()
        val fx = first.x * width
        val fy = first.y * height
        if (points.size == 1) {
            path.moveTo(fx, fy)
            path.lineTo(fx + 0.1f, fy + 0.1f)
            return path
        }
        path.moveTo(fx, fy)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val midX = (prev.x + curr.x) * 0.5f * width
            val midY = (prev.y + curr.y) * 0.5f * height
            path.quadTo(prev.x * width, prev.y * height, midX, midY)
        }
        val last = points.last()
        path.lineTo(last.x * width, last.y * height)
        return path
    }

    private fun getOrBuildEffectBitmap(
        source: Bitmap,
        effect: MosaicEffect,
        intensity: Int,
        scaleFactor: Float,
        seed: Int,
        cache: MosaicRenderCache?
    ): Bitmap? = when (effect) {
        MosaicEffect.MOSAIC -> {
            val blockPx = (intensity * scaleFactor).roundToInt().coerceAtLeast(3)
            getOrBuildMosaicBitmap(source, blockPx, "${effect.name}_$intensity", cache)
        }

        MosaicEffect.BLUR -> {
            val radiusPx = (intensity * scaleFactor).roundToInt().coerceAtLeast(2)
            getOrBuildBlurBitmap(source, radiusPx, "${effect.name}_$intensity", cache)
        }

        MosaicEffect.LOW_POLY -> {
            getOrBuildLowPolyBitmap(source, intensity, seed, "${effect.name}_${intensity}_$seed", cache)
        }

        MosaicEffect.HIGHLIGHT, MosaicEffect.SOLID -> null
    }

    private fun getOrBuildMosaicBitmap(
        source: Bitmap,
        blockPx: Int,
        cacheKey: String,
        cache: MosaicRenderCache?
    ): Bitmap {
        cache?.get(cacheKey)?.let { return it }
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        MosaicAlgorithms.applyPixelMosaic(pixels, w, h, blockPx)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
        cache?.put(cacheKey, bitmap)
        return bitmap
    }

    private fun getOrBuildBlurBitmap(
        source: Bitmap,
        radiusPx: Int,
        cacheKey: String,
        cache: MosaicRenderCache?
    ): Bitmap {
        cache?.get(cacheKey)?.let { return it }
        val w = source.width
        val h = source.height
        val maxDim = max(w, h)
        val downscale = if (maxDim > MAX_BLUR_WORKING_DIM) {
            maxDim.toFloat() / MAX_BLUR_WORKING_DIM
        } else {
            1f
        }
        val bw = max(1, (w / downscale).roundToInt())
        val bh = max(1, (h / downscale).roundToInt())
        val scaledRadius = max(1, (radiusPx / downscale).roundToInt()).coerceAtMost(120)

        val working = if (bw != w || bh != h) {
            Bitmap.createScaledBitmap(source, bw, bh, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }
        val pixels = IntArray(bw * bh)
        working.getPixels(pixels, 0, bw, 0, 0, bw, bh)
        MosaicAlgorithms.stackBlur(pixels, bw, bh, scaledRadius)
        working.setPixels(pixels, 0, bw, 0, 0, bw, bh)
        cache?.put(cacheKey, working)
        return working
    }

    private fun getOrBuildLowPolyBitmap(
        source: Bitmap,
        pointCount: Int,
        seed: Int,
        cacheKey: String,
        cache: MosaicRenderCache?
    ): Bitmap {
        cache?.get(cacheKey)?.let { return it }
        val w = source.width
        val h = source.height
        val maxDim = max(w, h)
        val workingScale = if (maxDim > MAX_LOW_POLY_WORKING_DIM) {
            MAX_LOW_POLY_WORKING_DIM.toFloat() / maxDim
        } else {
            1f
        }
        val sw = max(MIN_LOW_POLY_REGION_PX, (w * workingScale).roundToInt())
        val sh = max(MIN_LOW_POLY_REGION_PX, (h * workingScale).roundToInt())

        val sampled = if (sw != w || sh != h) {
            Bitmap.createScaledBitmap(source, sw, sh, true)
        } else {
            source
        }
        val triangles = try {
            val pixels = IntArray(sw * sh)
            sampled.getPixels(pixels, 0, sw, 0, 0, sw, sh)
            MosaicAlgorithms.generateLowPolyTriangles(pixels, sw, sh, pointCount, seed)
        } finally {
            if (sampled !== source) sampled.recycle()
        }

        // Render triangles directly at output size (or reasonable cap for cache).
        val targetW = w
        val targetH = h
        val scaleX = targetW.toFloat() / sw
        val scaleY = targetH.toFloat() / sh
        val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL_AND_STROKE
            strokeWidth = 1f
        }
        val path = Path()
        for (tri in triangles) {
            path.reset()
            path.moveTo(tri.x1 * scaleX, tri.y1 * scaleY)
            path.lineTo(tri.x2 * scaleX, tri.y2 * scaleY)
            path.lineTo(tri.x3 * scaleX, tri.y3 * scaleY)
            path.close()
            paint.color = tri.colorArgb
            canvas.drawPath(path, paint)
        }
        cache?.put(cacheKey, output)
        return output
    }
}

/**
 * Bounded LRU bitmap cache used during interactive Mosaic preview rendering.
 * Call [clear] whenever the source image changes or the ViewModel is cleared.
 */
class MosaicRenderCache(
    private val maxEntries: Int = 8,
    private val maxBytes: Long = DEFAULT_MAX_BYTES
) {
    private data class CacheEntry(val bitmap: Bitmap, val bytes: Long)

    private val entries = LinkedHashMap<String, CacheEntry>(maxEntries, 0.75f, true)
    private var currentBytes: Long = 0L

    @Synchronized
    fun get(key: String): Bitmap? {
        val entry = entries[key] ?: return null
        if (entry.bitmap.isRecycled) {
            entries.remove(key)
            currentBytes = (currentBytes - entry.bytes).coerceAtLeast(0L)
            return null
        }
        return entry.bitmap
    }

    @Synchronized
    fun put(key: String, bitmap: Bitmap) {
        if (bitmap.isRecycled) return
        val bytes = bitmap.allocationByteCount.toLong().coerceAtLeast(0L)
        val old = entries.put(key, CacheEntry(bitmap, bytes))
        if (old != null) {
            currentBytes = (currentBytes - old.bytes).coerceAtLeast(0L)
            if (old.bitmap !== bitmap && !old.bitmap.isRecycled) {
                old.bitmap.recycle()
            }
        }
        currentBytes += bytes
        trimToLimits(protectedKey = key)
    }

    @Synchronized
    fun clear(recycle: Boolean = true) {
        if (recycle) {
            entries.values.forEach { entry ->
                if (!entry.bitmap.isRecycled) entry.bitmap.recycle()
            }
        }
        entries.clear()
        currentBytes = 0L
    }

    private fun trimToLimits(protectedKey: String) {
        val iterator = entries.entries.iterator()
        while (iterator.hasNext() && (entries.size > maxEntries || currentBytes > maxBytes)) {
            val eldest = iterator.next()
            if (eldest.key == protectedKey) continue
            iterator.remove()
            currentBytes = (currentBytes - eldest.value.bytes).coerceAtLeast(0L)
            if (!eldest.value.bitmap.isRecycled) {
                eldest.value.bitmap.recycle()
            }
        }
    }

    companion object {
        const val DEFAULT_MAX_BYTES: Long = 48L * 1024L * 1024L
    }
}
