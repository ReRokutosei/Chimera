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
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.model.MosaicCanvasEditCallbacks
import com.rerokutosei.chimera.data.model.MosaicOperation
import com.rerokutosei.chimera.data.model.MosaicShape
import com.rerokutosei.chimera.data.model.MosaicTool
import com.rerokutosei.chimera.data.model.MosaicToolSettings
import com.rerokutosei.chimera.data.model.NormalizedPoint
import com.rerokutosei.chimera.data.model.NormalizedRect
import com.rerokutosei.chimera.data.model.OcrDetectedBox
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class RectHandle { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

private sealed interface ActiveDragMode {
    data object DrawRect : ActiveDragMode
    data object DrawBrush : ActiveDragMode
    data class MoveRect(
        val op: MosaicOperation.RectOp,
        val startNorm: NormalizedPoint,
        val startSnapshot: List<MosaicOperation>
    ) : ActiveDragMode

    data class ResizeRect(
        val op: MosaicOperation.RectOp,
        val handle: RectHandle,
        val startSnapshot: List<MosaicOperation>
    ) : ActiveDragMode
}

private data class LoupeTarget(
    val screenPos: Offset,
    val normPos: NormalizedPoint
)

private class MosaicCanvasGestureState(
    val callbacks: MosaicCanvasEditCallbacks,
    val getToolSettings: () -> MosaicToolSettings
) {
    var containerSize: IntSize = IntSize.Zero
    var imageSize: IntSize = IntSize.Zero
    var operations: List<MosaicOperation> = emptyList()
    var selectedOpId: String? = null
    var isComparing: Boolean = false
    var handleHitRadiusPx: Float = 56f
    var getScale: () -> Float = { 1f }
    var setScale: (Float) -> Unit = {}
    var getOffset: () -> Offset = { Offset.Zero }
    var setOffset: (Offset) -> Unit = {}
    var getDraftRect: () -> NormalizedRect? = { null }
    var setDraftRect: (NormalizedRect?) -> Unit = {}
    var getDraftPoints: () -> List<NormalizedPoint> = { emptyList() }
    var setDraftPoints: (List<NormalizedPoint>) -> Unit = {}
    var setLoupe: (LoupeTarget?) -> Unit = {}
    var lastMovedOp: MosaicOperation.RectOp? = null
    var ocrBoxes: List<OcrDetectedBox> = emptyList()
    var onToggleOcrBox: (String) -> Unit = {}
}

@Composable
fun MosaicCanvas(
    sourceBitmap: Bitmap,
    renderedBitmap: Bitmap?,
    operations: List<MosaicOperation>,
    selectedOpId: String?,
    isComparingOriginal: Boolean,
    isRendering: Boolean,
    toolSettings: MosaicToolSettings,
    callbacks: MosaicCanvasEditCallbacks,
    modifier: Modifier = Modifier
) {
    val activeBitmap = if (isComparingOriginal || renderedBitmap == null) sourceBitmap else renderedBitmap
    val imageBitmap = remember(activeBitmap) {
        if (!activeBitmap.isRecycled) activeBitmap.asImageBitmap() else null
    }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember(sourceBitmap) { mutableFloatStateOf(1f) }
    var offset by remember(sourceBitmap) { mutableStateOf(Offset.Zero) }
    var draftRect by remember { mutableStateOf<NormalizedRect?>(null) }
    var draftPoints by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
    var loupeTarget by remember { mutableStateOf<LoupeTarget?>(null) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val surfaceColor = MaterialTheme.colorScheme.surface
    val density = androidx.compose.ui.platform.LocalDensity.current
    val handleHitRadiusPx = with(density) { 28.dp.toPx() }

    val currentSettings by rememberUpdatedState(toolSettings)
    val currentCallbacks by rememberUpdatedState(callbacks)
    val currentOps by rememberUpdatedState(operations)
    val currentSelectedId by rememberUpdatedState(selectedOpId)
    val currentComparing by rememberUpdatedState(isComparingOriginal)
    val currentImgSize by rememberUpdatedState(IntSize(sourceBitmap.width, sourceBitmap.height))

    val gestureState = remember(sourceBitmap) {
        MosaicCanvasGestureState(
            callbacks = MosaicCanvasEditCallbacks(
                onCommitRect = { currentCallbacks.onCommitRect(it) },
                onCommitBrush = { currentCallbacks.onCommitBrush(it) },
                onSelectOp = { currentCallbacks.onSelectOp(it) },
                onUpdateSelectedRect = { op, commit, snap ->
                    currentCallbacks.onUpdateSelectedRect(op, commit, snap)
                },
                onCanvasTapEmpty = { currentCallbacks.onCanvasTapEmpty() },
                ocrBoxes = currentCallbacks.ocrBoxes,
                onToggleOcrBox = { currentCallbacks.onToggleOcrBox(it) }
            ),
            getToolSettings = { currentSettings }
        )
    }.apply {
        this.containerSize = containerSize
        this.imageSize = currentImgSize
        this.operations = currentOps
        this.selectedOpId = currentSelectedId
        this.isComparing = currentComparing
        this.handleHitRadiusPx = handleHitRadiusPx
        this.getScale = { scale }
        this.setScale = { scale = it }
        this.getOffset = { offset }
        this.setOffset = { offset = it }
        this.getDraftRect = { draftRect }
        this.setDraftRect = { draftRect = it }
        this.getDraftPoints = { draftPoints }
        this.setDraftPoints = { draftPoints = it }
        this.setLoupe = { loupeTarget = it }
        this.ocrBoxes = currentCallbacks.ocrBoxes
        this.onToggleOcrBox = { currentCallbacks.onToggleOcrBox(it) }
    }

    val fitRect = remember(containerSize, sourceBitmap.width, sourceBitmap.height) {
        computeFitRect(
            containerSize.width.toFloat(),
            containerSize.height.toFloat(),
            sourceBitmap.width.toFloat(),
            sourceBitmap.height.toFloat()
        )
    }
    val selectedRect = remember(operations, selectedOpId) {
        operations.firstOrNull { it.id == selectedOpId } as? MosaicOperation.RectOp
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
            if (!isComparingOriginal && selectedRect != null && callbacks.ocrBoxes.isEmpty()) {
                drawSelectedRectHandles(displayRect, selectedRect, primaryColor, surfaceColor)
            }
            if (!isComparingOriginal && callbacks.ocrBoxes.isNotEmpty()) {
                callbacks.ocrBoxes.forEach { box ->
                    val rect = box.rect.normalized()
                    val left = displayRect.left + rect.left * displayRect.width
                    val top = displayRect.top + rect.top * displayRect.height
                    val w = rect.width * displayRect.width
                    val h = rect.height * displayRect.height
                    val baseColor = if (box.isSensitive) errorColor else primaryColor
                    drawRoundRect(
                        color = baseColor.copy(alpha = if (box.isSelected) 0.34f else 0.08f),
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        color = if (box.isSelected) baseColor else baseColor.copy(alpha = 0.65f),
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(width = if (box.isSelected) 2.dp.toPx() else 1.dp.toPx())
                    )
                }
            }
            draftRect?.let {
                drawDraftRectOverlay(displayRect, it.normalized(), toolSettings.cornerRadiusRatio, primaryColor)
            }
            if (draftPoints.isNotEmpty()) {
                val color = if (toolSettings.tool == MosaicTool.ERASER) {
                    errorColor.copy(alpha = 0.65f)
                } else {
                    primaryColor.copy(alpha = 0.5f)
                }
                drawDraftBrushOverlay(displayRect, draftPoints, toolSettings.brushWidthRatio, color)
            }
            loupeTarget?.let { target ->
                if (imageBitmap != null) {
                    drawMagnifierLoupe(imageBitmap, target, primaryColor, surfaceColor)
                }
            }
        }
        MosaicCanvasOverlays(isComparingOriginal = isComparingOriginal, isRendering = isRendering)
    }
}

@Composable
private fun BoxScope.MosaicCanvasOverlays(isComparingOriginal: Boolean, isRendering: Boolean) {
    if (isComparingOriginal) {
        Surface(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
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
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            strokeWidth = 2.5.dp
        )
    }
}

private suspend fun AwaitPointerEventScope.handleMosaicGesture(state: MosaicCanvasGestureState) {
    val firstDown = awaitFirstDown(requireUnconsumed = false)
    val startRect = currentDisplayRect(state)
    val startNorm = screenToNormalized(firstDown.position, startRect)
    val mode = if (startNorm != null && !state.isComparing && state.ocrBoxes.isEmpty()) {
        resolveDragMode(state, firstDown.position, startNorm, startRect)
    } else {
        null
    }

    state.lastMovedOp = null
    if (mode == ActiveDragMode.DrawBrush && startNorm != null) {
        state.setDraftPoints(listOf(startNorm))
    } else if (mode == ActiveDragMode.DrawRect && startNorm != null) {
        state.setDraftRect(NormalizedRect(startNorm.x, startNorm.y, startNorm.x, startNorm.y))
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
            state.setLoupe(null)
            applyMultiTouchTransform(state, event.calculateZoom(), event.calculatePan())
            event.changes.forEach { if (it.positionChanged()) it.consume() }
        } else if (!isMultiTouch && lastPointerCount == 1 && mode != null) {
            val change = pressed.first()
            if (change.positionChanged()) {
                if ((change.position - firstDown.position).getDistance() > 8f) moved = true
                updateDragMode(state, mode, change.position)
                change.consume()
            }
        }
        lastPointerCount = pressed.size
    }

    state.setLoupe(null)
    if (!isMultiTouch) {
        finishGesture(state, mode, startNorm, moved)
    }
}

private fun resolveDragMode(
    state: MosaicCanvasGestureState,
    screenPos: Offset,
    startNorm: NormalizedPoint,
    displayRect: Rect
): ActiveDragMode {
    val selected = state.operations.firstOrNull { it.id == state.selectedOpId } as? MosaicOperation.RectOp
    if (selected != null && state.getToolSettings().tool != MosaicTool.ERASER) {
        val hitHandle = findHitHandle(screenPos, displayRect, selected.rect, state.handleHitRadiusPx)
        if (hitHandle != null) {
            return ActiveDragMode.ResizeRect(selected, hitHandle, state.operations)
        }
        if (rectContains(selected.rect.normalized(), startNorm)) {
            return ActiveDragMode.MoveRect(selected, startNorm, state.operations)
        }
    }
    val settings = state.getToolSettings()
    return if (settings.tool == MosaicTool.ERASER || settings.shape == MosaicShape.BRUSH) {
        ActiveDragMode.DrawBrush
    } else {
        ActiveDragMode.DrawRect
    }
}

private fun updateDragMode(
    state: MosaicCanvasGestureState,
    mode: ActiveDragMode,
    screenPos: Offset
) {
    val norm = screenToNormalizedClamped(screenPos, currentDisplayRect(state)) ?: return
    when (mode) {
        ActiveDragMode.DrawBrush -> {
            val current = state.getDraftPoints()
            val last = current.lastOrNull()
            if (last == null || abs(norm.x - last.x) + abs(norm.y - last.y) >= 0.004f) {
                state.setDraftPoints(current + norm)
            }
            state.setLoupe(LoupeTarget(screenPos, norm))
        }
        ActiveDragMode.DrawRect -> {
            state.getDraftRect()?.let { state.setDraftRect(it.copy(right = norm.x, bottom = norm.y)) }
            state.setLoupe(LoupeTarget(screenPos, norm))
        }
        is ActiveDragMode.MoveRect -> {
            val dx = norm.x - mode.startNorm.x
            val dy = norm.y - mode.startNorm.y
            val moved = shiftRectClamped(mode.op.rect.normalized(), dx, dy)
            val updated = mode.op.copy(rect = moved)
            state.lastMovedOp = updated
            state.callbacks.onUpdateSelectedRect(updated, false, mode.startSnapshot)
        }
        is ActiveDragMode.ResizeRect -> {
            val resized = resizeRectByHandle(mode.op.rect.normalized(), mode.handle, norm)
            val updated = mode.op.copy(rect = resized)
            state.lastMovedOp = updated
            state.callbacks.onUpdateSelectedRect(updated, false, mode.startSnapshot)
            state.setLoupe(LoupeTarget(screenPos, norm))
        }
    }
}

private fun finishGesture(
    state: MosaicCanvasGestureState,
    mode: ActiveDragMode?,
    startNorm: NormalizedPoint?,
    moved: Boolean
) {
    if (state.ocrBoxes.isNotEmpty()) {
        if (!moved && startNorm != null) {
            state.ocrBoxes.firstOrNull { box -> rectContains(box.rect.normalized(), startNorm) }
                ?.let { state.onToggleOcrBox(it.id) }
        }
        return
    }
    if (mode == null) {
        state.callbacks.onSelectOp(null)
        state.callbacks.onCanvasTapEmpty()
        return
    }
    if (!moved) {
        state.setDraftRect(null)
        state.setDraftPoints(emptyList())
        state.setLoupe(null)
        if (mode is ActiveDragMode.DrawBrush && !state.isComparing) {
            state.callbacks.onCommitBrush(listOfNotNull(startNorm))
            return
        }
        val hitOp = startNorm?.let { pt -> findTopRectAt(state.operations, pt) }
        if (hitOp != null) {
            state.callbacks.onSelectOp(hitOp.id)
        } else {
            state.callbacks.onSelectOp(null)
            state.callbacks.onCanvasTapEmpty()
        }
        return
    }

    when (mode) {
        ActiveDragMode.DrawBrush -> {
            val pts = state.getDraftPoints()
            state.setDraftPoints(emptyList())
            if (pts.isNotEmpty() && !state.isComparing) state.callbacks.onCommitBrush(pts)
        }
        ActiveDragMode.DrawRect -> {
            val rect = state.getDraftRect()
            state.setDraftRect(null)
            if (rect != null && rect.isValid() && !state.isComparing) state.callbacks.onCommitRect(rect)
        }
        is ActiveDragMode.MoveRect -> {
            state.lastMovedOp?.let { state.callbacks.onUpdateSelectedRect(it, true, mode.startSnapshot) }
        }
        is ActiveDragMode.ResizeRect -> {
            state.lastMovedOp?.let { state.callbacks.onUpdateSelectedRect(it, true, mode.startSnapshot) }
        }
    }
}

private fun findTopRectAt(operations: List<MosaicOperation>, pt: NormalizedPoint): MosaicOperation.RectOp? =
    operations.asReversed().firstOrNull { op ->
        op is MosaicOperation.RectOp && rectContains(op.rect.normalized(), pt)
    } as? MosaicOperation.RectOp

private fun rectContains(rect: NormalizedRect, pt: NormalizedPoint): Boolean =
    pt.x in rect.left..rect.right && pt.y in rect.top..rect.bottom

private fun findHitHandle(
    screenPos: Offset,
    displayRect: Rect,
    rect: NormalizedRect,
    hitRadiusPx: Float
): RectHandle? {
    val norm = rect.normalized()
    val handles = listOf(
        RectHandle.TOP_LEFT to Offset(displayRect.left + norm.left * displayRect.width, displayRect.top + norm.top * displayRect.height),
        RectHandle.TOP_RIGHT to Offset(displayRect.left + norm.right * displayRect.width, displayRect.top + norm.top * displayRect.height),
        RectHandle.BOTTOM_LEFT to Offset(displayRect.left + norm.left * displayRect.width, displayRect.top + norm.bottom * displayRect.height),
        RectHandle.BOTTOM_RIGHT to Offset(displayRect.left + norm.right * displayRect.width, displayRect.top + norm.bottom * displayRect.height)
    )
    return handles.minByOrNull { (_, pos) -> (screenPos - pos).getDistance() }
        ?.takeIf { (_, pos) -> (screenPos - pos).getDistance() <= hitRadiusPx }
        ?.first
}

private fun shiftRectClamped(rect: NormalizedRect, dx: Float, dy: Float): NormalizedRect {
    val w = rect.width
    val h = rect.height
    val newLeft = (rect.left + dx).coerceIn(0f, (1f - w).coerceAtLeast(0f))
    val newTop = (rect.top + dy).coerceIn(0f, (1f - h).coerceAtLeast(0f))
    return NormalizedRect(newLeft, newTop, newLeft + w, newTop + h)
}

private fun resizeRectByHandle(
    rect: NormalizedRect,
    handle: RectHandle,
    target: NormalizedPoint
): NormalizedRect {
    val minSize = 0.02f
    val raw = when (handle) {
        RectHandle.TOP_LEFT -> rect.copy(left = target.x, top = target.y)
        RectHandle.TOP_RIGHT -> rect.copy(right = target.x, top = target.y)
        RectHandle.BOTTOM_LEFT -> rect.copy(left = target.x, bottom = target.y)
        RectHandle.BOTTOM_RIGHT -> rect.copy(right = target.x, bottom = target.y)
    }.normalized()
    return if (raw.isValid(minSize)) raw else rect
}

private fun DrawScope.drawSelectedRectHandles(
    displayRect: Rect,
    op: MosaicOperation.RectOp,
    primaryColor: Color,
    surfaceColor: Color
) {
    val norm = op.rect.normalized()
    val left = displayRect.left + norm.left * displayRect.width
    val top = displayRect.top + norm.top * displayRect.height
    val width = norm.width * displayRect.width
    val height = norm.height * displayRect.height
    val radius = min(width, height) * op.cornerRadiusRatio

    drawRoundRect(
        color = primaryColor,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(
            width = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )
    )
    val corners = listOf(
        Offset(left, top),
        Offset(left + width, top),
        Offset(left, top + height),
        Offset(left + width, top + height)
    )
    val handleRadius = 7.dp.toPx()
    corners.forEach { corner ->
        drawCircle(color = surfaceColor, radius = handleRadius + 1.5.dp.toPx(), center = corner)
        drawCircle(color = primaryColor, radius = handleRadius, center = corner)
    }
}

private fun DrawScope.drawMagnifierLoupe(
    imageBitmap: ImageBitmap,
    target: LoupeTarget,
    primaryColor: Color,
    surfaceColor: Color
) {
    val loupeRadius = 52.dp.toPx()
    val verticalOffset = 88.dp.toPx()
    val centerX = target.screenPos.x.coerceIn(loupeRadius + 8.dp.toPx(), size.width - loupeRadius - 8.dp.toPx())
    val aboveY = target.screenPos.y - verticalOffset
    val centerY = if (aboveY - loupeRadius < 8.dp.toPx()) {
        (target.screenPos.y + verticalOffset).coerceAtMost(size.height - loupeRadius - 8.dp.toPx())
    } else {
        aboveY
    }
    val center = Offset(centerX, centerY)

    val srcHalfW = (imageBitmap.width * 0.08f).roundToInt().coerceIn(24, imageBitmap.width / 2)
    val srcHalfH = srcHalfW
    val cx = (target.normPos.x * imageBitmap.width).roundToInt()
    val cy = (target.normPos.y * imageBitmap.height).roundToInt()
    val srcLeft = (cx - srcHalfW).coerceIn(0, (imageBitmap.width - srcHalfW * 2).coerceAtLeast(0))
    val srcTop = (cy - srcHalfH).coerceIn(0, (imageBitmap.height - srcHalfH * 2).coerceAtLeast(0))
    val srcW = (srcHalfW * 2).coerceAtMost(imageBitmap.width - srcLeft).coerceAtLeast(1)
    val srcH = (srcHalfH * 2).coerceAtMost(imageBitmap.height - srcTop).coerceAtLeast(1)

    val clipCircle = Path().apply {
        addOval(Rect(center.x - loupeRadius, center.y - loupeRadius, center.x + loupeRadius, center.y + loupeRadius))
    }
    drawCircle(color = surfaceColor, radius = loupeRadius + 3.dp.toPx(), center = center)
    clipPath(clipCircle) {
        drawImage(
            image = imageBitmap,
            srcOffset = IntOffset(srcLeft, srcTop),
            srcSize = IntSize(srcW, srcH),
            dstOffset = IntOffset((center.x - loupeRadius).roundToInt(), (center.y - loupeRadius).roundToInt()),
            dstSize = IntSize((loupeRadius * 2).roundToInt(), (loupeRadius * 2).roundToInt())
        )
    }
    drawCircle(color = primaryColor, radius = loupeRadius, center = center, style = Stroke(width = 2.5.dp.toPx()))
    val cross = 8.dp.toPx()
    drawLine(primaryColor, Offset(center.x - cross, center.y), Offset(center.x + cross, center.y), strokeWidth = 1.5.dp.toPx())
    drawLine(primaryColor, Offset(center.x, center.y - cross), Offset(center.x, center.y + cross), strokeWidth = 1.5.dp.toPx())
}

private fun applyMultiTouchTransform(state: MosaicCanvasGestureState, zoomChange: Float, panChange: Offset) {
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

private fun currentDisplayRect(state: MosaicCanvasGestureState): Rect {
    val container = state.containerSize
    val img = state.imageSize
    val fit = computeFitRect(container.width.toFloat(), container.height.toFloat(), img.width.toFloat(), img.height.toFloat())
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
        style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f))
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
        path.quadraticTo(
            displayRect.left + prev.x * displayRect.width,
            displayRect.top + prev.y * displayRect.height,
            displayRect.left + (prev.x + curr.x) * 0.5f * displayRect.width,
            displayRect.top + (prev.y + curr.y) * 0.5f * displayRect.height
        )
    }
    val last = points.last()
    path.lineTo(displayRect.left + last.x * displayRect.width, displayRect.top + last.y * displayRect.height)
    drawPath(path = path, color = strokeColor, style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun computeFitRect(containerWidth: Float, containerHeight: Float, imageWidth: Float, imageHeight: Float): Rect {
    if (containerWidth <= 0f || containerHeight <= 0f || imageWidth <= 0f || imageHeight <= 0f) return Rect.Zero
    val padding = 12f
    val availW = max(1f, containerWidth - padding * 2)
    val availH = max(1f, containerHeight - padding * 2)
    val imageRatio = imageWidth / imageHeight
    val (drawW, drawH) = if (imageRatio > availW / availH) {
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

private fun clampOffset(offset: Offset, containerSize: IntSize, imageWidth: Float, imageHeight: Float, scale: Float): Offset {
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
