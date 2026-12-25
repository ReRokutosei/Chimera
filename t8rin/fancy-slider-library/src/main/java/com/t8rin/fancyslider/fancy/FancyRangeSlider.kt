/*
 * Based on ImageToolbox, an image editor for android
 * Original work Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 * Modified work Copyright (c) 2026 ReRokutosei
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * You should have received a copy of the Apache License
 * along with this program. If not, see <http://www.apache.org/licenses/LICENSE-2.0>.
 *
 * This file contains modifications from the original source code.
 * Original source: https://github.com/T8RIN/ImageToolbox
 */

package com.t8rin.fancyslider.fancy

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderColors
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.t8rin.fancyslider.base.CustomRangeSlider
import com.t8rin.fancyslider.base.toCustom
import com.t8rin.fancyslider.modifier.container
import com.t8rin.fancyslider.modifier.materialShadow
import com.t8rin.fancyslider.shapes.MaterialStarShape
import com.t8rin.fancyslider.utils.helper.FancySliderDefaults
import com.t8rin.fancyslider.utils.provider.ProvidesValue
import com.t8rin.fancyslider.utils.theme.outlineVariant

/**
 * A custom range slider aligned with ImageToolbox's FancyRangeSlider and FancyTrack.
 */
@Composable
fun FancyRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = FancySliderDefaults.colors(),
    startInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    endInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    thumbShape: Shape = MaterialStarShape,
    drawContainer: Boolean = true,
    drawShadows: Boolean = true
) {
    val thumbColor by animateColorAsState(
        targetValue = if (enabled) colors.thumbColor else colors.disabledThumbColor,
        label = "fancy_range_slider_thumb_color"
    )

    if (steps != 0) {
        var compositions by remember { mutableIntStateOf(0) }
        val haptics = LocalHapticFeedback.current
        val updatedValue by rememberUpdatedState(newValue = value)

        LaunchedEffect(updatedValue) {
            if (compositions > 0) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            compositions++
        }
    }

    ProvidesValue(LocalMinimumInteractiveComponentSize, Dp.Unspecified) {
        CustomRangeSlider(
            value = value,
            onValueChange = onValueChange,
            startInteractionSource = startInteractionSource,
            endInteractionSource = endInteractionSource,
            enabled = enabled,
            modifier = modifier.then(
                if (drawContainer) {
                    Modifier
                        .container(
                            shape = CircleShape,
                            autoShadowElevation = animateDpAsState(
                                targetValue = if (drawShadows) 1.dp else 0.dp,
                                label = "fancy_range_slider_shadow"
                            ).value,
                            resultPadding = 0.dp,
                            borderColor = MaterialTheme.colorScheme
                                .outlineVariant()
                                .copy(0.3f),
                            color = Color.Transparent
                                .copy(0.5f)
                                .compositeOver(MaterialTheme.colorScheme.surface)
                                .copy(colors.activeTrackColor.alpha),
                            composeColorOnTopOfBackground = false
                        )
                        .padding(horizontal = 6.dp)
                } else {
                    Modifier
                }
            ),
            colors = colors.toCustom(),
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            steps = steps,
            startThumb = {
                Spacer(
                    Modifier
                        .zIndex(100f)
                        .size(26.dp)
                        .indication(
                            interactionSource = startInteractionSource,
                            indication = ripple(
                                bounded = false,
                                radius = 24.dp
                            )
                        )
                        .hoverable(interactionSource = startInteractionSource)
                        .materialShadow(
                            shape = thumbShape,
                            elevation = 1.dp,
                            enabled = drawShadows
                        )
                        .background(thumbColor, thumbShape)
                )
            },
            endThumb = {
                Spacer(
                    Modifier
                        .zIndex(100f)
                        .size(26.dp)
                        .indication(
                            interactionSource = endInteractionSource,
                            indication = ripple(
                                bounded = false,
                                radius = 24.dp
                            )
                        )
                        .hoverable(interactionSource = endInteractionSource)
                        .materialShadow(
                            shape = thumbShape,
                            elevation = 1.dp,
                            enabled = drawShadows
                        )
                        .background(thumbColor, thumbShape)
                )
            },
            track = { sliderState ->
                FancyTrack(
                    rangeSliderState = sliderState,
                    colors = colors.toCustom(),
                    trackHeight = FancySliderDefaults.TrackHeight,
                    enabled = enabled
                )
            }
        )
    }
}
