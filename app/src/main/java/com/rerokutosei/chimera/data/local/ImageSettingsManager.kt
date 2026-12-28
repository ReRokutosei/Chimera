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
import androidx.datastore.preferences.core.intPreferencesKey
import com.rerokutosei.chimera.data.model.ImageListDirectionMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 图片设置管理器
 */
class ImageSettingsManager private constructor(private val context: Context) {

    companion object {
        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var INSTANCE: ImageSettingsManager? = null

        fun getInstance(context: Context): ImageSettingsManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ImageSettingsManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    // 图片设置键
    internal object PreferencesKeys {
        val OUTPUT_IMAGE_FORMAT =
            intPreferencesKey("output_image_format") // 0: PNG, 1: JPEG, 2: WEBP
        val OUTPUT_IMAGE_QUALITY = intPreferencesKey("output_image_quality") // 0-100
        val AUTO_CLEAR_IMAGES = booleanPreferencesKey("auto_clear_images")
        val USE_SAF_PICKER = booleanPreferencesKey("use_saf_picker") // 使用存储访问框架选择器
        val USE_EMBEDDED_PICKER = booleanPreferencesKey("use_embedded_picker") // 使用Embedded Picker
        val SLIDER_THUMB_SHAPE = intPreferencesKey("slider_thumb_shape") // 滑块手柄形状
        val IMAGE_LIST_DIRECTION = intPreferencesKey("image_list_direction") // 图片列表方向

        val allKeys: List<Preferences.Key<*>> = listOf(
            OUTPUT_IMAGE_FORMAT,
            OUTPUT_IMAGE_QUALITY,
            AUTO_CLEAR_IMAGES,
            USE_SAF_PICKER,
            USE_EMBEDDED_PICKER,
            SLIDER_THUMB_SHAPE,
            IMAGE_LIST_DIRECTION
        )
    }

    /**
     * 获取输出图片格式
     */
    fun getOutputImageFormatFlow(): Flow<Int> =
        context.chimeraDataStore.getPref(PreferencesKeys.OUTPUT_IMAGE_FORMAT, 1) // 默认JPEG

    /**
     * 设置输出图片格式
     */
    suspend fun setOutputImageFormat(format: Int) =
        context.chimeraDataStore.setPref(PreferencesKeys.OUTPUT_IMAGE_FORMAT, format)

    /**
     * 获取输出图片质量
     */
    fun getOutputImageQualityFlow(): Flow<Int> =
        context.chimeraDataStore.getPref(PreferencesKeys.OUTPUT_IMAGE_QUALITY, 85) // 默认85%

    /**
     * 设置输出图片质量
     */
    suspend fun setOutputImageQuality(quality: Int) =
        context.chimeraDataStore.setPref(PreferencesKeys.OUTPUT_IMAGE_QUALITY, quality)

    /**
     * 获取自动清理图片设置
     */
    fun getAutoClearImagesFlow(): Flow<Boolean> =
        context.chimeraDataStore.getPref(PreferencesKeys.AUTO_CLEAR_IMAGES, false)

    /**
     * 设置自动清理图片
     */
    suspend fun setAutoClearImages(enabled: Boolean) =
        context.chimeraDataStore.setPref(PreferencesKeys.AUTO_CLEAR_IMAGES, enabled)

    /**
     * 获取使用存储访问框架选择器设置
     */
    fun getUseSafPickerFlow(): Flow<Boolean> =
        context.chimeraDataStore.getPref(PreferencesKeys.USE_SAF_PICKER, false)

    /**
     * 设置使用存储访问框架选择器
     */
    suspend fun setUseSafPicker(enabled: Boolean) =
        context.chimeraDataStore.setPref(PreferencesKeys.USE_SAF_PICKER, enabled)

    /**
     * 获取使用Embedded Picker设置
     */
    fun getUseEmbeddedPickerFlow(): Flow<Boolean> =
        context.chimeraDataStore.getPref(PreferencesKeys.USE_EMBEDDED_PICKER, false)

    /**
     * 设置使用Embedded Picker
     */
    suspend fun setUseEmbeddedPicker(enabled: Boolean) =
        context.chimeraDataStore.setPref(PreferencesKeys.USE_EMBEDDED_PICKER, enabled)

    /**
     * 获取滑块手柄形状
     */
    fun getSliderThumbShapeFlow(): Flow<Int> =
        context.chimeraDataStore.getPref(PreferencesKeys.SLIDER_THUMB_SHAPE, 0) // 默认星形

    /**
     * 设置滑块手柄形状
     */
    suspend fun setSliderThumbShape(shape: Int) =
        context.chimeraDataStore.setPref(PreferencesKeys.SLIDER_THUMB_SHAPE, shape)

    /**
     * 获取图片列表方向
     */
    fun getImageListDirectionFlow(): Flow<ImageListDirectionMode> =
        context.chimeraDataStore.getPref(
            PreferencesKeys.IMAGE_LIST_DIRECTION,
            ImageListDirectionMode.HORIZONTAL.value
        ).map { value -> ImageListDirectionMode.fromValue(value) }

    /**
     * 设置图片列表方向
     */
    suspend fun setImageListDirection(direction: ImageListDirectionMode) =
        context.chimeraDataStore.setPref(PreferencesKeys.IMAGE_LIST_DIRECTION, direction.value)
}
