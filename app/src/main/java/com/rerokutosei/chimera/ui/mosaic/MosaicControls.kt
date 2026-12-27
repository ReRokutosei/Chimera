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

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.model.EraseTarget
import com.rerokutosei.chimera.data.model.HighlightMode
import com.rerokutosei.chimera.data.model.MosaicControlsCallbacks
import com.rerokutosei.chimera.data.model.MosaicShape
import com.rerokutosei.chimera.data.model.MosaicTool
import com.rerokutosei.chimera.data.model.MosaicToolSettings
import com.rerokutosei.chimera.ui.settings.getThumbShape
import com.rerokutosei.chimera.ui.theme.chimeraSliderColors
import com.t8rin.fancyslider.fancy.FancySlider
import kotlin.math.roundToInt

@Composable
fun MosaicCompactBottomControls(
    settings: MosaicToolSettings,
    isPanelExpanded: Boolean,
    sliderThumbShape: Int,
    hasSelectedOp: Boolean,
    callbacks: MosaicControlsCallbacks,
    modifier: Modifier = Modifier,
    hasHighlightOps: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(
            visible = isPanelExpanded,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
        ) {
            MosaicParameterCard(
                settings = settings,
                sliderThumbShape = sliderThumbShape,
                hasSelectedOp = hasSelectedOp,
                hasHighlightOps = hasHighlightOps,
                callbacks = callbacks
            )
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                toolItems().forEach { item ->
                    MosaicToolButton(
                        item = item,
                        selected = settings.tool == item.tool,
                        onClick = { callbacks.onSelectTool(item.tool) }
                    )
                }
            }
        }
    }
}

@Composable
fun MosaicWideSideControls(
    settings: MosaicToolSettings,
    sliderThumbShape: Int,
    hasSelectedOp: Boolean,
    callbacks: MosaicControlsCallbacks,
    modifier: Modifier = Modifier,
    hasHighlightOps: Boolean = false
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.mosaic_tools_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                toolItems().chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { item ->
                            val selected = settings.tool == item.tool
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { callbacks.onSelectTool(item.tool) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(item.iconRes),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            MosaicParameterCard(
                settings = settings,
                sliderThumbShape = sliderThumbShape,
                hasSelectedOp = hasSelectedOp,
                hasHighlightOps = hasHighlightOps,
                callbacks = callbacks
            )
        }
    }
}

@Composable
private fun MosaicParameterCard(
    settings: MosaicToolSettings,
    sliderThumbShape: Int,
    hasSelectedOp: Boolean,
    hasHighlightOps: Boolean,
    callbacks: MosaicControlsCallbacks,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (settings.tool != MosaicTool.ERASER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = settings.shape == MosaicShape.RECT,
                        onClick = { callbacks.onSelectShape(MosaicShape.RECT) },
                        label = { Text(stringResource(R.string.mosaic_shape_rect)) },
                        leadingIcon = {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_ms_crop_square),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = settings.shape == MosaicShape.BRUSH,
                        onClick = { callbacks.onSelectShape(MosaicShape.BRUSH) },
                        label = { Text(stringResource(R.string.mosaic_shape_brush)) },
                        leadingIcon = {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_ms_brush),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    if (hasSelectedOp) {
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = callbacks.onDeleteSelected) {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_ms_delete_outline),
                                contentDescription = stringResource(R.string.mosaic_delete_selected),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            ToolSpecificParameters(
                settings = settings,
                sliderThumbShape = sliderThumbShape,
                hasHighlightOps = hasHighlightOps,
                callbacks = callbacks
            )

            if (settings.tool == MosaicTool.ERASER || settings.shape == MosaicShape.BRUSH) {
                MosaicLabeledSlider(
                    label = stringResource(R.string.mosaic_brush_width),
                    valueText = "${(settings.brushWidthRatio * 100).roundToInt()}%",
                    value = settings.brushWidthRatio,
                    valueRange = MosaicToolSettings.MIN_BRUSH_WIDTH_RATIO..MosaicToolSettings.MAX_BRUSH_WIDTH_RATIO,
                    sliderThumbShape = sliderThumbShape,
                    onValueChange = callbacks.onBrushWidthChange
                )
            } else if (settings.tool != MosaicTool.ERASER) {
                MosaicLabeledSlider(
                    label = stringResource(R.string.mosaic_corner_radius),
                    valueText = "${(settings.cornerRadiusRatio * 100).roundToInt()}%",
                    value = settings.cornerRadiusRatio,
                    valueRange = 0f..MosaicToolSettings.MAX_CORNER_RADIUS_RATIO,
                    sliderThumbShape = sliderThumbShape,
                    onValueChange = callbacks.onCornerRadiusChange
                )
            }
        }
    }
}

@Composable
private fun ToolSpecificParameters(
    settings: MosaicToolSettings,
    sliderThumbShape: Int,
    hasHighlightOps: Boolean,
    callbacks: MosaicControlsCallbacks
) {
    when (settings.tool) {
        MosaicTool.MOSAIC -> {
            MosaicLabeledSlider(
                label = stringResource(R.string.mosaic_block_size),
                valueText = "${settings.mosaicBlockSize}",
                value = settings.mosaicBlockSize.toFloat(),
                valueRange = MosaicToolSettings.MIN_MOSAIC_BLOCK.toFloat()..MosaicToolSettings.MAX_MOSAIC_BLOCK.toFloat(),
                sliderThumbShape = sliderThumbShape,
                onValueChange = { callbacks.onBlockSizeChange(it.roundToInt()) }
            )
        }

        MosaicTool.BLUR -> {
            MosaicLabeledSlider(
                label = stringResource(R.string.mosaic_blur_radius),
                valueText = "${settings.blurRadius}",
                value = settings.blurRadius.toFloat(),
                valueRange = MosaicToolSettings.MIN_BLUR_RADIUS.toFloat()..MosaicToolSettings.MAX_BLUR_RADIUS.toFloat(),
                sliderThumbShape = sliderThumbShape,
                onValueChange = { callbacks.onBlurRadiusChange(it.roundToInt()) }
            )
        }

        MosaicTool.LOW_POLY -> {
            MosaicLabeledSlider(
                label = stringResource(R.string.mosaic_low_poly_density),
                valueText = "${settings.lowPolyCount}",
                value = settings.lowPolyCount.toFloat(),
                valueRange = MosaicToolSettings.MIN_LOW_POLY_COUNT.toFloat()..MosaicToolSettings.MAX_LOW_POLY_COUNT.toFloat(),
                sliderThumbShape = sliderThumbShape,
                onValueChange = { callbacks.onLowPolyCountChange(it.roundToInt()) }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = callbacks.onApplyFullLowPoly,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_ms_hexagon),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.mosaic_low_poly_full))
                }
                FilledTonalButton(
                    onClick = callbacks.onRandomizeLowPoly,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_ms_shuffle),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.mosaic_low_poly_shuffle))
                }
            }
        }

        MosaicTool.HIGHLIGHT -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = settings.highlightMode == HighlightMode.DIM,
                    onClick = { callbacks.onHighlightModeChange(HighlightMode.DIM) },
                    label = { Text(stringResource(R.string.mosaic_highlight_dim)) }
                )
                FilterChip(
                    selected = settings.highlightMode == HighlightMode.BLUR,
                    onClick = { callbacks.onHighlightModeChange(HighlightMode.BLUR) },
                    label = { Text(stringResource(R.string.mosaic_highlight_blur)) }
                )
            }
            val sliderLabel = if (settings.highlightMode == HighlightMode.DIM) {
                stringResource(R.string.mosaic_highlight_strength)
            } else {
                stringResource(R.string.mosaic_blur_radius)
            }
            MosaicLabeledSlider(
                label = sliderLabel,
                valueText = "${settings.highlightDimAlpha}",
                value = settings.highlightDimAlpha.toFloat(),
                valueRange = MosaicToolSettings.MIN_HIGHLIGHT_DIM_ALPHA.toFloat()..
                    MosaicToolSettings.MAX_HIGHLIGHT_DIM_ALPHA.toFloat(),
                sliderThumbShape = sliderThumbShape,
                onValueChange = { callbacks.onHighlightDimAlphaChange(it.roundToInt()) }
            )
        }

        MosaicTool.SOLID -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = settings.autoSampleColor,
                    onClick = { callbacks.onAutoSampleChange(!settings.autoSampleColor) },
                    label = { Text(stringResource(R.string.mosaic_auto_color)) },
                    leadingIcon = {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_colorize),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(settings.solidColorArgb))
                        .border(
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                            CircleShape
                        )
                        .clickable { callbacks.onOpenColorPicker() }
                )
            }
        }

        MosaicTool.ERASER -> {
            if (hasHighlightOps) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = settings.eraseTarget == EraseTarget.REDACTION,
                        onClick = { callbacks.onEraseTargetChange(EraseTarget.REDACTION) },
                        label = { Text(stringResource(R.string.mosaic_erase_redaction)) }
                    )
                    FilterChip(
                        selected = settings.eraseTarget == EraseTarget.HIGHLIGHT,
                        onClick = { callbacks.onEraseTargetChange(EraseTarget.HIGHLIGHT) },
                        label = { Text(stringResource(R.string.mosaic_erase_highlight)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MosaicLabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    sliderThumbShape: Int,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        FancySlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth(),
            colors = chimeraSliderColors(),
            thumbShape = getThumbShape(sliderThumbShape),
            drawContainer = false
        )
    }
}

private data class MosaicToolItem(
    val tool: MosaicTool,
    val labelRes: Int,
    @param:DrawableRes val iconRes: Int
)

private fun toolItems(): List<MosaicToolItem> = listOf(
    MosaicToolItem(MosaicTool.MOSAIC, R.string.mosaic_tool_mosaic, R.drawable.ic_ms_blur_on),
    MosaicToolItem(MosaicTool.BLUR, R.string.mosaic_tool_blur, R.drawable.ic_ms_blur_circular),
    MosaicToolItem(MosaicTool.LOW_POLY, R.string.mosaic_tool_low_poly, R.drawable.ic_ms_hexagon),
    MosaicToolItem(MosaicTool.HIGHLIGHT, R.string.mosaic_tool_highlight, R.drawable.ic_ms_highlight),
    MosaicToolItem(MosaicTool.SOLID, R.string.mosaic_tool_solid, R.drawable.ic_ms_format_color_fill),
    MosaicToolItem(MosaicTool.ERASER, R.string.mosaic_tool_eraser, R.drawable.ic_ms_auto_fix_off)
)

@Composable
private fun MosaicToolButton(
    item: MosaicToolItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val container = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        Color.Transparent
    }
    val content = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = container,
        contentColor = content
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(item.iconRes),
                contentDescription = stringResource(item.labelRes),
                modifier = Modifier.size(18.dp)
            )
            if (selected) {
                Text(
                    text = stringResource(item.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}
