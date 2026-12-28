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

package com.rerokutosei.chimera.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rerokutosei.chimera.data.model.AppColorScheme
import com.rerokutosei.chimera.data.model.PredefinedColorSchemes
import com.rerokutosei.chimera.data.model.ThemeMode
import com.rerokutosei.chimera.data.repository.ThemeRepository
import com.rerokutosei.chimera.utils.color.ColorUtils

@Composable
fun chimeraSliderColors(): SliderColors = SliderDefaults.colors(
    thumbColor = MaterialTheme.colorScheme.onSecondaryContainer,
    activeTrackColor = MaterialTheme.colorScheme.primary,
    inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
    activeTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f),
    inactiveTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
)

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val themeSettingsManager = ThemeRepository.getInstance(context)

    // 获取颜色方案设置
    val selectedColorScheme by themeSettingsManager.getSelectedColorSchemeFlow()
        .collectAsStateWithLifecycle(initialValue = "bocchi")

    val colorScheme = getColorScheme(
        selectedColorScheme = selectedColorScheme,
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        context = context,
        themeSettingsManager = themeSettingsManager
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.setDecorFitsSystemWindows(window, false)

            val insetsController = WindowCompat.getInsetsController(window, view)

            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
private fun getColorScheme(
    selectedColorScheme: String,
    darkTheme: Boolean,
    dynamicColor: Boolean,
    context: Context,
    themeSettingsManager: ThemeRepository
): androidx.compose.material3.ColorScheme {
    return when {
        dynamicColor && selectedColorScheme == "dynamic" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        // 自定义颜色方案
        selectedColorScheme == "custom" -> getCustomColorScheme(themeSettingsManager, darkTheme)

        else -> getPredefinedColorScheme(selectedColorScheme, darkTheme)
    }
}

@Composable
private fun getCustomColorScheme(
    themeSettingsManager: ThemeRepository,
    darkTheme: Boolean
): androidx.compose.material3.ColorScheme {
    val customPrimary by themeSettingsManager.getCustomPrimaryColorFlow()
        .collectAsStateWithLifecycle(initialValue = "")
    val customSecondary by themeSettingsManager.getCustomSecondaryColorFlow()
        .collectAsStateWithLifecycle(initialValue = "")
    val customTertiary by themeSettingsManager.getCustomTertiaryColorFlow()
        .collectAsStateWithLifecycle(initialValue = "")

    // 如果自定义颜色为空，则使用默认的 Bocchi 颜色方案作为后备
    val primary = if (customPrimary.isNotEmpty()) {
        parseColorSafely(customPrimary, PredefinedColorSchemes.bocchi.primary)
    } else {
        PredefinedColorSchemes.bocchi.primary
    }

    val secondary = if (customSecondary.isNotEmpty()) {
        parseColorSafely(customSecondary, PredefinedColorSchemes.bocchi.secondary)
    } else {
        PredefinedColorSchemes.bocchi.secondary
    }

    val tertiary = if (customTertiary.isNotEmpty()) {
        parseColorSafely(customTertiary, PredefinedColorSchemes.bocchi.tertiary)
    } else {
        PredefinedColorSchemes.bocchi.tertiary
    }

    return buildSeedColorScheme(
        scheme = AppColorScheme(
            name = "custom",
            primary = primary,
            secondary = secondary,
            tertiary = tertiary
        ),
        darkTheme = darkTheme
    )
}

/**
 * 解析颜色字符串
 * @param colorString 颜色字符串
 * @param defaultColor 解析失败时的默认颜色
 * @return 解析后的颜色或默认颜色
 */
private fun parseColorSafely(colorString: String, defaultColor: Color): Color {
    return ColorUtils.parseColorSafely(colorString, defaultColor)
}

private fun getPredefinedColorScheme(
    selectedColorScheme: String,
    darkTheme: Boolean
): androidx.compose.material3.ColorScheme {
    val scheme = PredefinedColorSchemes.findByName(selectedColorScheme)
    return buildSeedColorScheme(scheme = scheme, darkTheme = darkTheme)
}

private fun buildSeedColorScheme(
    scheme: AppColorScheme,
    darkTheme: Boolean
): androidx.compose.material3.ColorScheme {
    val pHsv = ColorUtils.colorToHSV(scheme.primary)
    val h = pHsv[0]
    val s = pHsv[1]
    val isYellowHue = h in 40f..70f && s > 0.4f

    fun onColorFor(bg: Color): Color =
        if (bg.luminance() > 0.42f || (isYellowHue && bg.luminance() > 0.28f)) {
            Color(0xFF221A00)
        } else {
            Color.White
        }

    if (darkTheme) {
        val adjusted = PredefinedColorSchemes.adjustColorsForDarkTheme(scheme)
        val primary = adjusted.primary
        val secondary = adjusted.secondary
        val tertiary = adjusted.tertiary
        val surface = Color(0xFF111114)
        val surfaceContainer = Color(0xFF1F1F24)
        val brightAccentText = lerp(Color.White, scheme.primary, 0.78f)
        val primaryContainer = primary.copy(alpha = 0.28f).compositeOver(surfaceContainer)
        val secondaryContainer = primary.copy(alpha = 0.22f).compositeOver(surfaceContainer)
        val tertiaryContainer = tertiary.copy(alpha = 0.24f).compositeOver(surfaceContainer)

        return darkColorScheme(
            primary = primary,
            onPrimary = onColorFor(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = brightAccentText,
            inversePrimary = scheme.primary,
            secondary = secondary,
            onSecondary = onColorFor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = brightAccentText,
            tertiary = tertiary,
            onTertiary = onColorFor(tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = lerp(Color.White, scheme.tertiary, 0.78f),
            background = surface,
            onBackground = Color(0xFFECECF0),
            surface = surface,
            onSurface = Color(0xFFECECF0),
            surfaceVariant = Color(0xFF2B2B33),
            onSurfaceVariant = Color(0xFFA8A8B2),
            surfaceContainerLowest = Color(0xFF0B0B0D),
            surfaceContainerLow = Color(0xFF18181C),
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = Color(0xFF27272D),
            surfaceContainerHighest = Color(0xFF313138),
            outline = Color(0xFF72727D),
            outlineVariant = Color(0xFF383842),
            inverseSurface = Color(0xFFECECF0),
            inverseOnSurface = Color(0xFF1C1C21),
            surfaceTint = primary
        )
    }

    val primary = scheme.primary
    val secondary = scheme.secondary
    val tertiary = scheme.tertiary
    val surface = Color(0xFFFAFAFC)
    val surfaceContainer = Color(0xFFF0F0F3)
    val vividAccentText = if (isYellowHue) {
        Color.hsv(h, s.coerceAtLeast(0.75f), 0.56f)
    } else {
        Color.hsv(h, s.coerceAtLeast(0.55f).coerceAtMost(0.95f), pHsv[2].coerceAtMost(0.78f))
    }
    val primaryContainer = lerp(Color.White, primary, 0.20f)
    val secondaryContainer = lerp(Color.White, primary, 0.16f)
    val tertiaryContainer = lerp(Color.White, tertiary, 0.18f)

    return lightColorScheme(
        primary = primary,
        onPrimary = onColorFor(primary),
        primaryContainer = primaryContainer,
        onPrimaryContainer = vividAccentText,
        inversePrimary = PredefinedColorSchemes.adjustColorsForDarkTheme(scheme).primary,
        secondary = secondary,
        onSecondary = onColorFor(secondary),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = vividAccentText,
        tertiary = tertiary,
        onTertiary = onColorFor(tertiary),
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = vividAccentText,
        background = surface,
        onBackground = Color(0xFF1B1B1F),
        surface = surface,
        onSurface = Color(0xFF1B1B1F),
        surfaceVariant = Color(0xFFE7E7EC),
        onSurfaceVariant = Color(0xFF56565F),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF5F5F7),
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = Color(0xFFE8E8EC),
        surfaceContainerHighest = Color(0xFFDFDFE5),
        outline = Color(0xFF8C8C96),
        outlineVariant = Color(0xFFD5D5DC),
        inverseSurface = Color(0xFF28282E),
        inverseOnSurface = Color(0xFFF4F4F7),
        surfaceTint = primary
    )
}

/**
 * 根据主题设置确定是否使用深色主题
 * @param context 上下文
 * @return 是否使用深色主题
 */
@Composable
fun shouldUseDarkTheme(): Boolean {
    val context = LocalContext.current
    val themeSettingsManager = ThemeRepository.getInstance(context)
    val themeMode by themeSettingsManager.getThemeModeFlow()
        .collectAsStateWithLifecycle(initialValue = ThemeMode.AUTO)

    return when (themeMode) {
        ThemeMode.AUTO -> isSystemInDarkTheme() // 自动模式，跟随系统
        ThemeMode.DARK -> true // 深色模式
        ThemeMode.LIGHT -> false // 浅色模式
    }
}
