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

package com.rerokutosei.chimera.ui.main

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.model.SplitConfig
import com.rerokutosei.chimera.ui.settings.getThumbShape
import com.rerokutosei.chimera.ui.theme.chimeraSliderColors
import com.t8rin.fancyslider.fancy.FancySlider
import com.t8rin.fancyslider.utils.helper.FancySliderDefaults
import kotlin.math.roundToInt

@Composable
fun SplitSettingsCard(
    cutConfig: SplitConfig,
    sliderThumbShape: Int,
    onColsChange: (Int) -> Unit,
    onRowsChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CutAxisSliderRow(
                label = stringResource(R.string.split_cols),
                value = cutConfig.cols,
                sliderThumbShape = sliderThumbShape,
                onValueChange = onColsChange
            )

            CutAxisSliderRow(
                label = stringResource(R.string.split_rows),
                value = cutConfig.rows,
                sliderThumbShape = sliderThumbShape,
                onValueChange = onRowsChange
            )
        }
    }
}

@Composable
fun SplitGridPreviewCard(
    cutConfig: SplitConfig,
    modifier: Modifier = Modifier
) {
    val summaryColor = when {
        !cutConfig.isValid || cutConfig.isLargeBatch -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(PREVIEW_MAX_WIDTH)
                    .height(PREVIEW_MAX_HEIGHT),
                contentAlignment = Alignment.Center
            ) {
                MiniCutGridPreview(
                    rows = cutConfig.rows,
                    cols = cutConfig.cols
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (cutConfig.isValid) {
                        stringResource(
                            R.string.split_summary,
                            cutConfig.totalSlices,
                            cutConfig.rows,
                            cutConfig.cols
                        )
                    } else {
                        stringResource(R.string.split_invalid_one_by_one)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = summaryColor
                )
                if (cutConfig.isLargeBatch) {
                    Text(
                        text = stringResource(R.string.split_large_batch_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun CutAxisSliderRow(
    label: String,
    value: Int,
    sliderThumbShape: Int,
    onValueChange: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = "$value",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FancySlider(
                value = value.toFloat(),
                onValueChange = { raw ->
                    val clamped = raw.roundToInt().coerceIn(SplitConfig.MIN_DIMENSION, SplitConfig.MAX_DIMENSION)
                    if (clamped != value) {
                        onValueChange(clamped)
                    }
                },
                valueRange = SplitConfig.MIN_DIMENSION.toFloat()..SplitConfig.MAX_DIMENSION.toFloat(),
                steps = SplitConfig.MAX_DIMENSION - SplitConfig.MIN_DIMENSION - 1,
                colors = chimeraSliderColors(),
                thumbShape = getThumbShape(sliderThumbShape),
                drawContainer = false,
                modifier = Modifier.weight(1f)
            )
            CutStepButton(
                icon = ImageVector.vectorResource(R.drawable.ic_ms_chevron_left),
                contentDescription = stringResource(R.string.split_decrease),
                enabled = value > SplitConfig.MIN_DIMENSION,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange((value - 1).coerceAtLeast(SplitConfig.MIN_DIMENSION))
                }
            )
            CutStepButton(
                icon = ImageVector.vectorResource(R.drawable.ic_ms_chevron_right),
                contentDescription = stringResource(R.string.split_increase),
                enabled = value < SplitConfig.MAX_DIMENSION,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange((value + 1).coerceAtMost(SplitConfig.MAX_DIMENSION))
                }
            )
        }
    }
}

@Composable
private fun CutStepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(FancySliderDefaults.TrackHeight)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun MiniCutGridPreview(
    rows: Int,
    cols: Int,
    modifier: Modifier = Modifier,
    maxWidth: Dp = PREVIEW_MAX_WIDTH,
    maxHeight: Dp = PREVIEW_MAX_HEIGHT,
    minDimension: Dp = PREVIEW_MIN_DIMENSION
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val fillColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
    val safeRows = rows.coerceAtLeast(1)
    val safeCols = cols.coerceAtLeast(1)
    val maxDim = maxOf(safeRows, safeCols)
    val aspectRatio = safeCols.toFloat() / safeRows.toFloat()
    val maxAspectRatio = maxWidth.value / maxHeight.value
    val (previewWidth, previewHeight) = if (aspectRatio >= maxAspectRatio) {
        maxWidth to (maxWidth / aspectRatio).coerceAtLeast(minDimension)
    } else {
        (maxHeight * aspectRatio).coerceAtLeast(minDimension) to maxHeight
    }

    Canvas(
        modifier = modifier
            .width(previewWidth)
            .height(previewHeight)
    ) {
        val borderStroke = if (maxDim > DENSE_GRID_THRESHOLD) {
            1.dp.toPx()
        } else {
            1.5.dp.toPx()
        }
        val dividerStroke = when {
            maxDim > VERY_DENSE_GRID_THRESHOLD -> 0.75.dp.toPx()
            maxDim > DENSE_GRID_THRESHOLD -> 1.dp.toPx()
            else -> 1.25.dp.toPx()
        }
        val dividerColor = if (maxDim > DENSE_GRID_THRESHOLD) {
            lineColor.copy(alpha = 0.75f)
        } else {
            lineColor
        }
        val inset = borderStroke / 2f
        val innerWidth = (size.width - borderStroke).coerceAtLeast(0f)
        val innerHeight = (size.height - borderStroke).coerceAtLeast(0f)
        val radiusPx = 6.dp.toPx()
        val cornerRadius = CornerRadius(radiusPx, radiusPx)
        val clipRoundRect = Path().apply {
            addRoundRect(
                RoundRect(
                    left = inset,
                    top = inset,
                    right = inset + innerWidth,
                    bottom = inset + innerHeight,
                    cornerRadius = cornerRadius
                )
            )
        }

        drawRoundRect(
            color = fillColor,
            topLeft = Offset(inset, inset),
            size = Size(innerWidth, innerHeight),
            cornerRadius = cornerRadius
        )
        clipPath(clipRoundRect) {
            for (c in 1 until safeCols) {
                val x = inset + innerWidth * c / safeCols
                drawLine(
                    color = dividerColor,
                    start = Offset(x, inset),
                    end = Offset(x, size.height - inset),
                    strokeWidth = dividerStroke
                )
            }
            for (r in 1 until safeRows) {
                val y = inset + innerHeight * r / safeRows
                drawLine(
                    color = dividerColor,
                    start = Offset(inset, y),
                    end = Offset(size.width - inset, y),
                    strokeWidth = dividerStroke
                )
            }
        }
        drawRoundRect(
            color = lineColor,
            topLeft = Offset(inset, inset),
            size = Size(innerWidth, innerHeight),
            cornerRadius = cornerRadius,
            style = Stroke(width = borderStroke)
        )
    }
}

private val PREVIEW_MAX_WIDTH = 132.dp
private val PREVIEW_MAX_HEIGHT = 84.dp
private val PREVIEW_MIN_DIMENSION = 32.dp
private const val DENSE_GRID_THRESHOLD = 10
private const val VERY_DENSE_GRID_THRESHOLD = 15
