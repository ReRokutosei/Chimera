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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixOff
import androidx.compose.material.icons.rounded.BlurCircular
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Hexagon
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.model.HighlightMode
import com.rerokutosei.chimera.data.model.MosaicControlsCallbacks
import com.rerokutosei.chimera.data.model.MosaicShape
import com.rerokutosei.chimera.data.model.MosaicTool
import com.rerokutosei.chimera.data.model.MosaicToolSettings
import com.rerokutosei.chimera.ui.settings.getThumbShape
import com.t8rin.fancyslider.fancy.FancySlider
import kotlin.math.roundToInt

@Composable
fun MosaicCompactBottomControls(
    settings: MosaicToolSettings,
    isPanelExpanded: Boolean,
    sliderThumbShape: Int,
    hasSelectedOp: Boolean,
    onRunOcr: () -> Unit,
    callbacks: MosaicControlsCallbacks,
    modifier: Modifier = Modifier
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
            if (com.rerokutosei.chimera.utils.ocr.OcrEngine.IS_AVAILABLE) {
                FilledTonalButton(
                    onClick = onRunOcr,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.ocr_button))
                }
            }

            MosaicParameterCard(
                settings = settings,
                sliderThumbShape = sliderThumbShape,
                hasSelectedOp = hasSelectedOp,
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
                if (com.rerokutosei.chimera.utils.ocr.OcrEngine.IS_AVAILABLE) {
                    VerticalDivider(
                        modifier = Modifier
                            .height(22.dp)
                            .padding(horizontal = 2.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    IconButton(onClick = onRunOcr, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = stringResource(R.string.ocr_button),
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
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
    onRunOcr: () -> Unit,
    callbacks: MosaicControlsCallbacks,
    modifier: Modifier = Modifier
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
                                        imageVector = item.icon,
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

            if (com.rerokutosei.chimera.utils.ocr.OcrEngine.IS_AVAILABLE) {
                FilledTonalButton(
                    onClick = onRunOcr,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.ocr_button))
                }
            }

            MosaicParameterCard(
                settings = settings,
                sliderThumbShape = sliderThumbShape,
                hasSelectedOp = hasSelectedOp,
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
                                imageVector = Icons.Rounded.CropSquare,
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
                                imageVector = Icons.Rounded.Brush,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    if (hasSelectedOp) {
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = callbacks.onDeleteSelected) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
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
                        imageVector = Icons.Rounded.Hexagon,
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
                        imageVector = Icons.Rounded.Shuffle,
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
                            imageVector = Icons.Rounded.Colorize,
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

        MosaicTool.ERASER -> Unit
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
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.secondary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
            ),
            thumbShape = getThumbShape(sliderThumbShape),
            drawContainer = false
        )
    }
}

private data class MosaicToolItem(
    val tool: MosaicTool,
    val labelRes: Int,
    val icon: ImageVector
)

private fun toolItems(): List<MosaicToolItem> = listOf(
    MosaicToolItem(MosaicTool.MOSAIC, R.string.mosaic_tool_mosaic, Icons.Rounded.BlurOn),
    MosaicToolItem(MosaicTool.BLUR, R.string.mosaic_tool_blur, Icons.Rounded.BlurCircular),
    MosaicToolItem(MosaicTool.LOW_POLY, R.string.mosaic_tool_low_poly, Icons.Rounded.Hexagon),
    MosaicToolItem(MosaicTool.HIGHLIGHT, R.string.mosaic_tool_highlight, Icons.Rounded.Highlight),
    MosaicToolItem(MosaicTool.SOLID, R.string.mosaic_tool_solid, Icons.Rounded.FormatColorFill),
    MosaicToolItem(MosaicTool.ERASER, R.string.mosaic_tool_eraser, Icons.Rounded.AutoFixOff)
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
                imageVector = item.icon,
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
