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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.model.PredefinedColorSchemes
import com.rerokutosei.chimera.data.repository.ThemeRepository
import com.rerokutosei.chimera.utils.color.ColorUtils
import com.rerokutosei.chimera.utils.common.ToastUtil

private val presetEasterEggSchemes = setOf("bocchi", "nijika", "kita", "ryo")

@Composable
internal fun rememberPresetThemeCircles(selectedColorScheme: String): List<Color> {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5
    val primaryColor = MaterialTheme.colorScheme.primary
    return remember(selectedColorScheme, isDarkTheme, primaryColor) {
        if (selectedColorScheme in presetEasterEggSchemes) {
            val baseColors = listOf(
                PredefinedColorSchemes.bocchi.primary,
                PredefinedColorSchemes.nijika.primary,
                PredefinedColorSchemes.kita.primary,
                PredefinedColorSchemes.ryo.primary
            )
            if (isDarkTheme) {
                baseColors.map { ColorUtils.adjustColorForDarkTheme(it) }
            } else {
                baseColors
            }
        } else {
            List(4) { primaryColor }
        }
    }
}

@Composable
internal fun rememberEasterEggClickHandler(selectedColorScheme: String): () -> Unit {
    val context = LocalContext.current
    var lastClickTime by remember { mutableLongStateOf(0L) }
    var clickCount by remember { mutableIntStateOf(0) }
    return {
        if (selectedColorScheme in presetEasterEggSchemes) {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastClickTime > 1000) {
                lastClickTime = currentTime
                clickCount = 1
            } else {
                clickCount++
                if (clickCount >= 4) {
                    ToastUtil.showShort(context, "Thank You!")
                    clickCount = 0
                }
            }
        }
    }
}

@Composable
fun TopAppBar(
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showHelpSheet by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val themeRepository = remember(context) { ThemeRepository.getInstance(context) }
    val selectedColorScheme by themeRepository.getSelectedColorSchemeFlow()
        .collectAsStateWithLifecycle(initialValue = "bocchi")
    val circleColors = rememberPresetThemeCircles(selectedColorScheme)
    val onEasterEggClick = rememberEasterEggClickHandler(selectedColorScheme)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.clickable(onClick = onEasterEggClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp) // 每个圆的间隔
            ) {
                circleColors.forEach { color ->
                    Canvas(
                        modifier = Modifier.size(20.dp) // 整个圆的大小
                    ) {
                        drawCircle(
                            color = color,
                            radius = size.minDimension / 2,
                            center = Offset(size.width / 2, size.height / 2),
                            style = Stroke(width = 4.dp.toPx()) // 圆线条的粗细
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { showHelpSheet = true }) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_help),
                    contentDescription = stringResource(R.string.help)
                )
            }
            IconButton(onClick = onNavigateToSettings) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_settings),
                    contentDescription = stringResource(R.string.settings)
                )
            }
        }
    }

    if (showHelpSheet) {
        HelpBottomSheet(
            onDismiss = { showHelpSheet = false }
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bottomSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = bottomSheetState,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            HelpContent()

            Spacer(modifier = Modifier.padding(bottom = 16.dp))
        }
    }
}

@Composable
fun HelpContent() {
    HelpCard(
        title = stringResource(R.string.help_card_title_mode_direct),
        content = stringResource(R.string.help_card_content_mode_direct)
    )
    HelpCard(
        title = stringResource(R.string.help_card_title_mode_overlay),
        content = stringResource(R.string.help_card_content_mode_overlay)
    )
    HelpCard(
        title = stringResource(R.string.help_card_title_format_limit),
        content = stringResource(R.string.help_card_content_format_limit)
    )
    HelpCard(
        title = stringResource(R.string.help_card_title_setting_performance),
        content = stringResource(R.string.help_card_content_setting_performance)
    )
}

@Composable
private fun HelpCard(
    title: String,
    content: String
) {
    androidx.compose.material3.Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = content,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
