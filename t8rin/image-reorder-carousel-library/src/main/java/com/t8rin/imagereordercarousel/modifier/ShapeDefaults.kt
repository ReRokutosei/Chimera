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

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp

object ShapeDefaults {
    val extraLarge = RoundedCornerShape(28.dp)
    val large = RoundedCornerShape(20.dp)
    val default = RoundedCornerShape(16.dp)
    val medium = RoundedCornerShape(12.dp)
    val small = RoundedCornerShape(8.dp)

    val top = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = 4.dp,
        bottomEnd = 4.dp
    )
    val bottom = RoundedCornerShape(
        topStart = 4.dp,
        topEnd = 4.dp,
        bottomStart = 16.dp,
        bottomEnd = 16.dp
    )
    val bottomStart = RoundedCornerShape(
        topStart = 4.dp,
        topEnd = 4.dp,
        bottomStart = 16.dp,
        bottomEnd = 4.dp
    )
    val bottomEnd = RoundedCornerShape(
        topStart = 4.dp,
        topEnd = 4.dp,
        bottomStart = 4.dp,
        bottomEnd = 16.dp
    )
}

@Composable
internal fun animateShape(
    targetValue: RoundedCornerShape
): CornerBasedShape {
    val spec = spring<androidx.compose.ui.unit.Dp>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val topStart by animateDpAsState(targetValue = 0.dp.coerceAtLeast(targetValue.topStart.dpValue()), animationSpec = spec, label = "topStart")
    val topEnd by animateDpAsState(targetValue = 0.dp.coerceAtLeast(targetValue.topEnd.dpValue()), animationSpec = spec, label = "topEnd")
    val bottomStart by animateDpAsState(targetValue = 0.dp.coerceAtLeast(targetValue.bottomStart.dpValue()), animationSpec = spec, label = "bottomStart")
    val bottomEnd by animateDpAsState(targetValue = 0.dp.coerceAtLeast(targetValue.bottomEnd.dpValue()), animationSpec = spec, label = "bottomEnd")
    return RoundedCornerShape(
        topStart = topStart,
        topEnd = topEnd,
        bottomStart = bottomStart,
        bottomEnd = bottomEnd
    )
}

private fun androidx.compose.foundation.shape.CornerSize.dpValue(): androidx.compose.ui.unit.Dp =
    when (this) {
        else -> toPx(
            shapeSize = androidx.compose.ui.geometry.Size(120f, 120f),
            density = androidx.compose.ui.unit.Density(1f)
        ).dp
    }
