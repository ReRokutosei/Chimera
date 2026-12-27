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

package com.rerokutosei.chimera.data.model

import com.rerokutosei.chimera.utils.image.ImageSaveOptions
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class MosaicEffect {
    MOSAIC,
    BLUR,
    LOW_POLY,
    HIGHLIGHT,
    SOLID
}

enum class MosaicShape {
    RECT,
    BRUSH
}

enum class MosaicTool {
    MOSAIC,
    BLUR,
    LOW_POLY,
    HIGHLIGHT,
    SOLID,
    ERASER;

    fun toEffectOrNull(): MosaicEffect? = when (this) {
        MOSAIC -> MosaicEffect.MOSAIC
        BLUR -> MosaicEffect.BLUR
        LOW_POLY -> MosaicEffect.LOW_POLY
        HIGHLIGHT -> MosaicEffect.HIGHLIGHT
        SOLID -> MosaicEffect.SOLID
        ERASER -> null
    }
}

enum class HighlightMode {
    DIM,
    BLUR
}

enum class EraseTarget {
    REDACTION,
    HIGHLIGHT
}

data class NormalizedPoint(
    val x: Float,
    val y: Float
) {
    fun clamped(): NormalizedPoint = NormalizedPoint(
        x = x.coerceIn(0f, 1f),
        y = y.coerceIn(0f, 1f)
    )
}

data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = abs(right - left)
    val height: Float get() = abs(bottom - top)

    fun normalized(): NormalizedRect = NormalizedRect(
        left = min(left, right).coerceIn(0f, 1f),
        top = min(top, bottom).coerceIn(0f, 1f),
        right = max(left, right).coerceIn(0f, 1f),
        bottom = max(top, bottom).coerceIn(0f, 1f)
    )

    fun isValid(minSize: Float = 0.008f): Boolean {
        val norm = normalized()
        return norm.width >= minSize && norm.height >= minSize
    }
}

sealed interface MosaicOperation {
    val id: String

    data class RectOp(
        override val id: String = UUID.randomUUID().toString(),
        val effect: MosaicEffect,
        val rect: NormalizedRect,
        val intensity: Int,
        val cornerRadiusRatio: Float = 0f,
        val highlightMode: HighlightMode = HighlightMode.DIM,
        val solidColorArgb: Int = 0xFF000000.toInt(),
        val seed: Int = 0
    ) : MosaicOperation

    data class BrushOp(
        override val id: String = UUID.randomUUID().toString(),
        val effect: MosaicEffect,
        val points: List<NormalizedPoint>,
        val brushWidthRatio: Float,
        val intensity: Int,
        val highlightMode: HighlightMode = HighlightMode.DIM,
        val solidColorArgb: Int = 0xFF000000.toInt(),
        val seed: Int = 0
    ) : MosaicOperation

    data class EraseBrushOp(
        override val id: String = UUID.randomUUID().toString(),
        val points: List<NormalizedPoint>,
        val brushWidthRatio: Float,
        val target: EraseTarget = EraseTarget.REDACTION
    ) : MosaicOperation

    data class FullLowPolyOp(
        override val id: String = UUID.randomUUID().toString(),
        val pointCount: Int,
        val seed: Int
    ) : MosaicOperation
}

data class MosaicToolSettings(
    val tool: MosaicTool = MosaicTool.MOSAIC,
    val shape: MosaicShape = MosaicShape.RECT,
    val mosaicBlockSize: Int = DEFAULT_MOSAIC_BLOCK,
    val blurRadius: Int = DEFAULT_BLUR_RADIUS,
    val lowPolyCount: Int = DEFAULT_LOW_POLY_COUNT,
    val cornerRadiusRatio: Float = 0f,
    val brushWidthRatio: Float = DEFAULT_BRUSH_WIDTH_RATIO,
    val highlightMode: HighlightMode = HighlightMode.DIM,
    val highlightDimAlpha: Int = DEFAULT_HIGHLIGHT_DIM_ALPHA,
    val solidColorArgb: Int = 0xFF000000.toInt(),
    val autoSampleColor: Boolean = true,
    val lowPolySeed: Int = 1,
    val eraseTarget: EraseTarget = EraseTarget.REDACTION
) {
    fun currentIntensity(): Int = when (tool) {
        MosaicTool.MOSAIC -> mosaicBlockSize
        MosaicTool.BLUR -> blurRadius
        MosaicTool.LOW_POLY -> lowPolyCount
        MosaicTool.HIGHLIGHT -> highlightDimAlpha
        MosaicTool.SOLID, MosaicTool.ERASER -> mosaicBlockSize
    }

    companion object {
        const val DEFAULT_MOSAIC_BLOCK = 20
        const val MIN_MOSAIC_BLOCK = 6
        const val MAX_MOSAIC_BLOCK = 64

        const val DEFAULT_BLUR_RADIUS = 24
        const val MIN_BLUR_RADIUS = 4
        const val MAX_BLUR_RADIUS = 60

        const val DEFAULT_LOW_POLY_COUNT = 320
        const val MIN_LOW_POLY_COUNT = 40
        const val MAX_LOW_POLY_COUNT = 1200

        const val DEFAULT_HIGHLIGHT_DIM_ALPHA = 165
        const val MIN_HIGHLIGHT_DIM_ALPHA = 72
        const val MAX_HIGHLIGHT_DIM_ALPHA = 235

        const val DEFAULT_BRUSH_WIDTH_RATIO = 0.045f
        const val MIN_BRUSH_WIDTH_RATIO = 0.012f
        const val MAX_BRUSH_WIDTH_RATIO = 0.14f

        const val MAX_CORNER_RADIUS_RATIO = 0.45f
    }
}

data class MosaicSaveOverride(
    val enabled: Boolean = false,
    val options: ImageSaveOptions? = null
)

data class MosaicControlsCallbacks(
    val onSelectTool: (MosaicTool) -> Unit,
    val onSelectShape: (MosaicShape) -> Unit,
    val onBlockSizeChange: (Int) -> Unit,
    val onBlurRadiusChange: (Int) -> Unit,
    val onLowPolyCountChange: (Int) -> Unit,
    val onRandomizeLowPoly: () -> Unit,
    val onApplyFullLowPoly: () -> Unit,
    val onCornerRadiusChange: (Float) -> Unit,
    val onBrushWidthChange: (Float) -> Unit,
    val onHighlightModeChange: (HighlightMode) -> Unit,
    val onHighlightDimAlphaChange: (Int) -> Unit,
    val onAutoSampleChange: (Boolean) -> Unit,
    val onOpenColorPicker: () -> Unit,
    val onEraseTargetChange: (EraseTarget) -> Unit = {},
    val onDeleteSelected: () -> Unit = {}
)

data class MosaicCanvasEditCallbacks(
    val onCommitRect: (NormalizedRect) -> Unit,
    val onCommitBrush: (List<NormalizedPoint>) -> Unit,
    val onSelectOp: (String?) -> Unit,
    val onUpdateSelectedRect: (MosaicOperation.RectOp, Boolean, List<MosaicOperation>?) -> Unit,
    val onCanvasTapEmpty: () -> Unit
)
