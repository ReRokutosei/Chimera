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

package com.rerokutosei.chimera.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.rerokutosei.chimera.data.model.ImageInfo
import com.rerokutosei.chimera.utils.common.LogManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.IOException

/**
 * 图片处理仓库
 */
class ImageRepository(context: Context) {

    private val appContext = context.applicationContext
    private val logManager = LogManager.getInstance(appContext)

    /**
     * 从Uri获取图片信息
     */
    suspend fun getImageInfo(uri: Uri): ImageInfo {
        return withContext(Dispatchers.IO) {
            try {
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }

                val opened = appContext.contentResolver.openInputStream(uri)?.use { inputStream ->
                    BitmapFactory.decodeStream(inputStream, null, options)
                    true
                } ?: false

                if (opened && options.outWidth > 0 && options.outHeight > 0) {
                    ImageInfo(
                        uri = uri,
                        name = uri.lastPathSegment ?: "Unknown",
                        size = 0L,
                        mimeType = appContext.contentResolver.getType(uri)
                            ?: options.outMimeType
                            ?: "image/*",
                        width = options.outWidth,
                        height = options.outHeight
                    )
                } else {
                    logManager.warn("ImageRepository", "无法加载图片信息: $uri")
                    ImageInfo(uri = uri)
                }
            } catch (e: OutOfMemoryError) {
                logManager.error("ImageRepository", "内存不足: ${e.message}", e)
                ImageInfo(uri = uri)
            } catch (e: FileNotFoundException) {
                logManager.error("ImageRepository", "图片文件不存在: ${e.message}", e)
                ImageInfo(uri = uri)
            } catch (e: SecurityException) {
                logManager.error("ImageRepository", "没有读取图片的权限: ${e.message}", e)
                ImageInfo(uri = uri)
            } catch (e: IOException) {
                logManager.error("ImageRepository", "读取图片时发生IO错误: ${e.message}", e)
                ImageInfo(uri = uri)
            } catch (e: IllegalArgumentException) {
                logManager.error("ImageRepository", "无效的图片URI: ${e.message}", e)
                ImageInfo(uri = uri)
            }
        }
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var INSTANCE: ImageRepository? = null

        fun getInstance(context: Context): ImageRepository {
            val applicationContext = context.applicationContext
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ImageRepository(applicationContext).also { INSTANCE = it }
            }
        }
    }
}