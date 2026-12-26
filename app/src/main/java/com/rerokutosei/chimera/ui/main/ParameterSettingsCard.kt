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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.ui.settings.getThumbShape
import com.rerokutosei.chimera.ui.theme.SpacingColorPickerDialog
import com.rerokutosei.chimera.ui.theme.chimeraSliderColors
import com.rerokutosei.chimera.ui.theme.shouldUseDarkTheme
import com.rerokutosei.chimera.utils.color.ColorUtils
import com.t8rin.fancyslider.fancy.FancySlider

@Composable
fun ParameterSettingsCard(
    uiState: MainUiState,
    isPageEntered: Boolean,
    isDataLoaded: Boolean,
    isInteractionEnabled: Boolean = true,
    sliderThumbShape: Int,
    onUpdateStitchMode: (StitchMode) -> Unit,
    onUpdateOverlayMode: (OverlayMode) -> Unit,
    onUpdateWidthScale: (WidthScale) -> Unit,
    onUpdateOverlayArea: (Int) -> Unit,
    onUpdateImageSpacing: (Int) -> Unit,
    onUpdateImageSpacingColor: (String) -> Unit = {}
) {
    val controlsEnabled = isPageEntered && isDataLoaded && isInteractionEnabled
    var isExpanded by rememberSaveable { mutableStateOf(true) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "parameter_card_chevron"
    )
    // 拼接参数设置
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isPageEntered && isDataLoaded) 1f else 0f),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.stitch_direction),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = MaterialTheme.typography.labelLarge.fontSize * 0.95f
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))

                val stitchModes = listOf(
                    StitchMode.DIRECT_HORIZONTAL,
                    StitchMode.DIRECT_VERTICAL
                )

                Box(modifier = Modifier.weight(1f)) {
                    CustomSegmentedButtonRow(
                        options = stitchModes,
                        selectedOption = uiState.stitchMode,
                        onOptionSelected = {
                            if (controlsEnabled) {
                                onUpdateStitchMode(it)
                            }
                        },
                        optionDisplayName = { getModeDisplayName(it) }
                    )
                }

                IconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_ms_expand_more),
                        contentDescription = stringResource(
                            if (isExpanded) R.string.collapse_parameters else R.string.expand_parameters
                        ),
                        modifier = Modifier.rotate(chevronRotation)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.image_overlay),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = MaterialTheme.typography.labelLarge.fontSize * 0.95f
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))

                val overlayModes = listOf(
                    OverlayMode.DISABLED,
                    OverlayMode.ENABLED
                )

                CustomSegmentedButtonRow(
                    options = overlayModes,
                    selectedOption = uiState.overlayMode,
                    onOptionSelected = {
                        if (controlsEnabled) {
                            onUpdateOverlayMode(it)
                        }
                    },
                    optionDisplayName = {
                        when (it) {
                            OverlayMode.DISABLED -> stringResource(R.string.overlay_disabled)
                            OverlayMode.ENABLED -> stringResource(R.string.overlay_enabled)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (uiState.overlayMode == OverlayMode.ENABLED) {
                val scaleText = if (uiState.stitchMode == StitchMode.DIRECT_VERTICAL) {
                    stringResource(R.string.width_scaling)
                } else {
                    stringResource(R.string.height_scaling)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = scaleText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = MaterialTheme.typography.labelLarge.fontSize * 0.95f
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))

                    // 叠加模式下，只显示最小和最大选项，隐藏原始选项
                    val widthScales = listOf(
                        WidthScale.MIN_WIDTH,
                        WidthScale.MAX_WIDTH
                    )

                    CustomSegmentedButtonRow(
                        options = widthScales,
                        selectedOption = uiState.widthScale,
                        onOptionSelected = {
                            if (controlsEnabled) {
                                onUpdateWidthScale(it)
                            }
                        },
                        optionDisplayName = {
                            if (uiState.stitchMode == StitchMode.DIRECT_VERTICAL) {
                                getWidthScaleDisplayName(it)
                            } else {
                                getHeightScaleDisplayName(it)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.overlay_ratio),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = MaterialTheme.typography.labelLarge.fontSize * 0.95f
                        )
                    )
                    Text("${uiState.overlayArea}%")
                }
                FancySlider(
                    value = uiState.overlayArea.toFloat(),
                    onValueChange = {
                        if (controlsEnabled) {
                            onUpdateOverlayArea(it.toInt())
                        }
                    },
                    valueRange = 0f..100f,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = controlsEnabled,
                    colors = chimeraSliderColors(),
                    thumbShape = getThumbShape(sliderThumbShape),
                    drawContainer = false
                )
            } else {
                val scaleText = if (uiState.stitchMode == StitchMode.DIRECT_VERTICAL) {
                    stringResource(R.string.width_scaling)
                } else {
                    stringResource(R.string.height_scaling)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = scaleText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = MaterialTheme.typography.labelLarge.fontSize * 0.95f
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))

                    // 当不使用叠加模式时，显示所有缩放选项
                    val widthScales = listOf(
                        WidthScale.MIN_WIDTH,
                        WidthScale.NONE,
                        WidthScale.MAX_WIDTH
                    )

                    CustomSegmentedButtonRow(
                        options = widthScales,
                        selectedOption = uiState.widthScale,
                        onOptionSelected = {
                            if (controlsEnabled) {
                                onUpdateWidthScale(it)
                            }
                        },
                        optionDisplayName = {
                            if (uiState.stitchMode == StitchMode.DIRECT_VERTICAL) {
                                getWidthScaleDisplayName(it)
                            } else {
                                getHeightScaleDisplayName(it)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.image_spacing),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = MaterialTheme.typography.labelLarge.fontSize * 0.95f
                        )
                    )
                    var showColorPicker by remember { mutableStateOf(false) }
                    val spacingColor =
                        ColorUtils.parseColorSafely(uiState.imageSpacingColor, Color.Black)
                    val isDark = shouldUseDarkTheme()
                    val displayColor =
                        if (isDark && spacingColor != Color.Black) ColorUtils.adjustColorForDarkTheme(
                            spacingColor
                        ) else spacingColor
                    Row(
                        modifier = Modifier.clickable(
                            enabled = controlsEnabled,
                            onClick = { showColorPicker = true }
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(displayColor)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${uiState.imageSpacing}px",
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            textAlign = TextAlign.End,
                            modifier = Modifier.widthIn(min = 38.dp)
                        )
                    }
                    if (showColorPicker) {
                        SpacingColorPickerDialog(
                            initialColor = spacingColor,
                            onColorSelected = { color ->
                                onUpdateImageSpacingColor(ColorUtils.formatColorToHex(color))
                            },
                            onDismissRequest = { showColorPicker = false }
                        )
                    }
                }

                // 图片间隔滑块
                FancySlider(
                    value = uiState.imageSpacing.toFloat(),
                    onValueChange = {
                        if (controlsEnabled) {
                            onUpdateImageSpacing(it.toInt())
                        }
                    },
                    valueRange = 0f..50f,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = controlsEnabled,
                    colors = chimeraSliderColors(),
                    thumbShape = getThumbShape(sliderThumbShape),
                    drawContainer = false
                )

                }
            }
        }
    }
}
}
