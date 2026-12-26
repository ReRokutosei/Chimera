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

package com.rerokutosei.chimera.ui.settings

import android.os.Build
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.model.ColorScheme
import com.rerokutosei.chimera.data.model.PredefinedColorSchemes
import com.rerokutosei.chimera.data.model.ThemeMode
import com.rerokutosei.chimera.ui.theme.ColorSchemePreview
import com.rerokutosei.chimera.ui.theme.CustomColorPickerDialog
import com.rerokutosei.chimera.utils.color.ColorUtils
import com.t8rin.fancyslider.shapes.DropletShape
import com.t8rin.fancyslider.shapes.EggShape
import com.t8rin.fancyslider.shapes.MaterialStarShape
import com.t8rin.fancyslider.shapes.OvalShape
import com.t8rin.fancyslider.shapes.PillShape
import com.t8rin.fancyslider.shapes.SmallMaterialStarShape
import com.t8rin.fancyslider.shapes.SquircleShape

@Composable
fun DisplaySettingsSection(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        DisplaySettingsHeader()

        SettingsGroupCard {
            ThemeModeSettings(uiState = uiState, viewModel = viewModel)
            SettingsGroupDivider()
            ThemeColorSettings(uiState = uiState, viewModel = viewModel)
            SettingsGroupDivider()
            SliderHandleIconSettings(uiState = uiState, viewModel = viewModel)
        }
    }
}

@Composable
fun DisplaySettingsHeader(modifier: Modifier = Modifier) {
    SettingsGroupHeader(
        icon = Icons.Rounded.BrightnessMedium,
        title = stringResource(R.string.display_settings),
        modifier = modifier
    )
}

@Composable
fun ThemeModeSettings(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel
) {
    // 主题模式设置
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        supportingContent = null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.theme_mode),
                style = MaterialTheme.typography.bodyLarge
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 自动模式按钮
                ThemeModeIconButton(
                    selected = uiState.themeMode == ThemeMode.AUTO,
                    onClick = { viewModel.setThemeMode(ThemeMode.AUTO) },
                    selectedIcon = if (isSystemInDarkTheme()) Icons.Rounded.BrightnessMedium else Icons.Rounded.BrightnessHigh,
                    unselectedIcon = Icons.Rounded.BrightnessAuto,
                    contentDescription = stringResource(R.string.auto_mode)
                )

                // 浅色模式按钮
                ThemeModeIconButton(
                    selected = uiState.themeMode == ThemeMode.LIGHT,
                    onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                    selectedIcon = Icons.Rounded.Flare,
                    unselectedIcon = Icons.Rounded.LightMode,
                    contentDescription = stringResource(R.string.light_mode)
                )

                // 深色模式按钮
                ThemeModeIconButton(
                    selected = uiState.themeMode == ThemeMode.DARK,
                    onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                    selectedIcon = Icons.Rounded.DarkMode,
                    unselectedIcon = Icons.Rounded.Bedtime,
                    contentDescription = stringResource(R.string.dark_mode)
                )
            }
        }
    }
}

@Composable
fun ThemeColorSettings(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel
) {
    // 主题颜色设置
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        supportingContent = {
            var showCustomColorPicker by remember { mutableStateOf(false) }

            if (showCustomColorPicker) {
                CustomColorPickerDialog(
                    onColorSelected = { colorScheme ->
                        // 使用十六进制格式保存自定义色彩方案
                        viewModel.setCustomPrimaryColor(ColorUtils.formatColorToHex(colorScheme.primary))
                        viewModel.setCustomSecondaryColor(ColorUtils.formatColorToHex(colorScheme.secondary))
                        viewModel.setCustomTertiaryColor(ColorUtils.formatColorToHex(colorScheme.tertiary))
                        viewModel.setSelectedColorScheme("custom")
                    },
                    onDismissRequest = { showCustomColorPicker = false }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val shouldUseDarkThemePreview = when (uiState.themeMode) {
                    ThemeMode.AUTO -> isSystemInDarkTheme() // 自动模式，跟随系统
                    ThemeMode.DARK -> true // 深色模式
                    ThemeMode.LIGHT -> false // 浅色模式
                }

                // 预定义颜色方案网格
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val colorSchemes = getColorSchemes()
                    val context = LocalContext.current

                    colorSchemes.forEach { (name, colorScheme) ->
                        val dynamicColorScheme =
                            if (name == "dynamic" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                if (shouldUseDarkThemePreview) {
                                    dynamicDarkColorScheme(context)
                                } else {
                                    dynamicLightColorScheme(context)
                                }
                            } else {
                                null
                            }

                        val isColorPicker = name == "custom"

                        ColorSchemeItem(
                            modifier = Modifier.weight(1f, fill = false),
                            colorScheme = colorScheme,
                            isSelected = uiState.selectedColorScheme == name,
                            isDarkThemePreview = shouldUseDarkThemePreview,
                            onClick = {
                                if (isColorPicker) {
                                    showCustomColorPicker = true
                                } else {
                                    viewModel.setSelectedColorScheme(name)
                                }
                            },
                            dynamicColorScheme = dynamicColorScheme,
                            isColorPicker = isColorPicker
                        )
                    }

                    // 显示当前保存的自定义色彩方案
                    val hasCustomColors = uiState.customPrimaryColor.isNotEmpty() &&
                        uiState.customSecondaryColor.isNotEmpty() &&
                        uiState.customTertiaryColor.isNotEmpty()

                    // 只有在已有自定义颜色时才显示自定义颜色选择器入口和已保存的方案
                    if (hasCustomColors) {
                        val customScheme = ColorScheme(
                            name = "custom",
                            primary = parseColorString(uiState.customPrimaryColor),
                            secondary = parseColorString(uiState.customSecondaryColor),
                            tertiary = parseColorString(uiState.customTertiaryColor)
                        )

                        ColorSchemeItem(
                            modifier = Modifier.weight(1f, fill = false),
                            colorScheme = customScheme,
                            isSelected = uiState.selectedColorScheme == "custom",
                            isDarkThemePreview = shouldUseDarkThemePreview,
                            onClick = {
                                viewModel.setSelectedColorScheme("custom")
                            },
                            isColorPicker = false
                        )

                        // 显示自定义颜色选择器入口
                        ColorSchemeItem(
                            modifier = Modifier.weight(1f, fill = false),
                            colorScheme = PredefinedColorSchemes.custom,
                            isSelected = false,
                            isDarkThemePreview = shouldUseDarkThemePreview,
                            onClick = {
                                showCustomColorPicker = true
                            },
                            isColorPicker = true
                        )
                    } else {
                        // 如果没有自定义颜色，则只显示选择器入口
                        ColorSchemeItem(
                            modifier = Modifier.weight(1f, fill = false),
                            colorScheme = PredefinedColorSchemes.custom,
                            isSelected = uiState.selectedColorScheme == "custom",
                            isDarkThemePreview = shouldUseDarkThemePreview,
                            onClick = {
                                showCustomColorPicker = true
                            },
                            isColorPicker = true
                        )
                    }
                }
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.theme_color),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

/**
 * 解析颜色字符串
 * 支持多种格式：#AARRGGBB, #RRGGBB, Color(0.0, 1.0, 0.29411766, 1.0, sRGB IEC61966-2.1)
 */
private fun parseColorString(colorString: String): androidx.compose.ui.graphics.Color {
    return ColorUtils.parseColorString(colorString)
}

@Composable
fun SliderHandleIconSettings(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel
) {
    // 滑块手柄图标
    val selectedContent = MaterialTheme.colorScheme.onSecondaryContainer
    val unselectedContent = MaterialTheme.colorScheme.onSurfaceVariant
    val selectedContainer = MaterialTheme.colorScheme.secondaryContainer
    val unselectedContainer = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    val thumbScrollState = rememberScrollState()
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        supportingContent = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalFadingEdge(thumbScrollState)
                    .horizontalScroll(thumbScrollState)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val shapes = listOf(
                    MaterialStarShape to stringResource(R.string.material_star_shape),
                    SmallMaterialStarShape to stringResource(R.string.small_material_star_shape),
                    DropletShape to stringResource(R.string.droplet_shape),
                    EggShape to stringResource(R.string.egg_shape),
                    OvalShape to stringResource(R.string.oval_shape),
                    PillShape to stringResource(R.string.pill_shape),
                    SquircleShape to stringResource(R.string.squircle_shape)
                )

                // 按钮和图标的大小
                val buttonSize = 40.dp
                val iconSize = buttonSize * 0.65f

                shapes.forEachIndexed { index, (shape, _) ->
                    val isSelected = uiState.sliderThumbShape == index
                    OutlinedButton(
                        onClick = {
                            viewModel.setSliderThumbShape(index)
                        },
                        modifier = Modifier.size(buttonSize),
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isSelected) selectedContainer else unselectedContainer,
                            contentColor = if (isSelected) selectedContent else unselectedContent
                        ),
                        border = null
                    ) {
                        val color = if (isSelected) selectedContent else unselectedContent
                        Canvas(modifier = Modifier.size(iconSize)) {
                            val outlineShape = shape.createOutline(size, layoutDirection, this)
                            if (outlineShape is Outline.Generic) {
                                if (!outlineShape.path.isEmpty) {
                                    drawPath(
                                        path = outlineShape.path,
                                        color = color
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.slider_handle_icon),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
fun ThemeModeIconButton(
    selected: Boolean,
    onClick: () -> Unit,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String
) {
    val transition = updateTransition(selected, label = "iconTransition")
    val containerColor by transition.animateColor(label = "containerColor") { isSelected ->
        if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    }
    val contentColor by transition.animateColor(label = "contentColor") { isSelected ->
        if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.size(40.dp),
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = contentDescription,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun ColorSchemeItem(
    modifier: Modifier = Modifier,
    colorScheme: ColorScheme,
    isSelected: Boolean,
    isDarkThemePreview: Boolean,
    onClick: () -> Unit,
    dynamicColorScheme: androidx.compose.material3.ColorScheme? = null,
    isColorPicker: Boolean = false
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        ColorSchemePreview(
            colorScheme = colorScheme,
            isSelected = isSelected,
            isDarkTheme = isDarkThemePreview,
            onClick = onClick,
            dynamicColorScheme = dynamicColorScheme,
            isColorPicker = isColorPicker
        )
    }
}

private fun getColorSchemes(): List<Triple<String, ColorScheme, Boolean>> {
    val schemes = mutableListOf<Triple<String, ColorScheme, Boolean>>()

    schemes.add(Triple("bocchi", PredefinedColorSchemes.bocchi, false))
    schemes.add(Triple("nijika", PredefinedColorSchemes.nijika, false))
    schemes.add(Triple("kita", PredefinedColorSchemes.kita, false))
    schemes.add(Triple("ryo", PredefinedColorSchemes.ryo, false))

    // 动态色彩 (仅在 Android 12+ 可见)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        schemes.add(Triple("dynamic", PredefinedColorSchemes.dynamic, false))
    }
    return schemes
}
