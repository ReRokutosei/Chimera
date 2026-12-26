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

package com.t8rin.imagereordercarousel.widgets

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagereordercarousel.R
import com.t8rin.imagereordercarousel.modifier.ShapeDefaults
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun ReorderItemMoveMenu(
    canMoveToStart: Boolean,
    canMoveToEnd: Boolean,
    onMoveToStart: () -> Unit,
    onMoveToEnd: () -> Unit,
    button: @Composable (onClick: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    extraMenuContent: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(modifier) {
        button { expanded = true }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = ShapeDefaults.large,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .padding(horizontal = 8.dp)
            ) {
                EnhancedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        expanded = false
                        scope.launch {
                            delay(200)
                            onMoveToStart()
                        }
                    },
                    shape = ShapeDefaults.top,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    enabled = canMoveToStart
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_ms_last_page),
                        contentDescription = null,
                        modifier = Modifier.scale(scaleX = -1f, scaleY = 1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.move_to_start))
                }
                Spacer(Modifier.height(4.dp))
                EnhancedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        expanded = false
                        scope.launch {
                            delay(200)
                            onMoveToEnd()
                        }
                    },
                    shape = ShapeDefaults.bottom,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    enabled = canMoveToEnd
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_ms_last_page),
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.move_to_end))
                }
                if (extraMenuContent != null) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    extraMenuContent { expanded = false }
                }
            }
        }
    }
}
