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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.t8rin.fancyslider.base.CustomSlider
import com.t8rin.fancyslider.base.CustomSliderState
import com.t8rin.fancyslider.base.toCustom
import com.t8rin.fancyslider.modifier.container
import com.t8rin.fancyslider.modifier.materialShadow
import com.t8rin.fancyslider.shapes.MaterialStarShape
import com.t8rin.fancyslider.utils.helper.FancySliderDefaults
import com.t8rin.fancyslider.utils.provider.ProvidesValue
import com.t8rin.fancyslider.utils.theme.outlineVariant

/**
 * A custom slider aligned with ImageToolbox's FancySlider and FancyTrack.
 */
@Composable
fun FancySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = FancySliderDefaults.colors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    thumbShape: Shape = MaterialStarShape,
    drawContainer: Boolean = true,
    drawShadows: Boolean = true,
    isAnimated: Boolean = false
) {
    val thumbColor by animateColorAsState(
        targetValue = if (enabled) colors.thumbColor else colors.disabledThumbColor,
        label = "fancy_slider_thumb_color"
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

    val sliderValue = if (isAnimated) {
        animateFloatAsState(
            targetValue = value,
            animationSpec = tween(100),
            label = "fancy_slider_value"
        ).value
    } else {
        value
    }

    val thumb: @Composable (CustomSliderState) -> Unit = { sliderState ->
        val sliderFraction by remember(sliderValue, sliderState) {
            derivedStateOf {
                val range = sliderState.valueRange.endInclusive - sliderState.valueRange.start
                if (range == 0f) 0f else (sliderValue - sliderState.valueRange.start) / range
            }
        }
        Spacer(
            Modifier
                .zIndex(100f)
                .rotate(1080f * sliderFraction)
                .size(26.dp)
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(
                        bounded = false,
                        radius = 24.dp
                    )
                )
                .hoverable(interactionSource = interactionSource)
                .materialShadow(
                    shape = thumbShape,
                    elevation = 1.dp,
                    enabled = drawShadows
                )
                .background(thumbColor, thumbShape)
        )
    }

    ProvidesValue(LocalMinimumInteractiveComponentSize, Dp.Unspecified) {
        CustomSlider(
            value = sliderValue,
            onValueChange = onValueChange,
            interactionSource = interactionSource,
            thumb = thumb,
            enabled = enabled,
            modifier = modifier.then(
                if (drawContainer) {
                    Modifier
                        .container(
                            shape = CircleShape,
                            autoShadowElevation = animateDpAsState(
                                targetValue = if (drawShadows) 1.dp else 0.dp,
                                label = "fancy_slider_shadow"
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
            track = { sliderState ->
                FancyTrack(
                    sliderState = sliderState,
                    colors = colors.toCustom(),
                    trackHeight = FancySliderDefaults.TrackHeight,
                    enabled = enabled
                )
            }
        )
    }
}
