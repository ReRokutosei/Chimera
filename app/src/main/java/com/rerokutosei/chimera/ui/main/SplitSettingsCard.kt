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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiniCutGridPreview(
                    rows = cutConfig.rows,
                    cols = cutConfig.cols
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = stringResource(R.string.split_decrease),
                enabled = value > SplitConfig.MIN_DIMENSION,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange((value - 1).coerceAtLeast(SplitConfig.MIN_DIMENSION))
                }
            )
            CutStepButton(
                icon = Icons.Rounded.ChevronRight,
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
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val fillColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
    val aspect = when {
        cols > rows -> 42.dp to 28.dp
        rows > cols -> 28.dp to 42.dp
        else -> 36.dp to 36.dp
    }
    Canvas(
        modifier = modifier
            .width(aspect.first)
            .height(aspect.second)
    ) {
        val stroke = 1.5.dp.toPx()
        val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        drawRoundRect(
            color = fillColor,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height),
            cornerRadius = radius
        )
        drawRoundRect(
            color = lineColor,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height),
            cornerRadius = radius,
            style = Stroke(width = stroke)
        )
        for (c in 1 until cols) {
            val x = size.width * c / cols
            drawLine(
                color = lineColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = stroke
            )
        }
        for (r in 1 until rows) {
            val y = size.height * r / rows
            drawLine(
                color = lineColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = stroke
            )
        }
    }
}
