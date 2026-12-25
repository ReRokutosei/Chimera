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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.t8rin.fancyslider.base.CustomRangeSliderState
import com.t8rin.fancyslider.base.CustomSliderColors
import com.t8rin.fancyslider.base.CustomSliderState

private val TickSize = 2.dp

@Composable
internal fun FancyTrack(
    sliderState: CustomSliderState,
    colors: CustomSliderColors,
    enabled: Boolean,
    trackHeight: Dp,
    shape: Shape = CircleShape
) {
    FancyTrack(
        tickFractions = sliderState.tickFractions,
        activeRangeStart = 0f,
        activeRangeEnd = sliderState.coercedValueAsFraction,
        colors = colors,
        enabled = enabled,
        trackHeight = trackHeight,
        shape = shape
    )
}

@Composable
internal fun FancyTrack(
    rangeSliderState: CustomRangeSliderState,
    colors: CustomSliderColors,
    enabled: Boolean,
    trackHeight: Dp,
    shape: Shape = CircleShape
) {
    FancyTrack(
        tickFractions = rangeSliderState.tickFractions,
        activeRangeStart = rangeSliderState.coercedActiveRangeStartAsFraction,
        activeRangeEnd = rangeSliderState.coercedActiveRangeEndAsFraction,
        colors = colors,
        enabled = enabled,
        trackHeight = trackHeight,
        shape = shape
    )
}

@Composable
private fun FancyTrack(
    tickFractions: FloatArray,
    activeRangeStart: Float,
    activeRangeEnd: Float,
    colors: CustomSliderColors,
    enabled: Boolean,
    trackHeight: Dp,
    shape: Shape
) {
    val inactiveTrackColor = colors.trackColor(enabled, active = false)
    val activeTrackColor = colors.trackColor(enabled, active = true)
    val inactiveTickColor = colors.tickColor(enabled, active = false)
    val activeTickColor = colors.tickColor(enabled, active = true)

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(trackHeight)
    ) {
        drawFancyTrack(
            tickFractions = tickFractions,
            activeRangeStart = activeRangeStart,
            activeRangeEnd = activeRangeEnd,
            inactiveTrackColor = inactiveTrackColor,
            activeTrackColor = activeTrackColor,
            inactiveTickColor = inactiveTickColor,
            activeTickColor = activeTickColor,
            shape = shape
        )
    }
}

private fun DrawScope.drawFancyTrack(
    tickFractions: FloatArray,
    activeRangeStart: Float,
    activeRangeEnd: Float,
    inactiveTrackColor: Color,
    activeTrackColor: Color,
    inactiveTickColor: Color,
    activeTickColor: Color,
    shape: Shape
) {
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val activeStart = if (isRtl) 1f - activeRangeEnd else activeRangeStart
    val activeEnd = if (isRtl) 1f - activeRangeStart else activeRangeEnd
    val tickSize = TickSize.toPx()

    drawFancyTrackSegment(
        startFraction = 0f,
        endFraction = 1f,
        color = inactiveTrackColor,
        shape = shape
    )
    drawFancyTrackSegment(
        startFraction = activeStart,
        endFraction = activeEnd,
        color = activeTrackColor,
        shape = shape
    )

    for (tick in tickFractions) {
        val outsideFraction = tick !in activeRangeStart..activeRangeEnd
        val visualTick = if (isRtl) 1f - tick else tick
        drawCircle(
            color = if (outsideFraction) inactiveTickColor else activeTickColor,
            center = Offset(size.width * visualTick, center.y),
            radius = tickSize / 2f
        )
    }
}

private fun DrawScope.drawFancyTrackSegment(
    startFraction: Float,
    endFraction: Float,
    color: Color,
    shape: Shape
) {
    val capRadius = size.height / 2f
    val left = size.width * startFraction.coerceIn(0f, 1f) - capRadius
    val right = size.width * endFraction.coerceIn(0f, 1f) + capRadius
    val width = right - left

    if (width <= 0f) return

    val outline = shape.createOutline(
        size = Size(
            width = width,
            height = size.height
        ),
        layoutDirection = layoutDirection,
        density = this
    )

    translate(left = left) {
        drawFancyTrackOutline(outline, color)
    }
}

private fun DrawScope.drawFancyTrackOutline(
    outline: Outline,
    color: Color
) {
    when (outline) {
        is Outline.Rectangle -> drawRect(
            color = color,
            topLeft = outline.rect.topLeft,
            size = outline.rect.size
        )

        is Outline.Rounded -> drawPath(
            path = Path().apply { addRoundRect(outline.roundRect) },
            color = color
        )

        is Outline.Generic -> drawPath(
            path = outline.path,
            color = color
        )
    }
}
