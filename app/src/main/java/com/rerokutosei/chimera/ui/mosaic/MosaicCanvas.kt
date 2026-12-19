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

package com.rerokutosei.chimera.ui.mosaic

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.model.MosaicShape
import com.rerokutosei.chimera.data.model.MosaicTool
import com.rerokutosei.chimera.data.model.MosaicToolSettings
import com.rerokutosei.chimera.data.model.NormalizedPoint
import com.rerokutosei.chimera.data.model.NormalizedRect
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private class MosaicCanvasGestureState(
    val onCommitRect: (NormalizedRect) -> Unit,
    val onCommitBrush: (List<NormalizedPoint>) -> Unit,
    val onCanvasTap: () -> Unit,
    val getToolSettings: () -> MosaicToolSettings
) {
    var containerSize: IntSize = IntSize.Zero
    var imageSize: IntSize = IntSize.Zero
    var isComparing: Boolean = false
    var getScale: () -> Float = { 1f }
    var setScale: (Float) -> Unit = {}
    var getOffset: () -> Offset = { Offset.Zero }
    var setOffset: (Offset) -> Unit = {}
    var getDraftRect: () -> NormalizedRect? = { null }
    var setDraftRect: (NormalizedRect?) -> Unit = {}
    var getDraftPoints: () -> List<NormalizedPoint> = { emptyList() }
    var setDraftPoints: (List<NormalizedPoint>) -> Unit = {}
}

@Composable
fun MosaicCanvas(
    sourceBitmap: Bitmap,
    renderedBitmap: Bitmap?,
    isComparingOriginal: Boolean,
    isRendering: Boolean,
    toolSettings: MosaicToolSettings,
    onCommitRect: (NormalizedRect) -> Unit,
    onCommitBrush: (List<NormalizedPoint>) -> Unit,
    onCanvasTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBitmap = if (isComparingOriginal || renderedBitmap == null) {
        sourceBitmap
    } else {
        renderedBitmap
    }
    val imageBitmap = remember(activeBitmap) {
        if (!activeBitmap.isRecycled) activeBitmap.asImageBitmap() else null
    }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember(sourceBitmap) { mutableFloatStateOf(1f) }
    var offset by remember(sourceBitmap) { mutableStateOf(Offset.Zero) }
    var draftRect by remember { mutableStateOf<NormalizedRect?>(null) }
    var draftPoints by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error

    val currentSettings by rememberUpdatedState(toolSettings)
    val currentCommitRect by rememberUpdatedState(onCommitRect)
    val currentCommitBrush by rememberUpdatedState(onCommitBrush)
    val currentOnTap by rememberUpdatedState(onCanvasTap)
    val currentComparing by rememberUpdatedState(isComparingOriginal)
    val currentImgSize by rememberUpdatedState(IntSize(sourceBitmap.width, sourceBitmap.height))

    val gestureState = remember(sourceBitmap) {
        MosaicCanvasGestureState(
            onCommitRect = { currentCommitRect(it) },
            onCommitBrush = { currentCommitBrush(it) },
            onCanvasTap = { currentOnTap() },
            getToolSettings = { currentSettings }
        )
    }.apply {
        this.containerSize = containerSize
        this.imageSize = currentImgSize
        this.isComparing = currentComparing
        this.getScale = { scale }
        this.setScale = { scale = it }
        this.getOffset = { offset }
        this.setOffset = { offset = it }
        this.getDraftRect = { draftRect }
        this.setDraftRect = { draftRect = it }
        this.getDraftPoints = { draftPoints }
        this.setDraftPoints = { draftPoints = it }
    }

    val fitRect = remember(containerSize, sourceBitmap.width, sourceBitmap.height) {
        computeFitRect(
            containerSize.width.toFloat(),
            containerSize.height.toFloat(),
            sourceBitmap.width.toFloat(),
            sourceBitmap.height.toFloat()
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .clipToBounds()
            .onSizeChanged { containerSize = it }
            .pointerInput(gestureState) {
                awaitEachGesture { handleMosaicGesture(gestureState) }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val displayRect = computeDisplayRectFromFit(fitRect, scale, offset)
            if (imageBitmap != null) {
                drawImage(
                    image = imageBitmap,
                    dstOffset = IntOffset(displayRect.left.roundToInt(), displayRect.top.roundToInt()),
                    dstSize = IntSize(
                        displayRect.width.roundToInt().coerceAtLeast(1),
                        displayRect.height.roundToInt().coerceAtLeast(1)
                    )
                )
            }
            draftRect?.let { rect ->
                drawDraftRectOverlay(displayRect, rect.normalized(), toolSettings.cornerRadiusRatio, primaryColor)
            }
            if (draftPoints.isNotEmpty()) {
                val strokeColor = if (toolSettings.tool == MosaicTool.ERASER) {
                    errorColor.copy(alpha = 0.65f)
                } else {
                    primaryColor.copy(alpha = 0.5f)
                }
                drawDraftBrushOverlay(displayRect, draftPoints, toolSettings.brushWidthRatio, strokeColor)
            }
        }

        MosaicCanvasOverlays(
            isComparingOriginal = isComparingOriginal,
            isRendering = isRendering
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.MosaicCanvasOverlays(
    isComparingOriginal: Boolean,
    isRendering: Boolean
) {
    if (isComparingOriginal) {
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.85f)
        ) {
            Text(
                text = stringResource(R.string.mosaic_original_badge),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }

    if (isRendering) {
        CircularProgressIndicator(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            strokeWidth = 2.5.dp
        )
    }
}

private suspend fun AwaitPointerEventScope.handleMosaicGesture(state: MosaicCanvasGestureState) {
    val firstDown = awaitFirstDown(requireUnconsumed = false)
    val settings = state.getToolSettings()
    val isBrushMode = settings.tool == MosaicTool.ERASER || settings.shape == MosaicShape.BRUSH
    val startRect = currentDisplayRect(state)
    val startNorm = screenToNormalized(firstDown.position, startRect)
    val startedInside = startNorm != null && !state.isComparing

    if (startedInside) {
        if (isBrushMode) {
            state.setDraftPoints(listOf(startNorm))
        } else {
            state.setDraftRect(NormalizedRect(startNorm.x, startNorm.y, startNorm.x, startNorm.y))
        }
    }

    var isMultiTouch = false
    var moved = false
    var lastPointerCount = 1

    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.filter { it.pressed }
        if (pressed.isEmpty()) break

        if (pressed.size >= 2) {
            isMultiTouch = true
            state.setDraftRect(null)
            state.setDraftPoints(emptyList())
            applyMultiTouchTransform(state, event.calculateZoom(), event.calculatePan())
            event.changes.forEach { if (it.positionChanged()) it.consume() }
        } else if (!isMultiTouch && lastPointerCount == 1 && startedInside) {
            val change = pressed.first()
            if (change.positionChanged()) {
                if ((change.position - firstDown.position).getDistance() > 6f) moved = true
                updateSinglePointerDraft(state, isBrushMode, change.position)
                change.consume()
            }
        }
        lastPointerCount = pressed.size
    }

    if (!isMultiTouch) {
        finishSinglePointerGesture(state, isBrushMode, moved)
    }
}

private fun applyMultiTouchTransform(
    state: MosaicCanvasGestureState,
    zoomChange: Float,
    panChange: Offset
) {
    val newScale = (state.getScale() * zoomChange).coerceIn(1f, 6f)
    val img = state.imageSize
    val newOffset = clampOffset(
        offset = state.getOffset() + panChange,
        containerSize = state.containerSize,
        imageWidth = img.width.toFloat(),
        imageHeight = img.height.toFloat(),
        scale = newScale
    )
    state.setScale(newScale)
    state.setOffset(newOffset)
}

private fun updateSinglePointerDraft(
    state: MosaicCanvasGestureState,
    isBrushMode: Boolean,
    position: Offset
) {
    val norm = screenToNormalizedClamped(position, currentDisplayRect(state)) ?: return
    if (isBrushMode) {
        val current = state.getDraftPoints()
        val last = current.lastOrNull()
        if (last == null || abs(norm.x - last.x) + abs(norm.y - last.y) >= 0.004f) {
            state.setDraftPoints(current + norm)
        }
    } else {
        state.getDraftRect()?.let { state.setDraftRect(it.copy(right = norm.x, bottom = norm.y)) }
    }
}

private fun finishSinglePointerGesture(
    state: MosaicCanvasGestureState,
    isBrushMode: Boolean,
    moved: Boolean
) {
    if (!moved && !isBrushMode) {
        state.setDraftRect(null)
        state.onCanvasTap()
    } else if (isBrushMode) {
        val points = state.getDraftPoints()
        state.setDraftPoints(emptyList())
        if (points.isNotEmpty() && !state.isComparing) {
            state.onCommitBrush(points)
        }
    } else {
        val rect = state.getDraftRect()
        state.setDraftRect(null)
        if (rect != null && rect.isValid() && !state.isComparing) {
            state.onCommitRect(rect)
        }
    }
}

private fun currentDisplayRect(state: MosaicCanvasGestureState): Rect {
    val container = state.containerSize
    val img = state.imageSize
    val fit = computeFitRect(
        container.width.toFloat(),
        container.height.toFloat(),
        img.width.toFloat(),
        img.height.toFloat()
    )
    return computeDisplayRectFromFit(fit, state.getScale(), state.getOffset())
}

private fun DrawScope.drawDraftRectOverlay(
    displayRect: Rect,
    rect: NormalizedRect,
    cornerRadiusRatio: Float,
    strokeColor: Color
) {
    val left = displayRect.left + rect.left * displayRect.width
    val top = displayRect.top + rect.top * displayRect.height
    val width = rect.width * displayRect.width
    val height = rect.height * displayRect.height
    val radius = min(width, height) * cornerRadiusRatio

    drawRoundRect(
        color = strokeColor.copy(alpha = 0.16f),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(radius, radius)
    )
    drawRoundRect(
        color = strokeColor,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(
            width = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
        )
    )
}

private fun DrawScope.drawDraftBrushOverlay(
    displayRect: Rect,
    points: List<NormalizedPoint>,
    brushWidthRatio: Float,
    strokeColor: Color
) {
    val strokePx = max(6f, min(displayRect.width, displayRect.height) * brushWidthRatio)
    val path = Path()
    val first = points.first()
    val fx = displayRect.left + first.x * displayRect.width
    val fy = displayRect.top + first.y * displayRect.height
    if (points.size == 1) {
        drawCircle(color = strokeColor, radius = strokePx / 2f, center = Offset(fx, fy))
        return
    }
    path.moveTo(fx, fy)
    for (i in 1 until points.size) {
        val prev = points[i - 1]
        val curr = points[i]
        val px = displayRect.left + prev.x * displayRect.width
        val py = displayRect.top + prev.y * displayRect.height
        val mx = displayRect.left + (prev.x + curr.x) * 0.5f * displayRect.width
        val my = displayRect.top + (prev.y + curr.y) * 0.5f * displayRect.height
        path.quadraticTo(px, py, mx, my)
    }
    val last = points.last()
    path.lineTo(
        displayRect.left + last.x * displayRect.width,
        displayRect.top + last.y * displayRect.height
    )
    drawPath(
        path = path,
        color = strokeColor,
        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun computeFitRect(
    containerWidth: Float,
    containerHeight: Float,
    imageWidth: Float,
    imageHeight: Float
): Rect {
    if (containerWidth <= 0f || containerHeight <= 0f || imageWidth <= 0f || imageHeight <= 0f) {
        return Rect.Zero
    }
    val padding = 12f
    val availW = max(1f, containerWidth - padding * 2)
    val availH = max(1f, containerHeight - padding * 2)
    val imageRatio = imageWidth / imageHeight
    val boxRatio = availW / availH
    val (drawW, drawH) = if (imageRatio > boxRatio) {
        availW to (availW / imageRatio)
    } else {
        (availH * imageRatio) to availH
    }
    return Rect((containerWidth - drawW) / 2f, (containerHeight - drawH) / 2f, (containerWidth + drawW) / 2f, (containerHeight + drawH) / 2f)
}

private fun computeDisplayRectFromFit(fitRect: Rect, scale: Float, offset: Offset): Rect {
    if (fitRect == Rect.Zero) return Rect.Zero
    val cx = fitRect.center.x + offset.x
    val cy = fitRect.center.y + offset.y
    val w = fitRect.width * scale
    val h = fitRect.height * scale
    return Rect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
}

private fun clampOffset(
    offset: Offset,
    containerSize: IntSize,
    imageWidth: Float,
    imageHeight: Float,
    scale: Float
): Offset {
    if (scale <= 1f) return Offset.Zero
    val fit = computeFitRect(containerSize.width.toFloat(), containerSize.height.toFloat(), imageWidth, imageHeight)
    val maxPanX = max(0f, (fit.width * scale - containerSize.width) / 2f + 120f)
    val maxPanY = max(0f, (fit.height * scale - containerSize.height) / 2f + 120f)
    return Offset(offset.x.coerceIn(-maxPanX, maxPanX), offset.y.coerceIn(-maxPanY, maxPanY))
}

private fun screenToNormalized(point: Offset, displayRect: Rect): NormalizedPoint? {
    if (displayRect.width <= 0f || displayRect.height <= 0f || !displayRect.contains(point)) return null
    return NormalizedPoint(
        x = (point.x - displayRect.left) / displayRect.width,
        y = (point.y - displayRect.top) / displayRect.height
    ).clamped()
}

private fun screenToNormalizedClamped(point: Offset, displayRect: Rect): NormalizedPoint? {
    if (displayRect.width <= 0f || displayRect.height <= 0f) return null
    return NormalizedPoint(
        x = ((point.x - displayRect.left) / displayRect.width).coerceIn(0f, 1f),
        y = ((point.y - displayRect.top) / displayRect.height).coerceIn(0f, 1f)
    )
}
