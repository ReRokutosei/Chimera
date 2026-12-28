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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.repository.ThemeRepository

@Composable
fun AppNavigationRail(
    isCutMode: Boolean,
    onToggleCutMode: (Boolean) -> Unit,
    isMosaicSelected: Boolean = false,
    onNavigateToMosaic: () -> Unit = {},
    onNavigateToSettings: () -> Unit,
    isSettingsSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    var showHelpSheet by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val themeRepository = remember(context) { ThemeRepository.getInstance(context) }
    val selectedColorScheme by themeRepository.getSelectedColorSchemeFlow()
        .collectAsStateWithLifecycle(initialValue = "bocchi")
    val circleColors = rememberPresetThemeCircles(selectedColorScheme)
    val onEasterEggClick = rememberEasterEggClickHandler(selectedColorScheme)

    NavigationRail(
        modifier = modifier.fillMaxHeight(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        header = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .padding(top = 16.dp, bottom = 8.dp)
                    .clickable(onClick = onEasterEggClick)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    circleColors.take(2).forEach { color ->
                        Canvas(modifier = Modifier.size(12.dp)) {
                            drawCircle(
                                color = color,
                                radius = size.minDimension / 2,
                                center = Offset(size.width / 2, size.height / 2),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    circleColors.drop(2).forEach { color ->
                        Canvas(modifier = Modifier.size(12.dp)) {
                            drawCircle(
                                color = color,
                                radius = size.minDimension / 2,
                                center = Offset(size.width / 2, size.height / 2),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        NavigationRailItem(
            selected = !isSettingsSelected && !isMosaicSelected && !isCutMode,
            onClick = {
                onToggleCutMode(false)
            },
            icon = { Icon(ImageVector.vectorResource(R.drawable.ic_ms_layers), contentDescription = null) },
            label = { Text(stringResource(R.string.stitch_mode)) }
        )

        NavigationRailItem(
            selected = !isSettingsSelected && !isMosaicSelected && isCutMode,
            onClick = {
                onToggleCutMode(true)
            },
            icon = { Icon(ImageVector.vectorResource(R.drawable.ic_ms_grid_view), contentDescription = null) },
            label = { Text(stringResource(R.string.split_mode)) }
        )

        NavigationRailItem(
            selected = !isSettingsSelected && isMosaicSelected,
            onClick = onNavigateToMosaic,
            icon = { Icon(ImageVector.vectorResource(R.drawable.ic_ms_blur_on), contentDescription = null) },
            label = { Text(stringResource(R.string.mosaic_mode)) }
        )

        Spacer(modifier = Modifier.weight(1f))

        IconButton(
            onClick = { showHelpSheet = true },
            modifier = Modifier.padding(bottom = 4.dp)
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_ms_help),
                contentDescription = stringResource(R.string.help),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (isSettingsSelected) {
            FilledTonalIconButton(
                onClick = onNavigateToSettings,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Icon(ImageVector.vectorResource(R.drawable.ic_ms_settings), contentDescription = stringResource(R.string.settings))
            }
        } else {
            IconButton(
                onClick = onNavigateToSettings,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_settings),
                    contentDescription = stringResource(R.string.settings),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showHelpSheet) {
        HelpBottomSheet(onDismiss = { showHelpSheet = false })
    }
}
