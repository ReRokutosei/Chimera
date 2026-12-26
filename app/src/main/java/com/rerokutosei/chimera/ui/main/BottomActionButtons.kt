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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rerokutosei.chimera.R

@Composable
fun BottomActionButtons(
    uiState: MainUiState,
    isCutMode: Boolean = false,
    controlsEnabled: Boolean,
    onClearImages: () -> Unit,
    onStartStitching: () -> Unit,
    onStartCutting: () -> Unit = {},
    onNavigateToStitch: () -> Unit,
    isStartButtonEnabled: Boolean = true,
    onAddImages: () -> Unit = {}
) {
    val buttonPadding = PaddingValues(horizontal = 8.dp)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 清空图片按钮
        FilledTonalButton(
            onClick = {
                if (controlsEnabled) {
                    onClearImages()
                }
            },
            modifier = Modifier.weight(1f),
            contentPadding = buttonPadding,
            enabled = uiState.selectedImages.isNotEmpty() && controlsEnabled
        ) {
            Text(
                text = stringResource(R.string.clear_images),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 添加图片按钮
        FilledTonalButton(
            onClick = {
                if (controlsEnabled) {
                    onAddImages()
                }
            },
            modifier = Modifier.weight(1f),
            contentPadding = buttonPadding,
            enabled = controlsEnabled
        ) {
            Text(
                text = stringResource(R.string.add_images),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 开始拼接/切割按钮
        if (isCutMode) {
            Button(
                onClick = {
                    if (controlsEnabled && uiState.selectedImages.isNotEmpty()) {
                        onNavigateToStitch()
                        onStartCutting()
                    }
                },
                modifier = Modifier.weight(1f),
                contentPadding = buttonPadding,
                enabled = uiState.selectedImages.isNotEmpty() && controlsEnabled && isStartButtonEnabled
            ) {
                Text(
                    text = stringResource(R.string.start_splitting),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Button(
                onClick = {
                    if (controlsEnabled && uiState.selectedImages.size >= 2) {
                        onNavigateToStitch()
                        onStartStitching()
                    }
                },
                modifier = Modifier.weight(1f),
                contentPadding = buttonPadding,
                enabled = uiState.selectedImages.size >= 2 && controlsEnabled && isStartButtonEnabled
            ) {
                Text(
                    text = stringResource(R.string.start_stitching),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}