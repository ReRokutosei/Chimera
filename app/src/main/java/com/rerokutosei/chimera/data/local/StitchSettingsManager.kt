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
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.rerokutosei.chimera.data.model.SplitConfig
import com.rerokutosei.chimera.ui.main.OverlayMode
import com.rerokutosei.chimera.ui.main.StitchMode
import com.rerokutosei.chimera.ui.main.WidthScale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 拼接设置管理器
 */
class StitchSettingsManager private constructor(private val context: Context) {

    companion object {
        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var INSTANCE: StitchSettingsManager? = null

        fun getInstance(context: Context): StitchSettingsManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: StitchSettingsManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    // 拼接设置键
    internal object PreferencesKeys {
        val STITCH_MODE = stringPreferencesKey("stitch_mode")
        val WIDTH_SCALE = stringPreferencesKey("width_scale")
        val OVERLAY_AREA = intPreferencesKey("overlay_area")
        val OVERLAY_MODE = stringPreferencesKey("overlay_mode")
        val IMAGE_SPACING = intPreferencesKey("image_spacing")
        val IMAGE_SPACING_COLOR = stringPreferencesKey("image_spacing_color")
        val CUT_GRID = intPreferencesKey("cut_grid")
        val CUT_PRESET = stringPreferencesKey("cut_preset")
        val CUT_ROWS = intPreferencesKey("cut_rows")
        val CUT_COLS = intPreferencesKey("cut_cols")
        val MULTI_THREAD_ENABLED = booleanPreferencesKey("multi_thread_enabled")

        val allKeys: List<Preferences.Key<*>> = listOf(
            STITCH_MODE,
            WIDTH_SCALE,
            OVERLAY_AREA,
            OVERLAY_MODE,
            IMAGE_SPACING,
            IMAGE_SPACING_COLOR,
            CUT_GRID,
            CUT_PRESET,
            CUT_ROWS,
            CUT_COLS,
            MULTI_THREAD_ENABLED
        )
    }

    fun getStitchModeFlow(): Flow<StitchMode> {
        return context.chimeraDataStore.getPref(PreferencesKeys.STITCH_MODE, "DIRECT_VERTICAL")
            .map {
                when (it) {
                    "DIRECT_HORIZONTAL" -> StitchMode.DIRECT_HORIZONTAL; else -> StitchMode.DIRECT_VERTICAL
                }
            }
    }

    suspend fun setStitchMode(mode: StitchMode) {
        context.chimeraDataStore.setPref(PreferencesKeys.STITCH_MODE, mode.name)
    }

    fun getWidthScaleFlow(): Flow<WidthScale> {
        return context.chimeraDataStore.getPref(PreferencesKeys.WIDTH_SCALE, "MIN_WIDTH")
            .map {
                when (it) {
                    "MAX_WIDTH" -> WidthScale.MAX_WIDTH; "MIN_WIDTH" -> WidthScale.MIN_WIDTH; else -> WidthScale.NONE
                }
            }
    }

    suspend fun setWidthScale(scale: WidthScale) {
        context.chimeraDataStore.setPref(PreferencesKeys.WIDTH_SCALE, scale.name)
    }

    fun getOverlayAreaFlow(): Flow<Int> =
        context.chimeraDataStore.getPref(PreferencesKeys.OVERLAY_AREA, 10)

    suspend fun setOverlayArea(area: Int) =
        context.chimeraDataStore.setPref(PreferencesKeys.OVERLAY_AREA, area)

    fun getOverlayModeFlow(): Flow<OverlayMode> {
        return context.chimeraDataStore.getPref(PreferencesKeys.OVERLAY_MODE, "DISABLED")
            .map { if (it == "ENABLED") OverlayMode.ENABLED else OverlayMode.DISABLED }
    }

    suspend fun setOverlayMode(mode: OverlayMode) {
        context.chimeraDataStore.setPref(PreferencesKeys.OVERLAY_MODE, mode.name)
    }

    fun getImageSpacingFlow(): Flow<Int> =
        context.chimeraDataStore.getPref(PreferencesKeys.IMAGE_SPACING, 0)

    suspend fun setImageSpacing(spacing: Int) =
        context.chimeraDataStore.setPref(PreferencesKeys.IMAGE_SPACING, spacing)

    fun getImageSpacingColorFlow(): Flow<String> =
        context.chimeraDataStore.getPref(PreferencesKeys.IMAGE_SPACING_COLOR, "#FF000000")

    suspend fun setImageSpacingColor(color: String) =
        context.chimeraDataStore.setPref(PreferencesKeys.IMAGE_SPACING_COLOR, color)

    fun getCutConfigFlow(): Flow<SplitConfig> {
        return context.chimeraDataStore.safeData()
            .map { preferences ->
                SplitConfig.fromStoredValues(
                    rows = preferences[PreferencesKeys.CUT_ROWS],
                    cols = preferences[PreferencesKeys.CUT_COLS],
                    legacyPresetId = preferences[PreferencesKeys.CUT_PRESET],
                    legacyGrid = preferences[PreferencesKeys.CUT_GRID]
                )
            }
    }

    suspend fun setCutConfig(config: SplitConfig) {
        context.chimeraDataStore.edit { preferences ->
            preferences[PreferencesKeys.CUT_ROWS] = config.rows
            preferences[PreferencesKeys.CUT_COLS] = config.cols
        }
    }

    fun getMultiThreadEnabledFlow(): Flow<Boolean> =
        context.chimeraDataStore.getPref(PreferencesKeys.MULTI_THREAD_ENABLED, false)

    suspend fun setMultiThreadEnabled(enabled: Boolean) =
        context.chimeraDataStore.setPref(PreferencesKeys.MULTI_THREAD_ENABLED, enabled)
}
