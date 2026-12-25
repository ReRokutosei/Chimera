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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

fun HapticFeedback.press() {
    performHapticFeedback(HapticFeedbackType.TextHandleMove)
}

fun HapticFeedback.longPress() {
    performHapticFeedback(HapticFeedbackType.LongPress)
}

fun Modifier.hapticsClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
) = composed {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    this.clickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = null
    ) {
        haptics.press()
        onClick()
    }
}
