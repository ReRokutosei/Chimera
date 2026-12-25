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

package com.t8rin.imagereordercarousel.modifier

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal fun Modifier.fadingEdges(
    state: LazyListState,
    isVertical: Boolean,
    length: Dp = 16.dp
): Modifier = composed {
    val startAlpha by animateFloatAsState(
        targetValue = if (state.canScrollBackward) 1f else 0f,
        label = "fading_edge_start"
    )
    val endAlpha by animateFloatAsState(
        targetValue = if (state.canScrollForward) 1f else 0f,
        label = "fading_edge_end"
    )

    if (startAlpha == 0f && endAlpha == 0f) {
        this
    } else {
        this
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val edgePx = length.toPx().coerceAtLeast(1f)
                if (isVertical) {
                    if (startAlpha > 0f) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 1f - startAlpha), Color.Black),
                                startY = 0f,
                                endY = edgePx
                            ),
                            topLeft = Offset.Zero,
                            size = Size(size.width, edgePx),
                            blendMode = BlendMode.DstIn
                        )
                    }
                    if (endAlpha > 0f) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Black, Color.Black.copy(alpha = 1f - endAlpha)),
                                startY = size.height - edgePx,
                                endY = size.height
                            ),
                            topLeft = Offset(0f, size.height - edgePx),
                            size = Size(size.width, edgePx),
                            blendMode = BlendMode.DstIn
                        )
                    }
                } else {
                    if (startAlpha > 0f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Black.copy(alpha = 1f - startAlpha), Color.Black),
                                startX = 0f,
                                endX = edgePx
                            ),
                            topLeft = Offset.Zero,
                            size = Size(edgePx, size.height),
                            blendMode = BlendMode.DstIn
                        )
                    }
                    if (endAlpha > 0f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Black, Color.Black.copy(alpha = 1f - endAlpha)),
                                startX = size.width - edgePx,
                                endX = size.width
                            ),
                            topLeft = Offset(size.width - edgePx, 0f),
                            size = Size(edgePx, size.height),
                            blendMode = BlendMode.DstIn
                        )
                    }
                }
            }
    }
}
