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

package com.rerokutosei.chimera.data.local

import android.annotation.SuppressLint
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rerokutosei.chimera.data.model.HighlightMode
import com.rerokutosei.chimera.data.model.MosaicShape
import com.rerokutosei.chimera.data.model.MosaicTool
import com.rerokutosei.chimera.data.model.MosaicToolSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.mosaicDataStore: DataStore<Preferences> by preferencesDataStore(name = "mosaic_settings")

class MosaicSettingsManager private constructor(private val context: Context) {

    companion object {
        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var INSTANCE: MosaicSettingsManager? = null

        fun getInstance(context: Context): MosaicSettingsManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MosaicSettingsManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private object Keys {
        val TOOL = stringPreferencesKey("mosaic_tool")
        val SHAPE = stringPreferencesKey("mosaic_shape")
        val BLOCK_SIZE = intPreferencesKey("mosaic_block_size")
        val BLUR_RADIUS = intPreferencesKey("mosaic_blur_radius")
        val LOW_POLY_COUNT = intPreferencesKey("mosaic_low_poly_count")
        val CORNER_RADIUS = floatPreferencesKey("mosaic_corner_radius")
        val BRUSH_WIDTH = floatPreferencesKey("mosaic_brush_width")
        val HIGHLIGHT_MODE = stringPreferencesKey("mosaic_highlight_mode")
        val HIGHLIGHT_DIM_ALPHA = intPreferencesKey("mosaic_highlight_dim_alpha")
        val SOLID_COLOR_ARGB = intPreferencesKey("mosaic_solid_color_argb")
        val AUTO_SAMPLE_COLOR = booleanPreferencesKey("mosaic_auto_sample_color")
    }

    fun getToolSettingsFlow(): Flow<MosaicToolSettings> {
        return context.mosaicDataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { prefs ->
                MosaicToolSettings(
                    tool = prefs[Keys.TOOL]
                        ?.let { name -> MosaicTool.entries.firstOrNull { it.name == name } }
                        ?: MosaicTool.MOSAIC,
                    shape = prefs[Keys.SHAPE]
                        ?.let { name -> MosaicShape.entries.firstOrNull { it.name == name } }
                        ?: MosaicShape.RECT,
                    mosaicBlockSize = (prefs[Keys.BLOCK_SIZE] ?: MosaicToolSettings.DEFAULT_MOSAIC_BLOCK)
                        .coerceIn(MosaicToolSettings.MIN_MOSAIC_BLOCK, MosaicToolSettings.MAX_MOSAIC_BLOCK),
                    blurRadius = (prefs[Keys.BLUR_RADIUS] ?: MosaicToolSettings.DEFAULT_BLUR_RADIUS)
                        .coerceIn(MosaicToolSettings.MIN_BLUR_RADIUS, MosaicToolSettings.MAX_BLUR_RADIUS),
                    lowPolyCount = (prefs[Keys.LOW_POLY_COUNT] ?: MosaicToolSettings.DEFAULT_LOW_POLY_COUNT)
                        .coerceIn(MosaicToolSettings.MIN_LOW_POLY_COUNT, MosaicToolSettings.MAX_LOW_POLY_COUNT),
                    cornerRadiusRatio = (prefs[Keys.CORNER_RADIUS] ?: 0f)
                        .coerceIn(0f, MosaicToolSettings.MAX_CORNER_RADIUS_RATIO),
                    brushWidthRatio = (prefs[Keys.BRUSH_WIDTH] ?: MosaicToolSettings.DEFAULT_BRUSH_WIDTH_RATIO)
                        .coerceIn(
                            MosaicToolSettings.MIN_BRUSH_WIDTH_RATIO,
                            MosaicToolSettings.MAX_BRUSH_WIDTH_RATIO
                        ),
                    highlightMode = prefs[Keys.HIGHLIGHT_MODE]
                        ?.let { name -> HighlightMode.entries.firstOrNull { it.name == name } }
                        ?: HighlightMode.DIM,
                    highlightDimAlpha = (
                        prefs[Keys.HIGHLIGHT_DIM_ALPHA] ?: MosaicToolSettings.DEFAULT_HIGHLIGHT_DIM_ALPHA
                        ).coerceIn(
                        MosaicToolSettings.MIN_HIGHLIGHT_DIM_ALPHA,
                        MosaicToolSettings.MAX_HIGHLIGHT_DIM_ALPHA
                    ),
                    solidColorArgb = prefs[Keys.SOLID_COLOR_ARGB] ?: 0xFF000000.toInt(),
                    autoSampleColor = prefs[Keys.AUTO_SAMPLE_COLOR] ?: true
                )
            }
    }

    suspend fun saveToolSettings(settings: MosaicToolSettings) {
        context.mosaicDataStore.edit { prefs ->
            prefs[Keys.TOOL] = settings.tool.name
            prefs[Keys.SHAPE] = settings.shape.name
            prefs[Keys.BLOCK_SIZE] = settings.mosaicBlockSize
            prefs[Keys.BLUR_RADIUS] = settings.blurRadius
            prefs[Keys.LOW_POLY_COUNT] = settings.lowPolyCount
            prefs[Keys.CORNER_RADIUS] = settings.cornerRadiusRatio
            prefs[Keys.BRUSH_WIDTH] = settings.brushWidthRatio
            prefs[Keys.HIGHLIGHT_MODE] = settings.highlightMode.name
            prefs[Keys.HIGHLIGHT_DIM_ALPHA] = settings.highlightDimAlpha
            prefs[Keys.SOLID_COLOR_ARGB] = settings.solidColorArgb
            prefs[Keys.AUTO_SAMPLE_COLOR] = settings.autoSampleColor
        }
    }
}
